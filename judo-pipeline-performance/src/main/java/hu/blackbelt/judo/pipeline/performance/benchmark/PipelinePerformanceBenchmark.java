package hu.blackbelt.judo.pipeline.performance.benchmark;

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

import hu.blackbelt.judo.pipeline.PipelineAggregator;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineResult;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.pipeline.performance.metrics.PerformanceMetricsCollector;
import hu.blackbelt.judo.pipeline.performance.synthetic.ModelSizeProfile;
import hu.blackbelt.judo.pipeline.performance.synthetic.SyntheticModelGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Runs performance benchmarks for the JUDO transformation pipeline.
 * <p>
 * Benchmarks run the pipeline with both ETL and Zeta engines over:
 * <ul>
 *   <li><b>Synthetic models</b> — generated in-memory at varying sizes</li>
 *   <li><b>Real models</b> — discovered from a configured directory</li>
 * </ul>
 * <p>
 * Each run executes multiple warmup iterations (discarded) followed by
 * measurement iterations. The median time is used as the representative value
 * to reduce JIT variance.
 * <p>
 * Usage:
 * <pre>{@code
 * PipelinePerformanceBenchmark benchmark = PipelinePerformanceBenchmark.builder()
 *     .warmupIterations(2)
 *     .measureIterations(5)
 *     .entityCounts(10, 100, 500, 1000)
 *     .memoryProfiling(true)
 *     .build();
 *
 * List<BenchmarkResult> results = benchmark.runSynthetic();
 * }</pre>
 */
public class PipelinePerformanceBenchmark {

    private static final Logger log = LoggerFactory.getLogger(PipelinePerformanceBenchmark.class);

    private final int warmupIterations;
    private final int measureIterations;
    private final int[] entityCounts;
    private final boolean memoryProfiling;
    private final Path syntheticOutputDir;
    private final Path realModelsBaseDir;

    private PipelinePerformanceBenchmark(Builder builder) {
        this.warmupIterations = builder.warmupIterations;
        this.measureIterations = builder.measureIterations;
        this.entityCounts = builder.entityCounts;
        this.memoryProfiling = builder.memoryProfiling;
        this.syntheticOutputDir = builder.syntheticOutputDir;
        this.realModelsBaseDir = builder.realModelsBaseDir;
    }

    /**
     * Runs benchmarks with synthetic models at all configured entity counts.
     *
     * @return list of benchmark results (2 per entity count: ETL and ZETA)
     */
    public List<BenchmarkResult> runSynthetic() {
        log.info("Running synthetic benchmarks — entity counts: {}", java.util.Arrays.toString(entityCounts));
        List<BenchmarkResult> results = new ArrayList<>();

        for (int entityCount : entityCounts) {
            ModelSizeProfile profile = ModelSizeProfile.forEntityCount(entityCount);
            String modelName = "synthetic-" + entityCount;

            try {
                Path modelFile = generateSyntheticModel(modelName, profile);
                results.add(benchmarkWithEngine(modelName, profile, TransformationEngine.ETL, modelFile));
                results.add(benchmarkWithEngine(modelName, profile, TransformationEngine.ZETA, modelFile));
            } catch (Exception e) {
                log.error("Failed to benchmark model size {}: {}", entityCount, e.getMessage());
                results.add(BenchmarkResult.builder()
                    .modelName(modelName)
                    .sizeProfile(profile)
                    .engine(TransformationEngine.ETL)
                    .failed(true)
                    .errorMessage(e.getMessage())
                    .build());
            }
        }

        return Collections.unmodifiableList(results);
    }

    /**
     * Runs benchmarks with real models discovered from {@code realModelsBaseDir}.
     * Invalid models are skipped with a warning.
     *
     * @return list of benchmark results
     */
    public List<BenchmarkResult> runRealModels() {
        if (realModelsBaseDir == null || !Files.exists(realModelsBaseDir)) {
            log.info("Real models directory not configured or does not exist — skipping real model benchmarks");
            return Collections.emptyList();
        }

        log.info("Running real model benchmarks from: {}", realModelsBaseDir);
        List<BenchmarkResult> results = new ArrayList<>();

        try (var stream = Files.list(realModelsBaseDir)) {
            stream
                .filter(p -> isModelFile(p.getFileName().toString()))
                .sorted()
                .forEach(modelPath -> {
                    String modelName = extractModelName(modelPath.getFileName().toString());
                    ModelSizeProfile profile = ModelSizeProfile.forEntityCount(100); // assume medium

                    try {
                        results.add(benchmarkWithEngine(modelName, profile,
                            TransformationEngine.ETL, modelPath));
                        results.add(benchmarkWithEngine(modelName, profile,
                            TransformationEngine.ZETA, modelPath));
                    } catch (Exception e) {
                        log.warn("Skipping real model '{}': {}", modelPath.getFileName(), e.getMessage());
                        results.add(BenchmarkResult.builder()
                            .modelName(modelName)
                            .sizeProfile(profile)
                            .engine(TransformationEngine.ETL)
                            .failed(true)
                            .errorMessage("Skipped: " + e.getMessage())
                            .build());
                    }
                });
        } catch (IOException e) {
            log.error("Error listing real models in {}: {}", realModelsBaseDir, e.getMessage());
        }

        return Collections.unmodifiableList(results);
    }

