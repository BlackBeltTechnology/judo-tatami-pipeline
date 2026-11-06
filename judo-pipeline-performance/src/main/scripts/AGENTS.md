# AGENTS.md — `judo-pipeline-performance/src/main/scripts`

Shell entry point developers use to launch the benchmark suite outside an IDE.

| File | Purpose |
|---|---|
| `run-benchmark.sh` | Launcher for the benchmark suite (`mvn test -pl judo-pipeline-performance -am -Dgroups=performance`), translating `--mode`/`--sizes`/`--iterations`/`--warmup`/`--memory-profiling`/`--html`/`--basedir` into `-Dpipeline.benchmark.*` properties; fixed `PROJECT_ROOT` depth contract → see `run-benchmark.sh.AGENTS.md` |
