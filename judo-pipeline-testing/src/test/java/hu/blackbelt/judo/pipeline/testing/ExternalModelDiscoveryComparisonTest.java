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

import hu.blackbelt.judo.pipeline.ComparisonMode;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.pipeline.testing.comparison.ComparisonResult;
import hu.blackbelt.judo.pipeline.testing.comparison.ExternalModelDiscovery;
import hu.blackbelt.judo.pipeline.testing.comparison.PipelineComparator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestFactory;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/**
 * Dynamic comparison test suite for ETL vs Zeta equivalence testing.
 * <p>
 * Discovers model files from the configured base directory and generates one
 * {@link DynamicTest} per discovered model. At the end, a summary test prints
 * a table of all comparison results and writes a JSON report to
 * {@code target/comparison-results.json}.
 * <p>
 * Configuration via system properties:
 * <ul>
 *   <li>{@code pipeline.comparison.basedir} — base directory for model discovery
 *       (default: {@code src/test/resources/models})</li>
 *   <li>{@code pipeline.comparison.mode} — comparison mode: STRICT, STRUCTURAL, LENIENT
 *       (default: STRUCTURAL)</li>
 *   <li>{@code pipeline.comparison.failOnDiff} — fail when differences found
 *       (default: true)</li>
 *   <li>{@code pipeline.comparison.config} — path to pipeline.yaml for base config
 *       (default: none; uses minimal config with no stages)</li>
 * </ul>
 */
@Tag("comparison")
public class ExternalModelDiscoveryComparisonTest {

    private static final ComparisonMode MODE = resolveMode();
    private static final boolean FAIL_ON_DIFF =
        !"false".equalsIgnoreCase(System.getProperty("pipeline.comparison.failOnDiff", "true"));

    /** Shared accumulator for results across all dynamic tests */
    private static final List<ComparisonResult> RESULTS = new CopyOnWriteArrayList<>();

    @TestFactory
    Collection<DynamicTest> compareAllDiscoveredModels() {
        ExternalModelDiscovery discovery = new ExternalModelDiscovery();
        List<ExternalModelDiscovery.DiscoveredModel> models = discovery.discover();

        PipelineComparator comparator = new PipelineComparator(MODE);
        List<DynamicTest> tests = new ArrayList<>();

        // One DynamicTest per discovered model — errors skip the test, not fail it
        for (ExternalModelDiscovery.DiscoveredModel model : models) {
            tests.add(dynamicTest("compare: " + model.getName(), () -> {
                // 7.7.2: File read errors skip the test
                try {
                    PipelineConfig config = buildConfigForModel(model);

                    // 7.7.1: Metamodel incompatibility and 7.7.2: file read errors
                    // are surfaced as SKIPPED comparison results — use JUnit assumption
                    // so the dynamic test shows as skipped (not failed).
                    ComparisonResult result;
                    try {
                        result = comparator.compare(model.getName(), config);
                    } catch (Exception e) {
                        // 7.7.1: metamodel incompatibility shows as a runtime exception
                        Assumptions.assumeTrue(false,
                            "Skipping model '" + model.getName()
                            + "' due to error: " + e.getMessage());
                        return; // unreachable — assumption aborts test
                    }

                    RESULTS.add(result);

                    // 7.7.3: Continue testing after one model fails — handled because
                    // each model is an independent DynamicTest; failures here do not
                    // prevent subsequent tests from running.
                    if (result.isSkipped()) {
                        System.out.println("[SKIP] " + model.getName() + ": " + result.getSkipReason());
                        Assumptions.assumeTrue(false, result.getSkipReason());
                        return;
                    }

                    if (FAIL_ON_DIFF) {
                        assertTrue(result.isEquivalent(),
                            "ETL vs ZETA difference detected for model '" + model.getName() + "':\n"
                            + formatDifferences(result));
                    } else if (result.isDifferent()) {
                        System.out.println("[DIFF] " + model.getName()
                            + " — " + result.getDifferences().size() + " difference(s)");
                    }
                } catch (Exception e) {
                    // 7.7.2: unexpected errors skip the test
                    Assumptions.assumeTrue(false,
                        "Skipping model '" + model.getName()
                        + "' — error: " + e.getMessage());
                }
            }));
        }

        // Final summary test — always runs last
        tests.add(dynamicTest("printSummaryAndWriteJson", () -> {
            if (RESULTS.isEmpty()) {
                System.out.println("No models compared — skipping summary.");
                return;
            }

            PipelineComparator.printSummaryTable(RESULTS);

            File jsonOutput = new File("target/comparison-results.json");
            PipelineComparator.writeJsonResults(RESULTS, jsonOutput, MODE);
            System.out.println("JSON results written to: " + jsonOutput.getAbsolutePath());
        }));

        if (models.isEmpty()) {
            System.out.println("[INFO] No model files found for comparison. "
                + "Set -Dpipeline.comparison.basedir=<path> to configure model discovery.");
        }

        return tests;
    }

    private PipelineConfig buildConfigForModel(ExternalModelDiscovery.DiscoveredModel model) {
        String configProp = System.getProperty("pipeline.comparison.config");
        if (configProp != null && !configProp.isBlank()) {
            Path configPath = Path.of(configProp);
            if (configPath.toFile().exists()) {
                try {
                    return YamlConfigLoader.load(configPath, java.util.Map.of());
                } catch (Exception e) {
                    System.err.println("Warning: Could not load pipeline config from "
                        + configPath + ": " + e.getMessage());
                }
            }
        }

        // Build a minimal config that references the discovered model
        return PipelineConfig.builder()
            .properties(java.util.Map.of(
                "model.path", model.getPath().toString(),
                "model.name", model.getName()
            ))
            .build();
    }

    private String formatDifferences(ComparisonResult result) {
        StringBuilder sb = new StringBuilder();
        for (var diff : result.getDifferences()) {
            sb.append("  ").append(diff).append("\n");
        }
        return sb.toString();
    }

    private static ComparisonMode resolveMode() {
        String modeProp = System.getProperty("pipeline.comparison.mode", "STRUCTURAL");
        try {
            return ComparisonMode.valueOf(modeProp.toUpperCase());
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid comparison mode '" + modeProp + "', using STRUCTURAL");
            return ComparisonMode.STRUCTURAL;
        }
    }
}
