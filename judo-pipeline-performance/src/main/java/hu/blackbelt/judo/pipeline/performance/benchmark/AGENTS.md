# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.benchmark`

Benchmark driver comparing ETL against Zeta, and the immutable record of one run.

| File | Purpose |
|---|---|
| `BenchmarkResult.java` | Immutable record of one model/engine benchmark. Exports `getModelName()`, `getSizeProfile()`, `getEngine()`, `getMedianMs()`, `getMinMs()`, `getMaxMs()`, `getStdDevMs()`, `getPeakMemoryMb()`, `getThroughputPerSecond()`, `getIterations()`, `isFailed()`, `getErrorMessage()`, `builder()`. Median, not mean, is the headline number. A failed run is still a result object: consumers must check `isFailed()` before trusting the timing fields, which stay at their `0` defaults. |
| `PipelinePerformanceBenchmark.java` | Runs the pipeline under both `ETL` and `ZETA` and emits `BenchmarkResult`s. Exports `runSynthetic()` — two results per configured entity count, one per engine — and `runRealModels()`, which scans `realModelsBaseDir` and skips unreadable models with a warning rather than aborting. Builder defaults: `warmupIterations = 2`, `measureIterations = 3`, `entityCounts = {10, 100, 500, 1000}`, `memoryProfiling = false`, `syntheticOutputDir = target/synthetic-models`. Warmup iterations are discarded to damp JIT variance. |
