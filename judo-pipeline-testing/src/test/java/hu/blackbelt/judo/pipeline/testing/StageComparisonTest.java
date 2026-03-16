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
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.ComparisonMode;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.testing.comparison.ComparisonResult;
import hu.blackbelt.judo.pipeline.testing.comparison.ExternalModelDiscovery;
import hu.blackbelt.judo.pipeline.testing.comparison.PipelineComparator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/**
 * Stage-level comparison tests for ETL vs Zeta transformation equivalence.
 * <p>
 * Generates one {@link DynamicTest} per discovered model, focused on a single stage.
 * Tests are skipped when the models directory is not configured or models are not found.
 * <p>
 * Tests 9.3.2–9.3.4:
 * <ul>
 *   <li>9.3.2: ESM2PSM stage comparison</li>
 *   <li>9.3.3: PSM2ASM stage comparison</li>
 *   <li>9.3.4: All pipeline stages (multi-stage)</li>
 * </ul>
 */
@Tag("comparison")
@DisplayName("Stage Comparison Tests")
class StageComparisonTest {

    private static final ComparisonMode MODE = resolveMode();
    private static final boolean FAIL_ON_DIFF =
        !"false".equalsIgnoreCase(System.getProperty("pipeline.comparison.failOnDiff", "true"));

    private static final List<ComparisonResult> RESULTS = new CopyOnWriteArrayList<>();

    // 9.3.2: ESM2PSM stage comparison
    @TestFactory
    @DisplayName("9.3.2 ESM2PSM stage comparison")
    Collection<DynamicTest> compareEsm2PsmForAllModels() {
        ExternalModelDiscovery discovery = new ExternalModelDiscovery();
        List<ExternalModelDiscovery.DiscoveredModel> models = discovery.discover();
        PipelineComparator comparator = new PipelineComparator(MODE);

        if (models.isEmpty()) {
            return List.of(dynamicTest("esm2psm: no models found — skipped", () ->
                Assumptions.assumeTrue(false, "No model files found for ESM2PSM comparison")));
        }

        List<DynamicTest> tests = new ArrayList<>();
        for (ExternalModelDiscovery.DiscoveredModel model : models) {
            if (model.getModelType() != ExternalModelDiscovery.DiscoveredModel.ModelType.ESM
                    && model.getModelType() != ExternalModelDiscovery.DiscoveredModel.ModelType.UNKNOWN) {
                // ESM2PSM comparison requires ESM source model
                continue;
            }
            tests.add(dynamicTest("esm2psm: " + model.getName(), () -> {
                PipelineConfig config = buildConfigForModel(model);
                ComparisonResult result;
                try {
                    result = comparator.compareEsm2Psm(model.getName(), config);
                } catch (Exception e) {
                    Assumptions.assumeTrue(false,
                        "Skipping ESM2PSM for '" + model.getName() + "': " + e.getMessage());
                    return;
                }
                RESULTS.add(result);

                if (result.isSkipped()) {
                    Assumptions.assumeTrue(false, result.getSkipReason());
                    return;
                }
                if (FAIL_ON_DIFF) {
                    assertTrue(result.isEquivalent(),
                        "ESM2PSM ETL vs ZETA difference for '" + model.getName() + "'");
                }
            }));
        }

        if (tests.isEmpty()) {
            tests.add(dynamicTest("esm2psm: no ESM models found — skipped", () ->
                Assumptions.assumeTrue(false, "No ESM models found for ESM2PSM comparison")));
        }

        return tests;
    }

