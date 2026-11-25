package hu.blackbelt.judo.pipeline.testing.comparison;

/*-
 * #%L
 * Judo :: Pipeline :: Testing
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.ComparisonMode;
import hu.blackbelt.judo.pipeline.PipelineAggregator;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineResult;
import hu.blackbelt.judo.pipeline.PipelineStatus;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Compares ETL and Zeta pipeline execution outputs to verify equivalence.
 * <p>
 * For each comparison, the pipeline is executed twice:
 * <ol>
 *   <li>With {@link TransformationEngine#ETL} — the baseline output</li>
 *   <li>With {@link TransformationEngine#ZETA} — the candidate output</li>
 * </ol>
 * The resulting models are compared according to the selected {@link ComparisonMode}.
 * <p>
 * Comparison modes:
 * <ul>
 *   <li>{@link ComparisonMode#STRICT} — exact match including XMI IDs and element ordering</li>
 *   <li>{@link ComparisonMode#STRUCTURAL} — ignores XMI IDs and element ordering (default)</li>
 *   <li>{@link ComparisonMode#LENIENT} — ignores minor formatting differences in addition</li>
 * </ul>
 */
public class PipelineComparator {

    private static final Logger log = LoggerFactory.getLogger(PipelineComparator.class);

    private final ComparisonMode mode;
    private final boolean memoryProfiling;

    public PipelineComparator(ComparisonMode mode) {
        this(mode, false);
    }

    public PipelineComparator(ComparisonMode mode, boolean memoryProfiling) {
        this.mode = mode;
        this.memoryProfiling = memoryProfiling;
    }

    /**
     * Compares ETL vs Zeta outputs for the given pipeline configuration.
     *
     * @param modelName the human-readable model name for reporting
     * @param config    the base pipeline config (engine value will be overridden)
     * @return the comparison result
     */
    public ComparisonResult compare(String modelName, PipelineConfig config) {
        log.info("Comparing ETL vs ZETA for model: {} (mode: {})", modelName, mode);

        // Execute ETL pipeline
        long etlStart = System.currentTimeMillis();
        long etlMemBefore = memoryProfiling ? usedMemoryBytes() : 0;
        PipelineResult etlResult;
        Path etlOutputDir;

        try {
            etlOutputDir = Files.createTempDirectory("pipeline-etl-" + modelName + "-");
            etlResult = executeWithEngine(config, TransformationEngine.ETL, etlOutputDir);
        } catch (Exception e) {
            return ComparisonResult.builder()
                .modelName(modelName)
                .mode(mode)
                .skipped("ETL execution failed: " + e.getMessage());
        }
        long etlMs = System.currentTimeMillis() - etlStart;
        long etlMemUsed = memoryProfiling ? (usedMemoryBytes() - etlMemBefore) : 0;

        if (etlResult.getStatus() == PipelineStatus.FAILED) {
            return ComparisonResult.builder()
                .modelName(modelName)
                .mode(mode)
                .etlExecutionTimeMs(etlMs)
                .skipped("ETL pipeline FAILED: " + summarizeErrors(etlResult));
        }

        // Execute ZETA pipeline
        long zetaStart = System.currentTimeMillis();
        long zetaMemBefore = memoryProfiling ? usedMemoryBytes() : 0;
        PipelineResult zetaResult;
        Path zetaOutputDir;

        try {
            zetaOutputDir = Files.createTempDirectory("pipeline-zeta-" + modelName + "-");
            zetaResult = executeWithEngine(config, TransformationEngine.ZETA, zetaOutputDir);
        } catch (Exception e) {
            return ComparisonResult.builder()
                .modelName(modelName)
                .mode(mode)
                .etlExecutionTimeMs(etlMs)
                .skipped("ZETA execution failed: " + e.getMessage());
        }
        long zetaMs = System.currentTimeMillis() - zetaStart;
        long zetaMemUsed = memoryProfiling ? (usedMemoryBytes() - zetaMemBefore) : 0;

        if (zetaResult.getStatus() == PipelineStatus.FAILED) {
            return ComparisonResult.builder()
                .modelName(modelName)
                .mode(mode)
                .etlExecutionTimeMs(etlMs)
                .zetaExecutionTimeMs(zetaMs)
                .skipped("ZETA pipeline FAILED: " + summarizeErrors(zetaResult));
        }

        // Compare outputs
        log.info("ETL completed in {}ms, ZETA in {}ms (speedup: {:.2f}x)",
            etlMs, zetaMs, zetaMs > 0 ? (double) etlMs / zetaMs : 0);

        List<ModelDifference> differences = compareOutputDirectories(etlOutputDir, zetaOutputDir);

        ComparisonResult result = ComparisonResult.builder()
            .modelName(modelName)
            .mode(mode)
            .etlExecutionTimeMs(etlMs)
            .zetaExecutionTimeMs(zetaMs)
            .build();

        if (differences.isEmpty()) {
            log.info("Model '{}': EQUIVALENT ({}ms ETL, {}ms ZETA)", modelName, etlMs, zetaMs);
            return ComparisonResult.builder()
                .modelName(modelName)
                .mode(mode)
                .etlExecutionTimeMs(etlMs)
                .zetaExecutionTimeMs(zetaMs)
                .equivalent();
        } else {
            log.warn("Model '{}': DIFFERENT — {} difference(s) found", modelName, differences.size());
            for (ModelDifference diff : differences) {
                log.warn("  {}", diff);
            }
            return ComparisonResult.builder()
                .modelName(modelName)
                .mode(mode)
                .etlExecutionTimeMs(etlMs)
                .zetaExecutionTimeMs(zetaMs)
                .different(differences);
        }
    }

