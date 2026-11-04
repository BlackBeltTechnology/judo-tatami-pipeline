# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.metrics`

Measurement instrument used by the benchmark driver: timing, heap peak, throughput.

| File | Purpose |
|---|---|
| `PerformanceMetricsCollector.java` | Samples timing/heap/throughput; `endWarmup()` wipes samples; `enableMemoryProfiling()` returns a NEW collector → see `PerformanceMetricsCollector.java.AGENTS.md` |
