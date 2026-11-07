## ADDED Requirements

### Requirement: Auto-discover ESM models for comparison testing
The test SHALL auto-discover ESM model files from a base directory specified by the `judo.test.discovery.basedir` system property, following the convention `{name}/application/model/target/generated-resources/model/{name}-esm.model`.

#### Scenario: Models discovered from basedir
- **WHEN** `judo.test.discovery.basedir` points to a directory containing model subdirectories
- **THEN** each subdirectory with a matching ESM model file SHALL produce a DynamicTest

#### Scenario: No basedir configured
- **WHEN** `judo.test.discovery.basedir` is not set and no properties file exists
- **THEN** the test SHALL be skipped with an assumption failure

### Requirement: Merge discovered models with properties-file overrides
The test SHALL merge auto-discovered models with configurations from `external-model-tests.properties`. Properties-file entries SHALL override discovered entries with the same name.

#### Scenario: Properties override discovered config
- **WHEN** a model named "northwind" is discovered AND the properties file also defines "northwind" with custom parameters
- **THEN** the properties-file configuration SHALL take precedence

### Requirement: Run ETL and ZETA transformations and compare results
For each discovered model, the test SHALL execute both ETL and ZETA ESM2PSM transformations, measure execution time, and compare results using ModelComparator.

#### Scenario: Equivalent models
- **WHEN** ETL and ZETA produce equivalent PSM models
- **THEN** the test SHALL record "EQUIVALENT" result with timing data

#### Scenario: Non-equivalent models
- **WHEN** ETL and ZETA produce different PSM models
- **THEN** the test SHALL fail with a detailed difference report

#### Scenario: Model cannot be loaded
- **WHEN** a discovered model file cannot be loaded (metamodel incompatibility)
- **THEN** the test SHALL be skipped with an assumption failure

### Requirement: Produce summary report and JSON output
After all model tests complete, a final summary test SHALL print a formatted table of results and write `target/comparison-results.json`.

#### Scenario: Summary after all models
- **WHEN** all model tests have completed
- **THEN** `printSummary("ESM2PSM")` and `writeJsonResults("esm2psm", ...)` SHALL be called
