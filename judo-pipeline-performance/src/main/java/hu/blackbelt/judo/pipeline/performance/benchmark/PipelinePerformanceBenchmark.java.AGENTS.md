# `PipelinePerformanceBenchmark.java`

Runs the pipeline under both `ETL` and `ZETA` and emits `BenchmarkResult`s. Exports `runSynthetic()` — two results per configured entity count, one per engine — and `runRealModels()`, which scans `realModelsBaseDir` and skips unreadable models with a warning rather than aborting.
Builder defaults: `warmupIterations = 2`, `measureIterations = 3`, `entityCounts = {10, 100, 500, 1000}`, `memoryProfiling = false`, `syntheticOutputDir = target/synthetic-models`.
Warmup iterations are discarded to damp JIT variance.