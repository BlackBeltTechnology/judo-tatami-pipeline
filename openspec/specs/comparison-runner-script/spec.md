## ADDED Requirements

### Requirement: Shell script to run ESM2PSM comparison tests
A `run-comparison.sh` script at the judo-tatami root SHALL run the `Esm2PsmDiscoveryComparisonTest` with configurable options, following the same interface as `judo-tatami-base/run-comparison.sh`.

#### Scenario: Default run
- **WHEN** `./run-comparison.sh` is executed without arguments
- **THEN** the script SHALL auto-detect the models basedir from `../judo-tatami-tests/models` and run with STRICT comparison mode

#### Scenario: Custom mode and basedir
- **WHEN** `./run-comparison.sh --mode STRUCTURAL --basedir /path/to/models` is executed
- **THEN** the script SHALL pass the specified mode and basedir as system properties

#### Scenario: Performance-only mode
- **WHEN** `./run-comparison.sh --perf-only` is executed
- **THEN** model comparison SHALL be disabled, running performance measurement only

#### Scenario: JSON output
- **WHEN** `./run-comparison.sh --json` is executed
- **THEN** the script SHALL output aggregated JSON to stdout after tests complete

### Requirement: Maven performance profile
The root `pom.xml` SHALL define a `performance` Maven profile that sets `<excludedGroups>NONE</excludedGroups>` in surefire configuration, enabling `@Tag("performance")` tests to run.

#### Scenario: Tests excluded by default
- **WHEN** `mvn test` is run without `-Pperformance`
- **THEN** tests tagged with `@Tag("performance")` SHALL be excluded

#### Scenario: Tests included with profile
- **WHEN** `mvn test -Pperformance` is run
- **THEN** tests tagged with `@Tag("performance")` SHALL be included
