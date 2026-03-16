## ADDED Requirements

### Requirement: PipelineAggregatorImpl selects the correct adapter per stage and engine
`PipelineAggregatorImpl.executeStageInternal()` SHALL no longer be a stub. It SHALL:
1. Determine the engine to use: `stageConfig.getEngine()` if set, else the pipeline-level `engine`
2. Find a registered `TransformationAdapter` where `getEngine() == engine && supports(stage)`
3. Delegate to `adapter.execute(stage, stageConfig)`
4. Return the `ExecutionResult` from the adapter

#### Scenario: correct adapter is selected by engine and stage
- **WHEN** the pipeline engine is ZETA and stage is PSM2MEASURE
- **THEN** the `ZetaTransformationAdapter` SHALL be invoked for PSM2MEASURE

#### Scenario: stage-level engine override is respected
- **WHEN** the pipeline engine is ZETA but a specific stage has engine = ETL
- **THEN** the `EtlTransformationAdapter` SHALL be used for that stage

#### Scenario: no matching adapter throws UnsupportedOperationException
- **WHEN** no registered adapter supports the requested stage+engine combination
- **THEN** `executeStageInternal` SHALL throw `UnsupportedOperationException` with a descriptive message

### Requirement: PipelineAggregatorImpl registers all three adapter types
`PipelineAggregatorImpl` SHALL accept and register `EtlTransformationAdapter`, `ZetaTransformationAdapter`, and `JavaTransformationAdapter` for stage dispatch.

#### Scenario: adapters are registered at construction time
- **WHEN** `PipelineAggregatorImpl` is constructed with a config
- **THEN** all three adapter types SHALL be available for dispatch

#### Scenario: execute() runs full pipeline with correct adapters
- **WHEN** `execute()` is called on a configured aggregator
- **THEN** each enabled stage SHALL invoke the appropriate adapter
- **THEN** the returned `PipelineResult` SHALL contain one `ExecutionResult` per executed stage