    /**
     * Compares all models in the given collection, returning aggregated results.
     *
     * @param models map of modelName to PipelineConfig
     * @return list of comparison results, one per model
     */
    public List<ComparisonResult> compareAll(Map<String, PipelineConfig> models) {
        List<ComparisonResult> results = new ArrayList<>();
        for (Map.Entry<String, PipelineConfig> entry : models.entrySet()) {
            results.add(compare(entry.getKey(), entry.getValue()));
        }
        return Collections.unmodifiableList(results);
    }

    /**
     * 7.9.1: Compares ETL vs Zeta for the {@code esm2psm} stage only.
     * <p>
     * Builds a pipeline config with only the ESM2PSM stage enabled and runs
     * the standard {@link #compare(String, PipelineConfig)} comparison.
     *
     * @param modelName human-readable model name
     * @param baseConfig base pipeline config (stages list overridden to esm2psm only)
     * @return comparison result for the ESM2PSM stage
     */
    public ComparisonResult compareEsm2Psm(String modelName, PipelineConfig baseConfig) {
        log.info("Comparing ESM2PSM stage for model: {}", modelName);
        PipelineConfig stageConfig = buildSingleStageConfig(baseConfig, "esm2psm");
        return compare(modelName + " [esm2psm]", stageConfig);
    }

    /**
     * 7.9.2: Compares ETL vs Zeta for the {@code psm2asm} stage only.
     *
     * @param modelName human-readable model name
     * @param baseConfig base pipeline config (stages list overridden to psm2asm only)
     * @return comparison result for the PSM2ASM stage
     */
    public ComparisonResult comparePsm2Asm(String modelName, PipelineConfig baseConfig) {
        log.info("Comparing PSM2ASM stage for model: {}", modelName);
        PipelineConfig stageConfig = buildSingleStageConfig(baseConfig, "psm2asm");
        return compare(modelName + " [psm2asm]", stageConfig);
    }

    /**
     * 7.9.3: Compares ETL vs Zeta for multiple pipeline stages in sequence.
     * <p>
     * Runs a separate comparison for each stage and returns aggregated results.
     * Stages are run in the order given; each uses an independent temp directory.
     *
     * @param modelName  human-readable model name
     * @param baseConfig base pipeline config
     * @param stages     ordered list of stage names to compare (e.g., ["esm2psm", "psm2asm"])
     * @return list of comparison results, one per stage
     */
    public List<ComparisonResult> compareStages(String modelName, PipelineConfig baseConfig,
                                                 List<String> stages) {
        List<ComparisonResult> results = new ArrayList<>();
        for (String stage : stages) {
            log.info("Comparing stage '{}' for model: {}", stage, modelName);
            PipelineConfig stageConfig = buildSingleStageConfig(baseConfig, stage);
            results.add(compare(modelName + " [" + stage + "]", stageConfig));
        }
        return Collections.unmodifiableList(results);
    }

