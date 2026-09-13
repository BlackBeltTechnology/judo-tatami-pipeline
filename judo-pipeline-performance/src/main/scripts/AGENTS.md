# AGENTS.md — `judo-pipeline-performance/src/main/scripts`

Shell entry point developers use to launch the benchmark suite outside an IDE.

| File | Purpose |
|---|---|
| `run-benchmark.sh` | Launches `mvn test -pl judo-pipeline-performance -am -Dgroups=performance`. `--mode synthetic\|real\|both` picks the `PipelinePerformanceBenchmarkTest` method filter; `--sizes`, `--iterations`, `--warmup`, `--memory-profiling`, `--html`, `--basedir` become `-Dpipeline.benchmark.*` properties. Invalid `--mode` exits 1. Derives `PROJECT_ROOT` as `../../../../..`, so script must stay at `src/main/scripts` depth. |
