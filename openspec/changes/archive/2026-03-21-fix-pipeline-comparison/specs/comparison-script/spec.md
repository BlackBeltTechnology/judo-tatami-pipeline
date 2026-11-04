## ADDED Requirements

### Requirement: Script builds SNAPSHOT dependencies before comparison

The `run-comparison.sh` script SHALL build all modules with SNAPSHOT versions in dependency order before running comparison tests. Modules with `-develop` or feature-branch versions SHALL NOT be built.

#### Scenario: SNAPSHOT modules are built
- **WHEN** `run-comparison.sh` is executed
- **THEN** the script SHALL build these SNAPSHOT modules in order: judo-zeta, judo-meta-esm, judo-meta-psm, judo-meta-ui, judo-tatami, judo-tatami-base, judo-tatami-client, then judo-tatami-pipeline itself

#### Scenario: Build failure stops execution
- **WHEN** a SNAPSHOT module build fails
- **THEN** the script SHALL exit with an error message identifying which module failed

#### Scenario: Build can be skipped
- **WHEN** `--skip-build` flag is provided
- **THEN** the script SHALL skip SNAPSHOT dependency builds and proceed directly to comparison

### Requirement: Script runs full pipeline comparison

The `run-comparison.sh` script SHALL execute the full pipeline comparison test via Maven, supporting configurable comparison mode and external model directories.

#### Scenario: Default execution
- **WHEN** `run-comparison.sh` is run without arguments
- **THEN** it SHALL build SNAPSHOT deps, then run `FullPipelineComparisonTest` with STRICT mode and Northwind model

#### Scenario: Custom comparison mode
- **WHEN** `run-comparison.sh --mode STRUCTURAL` is run
- **THEN** the comparison test SHALL use STRUCTURAL comparison mode

#### Scenario: External models
- **WHEN** `run-comparison.sh --basedir /path/to/models` is run
- **THEN** the comparison test SHALL also discover and compare external models from the specified directory

### Requirement: Script reports per-stage results

The script SHALL print a cross-stage summary table showing comparison results for each pipeline stage.

#### Scenario: Summary table output
- **WHEN** comparison completes
- **THEN** the script SHALL print a table with columns: Stage, Result (PASS/FAIL/SKIP), ETL Time, ZETA Time, Speedup, Differences

#### Scenario: JSON output
- **WHEN** `--json` flag is provided
- **THEN** the script SHALL output aggregated JSON results to stdout after the summary
