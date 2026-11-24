# mojo-model-save Specification

## Purpose
What `judo-pipeline:execute` writes to `destination`: the models of the workflow's own context, on success and on any failure.

## Requirements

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

### Requirement: The mojo saves the models the workflow produced
`judo-pipeline:execute` SHALL save the models from the same `TransformationContext` that the workflow filled: the production `WorkflowFactory` (`PipelineWorkflowFactories.forEngine`) passes the context it receives into the workflow. When saving is enabled and the run succeeds, `destination` SHALL contain a `<modelName>-` file for every model in that context.

#### Scenario: Core model files
- **WHEN** the run succeeds with saving enabled
- **THEN** `destination` contains `-esm.model`, `-psm.model`, `-asm.model`, `-measure.model`, `-expression.model`, and `-rdbms_<dialect>.model` and `-liquibase_<dialect>.changelog.xml` per configured dialect
- **AND** other models in the context (script, keycloak, query, transformation traces) are saved too

#### Scenario: Zeta run on an ESM model
- **WHEN** `judo-pipeline:execute` runs with `engine: ZETA`, an ESM input and saving enabled, and the run succeeds
- **THEN** `destination` contains `<modelName>-esm.model`, `<modelName>-psm.model` and `<modelName>-asm.model`
- **AND** it contains `<modelName>-rdbms_<dialect>.model` and `<modelName>-liquibase_<dialect>.changelog.xml` for each configured dialect

#### Scenario: ETL run on an ESM model
- **WHEN** the pipeline runs with `engine: ETL`, the ETL aggregate on the classpath and saving enabled
- **THEN** the same core model file names are written as for the Zeta run

#### Scenario: Facade context is the workflow context
- **WHEN** `PipelineFacade.execute()` finishes with the production workflow factory
- **THEN** `PipelineFacade.getTransformationContext()` returns the context that holds the ESM, PSM and ASM models

#### Scenario: Context is available to the factory before the run
- **WHEN** a `WorkflowFactory` puts an object into the context it receives in `create(parameters, context)` and delegates to the production factory
- **THEN** the workflow sees that object during the run

### Requirement: Partial models are saved on any workflow failure
When the workflow fails, by any `RuntimeException` or by returning a `WorkReport` with status FAILED, the pipeline SHALL report FAILED and SHALL save every model already in the context, whatever the `saveModels` setting. The failure message SHALL name the exception class when it is not an `IllegalStateException`.

#### Scenario: Failure after esm2psm
- **WHEN** the workflow throws after the PSM was produced
- **THEN** the result status is FAILED
- **AND** `destination` contains `<modelName>-esm.model` and `<modelName>-psm.model`

#### Scenario: Unexpected exception type
- **WHEN** the workflow throws a `RuntimeException` that is not an `IllegalStateException`
- **THEN** the facade returns a FAILED result with a TRANSFORMATION error instead of propagating the exception
- **AND** the error message starts with the exception class name
- **AND** the models already in the context are saved

#### Scenario: Workflow returns a FAILED report
- **WHEN** the workflow returns a `WorkReport` with status FAILED instead of throwing
- **THEN** the facade returns a FAILED result with a TRANSFORMATION error

### Requirement: Saving a context without an ESM model warns
`DefaultWorkflowSave.saveModels` SHALL log a WARN "no ESM model in transformation context" when the context holds no `EsmModel`, so an empty save is visible.

#### Scenario: Empty context
- **WHEN** `saveModels` is called with a context that has no ESM model
- **THEN** a WARN naming the missing ESM model is logged
- **AND** no exception is thrown and no file is written
