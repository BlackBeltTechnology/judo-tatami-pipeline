## Context

The tatami-base modules each have a `*DiscoveryComparisonTest` (e.g., `Psm2AsmDiscoveryComparisonTest`) that follows a consistent pattern:
- Extends `AbstractExternalModelTest` from `judo-tatami-test-utils`
- Uses `@TestFactory` returning `Collection<DynamicTest>` (not `@ParameterizedTest`)
- Auto-discovers models via `judo.test.discovery.basedir` system property
- Merges with `external-model-tests.properties` for overrides
- Uses `recordResult()` → `printSummary()` → `writeJsonResults()` pipeline
- Tagged with `@Tag("comparison")` and `@Tag("performance")`
- Compatible with `run-comparison.sh` script

The ESM2PSM module needs the same pattern for ESM→PSM transformations.

## Goals / Non-Goals

**Goals:**
- Follow the exact `Psm2AsmDiscoveryComparisonTest` pattern for ESM2PSM
- Single measurement iteration (no warmup by default, configurable via properties)
- Produce `target/comparison-results.json` for script consumption
- Add `run-comparison.sh` to judo-tatami root
- Add `performance` Maven profile to activate `@Tag("performance")` tests

**Non-Goals:**
- Modifying existing `Esm2PsmExternalModelTest` or other comparison tests
- Adding parallel mode support (can be added later)
- Cross-module aggregation (judo-tatami has only one transformation module)

## Decisions

**1. Use `@TestFactory` + `DynamicTest` (not `@ParameterizedTest`)**
- Matches tatami-base pattern exactly
- Allows adding a final "Summary" test that runs `printSummary()` + `writeJsonResults()`
- `@ParameterizedTest` doesn't support this summary-at-end pattern

**2. Model discovery via `judo.test.discovery.basedir` system property**
- Same property name as tatami-base for consistency
- Discovers ESM models at `{name}/application/model/target/generated-resources/model/{name}-esm.model`
- Fallback to `external-model-tests.properties` for additional/override models

**3. Transformation via direct API calls (not Work classes)**
- ESM2PSM doesn't have a `Work` class pattern like tatami-base
- Use `Esm2Psm.executeEsm2PsmTransformation()` directly (same as existing tests)

**4. Maven `performance` profile overrides `excludedGroups`**
- Root pom already has `<excludedGroups>performance</excludedGroups>`
- Profile sets `<excludedGroups>NONE</excludedGroups>` to include performance-tagged tests
- Matches convention used by tatami-base

## Risks / Trade-offs

- [ESM model loading] ESM models may have metamodel incompatibilities with current SNAPSHOT versions → Wrap in try/catch with `Assumptions.assumeTrue(false)` to skip gracefully (same as Psm2AsmDiscoveryComparisonTest)
- [Single module script] `run-comparison.sh` only has one module (esm2psm) unlike tatami-base's 5 modules → Keep the script structure for consistency and future extensibility
