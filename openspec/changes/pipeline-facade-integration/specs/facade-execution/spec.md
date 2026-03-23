## ADDED Requirements

### Requirement: Facade delegates stage execution to workflow
`PipelineAggregatorImpl` SHALL delegate all stage execution to the appropriate workflow class (`ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow`). It SHALL NOT iterate stages or dispatch to `TransformationAdapter` instances itself.

#### Scenario: Zeta engine selected
- **WHEN** PipelineConfig has `engine: ZETA` and an ESM source model is provided
- **THEN** the facade creates a `ZetaPipelineWorkflow` with translated `PipelineParameters` and calls `startPipeline()`

#### Scenario: ETL engine selected
- **WHEN** PipelineConfig has `engine: ETL` and an ESM source model is provided
- **THEN** the facade creates an `EpsilonPipelineWorkflow` with translated `PipelineParameters` and calls `startPipeline()`

### Requirement: Generators receive populated TransformationContext
After the workflow completes successfully, the facade SHALL pass `workflow.getTransformationContext()` as the `Object context` parameter to each `GeneratorAdapter.generate()` call. The context SHALL contain all models produced by the transformation stages.

#### Scenario: Generator receives PSM model
- **WHEN** the workflow executes ESM2PSM and PSM2ASM stages successfully
- **THEN** a PSM generator adapter receives a context from which `PsmModel` can be extracted via `((TransformationContext) context).getByClass(PsmModel.class)`

#### Scenario: Generator receives UI model
- **WHEN** the workflow executes ESM2UI stage successfully
- **THEN** a UI generator adapter receives a context from which `UiModel` can be extracted

### Requirement: Generators run only on workflow success
The facade SHALL run generators only if the workflow completes without throwing. If the workflow throws `IllegalStateException`, no generators SHALL execute.

#### Scenario: Workflow succeeds then generators run
- **WHEN** workflow.startPipeline() returns successfully
- **THEN** all configured generators execute in order

#### Scenario: Workflow fails skips generators
- **WHEN** workflow.startPipeline() throws IllegalStateException
- **THEN** no generators execute and PipelineResult has status FAILED

### Requirement: Generator matching by template name
The facade SHALL match each `GeneratorConfig` to a `GeneratorAdapter` using `adapter.supports(config.getTemplate())`. If no adapter matches a generator config, that generator SHALL be skipped (not fail the pipeline).

#### Scenario: Matching adapter found
- **WHEN** GeneratorConfig has `template: "psm-sdk-core"` and a PsmGeneratorAdapter supports that template
- **THEN** PsmGeneratorAdapter.generate() is called with the config and context

#### Scenario: No matching adapter
- **WHEN** GeneratorConfig has `template: "unknown-template"` and no adapter supports it
- **THEN** that generator is skipped and PipelineResult still reports SUCCESS for the overall pipeline

### Requirement: PipelineResult combines workflow and generator results
The facade SHALL return a `PipelineResult` that includes stage execution results (from workflow metrics), generator results, overall status, and any errors.

#### Scenario: Full success
- **WHEN** workflow succeeds and all generators succeed
- **THEN** PipelineResult has status SUCCESS with ExecutionResults for each stage and GeneratorResults for each generator

#### Scenario: Workflow failure
- **WHEN** workflow throws IllegalStateException with message "Transformation failed"
- **THEN** PipelineResult has status FAILED with a PipelineError containing the exception message and category TRANSFORMATION

### Requirement: PipelineAggregatorImpl moves to pipeline-core
The `PipelineAggregatorImpl` class SHALL be located in the `judo-pipeline-core` module. The `PipelineAggregator` interface SHALL remain in `judo-pipeline-api`.

#### Scenario: Module placement
- **WHEN** a caller constructs a PipelineAggregatorImpl
- **THEN** the class is imported from `hu.blackbelt.judo.pipeline.core` (or equivalent package in judo-pipeline-core)
