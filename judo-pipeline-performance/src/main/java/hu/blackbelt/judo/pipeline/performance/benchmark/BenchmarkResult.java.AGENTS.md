# `BenchmarkResult.java`

Immutable record of one model/engine benchmark. Exports `getModelName()`, `getSizeProfile()`, `getEngine()`, `getMedianMs()`, `getMinMs()`, `getMaxMs()`, `getStdDevMs()`, `getPeakMemoryMb()`, `getThroughputPerSecond()`, `getIterations()`, `isFailed()`, `getErrorMessage()`, `builder()`.
Median, not mean, is the headline number.
A failed run is still a result object — consumers must check `isFailed()` before trusting the timing fields, which stay at their `0` defaults.