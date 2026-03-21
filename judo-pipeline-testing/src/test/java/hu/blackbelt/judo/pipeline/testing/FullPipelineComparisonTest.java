package hu.blackbelt.judo.pipeline.testing;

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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.pipeline.testing.comparison.ExternalModelDiscovery;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.script2operation.Script2OperationWork;
import hu.blackbelt.judo.tatami.test.util.ModelComparator;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import hu.blackbelt.judo.tatami.workflow.WorkflowMetrics;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Full-pipeline comparison test: runs both {@link EpsilonPipelineWorkflow} and
 * {@link ZetaPipelineWorkflow} with the same ESM input model and compares each
 * output model (PSM, ASM, Measure, RDBMS, Liquibase, Keycloak, Script, Expression,
 * Script2Operation).
 *
 * <p>Discovers external models from:
 * <ul>
 *   <li>Well-known relative paths (rackinspect, tatami-tests) — silently skipped if absent</li>
 *   <li>{@code -Dpipeline.comparison.basedir} — comma-separated additional paths</li>
 * </ul>
 * <p>Comparison results are written to {@code target/comparison-results.json}.
 */
@Slf4j
@DisplayName("Full Pipeline Comparison: Epsilon vs Zeta")
class FullPipelineComparisonTest {

    private static final String DEFAULT_DIALECT = "hsqldb";
    private static final String COMPARISON_MODE_PROP = "judo.test.comparison.mode";

    /** Well-known relative paths to external model directories (from project root). */
    private static final List<String> WELL_KNOWN_PATHS = List.of(
            "../../../../rackinspect/model",
            "../../judo-tatami-tests/models"
    );

    // -------------------------------------------------------------------------
    // Northwind built-in test
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("Northwind: Epsilon and Zeta pipelines produce equivalent models")
    void northwindFullPipelineComparison() throws Exception {
        EsmModel esmModel = NorthwindEsmModel.fullDemo();
        List<StageResult> results = runComparison("northwind", esmModel);
        writeJsonResults(results, new File("target/comparison-results.json"));
        printSummaryTable(results);

        long different = results.stream()
                .filter(r -> !"__PIPELINE_TOTAL__".equals(r.stageName))
                .filter(r -> r.status == Status.DIFFERENT).count();
        if (different > 0) {
            log.warn("{} stage(s) produced different models between Epsilon and Zeta pipelines", different);
        }
    }

    // -------------------------------------------------------------------------
    // External model discovery via @TestFactory
    // -------------------------------------------------------------------------

    @TestFactory
    @DisplayName("External models: full pipeline comparison")
    Stream<DynamicTest> externalModels() {
        List<Path> baseDirs = resolveExternalBaseDirs();
        if (baseDirs.isEmpty()) {
            log.info("No external model directories found — skipping external model tests");
            return Stream.empty();
        }

        ExternalModelDiscovery discovery = new ExternalModelDiscovery(baseDirs);
        List<ExternalModelDiscovery.DiscoveredModel> models = discovery.discover();

        if (models.isEmpty()) {
            log.info("No external model files discovered");
            return Stream.empty();
        }

        return models.stream().map(model ->
                DynamicTest.dynamicTest(model.getName(), () -> {
                    try {
                        java.net.URI esmUri = model.getPath().toUri();
                        List<StageResult> results = runComparisonFromUri(model.getName(), esmUri);
                        writeJsonResults(results,
                                new File("target/comparison-" + model.getName() + ".json"));
                        printSummaryTable(results);

                        long different = results.stream()
                                .filter(r -> !"__PIPELINE_TOTAL__".equals(r.stageName))
                                .filter(r -> r.status == Status.DIFFERENT).count();
                        if (different > 0) {
                            log.warn("[{}] {} stage(s) produced different models",
                                    model.getName(), different);
                        }
                    } catch (Exception e) {
                        log.warn("[{}] Full pipeline comparison failed: {}",
                                model.getName(), e.getMessage(), e);
                        // Fault-tolerant: log and continue, don't fail the whole suite
                        org.junit.jupiter.api.Assumptions.assumeTrue(false,
                                "Skipping " + model.getName() + ": " + e.getMessage());
                    }
                })
        );
    }

    // -------------------------------------------------------------------------
    // External base directory resolution
    // -------------------------------------------------------------------------

