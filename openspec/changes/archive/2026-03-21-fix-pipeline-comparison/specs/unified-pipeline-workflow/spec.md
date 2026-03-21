## ADDED Requirements

### Requirement: Two separate pipeline workflows for Epsilon and Zeta

The system SHALL provide two distinct pipeline workflow classes:
- `EpsilonPipelineWorkflow` - uses ETL transformations and EVL validations exclusively
- `ZetaPipelineWorkflow` - uses Zeta transformations and Zeta validations exclusively

Both SHALL extend a shared `AbstractPipelineWorkflow` base class that handles model loading, stage ordering, and parameter management.

#### Scenario: Epsilon pipeline uses only ETL engine
- **WHEN** `EpsilonPipelineWorkflow` executes
- **THEN** all transformation Work classes SHALL be instantiated with `TransformationMode.ETL`
- **THEN** all validation Work classes SHALL be the EVL variants (e.g., `PsmValidationWork`, `AsmValidationWork`)

#### Scenario: Zeta pipeline uses only Zeta engine
- **WHEN** `ZetaPipelineWorkflow` executes
- **THEN** all transformation Work classes SHALL be instantiated with `TransformationMode.ZETA`
- **THEN** all validation Work classes SHALL be the Zeta variants (e.g., `PsmValidationZetaWork`, `AsmValidationZetaWork`)

#### Scenario: Clean Epsilon removal
- **WHEN** Epsilon is deprecated in the future
- **THEN** only `EpsilonPipelineWorkflow` and its imports need to be deleted
- **THEN** `ZetaPipelineWorkflow` and `AbstractPipelineWorkflow` SHALL remain unchanged

### Requirement: Pipelines orchestrate all transformation stages

Both pipeline workflows SHALL orchestrate all transformation stages from all consumed projects in dependency order:
- ESM2PSM (or JSL2PSM)
- PSM2ASM, PSM2MEASURE
- ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS
- RDBMS2LIQUIBASE, SCRIPT2OPERATION
- ESM2UI, JSL2UI (future)

#### Scenario: Full ESM pipeline execution
- **WHEN** pipeline is invoked with an ESM model and all stages enabled
- **THEN** system SHALL execute ESM2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION in dependency order

#### Scenario: Stages can be individually disabled
- **WHEN** pipeline is invoked with specific stages marked as ignored (e.g., ignoreAsm2Keycloak=true)
- **THEN** system SHALL skip disabled stages and continue with remaining stages

### Requirement: Abstract base class handles shared logic

`AbstractPipelineWorkflow` SHALL provide:
- Pipeline parameter configuration (ignore flags, dialects, validation toggle, parallel/sequential mode)
- Model loading helpers (loadEsmModel, loadPsmModel)
- Stage ordering using SequentialFlow/ParallelFlow from judo-tatami-core
- Abstract factory methods that concrete pipelines override to create engine-specific Work instances

#### Scenario: Shared stage ordering
- **WHEN** either pipeline executes with `runInParallel=true`
- **THEN** independent stages (e.g., PSM2ASM and PSM2MEASURE) SHALL run in parallel
- **THEN** dependent stages SHALL run sequentially (e.g., ESM2PSM before PSM2ASM)

#### Scenario: Shared parameter handling
- **WHEN** either pipeline is configured with dialectList=["hsqldb"]
- **THEN** the pipeline SHALL create RDBMS and Liquibase Work instances for each dialect

### Requirement: Validation Work classes selected per pipeline

For Work classes with mode parameter (Pattern A), each pipeline SHALL pass the corresponding mode. For Work classes with separate ETL/Zeta classes (Pattern B), each pipeline SHALL instantiate the correct class.

#### Scenario: Epsilon pipeline uses EVL validation classes
- **WHEN** Epsilon pipeline runs with validation enabled
- **THEN** system SHALL use `PsmValidationWork`, `AsmValidationWork`, `ExpressionValidationOnAsmWork`

#### Scenario: Zeta pipeline uses Zeta validation classes
- **WHEN** Zeta pipeline runs with validation enabled
- **THEN** system SHALL use `PsmValidationZetaWork`, `AsmValidationZetaWork`, `ExpressionValidationOnAsmZetaWork`

#### Scenario: ESM validation uses mode parameter
- **WHEN** Zeta pipeline runs with ESM validation enabled
- **THEN** system SHALL pass `ValidationMode.ZETA` to `EsmValidationWork` parameter builder

### Requirement: Graceful handling of missing Zeta validation

`ZetaPipelineWorkflow` SHALL catch `UnsupportedOperationException` from validation Work classes that lack Zeta implementation, log a warning, and continue pipeline execution.

#### Scenario: Unimplemented Zeta validation is reported
- **WHEN** a validation Work class throws `UnsupportedOperationException` in Zeta pipeline
- **THEN** system SHALL log a warning with the stage name and continue execution
- **THEN** the comparison report SHALL indicate which validations were skipped

### Requirement: Pipeline supports RDBMS dialect configuration

Both pipelines SHALL accept a list of RDBMS dialects and create Asm2RdbmsWork and Rdbms2LiquibaseWork instances for each dialect.

#### Scenario: Multiple dialects
- **WHEN** pipeline is configured with dialectList=["hsqldb", "postgresql"]
- **THEN** system SHALL create separate RDBMS and Liquibase transformations for each dialect

### Requirement: Root artifactId is renamed

The root pom.xml `artifactId` SHALL be `judo-tatami-pipeline-parent` to avoid collision with the existing `judo-tatami-parent` in the judo-tatami project.

#### Scenario: No artifactId collision
- **WHEN** both judo-tatami and judo-tatami-pipeline are in the local Maven repository
- **THEN** their artifactIds SHALL be distinct (`judo-tatami-parent` vs `judo-tatami-pipeline-parent`)
