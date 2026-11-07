## ADDED Requirements

### Requirement: Full pipeline comparison test

The system SHALL provide a `FullPipelineComparisonTest` that runs the complete transformation pipeline with both ETL and ZETA engines using the same input model, then compares all output models.

#### Scenario: Northwind model comparison
- **WHEN** the comparison test runs with the Northwind ESM model
- **THEN** system SHALL execute the full pipeline twice (ETL and ZETA)
- **THEN** system SHALL compare output models per stage: PSM, ASM, Measure, RDBMS, Liquibase, Keycloak, Script, Expression

#### Scenario: External model comparison via discovery
- **WHEN** the comparison test runs with `--basedir` pointing to an external models directory
- **THEN** system SHALL discover ESM model files and run full pipeline comparison for each

### Requirement: Per-stage comparison reporting

The comparison test SHALL report results per transformation stage, including: stage name, comparison result (EQUIVALENT/DIFFERENT/SKIPPED), ETL execution time, ZETA execution time, speedup ratio, and difference count if not equivalent.

#### Scenario: All stages equivalent
- **WHEN** ETL and ZETA produce identical output for all stages
- **THEN** all stages SHALL report status EQUIVALENT with zero differences

#### Scenario: Stage with differences
- **WHEN** ETL and ZETA produce different output for a stage
- **THEN** that stage SHALL report status DIFFERENT with the number of differences
- **THEN** differences SHALL be written to a diff report file

#### Scenario: Skipped stage
- **WHEN** a stage is disabled or not applicable
- **THEN** that stage SHALL report status SKIPPED

### Requirement: Comparison uses ModelComparator from test-utils

The comparison SHALL use the existing `ModelComparator` from `judo-tatami-base/judo-tatami-test-utils` with configurable comparison mode (STRICT, STRUCTURAL, LENIENT) via system property `judo.test.comparison.mode`.

#### Scenario: Strict comparison mode
- **WHEN** comparison mode is set to STRICT
- **THEN** models SHALL be compared including XMI IDs and ordering

#### Scenario: Structural comparison mode
- **WHEN** comparison mode is set to STRUCTURAL
- **THEN** models SHALL be compared by structure, ignoring XMI ID differences

### Requirement: JSON results output

The comparison test SHALL write aggregated results to `target/comparison-results.json` containing per-stage comparison data.

#### Scenario: JSON results generated
- **WHEN** comparison test completes
- **THEN** `target/comparison-results.json` SHALL contain an array of per-stage results with stage name, status, timing data, and difference count