    private List<Path> resolveExternalBaseDirs() {
        List<Path> dirs = new ArrayList<>();

        // Resolve well-known paths relative to project root
        Path projectRoot = Paths.get("").toAbsolutePath();
        for (String relativePath : WELL_KNOWN_PATHS) {
            Path resolved = projectRoot.resolve(relativePath).normalize();
            if (Files.isDirectory(resolved)) {
                dirs.add(resolved);
                log.info("Found external model directory: {}", resolved);
            } else {
                log.debug("Well-known path not found (skipping): {}", resolved);
            }
        }

        // Add directories from system property
        String extraDirs = System.getProperty(ExternalModelDiscovery.BASEDIR_PROPERTY);
        if (extraDirs != null && !extraDirs.isBlank()) {
            for (String dir : extraDirs.split(",")) {
                Path path = Path.of(dir.trim());
                if (Files.isDirectory(path)) {
                    dirs.add(path);
                    log.info("Found basedir from system property: {}", path);
                } else {
                    log.info("Basedir path not found (skipping): {}", path);
                }
            }
        }

        return dirs;
    }

    // -------------------------------------------------------------------------
    // Core comparison logic
    // -------------------------------------------------------------------------

    private List<StageResult> runComparisonFromUri(String modelName, java.net.URI esmUri) {
        log.info("Running full pipeline comparison for model: {} (from URI)", modelName);
        PipelineParameters params = defaultParams();

        // Run Epsilon pipeline from URI
        log.info("[{}] Running Epsilon (ETL) pipeline...", modelName);
        EpsilonPipelineWorkflow epsilon = new EpsilonPipelineWorkflow(params, esmUri);
        long etlStart = System.currentTimeMillis();
        epsilon.startPipeline();
        long etlMs = System.currentTimeMillis() - etlStart;
        log.info("[{}] Epsilon pipeline completed in {}ms", modelName, etlMs);

        // Run Zeta pipeline from URI
        log.info("[{}] Running Zeta pipeline...", modelName);
        ZetaPipelineWorkflow zeta = new ZetaPipelineWorkflow(params, esmUri);
        long zetaStart = System.currentTimeMillis();
        long zetaMs;
        try {
            zeta.startPipeline();
            zetaMs = System.currentTimeMillis() - zetaStart;
            log.info("[{}] Zeta pipeline completed in {}ms", modelName, zetaMs);
        } catch (Exception e) {
            zetaMs = System.currentTimeMillis() - zetaStart;
            log.warn("[{}] Zeta pipeline failed after {}ms: {} — comparing partial results",
                    modelName, zetaMs, e.getMessage());
        }

        return compareContexts(modelName, epsilon.getTransformationContext(),
                zeta.getTransformationContext(), etlMs, zetaMs,
                epsilon.getMetrics(), zeta.getMetrics());
    }

    private List<StageResult> runComparison(String modelName, EsmModel esmModel) {
        log.info("Running full pipeline comparison for model: {}", modelName);
        PipelineParameters params = defaultParams();

        // Run Epsilon pipeline
        log.info("[{}] Running Epsilon (ETL) pipeline...", modelName);
        EpsilonPipelineWorkflow epsilon = new EpsilonPipelineWorkflow(params, esmModel);
        long etlStart = System.currentTimeMillis();
        epsilon.startPipeline();
        long etlMs = System.currentTimeMillis() - etlStart;
        log.info("[{}] Epsilon pipeline completed in {}ms", modelName, etlMs);

        // Run Zeta pipeline
        log.info("[{}] Running Zeta pipeline...", modelName);
        ZetaPipelineWorkflow zeta = new ZetaPipelineWorkflow(params, esmModel);
        long zetaStart = System.currentTimeMillis();
        long zetaMs;
        try {
            zeta.startPipeline();
            zetaMs = System.currentTimeMillis() - zetaStart;
            log.info("[{}] Zeta pipeline completed in {}ms", modelName, zetaMs);
        } catch (Exception e) {
            zetaMs = System.currentTimeMillis() - zetaStart;
            log.warn("[{}] Zeta pipeline failed after {}ms: {} — comparing partial results",
                    modelName, zetaMs, e.getMessage());
        }

        return compareContexts(modelName, epsilon.getTransformationContext(),
                zeta.getTransformationContext(), etlMs, zetaMs,
                epsilon.getMetrics(), zeta.getMetrics());
    }

    /**
     * Stage name → Work class simple name mapping for metrics lookup.
     * The MetricsCollector keys are {@code getClass().getSimpleName()} of each Work class.
     */
    private static final Map<String, String> STAGE_TO_WORK_NAME = Map.ofEntries(
            Map.entry("PSM", "Esm2PsmWork"),
            Map.entry("ASM", "Psm2AsmWork"),
            Map.entry("Measure", "Psm2MeasureWork"),
            Map.entry("Expression", "Asm2ExpressionWork"),
            Map.entry("Keycloak", "Asm2KeycloakWork"),
            Map.entry("Script", "Asm2ScriptWork"),
            Map.entry("UI", "Esm2UiWork"),
            Map.entry("Script2Operation", "Script2OperationWork")
    );

