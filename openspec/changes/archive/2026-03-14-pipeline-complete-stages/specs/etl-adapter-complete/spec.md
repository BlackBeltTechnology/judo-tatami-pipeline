## ADDED Requirements

### Requirement: EtlTransformationAdapter supports all ETL-compatible stages
The `EtlTransformationAdapter` SHALL support all stages that have ETL transformation scripts. Based on the judo-tatami workflow, the ETL-compatible stages are:
- ESM2PSM, PSM2ASM, PSM2MEASURE, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2PSM, JSL2UI

Note: ASM2EXPRESSION is excluded (no ETL file exists).

#### Scenario: supports returns true for all ETL stages
- **WHEN** `etlAdapter.supports(stage)` is called for any ETL-compatible stage
- **THEN** it SHALL return `true`

#### Scenario: supports returns false for ASM2EXPRESSION
- **WHEN** `etlAdapter.supports(PipelineStage.ASM2EXPRESSION)` is called
- **THEN** it SHALL return `false`

### Requirement: EtlTransformationAdapter routes to correct workflow class per stage
The adapter SHALL select the appropriate workflow class based on the source model type:
- ESM source (ESM2PSM, ESM2UI): `EsmDefaultWorkflow`
- JSL source (JSL2PSM, JSL2UI): `JslDefaultWorkflow`
- PSM source (PSM2ASM, PSM2MEASURE): `PsmDefaultWorkflow`
- ASM/RDBMS source (all others): `DefaultWorkflow`

#### Scenario: ESM2PSM routes to EsmDefaultWorkflow
- **WHEN** `etlAdapter.execute(ESM2PSM, config)` is called
- **THEN** an `EsmDefaultWorkflow` SHALL be created and started

#### Scenario: JSL2PSM routes to JslDefaultWorkflow
- **WHEN** `etlAdapter.execute(JSL2PSM, config)` is called
- **THEN** a `JslDefaultWorkflow` SHALL be created and started

#### Scenario: PSM2MEASURE routes to PsmDefaultWorkflow
- **WHEN** `etlAdapter.execute(PSM2MEASURE, config)` is called
- **THEN** a `PsmDefaultWorkflow` SHALL be created and started

### Requirement: EtlTransformationAdapter sets ignore flags to isolate target stage
When executing a single stage, all other stages SHALL be ignored via `DefaultWorkflowSetupParameters` ignore flags so only the requested stage runs.

#### Scenario: ESM2PSM execution ignores all downstream stages
- **WHEN** `etlAdapter.execute(ESM2PSM, config)` is called
- **THEN** the workflow parameters SHALL have all stages except ESM2PSM set to ignore

#### Scenario: ETL workflow failure propagates as FAILED result
- **WHEN** the ETL workflow returns `WorkStatus.FAILED`
- **THEN** the adapter SHALL return `PipelineStatus.FAILED`
- **THEN** the result SHALL contain a `PipelineError` with the workflow's error message
