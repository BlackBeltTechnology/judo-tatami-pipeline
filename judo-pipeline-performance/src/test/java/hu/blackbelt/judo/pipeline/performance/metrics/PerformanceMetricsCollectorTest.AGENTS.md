# `PerformanceMetricsCollectorTest.java`

390-line spec for `PerformanceMetricsCollector`, the timing/statistics primitive
behind the benchmark suite. Real `Thread.sleep` calls produce the elapsed times,
so assertions are about ordering and sign, not exact durations.

- **Initial state.** A fresh collector reports zero measurements, and `median`,
  `min`, `max`, `avg` all return `0` rather than throwing or returning NaN on an
  empty sample.
- **`start()` / `stop()` cycle.** One cycle records exactly one measurement, N
  cycles record N. Elapsed time after a sleep is strictly positive, the median
  lies inside `[min, max]`, and `min <= median <= max` holds.
- **Warmup.** Measurements taken before `endWarmup()` are discarded; those after
  are kept. `endWarmup()` also **clears anything already recorded** — a caller
  who measures, then calls `endWarmup()`, loses that data.
- **`reset()`.** Clears every measurement, and the collector remains usable
  afterwards (collecting again works).
- **`getThroughputPerSecond()`.** Returns `0` with no measurements, a positive
  value once measured, and rises with element count for the same elapsed time.
- **`getStdDevMs()`.** `0` for zero and for a single measurement (no divide-by-
  zero), non-negative for several.
- **Memory profiling.** Peak memory is `0` while profiling is disabled and
  positive when enabled. `enableMemoryProfiling()` **returns a new instance**
  rather than mutating the receiver — the collector is configured functionally.
- **`getMeasurements()`.** Returns an unmodifiable copy; mutating the returned
  list throws, and later measurements do not appear in a previously returned
  list.
