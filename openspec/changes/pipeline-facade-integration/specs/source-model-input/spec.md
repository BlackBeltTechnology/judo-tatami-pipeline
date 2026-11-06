## ADDED Requirements

### Requirement: ESM source model accepted via factory method
The facade SHALL provide a factory method or constructor that accepts an `EsmModel` as the source model. When an ESM model is provided, the facade SHALL use the ESM workflow path (ESM2PSM, ESM2UI, etc.).

#### Scenario: ESM model construction
- **WHEN** caller creates facade with `PipelineFacade.withEsm(config, esmModel, generatorAdapters)`
- **THEN** execute() creates a workflow using the ESM model and runs ESM-path stages

### Requirement: JSL source model accepted via factory method
The facade SHALL provide a factory method or constructor that accepts a `JslDslModel` as the source model. When a JSL model is provided, the facade SHALL use the JSL workflow path (JSL2PSM, JSL2UI, etc.).

#### Scenario: JSL model construction
- **WHEN** caller creates facade with `PipelineFacade.withJsl(config, jslModel, generatorAdapters)`
- **THEN** execute() creates a workflow using the JSL model and runs JSL-path stages

### Requirement: Engine determines workflow class
The facade SHALL select the concrete workflow class based on `PipelineConfig.engine`:
- `ZETA` → `ZetaPipelineWorkflow` (ESM) or Zeta JSL workflow (JSL)
- `ETL` → `EpsilonPipelineWorkflow` (ESM) or JSL ETL workflow (JSL)

#### Scenario: Zeta engine with ESM
- **WHEN** config has `engine: ZETA` and ESM model is provided
- **THEN** facade instantiates `ZetaPipelineWorkflow`

#### Scenario: ETL engine with ESM
- **WHEN** config has `engine: ETL` and ESM model is provided
- **THEN** facade instantiates `EpsilonPipelineWorkflow`

### Requirement: Null source model rejected
The facade SHALL throw `IllegalArgumentException` if constructed without a source model (both ESM and JSL are null).

#### Scenario: No model provided
- **WHEN** caller constructs facade with null ESM model and null JSL model
- **THEN** IllegalArgumentException is thrown with a descriptive message
