# `run-comparison.sh`

Two-phase driver: install upstream SNAPSHOTs, then run the dual-engine
comparison test and summarize it.

- **Phase 1 — SNAPSHOT prerequisites** (skipped by `--skip-build`). Runs
  `./mvnw clean install -DskipTests -q` in, in order: `runtime/judo-zeta`,
  `models/judo-meta-esm`, `models/judo-meta-psm`, `models/judo-meta-ui`,
  `runtime/judo-tatami`, `runtime/judo-tatami-base`,
  `runtime/judo-tatami-client`. Each uses the sibling repo's own `mvnw`, never
  a root reactor build. A missing directory only warns; a failing build exits 1.
- **Phase 2 — comparison run.** `mvn test -pl judo-pipeline-testing -am
  -Dtest=FullPipelineComparisonTest -Djudo.test.comparison.mode=$MODE
  -Dsurefire.failIfNoSpecifiedTests=false`. `--basedir` adds
  `-Dpipeline.comparison.basedir` (consumed by `ExternalModelDiscovery`);
  `--perf-only` adds `-Djudo.test.comparison.enabled=false` so differences are
  reported without failing the build.
- **Path assumptions.** `PROJECT_ROOT` is `../../../..` from the script (four
  levels, unlike the performance module's five) and `JUDO_NG_ROOT` is
  `PROJECT_ROOT/../..`. Both break if the script moves or if this repo is
  checked out outside `judo-ng/runtime/`.
- **Mode default mismatch — real, not a typo to "fix" blindly.** The header/usage
  text documents `STRICT|STRUCTURAL|LENIENT` with default `STRUCTURAL`, but the
  code defaults `MODE` to `SKELETON` and the validator accepts
  `STRICT|SKELETON|STRUCTURAL|LENIENT` while its error message lists only three.
  `PIPELINE_COMPARISON_MODE` / `PIPELINE_COMPARISON_BASEDIR` are env fallbacks
  for `--mode` / `--basedir`.
- **Summary phase.** Reads
  `judo-pipeline-testing/target/comparison-results.json` when present and, if
  `jq` is installed, prints a per-stage table plus Total/Equivalent/Different/
  Skipped counts and the list of `DIFFERENT` stages; without `jq` it only points
  at the file. `--json` additionally cats the raw file. The script exits with the
  maven exit code, so the summary never changes pass/fail.
- `--help` greps the script's own leading `#` block, so the header comment IS
  the usage text.
