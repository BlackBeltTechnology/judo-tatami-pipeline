# `PipelinePerformanceBenchmarkTest.java`

Not a unit test — a benchmark *driver* wearing a JUnit costume. The whole class
is `@Tag("performance")`, so an ordinary `mvn test` skips it; enable with the
`-Pperformance` profile or `-Dgroups=performance`.

**Configuration is entirely by system property**, read into `static final`
fields at class-init time:

| Property | Default | Effect |
|---|---|---|
| `pipeline.benchmark.warmup` | `2` | warmup iterations |
| `pipeline.benchmark.iterations` | `3` | measured iterations |
| `pipeline.benchmark.memory` | `false` | memory profiling on/off |
| `pipeline.benchmark.htmlReport` | `target/benchmark-report.html` | HTML report path |
| `pipeline.benchmark.basedir` | *(blank)* | base dir for real-model runs |

**Tests**

- `benchmarkSyntheticModel(int)` — `@ParameterizedTest` over entity counts
  `10, 100, 500, 1000`, `@Timeout(5, MINUTES)`. Builds a
  `PipelinePerformanceBenchmark` writing synthetic models to
  `target/synthetic-models`, calls `runSynthetic()`, asserts the result list is
  non-empty, and prints median/min/max/σ per engine. The *only* real assertion
  in the class — there is no performance threshold, so this suite reports rather
  than gates.
- `benchmarkRealModels()` — `@Timeout(10, MINUTES)`. **Self-skipping**: returns
  early with a `[SKIP]` line when `pipeline.benchmark.basedir` is blank, so it
  passes vacuously unless a real-model directory is supplied.
- `generateReport()` — consumes the accumulated results and writes the HTML
  report via `HtmlReportGenerator` plus a JSON report through the private
  `writeJsonReport`. Skips when nothing was collected.

**Ordering contract.** Results accumulate in the `static final List<BenchmarkResult>
ALL_RESULTS`, guarded by `synchronized` blocks. `generateReport()` therefore
depends on the benchmark methods having already run in the same JVM; running it
in isolation produces the `[SKIP]` path, not a failure.
