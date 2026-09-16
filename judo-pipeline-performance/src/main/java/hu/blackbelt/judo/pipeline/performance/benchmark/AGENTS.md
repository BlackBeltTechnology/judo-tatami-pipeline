# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.benchmark`

Benchmark driver comparing ETL against Zeta, and the immutable record of one run.

| File | Purpose |
|---|---|
| `BenchmarkResult.java` | Immutable one-run record; headline `getMedianMs()`; `isFailed()` gates timing fields, which stay `0` → see `BenchmarkResult.java.AGENTS.md` |
| `PipelinePerformanceBenchmark.java` | `runSynthetic()`/`runRealModels()` under `ETL`+`ZETA` emit `BenchmarkResult`s; warmup iterations discarded → see `PipelinePerformanceBenchmark.java.AGENTS.md` |