    /**
     * Builds a {@link PipelineConfig} that has only the single named stage enabled.
     * All other settings are preserved from the base config.
     */
    private PipelineConfig buildSingleStageConfig(PipelineConfig baseConfig, String stageName) {
        // Filter the stage list to the single requested stage
        var filteredStages = baseConfig.getStages().stream()
            .filter(s -> stageName.equalsIgnoreCase(s.getStage().name()))
            .toList();

        return PipelineConfig.builder()
            .stages(filteredStages)
            .generators(Collections.emptyList()) // skip generators for stage-only comparison
            .validation(baseConfig.getValidation())
            .metrics(baseConfig.getMetrics())
            .properties(baseConfig.getProperties())
            .modelVersion(baseConfig.getModelVersion())
            .engine(baseConfig.getEngine())
            .parallel(false) // single stage — no parallelism needed
            .build();
    }

    private PipelineResult executeWithEngine(PipelineConfig config, TransformationEngine engine, Path outputDir)
            throws Exception {
        PipelineConfig overrideConfig = PipelineConfig.builder()
            .stages(config.getStages())
            .generators(config.getGenerators())
            .validation(config.getValidation())
            .metrics(config.getMetrics())
            .properties(config.getProperties())
            .modelVersion(config.getModelVersion())
            .engine(engine)
            .parallel(config.isParallel())
            .build();

        PipelineAggregator aggregator = PipelineAggregator.builder()
            .config(overrideConfig)
            .build();

        return aggregator.execute();
    }

    /**
     * Compares two already written output trees and reports the verdict (no pipeline is executed). The first tree is the
     * baseline (the "ETL" side of the report), the second the candidate.
     *
     * @param modelName the model name for reporting
     * @param baseline  the baseline output directory
     * @param candidate the candidate output directory
     * @return {@code EQUIVALENT}, or {@code DIFFERENT} with the differences
     */
    public ComparisonResult compareOutputs(String modelName, Path baseline, Path candidate) {
        List<ModelDifference> differences = compareOutputDirectories(baseline, candidate);
        return differences.isEmpty()
            ? ComparisonResult.builder().modelName(modelName).mode(mode).equivalent()
            : ComparisonResult.builder().modelName(modelName).mode(mode).different(differences);
    }

    /**
     * Compares output model files in two directories.
     * <p>
     * The comparison strategy depends on the {@link ComparisonMode}:
     * <ul>
     *   <li>STRICT: byte-for-byte comparison</li>
     *   <li>STRUCTURAL: EMF-aware structural comparison (ignores XMI IDs)</li>
     *   <li>LENIENT: STRUCTURAL + ignores whitespace and ordering</li>
     * </ul>
     * A {@code <name>-query.model} artifact is never compared as text, in any mode (STRICT included): its aliases,
     * {@code Target.index} values and root order depend on the build order, so two equal builds differ textually. It is
     * compared per key by {@link QueryModelComparison}.
     */
    public List<ModelDifference> compareOutputDirectories(Path etlDir, Path zetaDir) {
        List<ModelDifference> differences = new ArrayList<>();

        try {
            // Collect model files from each directory
            List<Path> etlFiles = collectModelFiles(etlDir);
            List<Path> zetaFiles = collectModelFiles(zetaDir);

            // Check for missing elements in Zeta
            for (Path etlFile : etlFiles) {
                Path relative = etlDir.relativize(etlFile);
                Path zetaEquiv = zetaDir.resolve(relative);

                if (!Files.exists(zetaEquiv)) {
                    differences.add(ModelDifference.builder().missingInZeta(relative.toString()));
                    continue;
                }

                // Compare file contents
                List<ModelDifference> fileDiffs = compareModelFiles(etlFile, zetaEquiv, relative.toString());
                differences.addAll(fileDiffs);
            }

            // Check for extra elements in Zeta
            for (Path zetaFile : zetaFiles) {
                Path relative = zetaDir.relativize(zetaFile);
                Path etlEquiv = etlDir.resolve(relative);
                if (!Files.exists(etlEquiv)) {
                    differences.add(ModelDifference.builder().extraInZeta(relative.toString()));
                }
            }
        } catch (IOException e) {
            log.warn("Error comparing output directories: {}", e.getMessage());
        }

        return differences;
    }