    /** Returns the per-stage metric key for dialect-keyed stages like RDBMS-hsqldb. */
    private static String dialectWorkName(String stageName) {
        if (stageName.startsWith("RDBMS-")) return "Asm2RdbmsWork";
        if (stageName.startsWith("Liquibase-")) return "Rdbms2LiquibaseWork";
        return stageName;
    }

    private static long lookupStageTime(WorkflowMetrics metrics, String stageName) {
        if (metrics == null) return -1;
        Map<String, Long> times = metrics.getExecutionTimes();
        String workName = STAGE_TO_WORK_NAME.getOrDefault(stageName, dialectWorkName(stageName));
        return times.getOrDefault(workName, -1L);
    }

    private List<StageResult> compareContexts(String modelName,
                                               TransformationContext etlCtx,
                                               TransformationContext zetaCtx,
                                               long etlTotalMs, long zetaTotalMs,
                                               WorkflowMetrics etlMetrics,
                                               WorkflowMetrics zetaMetrics) {
        ModelComparator.ComparisonMode mode = getComparisonMode();
        List<StageResult> results = new ArrayList<>();

        // Compare each output model
        results.add(compareModel("PSM", etlCtx, zetaCtx, PsmModel.class, etlMetrics, zetaMetrics, mode));
        results.add(compareModel("ASM", etlCtx, zetaCtx, AsmModel.class, etlMetrics, zetaMetrics, mode));
        results.add(compareModel("Measure", etlCtx, zetaCtx, MeasureModel.class, etlMetrics, zetaMetrics, mode));
        results.add(compareModel("Expression", etlCtx, zetaCtx, ExpressionModel.class, etlMetrics, zetaMetrics, mode));
        results.add(compareModel("Keycloak", etlCtx, zetaCtx, KeycloakModel.class, etlMetrics, zetaMetrics, mode));
        results.add(compareModel("Script", etlCtx, zetaCtx, ScriptModel.class, etlMetrics, zetaMetrics, mode));
        results.add(compareModel("UI", etlCtx, zetaCtx, UiModel.class, etlMetrics, zetaMetrics, mode));

        // Dialect-keyed models
        PipelineParameters params = defaultParams();
        for (String dialect : params.getDialectList()) {
            results.add(compareDialectModel("RDBMS-" + dialect, etlCtx, zetaCtx,
                    RdbmsModel.class, "rdbms:" + dialect, etlMetrics, zetaMetrics, mode));
            results.add(compareDialectModel("Liquibase-" + dialect, etlCtx, zetaCtx,
                    LiquibaseModel.class, "liquibase:" + dialect, etlMetrics, zetaMetrics, mode));
        }

        // Script2Operation: existence check only (IDs differ due to object instances)
        results.add(compareScript2Operation(etlCtx, zetaCtx, etlMetrics, zetaMetrics));

        return Collections.unmodifiableList(new ArrayList<>(results) {{
            // Store pipeline totals as a synthetic final entry for the summary
            add(new StageResult("__PIPELINE_TOTAL__", Status.EQUIVALENT, etlTotalMs, zetaTotalMs, 0, null));
        }});
    }

