## MODIFIED Requirements

### Requirement: Pipeline phase ordering with corrected validation and generator placement
`AbstractPipelineWorkflow.startPipeline()` SHALL order phases so that validations run after their source models are produced, and generators run in the earliest phase where their required model is available.

#### Scenario: PSM validation runs after esm2psm
- **WHEN** `validateModels` is true and `esm2psm` is enabled
- **THEN** PSM validation runs in Phase 3 (after esm2psm completes in Phase 2)
- **AND** PSM validation does NOT run in Phase 1

#### Scenario: ESM validation still runs in Phase 1
- **WHEN** `validateModels` is true
- **THEN** ESM validation runs in Phase 1 (ESM model is loaded before pipeline starts)

#### Scenario: ASM validation runs after psm2asm
- **WHEN** `validateModels` is true and `psm2asm` is enabled
- **THEN** ASM validation runs in Phase 5 (after psm2asm completes in Phase 4)

#### Scenario: Parallel mode phase layout
- **WHEN** `runInParallel` is true
- **THEN** the pipeline executes as:
  - Phase 1: ESM Validation + ESM generators (after: null)
  - Phase 2: esm2psm + esm2ui
  - Phase 3: PSM Validation
  - Phase 4: psm2asm + psm2measure + PSM generators (after: esm2psm)
  - Phase 5: ASM Validation
  - Phase 6: asm2expression + asm2keycloak + asm2script + asm2rdbms + ASM generators (after: psm2asm)
  - Phase 7: exprValidation + script2operation + rdbms2liquibase + UI generators (after: esm2ui)

#### Scenario: Sequential mode preserves order
- **WHEN** `runInParallel` is false
- **THEN** all work items execute sequentially in the same dependency order as parallel mode, but one at a time

#### Scenario: Zeta transformations always create traces
- **WHEN** the pipeline runs with `engine: ZETA`
- **THEN** all Zeta transformations SHALL produce transformation traces
- **AND** `Esm2PsmWorkParameter.createTrace` SHALL be set to `true`
- **AND** traces are stored in `TransformationContext` and saved by `DefaultWorkflowSave.saveModels()`

#### Scenario: Pipeline failure does not throw — returns report
- **WHEN** a Work class fails (transformation or generator)
- **THEN** `startPipeline()` SHALL return the `WorkReport` with `FAILED` status instead of throwing `IllegalStateException`
- **AND** the `TransformationContext` retains all models produced before the failure
- **AND** the caller (PipelineFacade/Mojo) decides whether to save and/or throw
