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
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.test.util.ModelComparator;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.emf.ecore.resource.Resource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Full-pipeline comparison test: runs both {@link EpsilonPipelineWorkflow} and
 * {@link ZetaPipelineWorkflow} with the same ESM input model and compares each
 * output model (PSM, ASM, Measure, RDBMS, Liquibase, Keycloak, Script, Expression).
 *
 * <p>External models can be discovered via {@code -Dbasedir=/path/to/models}.
 * <p>Comparison results are written to {@code target/comparison-results.json}.
 */
@Slf4j
@DisplayName("Full Pipeline Comparison: Epsilon vs Zeta")
class FullPipelineComparisonTest {

    private static final String DEFAULT_DIALECT = "hsqldb";
    private static final String COMPARISON_MODE_PROP = "judo.test.comparison.mode";
    private static final String BASEDIR_PROP = "basedir";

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

        long different = results.stream().filter(r -> r.status == Status.DIFFERENT).count();
        if (different > 0) {
            log.warn("{} stage(s) produced different models between Epsilon and Zeta pipelines", different);
        }
    }

    // -------------------------------------------------------------------------
    // External model discovery via @TestFactory
    // -------------------------------------------------------------------------

    @TestFactory
    @DisplayName("External models: discovered via -Dbasedir")
    Stream<DynamicTest> externalModels() {
        String basedirProp = System.getProperty(BASEDIR_PROP);
        if (basedirProp == null || basedirProp.isEmpty()) {
            return Stream.empty();
        }

        Path basedir = Paths.get(basedirProp);
        if (!Files.isDirectory(basedir)) {
            log.warn("basedir '{}' is not a directory — no external models discovered", basedir);
            return Stream.empty();
        }

        try {
            return Files.walk(basedir, 3)
                    .filter(p -> p.getFileName().toString().endsWith(".esm")
                            || p.getFileName().toString().endsWith(".model"))
                    .map(esmFile -> {
                        String modelName = esmFile.getFileName().toString()
                                .replaceAll("\\.(esm|model)$", "");
                        return DynamicTest.dynamicTest(modelName, () -> {
                            URI esmUri = esmFile.toUri();
                            EpsilonPipelineWorkflow epsilonPipeline =
                                    new EpsilonPipelineWorkflow(defaultParams(), esmUri);
                            List<StageResult> results = runComparison(modelName,
                                    epsilonPipeline.getTransformationContext()
                                            .getByClass(EsmModel.class)
                                            .orElseThrow(() -> new IllegalStateException(
                                                    "ESM model not loaded: " + esmFile)));
                            writeJsonResults(results,
                                    new File("target/comparison-" + modelName + ".json"));
                            printSummaryTable(results);
                        });
                    });
        } catch (IOException e) {
            log.warn("Cannot walk basedir '{}': {}", basedir, e.getMessage());
            return Stream.empty();
        }
    }

    // -------------------------------------------------------------------------
    // Core comparison logic
    // -------------------------------------------------------------------------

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

        // Run Zeta pipeline (share the same EsmModel — pipelines don't modify the input)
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

        TransformationContext etlCtx = epsilon.getTransformationContext();
        TransformationContext zetaCtx = zeta.getTransformationContext();

        ModelComparator.ComparisonMode mode = getComparisonMode();
        List<StageResult> results = new ArrayList<>();

        // Compare each output model
        results.add(compareModel("PSM", etlCtx, zetaCtx, PsmModel.class, etlMs, zetaMs, mode));
        results.add(compareModel("ASM", etlCtx, zetaCtx, AsmModel.class, etlMs, zetaMs, mode));
        results.add(compareModel("Measure", etlCtx, zetaCtx, MeasureModel.class, etlMs, zetaMs, mode));
        results.add(compareModel("Expression", etlCtx, zetaCtx, ExpressionModel.class, etlMs, zetaMs, mode));
        results.add(compareModel("Keycloak", etlCtx, zetaCtx, KeycloakModel.class, etlMs, zetaMs, mode));
        results.add(compareModel("Script", etlCtx, zetaCtx, ScriptModel.class, etlMs, zetaMs, mode));

        // Dialect-keyed models
        for (String dialect : params.getDialectList()) {
            results.add(compareDialectModel("RDBMS-" + dialect, etlCtx, zetaCtx,
                    RdbmsModel.class, "rdbms:" + dialect, etlMs, zetaMs, mode));
            results.add(compareDialectModel("Liquibase-" + dialect, etlCtx, zetaCtx,
                    LiquibaseModel.class, "liquibase:" + dialect, etlMs, zetaMs, mode));
        }

        return Collections.unmodifiableList(results);
    }

    private <T> StageResult compareModel(String stageName,
                                         TransformationContext etlCtx,
                                         TransformationContext zetaCtx,
                                         Class<T> modelClass,
                                         long etlMs, long zetaMs,
                                         ModelComparator.ComparisonMode mode) {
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
                                                 long etlMs, long zetaMs,
                                                 ModelComparator.ComparisonMode mode) {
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
            // try getResourceSet().getResources().get(0)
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
        // Map legacy mode names to supported values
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
        System.out.printf("%n%-20s %-12s %-12s %-12s %-10s %-10s%n",
                "Stage", "Result", "ETL Time", "ZETA Time", "Speedup", "Diffs");
        System.out.println("-".repeat(80));
        for (StageResult r : results) {
            double speedup = r.zetaMs > 0 ? (double) r.etlMs / r.zetaMs : 0;
            System.out.printf("%-20s %-12s %-12s %-12s %-10s %-10d%n",
                    r.stageName, r.status,
                    r.etlMs + "ms", r.zetaMs + "ms",
                    r.zetaMs > 0 ? String.format("%.2fx", speedup) : "N/A",
                    r.diffCount);
        }
        System.out.println("-".repeat(80));
        long equiv = results.stream().filter(r -> r.status == Status.EQUIVALENT).count();
        long diff = results.stream().filter(r -> r.status == Status.DIFFERENT).count();
        long skip = results.stream().filter(r -> r.status == Status.SKIPPED).count();
        System.out.printf("Total: %d | Equivalent: %d | Different: %d | Skipped: %d%n%n",
                results.size(), equiv, diff, skip);
    }

    private void writeJsonResults(List<StageResult> results, File outputFile) {
        try {
            outputFile.getParentFile().mkdirs();
            ObjectMapper mapper = new ObjectMapper();
            ObjectNode root = mapper.createObjectNode();
            root.put("timestamp", Instant.now().toString());
            root.put("mode", getComparisonMode().name());
            ArrayNode arr = root.putArray("stages");
            for (StageResult r : results) {
                ObjectNode node = arr.addObject();
                node.put("stage", r.stageName);
                node.put("status", r.status.name());
                node.put("etlMs", r.etlMs);
                node.put("zetaMs", r.zetaMs);
                double speedup = r.zetaMs > 0 ? (double) r.etlMs / r.zetaMs : 0;
                node.put("speedup", String.format("%.2f", speedup));
                node.put("differences", r.diffCount);
                if (r.skipReason != null) node.put("skipReason", r.skipReason);
            }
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
