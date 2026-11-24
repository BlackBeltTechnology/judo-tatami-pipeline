## ADDED Requirements

### Requirement: Transformed models saved to destination directory
`PipelineMojo` SHALL save all transformed models to the `destination` directory after pipeline execution using `DefaultWorkflowSave.saveModels()`.

#### Scenario: Successful save after pipeline completion
- **WHEN** the pipeline executes successfully and `saveModels` is `true`
- **THEN** all model artifacts are written to the destination directory (ESM, PSM, ASM, Measure, Expression, Script, Keycloak, RDBMS per dialect, Liquibase per dialect, traces, script2operation.jar)

#### Scenario: Save after pipeline failure — always
- **WHEN** the pipeline fails (any stage or generator Work throws)
- **THEN** partial models are ALWAYS saved to the destination directory regardless of the `saveModels` setting
- **AND** `MojoFailureException` is thrown after saving

#### Scenario: Save disabled — success case only
- **WHEN** `saveModels` is `false` and the pipeline succeeds
- **THEN** no model files are written to disk

### Requirement: Destination directory parameter
`PipelineMojo` SHALL accept a `destination` parameter defaulting to `${project.build.directory}/generated-resources/model`.

#### Scenario: Custom destination
- **WHEN** `<destination>${basedir}/target/models</destination>` is configured
- **THEN** all model artifacts are written to that directory

#### Scenario: Default destination
- **WHEN** no `destination` parameter is set
- **THEN** models are written to `${project.build.directory}/generated-resources/model`

### Requirement: Dialect list passed to save
`PipelineMojo` SHALL read the dialect list from `PipelineParameters` and pass it to `DefaultWorkflowSave.saveModels()`.

#### Scenario: Multiple dialects saved
- **WHEN** pipeline.yaml configures ASM2RDBMS with dialects `[hsqldb, postgresql]`
- **THEN** RDBMS and Liquibase artifacts are saved for both dialects
