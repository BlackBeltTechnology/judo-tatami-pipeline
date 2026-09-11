# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.metrics`

Measurement instrument used by the benchmark driver: timing, heap peak, throughput.

| File | Purpose |
|---|---|
| `PerformanceMetricsCollector.java` | Collects timing, heap and throughput samples per benchmark run. Exports `start()`/`stop()`, `startWarmup()`/`endWarmup()`, `getMedianMs()`, `getMinMs()`, `getMaxMs()`, `getAvgMs()`, `getStdDevMs()`, `getPeakMemoryMb()`, `getThroughputPerSecond(int)`, `getMeasurements()`, `reset()`. `endWarmup()` wipes recorded samples — end warmup before the first measured `start()`. `enableMemoryProfiling()` returns a NEW collector; the receiver stays unprofiled and its memory getters return `0`. Profiled `start()` forces `System.gc()`. |