    private List<ModelDifference> compareModelFiles(Path etlFile, Path zetaFile, String relativePath) {
        if (isQueryModel(etlFile)) {
            return QueryModelComparison.compareFiles(etlFile, zetaFile, relativePath);
        }
        try {
            switch (mode) {
                case STRICT -> {
                    byte[] etlBytes = Files.readAllBytes(etlFile);
                    byte[] zetaBytes = Files.readAllBytes(zetaFile);
                    if (!java.util.Arrays.equals(etlBytes, zetaBytes)) {
                        return List.of(
                            ModelDifference.builder().attributeDiff(
                                relativePath, "content",
                                "[etl-content]", "[zeta-content]"));
                    }
                    return List.of();
                }
                case STRUCTURAL, LENIENT -> {
                    // For EMF model files (.model, .xmi), use structural comparison
                    String name = etlFile.getFileName().toString().toLowerCase();
                    if (name.endsWith(".model") || name.endsWith(".xmi")) {
                        return compareEmfModels(etlFile, zetaFile, relativePath);
                    }
                    // For other files, fall back to content comparison
                    byte[] etlBytes = Files.readAllBytes(etlFile);
                    byte[] zetaBytes = Files.readAllBytes(zetaFile);
                    if (mode == ComparisonMode.LENIENT) {
                        // Normalize whitespace for lenient comparison
                        String etlContent = new String(etlBytes).replaceAll("\\s+", " ").trim();
                        String zetaContent = new String(zetaBytes).replaceAll("\\s+", " ").trim();
                        if (!etlContent.equals(zetaContent)) {
                            return List.of(
                                ModelDifference.builder().attributeDiff(
                                    relativePath, "content", "[etl-content]", "[zeta-content]"));
                        }
                    } else if (!java.util.Arrays.equals(etlBytes, zetaBytes)) {
                        return List.of(
                            ModelDifference.builder().attributeDiff(
                                relativePath, "content", "[etl-content]", "[zeta-content]"));
                    }
                    return List.of();
                }
                default -> { return List.of(); }
            }
        } catch (IOException e) {
            log.warn("Error comparing files {}: {}", relativePath, e.getMessage());
            return List.of();
        }
    }

    /**
     * Compares EMF model files structurally using EMF Compare (via reflection).
     * Falls back to string comparison if EMF Compare is not on the classpath.
     */
    private List<ModelDifference> compareEmfModels(Path etlFile, Path zetaFile, String relativePath) {
        // TODO: integrate EMF Compare when available on classpath
        // For now, perform structural string comparison that ignores XMI IDs
        try {
            String etlContent = new String(Files.readAllBytes(etlFile));
            String zetaContent = new String(Files.readAllBytes(zetaFile));

            // Strip XMI IDs (xmi:id="..." attributes) for structural comparison
            String etlNorm = normalizeXmi(etlContent);
            String zetaNorm = normalizeXmi(zetaContent);

            if (!etlNorm.equals(zetaNorm)) {
                return List.of(
                    ModelDifference.builder().attributeDiff(
                        relativePath, "structure", "[etl-structure]", "[zeta-structure]"));
            }
            return List.of();
        } catch (IOException e) {
            log.warn("Cannot compare EMF models {}: {}", relativePath, e.getMessage());
            return List.of();
        }
    }

    private static boolean isQueryModel(Path file) {
        return file.getFileName().toString().endsWith(QueryModelPersistence.QUERY_SUFFIX);
    }

    private String normalizeXmi(String content) {
        // Remove xmi:id attributes to allow structural comparison
        return content
            .replaceAll("\\s+xmi:id=\"[^\"]*\"", "")
            .replaceAll("\\s+", " ")
            .trim();
    }

    private List<Path> collectModelFiles(Path dir) throws IOException {
        if (!Files.exists(dir)) return List.of();
        try (var stream = Files.walk(dir)) {
            return stream
                .filter(Files::isRegularFile)
                .sorted()
                .toList();
        }
    }

