# mojo-facade-delegation Specification

## Purpose
TBD - created by archiving change pipeline-mojo-facade-wiring. Update Purpose after archive.

## Requirements

### Requirement: PipelineMojo delegates to PipelineFacade
`PipelineMojo` SHALL use `PipelineFacade` from `judo-pipeline-core` instead of the deprecated `PipelineAggregatorImpl`. The Mojo SHALL create a `WorkflowFactory` that instantiates the appropriate workflow class based on engine configuration.

#### Scenario: Zeta engine selected
- **WHEN** `pipeline.yaml` has `engine: ZETA` and an ESM model file is provided
- **THEN** the Mojo creates a `WorkflowFactory` that instantiates `ZetaPipelineWorkflow`
- **AND** `PipelineFacade.execute()` delegates to the Zeta workflow

#### Scenario: ETL engine selected
- **WHEN** `pipeline.yaml` has `engine: ETL` and an ESM model file is provided
- **THEN** the Mojo creates a `WorkflowFactory` that instantiates `EpsilonPipelineWorkflow`

#### Scenario: Engine override via CLI
- **WHEN** `-Dpipeline.engine=ETL` is passed on the command line
- **THEN** the CLI value overrides the YAML engine setting

### Requirement: PipelineFacade simplified — no generator adapter list
`PipelineFacade` SHALL NOT accept or execute generator adapters. Generator execution SHALL be handled by `GeneratorWork` instances inside the workflow pipeline. The `PipelineFacade.withEsm()` factory method SHALL accept only `PipelineConfig` and `WorkflowFactory`.

#### Scenario: Facade created without generator adapters
- **WHEN** `PipelineFacade.withEsm(config, factory)` is called
- **THEN** the facade is created successfully
- **AND** `execute()` runs the workflow without a post-pipeline generator loop

### Requirement: PipelineFacade exposes TransformationContext
`PipelineFacade` SHALL expose the `TransformationContext` created during `execute()` via a `getTransformationContext()` method.

#### Scenario: Context available after successful execution
- **WHEN** `PipelineFacade.execute()` completes successfully
- **THEN** `facade.getTransformationContext()` returns a non-null `TransformationContext`

#### Scenario: Context available after failed execution
- **WHEN** `PipelineFacade.execute()` catches an `IllegalStateException`
- **THEN** `facade.getTransformationContext()` returns the context with partial models

### Requirement: Classloader setup for plugin execution
`PipelineMojo` SHALL configure the thread context classloader to include project compile classpath elements, plugin artifact files, and plugin classrealm URLs before executing the pipeline.

#### Scenario: Work classes find transformation resources
- **WHEN** the pipeline executes with the configured classloader
- **THEN** Work classes can load ETL files, Zeta rules, and generator templates from the classpath

### Requirement: Generator config translated to PipelineParameters
`ConfigTranslator` SHALL translate `PipelineConfig.generators` entries into `GeneratorWorkConfig` objects on `PipelineParameters`.

#### Scenario: Generator entries translated
- **WHEN** `PipelineConfig` has two generator entries (sdk, rest)
- **THEN** `PipelineParameters.getGenerators()` contains two `GeneratorWorkConfig` objects with engine, type, after, uris, targetDirectory, and templateParameters
