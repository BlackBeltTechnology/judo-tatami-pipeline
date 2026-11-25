## ADDED Requirements

### Requirement: The pipeline replaces the model version placeholder
When the root ESM model has version `$MODEL_VERSION_PLACEHOLDER$`, the pipeline workflow SHALL replace it exactly
once per run with the normalized model version (legacy `normalizeVersion` rule) before any transformation runs. No
model produced or saved by the run SHALL contain the placeholder.

#### Scenario: Explicit release version
- **WHEN** the pipeline runs on an ESM with the placeholder version and model version `1.2.3`
- **THEN** the ESM, RDBMS and ASM models have version `1.2.3`
- **AND** every Liquibase changeset context is `full and 1.2.3`

#### Scenario: Snapshot version
- **WHEN** the model version is `1.0.0-SNAPSHOT`
- **THEN** the produced version matches `1.0.0.\d{8}_\d{6}_SNAPSHOT`
- **AND** every produced and saved model carries the same timestamp

#### Scenario: No version configured
- **WHEN** a `PipelineFacade` or workflow runs without a model version
- **THEN** the produced version matches `1.0.0.\d{8}_\d{6}_SNAPSHOT`

#### Scenario: Concrete or missing ESM version is kept
- **WHEN** the root ESM model has a version other than the placeholder, or no version
- **THEN** that version is kept unchanged and the run does not fail

#### Scenario: Both engines
- **WHEN** the run uses `ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow` on an ESM input
- **THEN** the placeholder is replaced the same way

### Requirement: The model version source order
`judo-pipeline:execute` SHALL take the model version from, in order: the `pipeline.modelVersion` mojo parameter if
not blank, then the YAML `modelVersion` key if not blank, then `project.version`. The mojo SHALL pass the
un-normalized value to the workflow. After the run, it SHALL log the version of the root ESM model, which is the
version the run used.

#### Scenario: Mojo parameter wins
- **WHEN** the mojo `modelVersion` is `1.0.0.20261124_999999_SNAPSHOT` and the YAML has `modelVersion: 9.9.9`
- **THEN** the output carries `1.0.0.20261124_999999_SNAPSHOT`

#### Scenario: YAML key
- **WHEN** no mojo parameter is set and the YAML has `modelVersion: 2.0.0`
- **THEN** the output carries `2.0.0`

#### Scenario: Default to the project version
- **WHEN** neither is set and `project.version` is `1.0.0-SNAPSHOT`
- **THEN** the output carries a `1.0.0.<ts>_SNAPSHOT` version

#### Scenario: Logged version for a concrete ESM version
- **WHEN** the ESM root has version `3.1.4` and the mojo parameter is `9.9.9`
- **THEN** the mojo logs `3.1.4`
