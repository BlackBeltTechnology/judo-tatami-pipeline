package hu.blackbelt.judo.pipeline.performance;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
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

import hu.blackbelt.judo.pipeline.performance.benchmark.BenchmarkResult;
import hu.blackbelt.judo.pipeline.performance.benchmark.PipelinePerformanceBenchmark;
import hu.blackbelt.judo.pipeline.performance.report.HtmlReportGenerator;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Performance benchmark test suite for the JUDO Pipeline.
 * <p>
 * Tagged with {@code "performance"} to allow exclusion from regular unit test runs.
 * Enable with Maven profile {@code -Pperformance} or {@code -Dgroups=performance}.
 * <p>
 * Configuration via system properties:
 * <ul>
 *   <li>{@code pipeline.benchmark.warmup} — warmup iterations (default: 2)</li>
 *   <li>{@code pipeline.benchmark.iterations} — measured iterations (default: 3)</li>
 *   <li>{@code pipeline.benchmark.memory} — enable memory profiling (default: false)</li>
 *   <li>{@code pipeline.benchmark.htmlReport} — path for HTML report</li>
 *   <li>{@code pipeline.benchmark.basedir} — base dir for real model benchmarks</li>
 * </ul>
 */
@Tag("performance")
class PipelinePerformanceBenchmarkTest {

    private static final int WARMUP = Integer.parseInt(
        System.getProperty("pipeline.benchmark.warmup", "2"));
    private static final int ITERATIONS = Integer.parseInt(
        System.getProperty("pipeline.benchmark.iterations", "3"));
    private static final boolean MEMORY =
        "true".equalsIgnoreCase(System.getProperty("pipeline.benchmark.memory", "false"));
    private static final String HTML_REPORT =
        System.getProperty("pipeline.benchmark.htmlReport", "target/benchmark-report.html");
    private static final String BASEDIR =
        System.getProperty("pipeline.benchmark.basedir", "");

    /** Shared results across parameterized tests for final report */
    private static final List<BenchmarkResult> ALL_RESULTS = new ArrayList<>();

    @ParameterizedTest(name = "benchmark entityCount={0}")
    @ValueSource(ints = {10, 100, 500, 1000})
    @Timeout(value = 5, unit = TimeUnit.MINUTES)
    void benchmarkSyntheticModel(int entityCount) {
        PipelinePerformanceBenchmark benchmark = PipelinePerformanceBenchmark.builder()
            .warmupIterations(WARMUP)
            .measureIterations(ITERATIONS)
            .entityCounts(entityCount)
            .memoryProfiling(MEMORY)
            .syntheticOutputDir(Path.of("target/synthetic-models"))
            .build();

        List<BenchmarkResult> results = benchmark.runSynthetic();
        assertFalse(results.isEmpty(), "Expected at least one benchmark result");

        synchronized (ALL_RESULTS) {
            ALL_RESULTS.addAll(results);
        }

        for (BenchmarkResult result : results) {
            System.out.printf("  [%s] %s: median=%dms, min=%dms, max=%dms, σ=%.1fms%n",
                result.getEngine(), result.getModelName(),
                result.getMedianMs(), result.getMinMs(), result.getMaxMs(), result.getStdDevMs());
        }
    }

    @Test
    @Tag("performance")
    @Timeout(value = 10, unit = TimeUnit.MINUTES)
    void benchmarkRealModels() {
        if (BASEDIR.isBlank()) {
            System.out.println("[SKIP] No real models base dir configured (pipeline.benchmark.basedir not set)");
            return;
        }

        PipelinePerformanceBenchmark benchmark = PipelinePerformanceBenchmark.builder()
            .warmupIterations(WARMUP)
            .measureIterations(ITERATIONS)
            .memoryProfiling(MEMORY)
            .realModelsBaseDir(Path.of(BASEDIR))
            .build();

        List<BenchmarkResult> results = benchmark.runRealModels();
        synchronized (ALL_RESULTS) {
            ALL_RESULTS.addAll(results);
        }

        System.out.println("Real model benchmarks complete: " + results.size() + " result(s)");
    }

    @Test
    @Tag("performance")
    void generateReport() throws Exception {
        synchronized (ALL_RESULTS) {
            if (ALL_RESULTS.isEmpty()) {
                System.out.println("[SKIP] No benchmark results to report");
                return;
            }

            // Write HTML report
            File htmlFile = new File(HTML_REPORT);
            new HtmlReportGenerator().generate(ALL_RESULTS, htmlFile);
            System.out.println("HTML report written to: " + htmlFile.getAbsolutePath());

            // Write JSON report
            File jsonFile = new File("target/benchmark-results.json");
            writeJsonReport(ALL_RESULTS, jsonFile);
            System.out.println("JSON report written to: " + jsonFile.getAbsolutePath());
        }
    }

    private void writeJsonReport(List<BenchmarkResult> results, File outputFile) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"timestamp\": \"").append(java.time.Instant.now()).append("\",\n");
        sb.append("  \"results\": [\n");
        for (int i = 0; i < results.size(); i++) {
            BenchmarkResult r = results.get(i);
            sb.append("    {\n");
            sb.append("      \"model\": \"").append(r.getModelName()).append("\",\n");
            sb.append("      \"engine\": \"").append(r.getEngine()).append("\",\n");
            if (r.isFailed()) {
                sb.append("      \"failed\": true,\n");
                sb.append("      \"error\": \"").append(r.getErrorMessage()).append("\"\n");
            } else {
                int entities = r.getSizeProfile() != null ? r.getSizeProfile().getEntityCount() : 0;
                sb.append("      \"entities\": ").append(entities).append(",\n");
                sb.append("      \"medianMs\": ").append(r.getMedianMs()).append(",\n");
                sb.append("      \"minMs\": ").append(r.getMinMs()).append(",\n");
                sb.append("      \"maxMs\": ").append(r.getMaxMs()).append(",\n");
                sb.append("      \"stdDevMs\": ").append(String.format("%.2f", r.getStdDevMs())).append(",\n");
                sb.append("      \"peakMemoryMb\": ").append(String.format("%.2f", r.getPeakMemoryMb())).append(",\n");
                sb.append("      \"throughput\": ").append(String.format("%.0f", r.getThroughputPerSecond())).append(",\n");
                sb.append("      \"iterations\": ").append(r.getIterations()).append("\n");
            }
            sb.append("    }").append(i < results.size() - 1 ? "," : "").append("\n");
        }
        sb.append("  ]\n}\n");
        outputFile.getParentFile().mkdirs();
        java.nio.file.Files.writeString(outputFile.toPath(), sb.toString());
    }
}