    private BenchmarkResult benchmarkWithEngine(String modelName, ModelSizeProfile profile,
            TransformationEngine engine, Path modelFile) {

        log.info("Benchmarking {} with {} ({} entities, {} warmup, {} measure)",
            modelName, engine, profile.getEntityCount(), warmupIterations, measureIterations);

        PerformanceMetricsCollector collector = new PerformanceMetricsCollector(memoryProfiling);

        PipelineConfig config = buildConfig(engine, modelFile);

        // Warmup
        if (warmupIterations > 0) {
            collector.startWarmup();
            for (int i = 0; i < warmupIterations; i++) {
                try {
                    runOnce(config, collector);
                } catch (Exception e) {
                    log.debug("Warmup iteration {} failed (expected during JIT): {}", i, e.getMessage());
                }
            }
            collector.endWarmup();
            log.debug("Warmup complete ({} iterations discarded)", warmupIterations);
        }

        // Measured runs
        Exception lastError = null;
        for (int i = 0; i < measureIterations; i++) {
            try {
                runOnce(config, collector);
                log.debug("  Run {}/{}: {}ms", i + 1, measureIterations, collector.getLastElapsedMs());
            } catch (Exception e) {
                log.warn("  Run {}/{} FAILED: {}", i + 1, measureIterations, e.getMessage());
                lastError = e;
            }
        }

        if (collector.getMeasurementCount() == 0) {
            String err = lastError != null ? lastError.getMessage() : "all iterations failed";
            return BenchmarkResult.builder()
                .modelName(modelName)
                .sizeProfile(profile)
                .engine(engine)
                .failed(true)
                .errorMessage(err)
                .build();
        }

        return BenchmarkResult.builder()
            .modelName(modelName)
            .sizeProfile(profile)
            .engine(engine)
            .medianMs(collector.getMedianMs())
            .minMs(collector.getMinMs())
            .maxMs(collector.getMaxMs())
            .stdDevMs(collector.getStdDevMs())
            .peakMemoryMb(collector.getPeakMemoryMb())
            .throughputPerSecond(collector.getThroughputPerSecond(profile.getEntityCount()))
            .iterations(collector.getMeasurementCount())
            .build();
    }

    private void runOnce(PipelineConfig config, PerformanceMetricsCollector collector) throws Exception {
        collector.start();
        try {
            PipelineAggregator aggregator = PipelineAggregator.builder()
                .config(config)
                .build();
            PipelineResult result = aggregator.execute();
        } finally {
            collector.stop();
        }
    }

    private PipelineConfig buildConfig(TransformationEngine engine, Path modelFile) {
        return PipelineConfig.builder()
            .engine(engine)
            .parallel(false)
            .properties(java.util.Map.of("model.path", modelFile.toString()))
            .build();
    }

    private Path generateSyntheticModel(String modelName, ModelSizeProfile profile) throws IOException {
        SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
            .profile(profile)
            .outputDirectory(syntheticOutputDir)
            .build();
        return generator.generateEsmModel(modelName);
    }

    private boolean isModelFile(String filename) {
        String lower = filename.toLowerCase();
        return lower.endsWith(".model") || lower.endsWith(".xmi");
    }

    private String extractModelName(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private int warmupIterations = 2;
        private int measureIterations = 3;
        private int[] entityCounts = {10, 100, 500, 1000};
        private boolean memoryProfiling = false;
        private Path syntheticOutputDir = Path.of("target/synthetic-models");
        private Path realModelsBaseDir;

        public Builder warmupIterations(int n) { this.warmupIterations = n; return this; }
        public Builder measureIterations(int n) { this.measureIterations = n; return this; }
        public Builder entityCounts(int... counts) { this.entityCounts = counts; return this; }
        public Builder memoryProfiling(boolean v) { this.memoryProfiling = v; return this; }
        public Builder syntheticOutputDir(Path p) { this.syntheticOutputDir = p; return this; }
        public Builder realModelsBaseDir(Path p) { this.realModelsBaseDir = p; return this; }

        public PipelinePerformanceBenchmark build() {
            return new PipelinePerformanceBenchmark(this);
        }
    }
}