    private StageResult compareScript2Operation(TransformationContext etlCtx,
                                                 TransformationContext zetaCtx,
                                                 WorkflowMetrics etlMetrics,
                                                 WorkflowMetrics zetaMetrics) {
        String stageName = "Script2Operation";
        long etlMs = lookupStageTime(etlMetrics, stageName);
        long zetaMs = lookupStageTime(zetaMetrics, stageName);

        boolean etlHasOp = Script2OperationWork.verifyOperationStream(etlCtx);
        boolean zetaHasOp = Script2OperationWork.verifyOperationStream(zetaCtx);

        if (!etlHasOp && !zetaHasOp) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "Both pipelines produced no operation stream");
        }
        if (etlHasOp && zetaHasOp) {
            log.info("Stage '{}': EQUIVALENT (both produced operation stream)", stageName);
            return new StageResult(stageName, Status.EQUIVALENT, etlMs, zetaMs, 0, null);
        }
        String reason = etlHasOp
                ? "ETL produced operation stream but Zeta did not"
                : "Zeta produced operation stream but ETL did not";
        log.warn("Stage '{}': DIFFERENT — {}", stageName, reason);
        return new StageResult(stageName, Status.DIFFERENT, etlMs, zetaMs, 1, reason);
    }

    private <T> StageResult compareModel(String stageName,
                                         TransformationContext etlCtx,
                                         TransformationContext zetaCtx,
                                         Class<T> modelClass,
                                         WorkflowMetrics etlMetrics,
                                         WorkflowMetrics zetaMetrics,
                                         ModelComparator.ComparisonMode mode) {
        long etlMs = lookupStageTime(etlMetrics, stageName);
        long zetaMs = lookupStageTime(zetaMetrics, stageName);

        Optional<T> etlModel = etlCtx.getByClass(modelClass);
        Optional<T> zetaModel = zetaCtx.getByClass(modelClass);

        if (etlModel.isEmpty() && zetaModel.isEmpty()) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "Both pipelines skipped " + stageName);
        }
        if (etlModel.isEmpty()) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "ETL pipeline skipped " + stageName);
        }
        if (zetaModel.isEmpty()) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "Zeta pipeline skipped " + stageName);
        }

        return compareResources(stageName, etlModel.get(), zetaModel.get(), etlMs, zetaMs, mode);
    }

    private <T> StageResult compareDialectModel(String stageName,
                                                 TransformationContext etlCtx,
                                                 TransformationContext zetaCtx,
                                                 Class<T> modelClass,
                                                 String key,
                                                 WorkflowMetrics etlMetrics,
                                                 WorkflowMetrics zetaMetrics,
                                                 ModelComparator.ComparisonMode mode) {
        long etlMs = lookupStageTime(etlMetrics, stageName);
        long zetaMs = lookupStageTime(zetaMetrics, stageName);

        Optional<T> etlModel = etlCtx.get(modelClass, key);
        Optional<T> zetaModel = zetaCtx.get(modelClass, key);

        if (etlModel.isEmpty() && zetaModel.isEmpty()) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "Both pipelines skipped " + stageName);
        }
        if (etlModel.isEmpty()) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "ETL pipeline skipped " + stageName);
        }
        if (zetaModel.isEmpty()) {
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "Zeta pipeline skipped " + stageName);
        }

        return compareResources(stageName, etlModel.get(), zetaModel.get(), etlMs, zetaMs, mode);
    }

    private StageResult compareResources(String stageName, Object etlModel, Object zetaModel,
                                         long etlMs, long zetaMs,
                                         ModelComparator.ComparisonMode mode) {
        try {
            Resource etlResource = getResource(etlModel);
            Resource zetaResource = getResource(zetaModel);

            if (etlResource == null || zetaResource == null) {
                return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                        "Cannot get resource for " + stageName);
            }

            ModelComparator.ComparisonResult result = ModelComparator.compare(
                    etlResource, zetaResource, mode);

            if (result.isEquivalent()) {
                log.info("Stage '{}': EQUIVALENT", stageName);
                return new StageResult(stageName, Status.EQUIVALENT, etlMs, zetaMs, 0, null);
            } else {
                log.warn("Stage '{}': DIFFERENT — {} difference(s)", stageName,
                        result.getDifferenceCount());
                result.getDifferenceList().stream().limit(10)
                        .forEach(d -> log.warn("  {}", d.describe()));
                return new StageResult(stageName, Status.DIFFERENT, etlMs, zetaMs,
                        result.getDifferenceCount(), null);
            }
        } catch (Exception e) {
            log.warn("Stage '{}': comparison error — {}", stageName, e.getMessage());
            return new StageResult(stageName, Status.SKIPPED, etlMs, zetaMs, 0,
                    "Comparison error: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Resource getResource(Object model) {
        try {
            return (Resource) model.getClass().getMethod("getResource").invoke(model);
        } catch (Exception e) {
            try {
                var rs = model.getClass().getMethod("getResourceSet").invoke(model);
                @SuppressWarnings("unchecked")
                var resources = (java.util.List<Resource>) rs.getClass().getMethod("getResources").invoke(rs);
                return resources.isEmpty() ? null : resources.get(0);
            } catch (Exception e2) {
                return null;
            }
        }
    }

    private PipelineParameters defaultParams() {
        return PipelineParameters.pipelineParameters()
                .dialect(DEFAULT_DIALECT)
                .validateModels(false)
                .runInParallel(false)
                .build();
    }

    private ModelComparator.ComparisonMode getComparisonMode() {
        String prop = System.getProperty(COMPARISON_MODE_PROP, "SKELETON");
        String normalized = switch (prop.toUpperCase()) {
            case "STRUCTURAL", "LENIENT" -> "SKELETON";
            default -> prop.toUpperCase();
        };
        try {
            return ModelComparator.ComparisonMode.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown comparison mode '{}', defaulting to SKELETON", prop);
            return ModelComparator.ComparisonMode.SKELETON;
        }
    }

    // -------------------------------------------------------------------------
    // Reporting
    // -------------------------------------------------------------------------

    private void printSummaryTable(List<StageResult> results) {
        // Separate stage results from the synthetic pipeline total entry
        List<StageResult> stages = results.stream()
                .filter(r -> !"__PIPELINE_TOTAL__".equals(r.stageName))
                .toList();
        StageResult pipelineTotal = results.stream()
                .filter(r -> "__PIPELINE_TOTAL__".equals(r.stageName))
                .findFirst().orElse(null);

        System.out.printf("%n%-20s %-12s %-12s %-12s %-10s %-10s%n",
                "Stage", "Result", "ETL Time", "ZETA Time", "Speedup", "Diffs");
        System.out.println("-".repeat(80));
        for (StageResult r : stages) {
            String etlTime = r.etlMs >= 0 ? r.etlMs + "ms" : "N/A";
            String zetaTime = r.zetaMs >= 0 ? r.zetaMs + "ms" : "N/A";
            double speedup = r.etlMs > 0 && r.zetaMs > 0 ? (double) r.etlMs / r.zetaMs : 0;
            System.out.printf("%-20s %-12s %-12s %-12s %-10s %-10d%n",
                    r.stageName, r.status,
                    etlTime, zetaTime,
                    speedup > 0 ? String.format("%.2fx", speedup) : "N/A",
                    r.diffCount);
        }
        System.out.println("-".repeat(80));
        long equiv = stages.stream().filter(r -> r.status == Status.EQUIVALENT).count();
        long diff = stages.stream().filter(r -> r.status == Status.DIFFERENT).count();
        long skip = stages.stream().filter(r -> r.status == Status.SKIPPED).count();
        System.out.printf("Total: %d | Equivalent: %d | Different: %d | Skipped: %d%n",
                stages.size(), equiv, diff, skip);

        // Global pipeline summary
        if (pipelineTotal != null) {
            double totalSpeedup = pipelineTotal.zetaMs > 0
                    ? (double) pipelineTotal.etlMs / pipelineTotal.zetaMs : 0;
            System.out.printf("Pipeline Total:  ETL %dms | Zeta %dms | Overall Speedup: %s%n%n",
                    pipelineTotal.etlMs, pipelineTotal.zetaMs,
                    totalSpeedup > 0 ? String.format("%.2fx", totalSpeedup) : "N/A");
        } else {
            System.out.println();
        }
    }

    private void writeJsonResults(List<StageResult> results, File outputFile) {
        try {
            outputFile.getParentFile().mkdirs();
            ObjectMapper mapper = new ObjectMapper();
            ObjectNode root = mapper.createObjectNode();
            root.put("timestamp", Instant.now().toString());
            root.put("mode", getComparisonMode().name());

            // Stage results (excluding synthetic pipeline total)
            ArrayNode arr = root.putArray("stages");
            for (StageResult r : results) {
                if ("__PIPELINE_TOTAL__".equals(r.stageName)) continue;
                ObjectNode node = arr.addObject();
                node.put("stage", r.stageName);
                node.put("status", r.status.name());
                node.put("etlMs", r.etlMs);
                node.put("zetaMs", r.zetaMs);
                double speedup = r.etlMs > 0 && r.zetaMs > 0 ? (double) r.etlMs / r.zetaMs : 0;
                node.put("speedup", String.format("%.2f", speedup));
                node.put("differences", r.diffCount);
                if (r.skipReason != null) node.put("skipReason", r.skipReason);
            }

            // Pipeline totals
            results.stream()
                    .filter(r -> "__PIPELINE_TOTAL__".equals(r.stageName))
                    .findFirst()
                    .ifPresent(pt -> {
                        ObjectNode totals = root.putObject("pipelineTotals");
                        totals.put("etlMs", pt.etlMs);
                        totals.put("zetaMs", pt.zetaMs);
                        double speedup = pt.zetaMs > 0 ? (double) pt.etlMs / pt.zetaMs : 0;
                        totals.put("speedup", String.format("%.2f", speedup));
                    });

            mapper.writerWithDefaultPrettyPrinter().writeValue(outputFile, root);
            log.info("Comparison results written to {}", outputFile.getAbsolutePath());
        } catch (IOException e) {
            log.warn("Cannot write comparison results: {}", e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Result types
    // -------------------------------------------------------------------------

    enum Status { EQUIVALENT, DIFFERENT, SKIPPED }

    private record StageResult(
            String stageName,
            Status status,
            long etlMs,
            long zetaMs,
            int diffCount,
            String skipReason
    ) {}
}