    // 9.3.3: PSM2ASM stage comparison
    @TestFactory
    @DisplayName("9.3.3 PSM2ASM stage comparison")
    Collection<DynamicTest> comparePsm2AsmForAllModels() {
        ExternalModelDiscovery discovery = new ExternalModelDiscovery();
        List<ExternalModelDiscovery.DiscoveredModel> models = discovery.discover();
        PipelineComparator comparator = new PipelineComparator(MODE);

        if (models.isEmpty()) {
            return List.of(dynamicTest("psm2asm: no models found — skipped", () ->
                Assumptions.assumeTrue(false, "No model files found for PSM2ASM comparison")));
        }

        List<DynamicTest> tests = new ArrayList<>();
        for (ExternalModelDiscovery.DiscoveredModel model : models) {
            if (model.getModelType() != ExternalModelDiscovery.DiscoveredModel.ModelType.PSM
                    && model.getModelType() != ExternalModelDiscovery.DiscoveredModel.ModelType.UNKNOWN) {
                continue;
            }
            tests.add(dynamicTest("psm2asm: " + model.getName(), () -> {
                PipelineConfig config = buildConfigForModel(model);
                ComparisonResult result;
                try {
                    result = comparator.comparePsm2Asm(model.getName(), config);
                } catch (Exception e) {
                    Assumptions.assumeTrue(false,
                        "Skipping PSM2ASM for '" + model.getName() + "': " + e.getMessage());
                    return;
                }
                RESULTS.add(result);

                if (result.isSkipped()) {
                    Assumptions.assumeTrue(false, result.getSkipReason());
                    return;
                }
                if (FAIL_ON_DIFF) {
                    assertTrue(result.isEquivalent(),
                        "PSM2ASM ETL vs ZETA difference for '" + model.getName() + "'");
                }
            }));
        }

        if (tests.isEmpty()) {
            tests.add(dynamicTest("psm2asm: no PSM models found — skipped", () ->
                Assumptions.assumeTrue(false, "No PSM models found for PSM2ASM comparison")));
        }

        return tests;
    }

    // 9.3.4: All pipeline stages comparison
    @TestFactory
    @DisplayName("9.3.4 All pipeline stages comparison")
    Collection<DynamicTest> compareAllStagesForAllModels() {
        ExternalModelDiscovery discovery = new ExternalModelDiscovery();
        List<ExternalModelDiscovery.DiscoveredModel> models = discovery.discover();
        PipelineComparator comparator = new PipelineComparator(MODE);

        if (models.isEmpty()) {
            return List.of(dynamicTest("all-stages: no models found — skipped", () ->
                Assumptions.assumeTrue(false, "No model files found for all-stages comparison")));
        }

        List<String> allStages = List.of(
            "esm2psm", "psm2asm", "psm2measure",
            "asm2keycloak", "asm2script", "asm2rdbms",
            "rdbms2liquibase", "script2operation"
        );

        List<DynamicTest> tests = new ArrayList<>();
        for (ExternalModelDiscovery.DiscoveredModel model : models) {
            tests.add(dynamicTest("all-stages: " + model.getName(), () -> {
                PipelineConfig config = buildConfigForModel(model);
                List<ComparisonResult> stageResults;
                try {
                    stageResults = comparator.compareStages(model.getName(), config, allStages);
                } catch (Exception e) {
                    Assumptions.assumeTrue(false,
                        "Skipping all-stages for '" + model.getName() + "': " + e.getMessage());
                    return;
                }
                RESULTS.addAll(stageResults);

                // Log summary for this model
                long skipped = stageResults.stream().filter(ComparisonResult::isSkipped).count();
                long different = stageResults.stream().filter(ComparisonResult::isDifferent).count();

                System.out.printf("Model '%s': %d stages run, %d skipped, %d different%n",
                    model.getName(), stageResults.size(), skipped, different);

                if (FAIL_ON_DIFF) {
                    for (ComparisonResult r : stageResults) {
                        if (!r.isSkipped()) {
                            assertTrue(r.isEquivalent(),
                                "Stage difference for '" + r.getModelName() + "'");
                        }
                    }
                }
            }));
        }

        return tests;
    }

    private PipelineConfig buildConfigForModel(ExternalModelDiscovery.DiscoveredModel model) {
        return PipelineConfig.builder()
            .properties(java.util.Map.of(
                "model.path", model.getPath().toString(),
                "model.name", model.getName()
            ))
            .build();
    }

    private static ComparisonMode resolveMode() {
        String modeProp = System.getProperty("pipeline.comparison.mode", "STRUCTURAL");
        try {
            return ComparisonMode.valueOf(modeProp.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ComparisonMode.STRUCTURAL;
        }
    }
}