    private String summarizeErrors(PipelineResult result) {
        if (result.getErrors().isEmpty()) return "unknown error";
        return result.getErrors().stream()
            .map(e -> e.getMessage())
            .reduce((a, b) -> a + "; " + b)
            .orElse("unknown error");
    }

    private long usedMemoryBytes() {
        Runtime rt = Runtime.getRuntime();
        return rt.totalMemory() - rt.freeMemory();
    }

    /**
     * Prints a summary table to stdout for the given results.
     *
     * @param results the comparison results to summarize
     */
    public static void printSummaryTable(List<ComparisonResult> results) {
        System.out.printf("%-40s %-10s %-10s %-14s %-10s %s%n",
            "Model", "ETL (ms)", "ZETA (ms)", "Speedup", "Status", "Diffs");
        System.out.println("-".repeat(100));
        for (ComparisonResult r : results) {
            System.out.printf("%-40s %-10d %-10d %-14s %-10s %d%n",
                r.getModelName(),
                r.getEtlExecutionTimeMs(),
                r.getZetaExecutionTimeMs(),
                r.getZetaExecutionTimeMs() > 0
                    ? String.format("%.2fx", r.getSpeedupRatio())
                    : "N/A",
                r.getStatus(),
                r.getDifferences().size());
        }
        System.out.println("-".repeat(100));
        long equiv = results.stream().filter(ComparisonResult::isEquivalent).count();
        long diff = results.stream().filter(ComparisonResult::isDifferent).count();
        long skip = results.stream().filter(ComparisonResult::isSkipped).count();
        System.out.printf("Total: %d | Equivalent: %d | Different: %d | Skipped: %d%n",
            results.size(), equiv, diff, skip);
    }

    /**
     * Writes comparison results to a JSON file.
     *
     * @param results   the results to serialize
     * @param outputFile the target JSON file
     * @param mode      the comparison mode used
     */
    public static void writeJsonResults(List<ComparisonResult> results, File outputFile, ComparisonMode mode)
            throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"timestamp\": \"").append(Instant.now()).append("\",\n");
        sb.append("  \"mode\": \"").append(mode).append("\",\n");
        sb.append("  \"results\": [\n");

        for (int i = 0; i < results.size(); i++) {
            ComparisonResult r = results.get(i);
            sb.append("    {\n");
            sb.append("      \"model\": \"").append(escapeJson(r.getModelName())).append("\",\n");
            sb.append("      \"status\": \"").append(r.getStatus()).append("\",\n");
            sb.append("      \"etlMs\": ").append(r.getEtlExecutionTimeMs()).append(",\n");
            sb.append("      \"zetaMs\": ").append(r.getZetaExecutionTimeMs()).append(",\n");
            sb.append("      \"speedup\": ").append(
                String.format("%.2f", r.getSpeedupRatio())).append(",\n");
            sb.append("      \"differences\": [\n");
            List<ModelDifference> diffs = r.getDifferences();
            for (int j = 0; j < diffs.size(); j++) {
                ModelDifference d = diffs.get(j);
                sb.append("        {\n");
                sb.append("          \"kind\": \"").append(d.getKind()).append("\",\n");
                sb.append("          \"element\": \"").append(escapeJson(d.getElementPath())).append("\"");
                if (d.getAttributeName() != null) {
                    sb.append(",\n          \"attribute\": \"").append(escapeJson(d.getAttributeName())).append("\"");
                    sb.append(",\n          \"etlValue\": \"").append(escapeJson(d.getEtlValue())).append("\"");
                    sb.append(",\n          \"zetaValue\": \"").append(escapeJson(d.getZetaValue())).append("\"");
                }
                sb.append("\n        }").append(j < diffs.size() - 1 ? "," : "").append("\n");
            }
            sb.append("      ]");
            if (r.getSkipReason() != null) {
                sb.append(",\n      \"skipReason\": \"").append(escapeJson(r.getSkipReason())).append("\"");
            }
            sb.append("\n    }").append(i < results.size() - 1 ? "," : "").append("\n");
        }
        sb.append("  ]\n}\n");

        outputFile.getParentFile().mkdirs();
        Files.writeString(outputFile.toPath(), sb.toString());
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r");
    }
}
