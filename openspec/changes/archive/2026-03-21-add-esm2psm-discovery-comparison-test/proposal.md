## Why

The tatami-base modules (psm2asm, asm2rdbms, etc.) have `*DiscoveryComparisonTest` classes that auto-discover external models and produce summary reports with JSON output, compatible with `run-comparison.sh`. The ESM2PSM module in judo-tatami lacks this pattern — it has `Esm2PsmExternalModelTest` (uses `@ParameterizedTest`, no summary/JSON) and Northwind-only comparison tests. This creates a gap: the comparison script cannot include ESM2PSM in cross-module runs.

## What Changes

- Add `Esm2PsmDiscoveryComparisonTest` in `perf` package following the exact tatami-base `*DiscoveryComparisonTest` pattern (`@TestFactory`, `DynamicTest`, `recordResult()`, `printSummary()`, `writeJsonResults()`)
- Add `run-comparison.sh` script for judo-tatami (single module: ESM2PSM)
- Add Maven `performance` profile to judo-tatami's root pom.xml to include `@Tag("performance")` tests when activated
- Tests run measurement once (single iteration, no warmup by default) as requested

## Capabilities

### New Capabilities
- `discovery-comparison-test`: ESM2PSM discovery-based comparison test with auto-discovery, summary reporting, and JSON output
- `comparison-runner-script`: Shell script to run ESM2PSM comparison tests with CLI options (mode, basedir, perf-only, json)

### Modified Capabilities

## Impact

- New test class: `judo-tatami-esm2psm/src/test/java/.../perf/Esm2PsmDiscoveryComparisonTest.java`
- New script: `run-comparison.sh` at judo-tatami root
- Modified: root `pom.xml` (add `performance` Maven profile)
- No API changes, no runtime impact — test infrastructure only
