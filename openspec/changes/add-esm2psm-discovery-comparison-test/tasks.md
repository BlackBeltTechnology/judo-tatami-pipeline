## 1. Test Class

- [x] 1.1 Create `Esm2PsmDiscoveryComparisonTest.java` in `judo-tatami-esm2psm/src/test/java/hu/blackbelt/judo/tatami/esm2psm/perf/` package, following the `Psm2AsmDiscoveryComparisonTest` pattern: `@TestFactory`, `@Tag("comparison")`, `@Tag("performance")`, auto-discovery via `judo.test.discovery.basedir`, merge with `external-model-tests.properties`, `recordResult()` + `printSummary()` + `writeJsonResults()`, graceful skip on metamodel incompatibility

## 2. Maven Configuration

- [x] 2.1 Add `performance` Maven profile to root `pom.xml` that sets `<excludedGroups>NONE</excludedGroups>` in surefire plugin to enable `@Tag("performance")` tests

## 3. Runner Script

- [x] 3.1 Create `run-comparison.sh` at judo-tatami root, adapted from tatami-base's script: single module `judo-tatami-esm2psm:Esm2PsmDiscoveryComparisonTest:ESM2PSM`, auto-detect basedir from `../judo-tatami-tests/models`, support `--mode`, `--basedir`, `--perf-only`, `--module`, `--json` options
