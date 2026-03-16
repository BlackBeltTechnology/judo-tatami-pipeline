## ADDED Requirements

### Requirement: ZetaTransformationAdapter supports all 9 Zeta-capable stages
The `ZetaTransformationAdapter` SHALL support the following 9 stages (note: ASM2EXPRESSION has no Zeta class and is excluded):
- ESM2PSM → `Esm2PsmZeta`
- PSM2ASM → `Psm2AsmZetaTransformation`
- PSM2MEASURE → `Psm2MeasureZetaTransformation`
- ASM2KEYCLOAK → `Asm2KeycloakZetaTransformation`
- ASM2SCRIPT → `Asm2ScriptZeta`
- ASM2RDBMS → `Asm2RdbmsZetaTransformation`
- RDBMS2LIQUIBASE → `Rdbms2LiquibaseZetaTransformation`
- SCRIPT2OPERATION → `Script2OperationZeta`
- ESM2UI → `Esm2UiZetaTransformation`
- JSL2PSM → `Jsl2PsmZetaTransformation`
- JSL2UI → `Jsl2UiZetaTransformation`

#### Scenario: supports returns true for all Zeta stages
- **WHEN** `zetaAdapter.supports(stage)` is called for each of the 11 Zeta stages
- **THEN** it SHALL return `true` for each

#### Scenario: supports returns false for ASM2EXPRESSION
- **WHEN** `zetaAdapter.supports(PipelineStage.ASM2EXPRESSION)` is called
- **THEN** it SHALL return `false`

### Requirement: ZetaTransformationAdapter executes each Zeta stage via its Zeta class
For each supported stage, the adapter SHALL delegate to the appropriate Zeta transformation class.

#### Scenario: PSM2MEASURE executes Psm2MeasureZetaTransformation
- **WHEN** `zetaAdapter.execute(PSM2MEASURE, config)` is called with a valid PSM model
- **THEN** `Psm2MeasureZetaTransformation` SHALL be invoked
- **THEN** the result status SHALL be `PipelineStatus.SUCCESS`

#### Scenario: ASM2KEYCLOAK executes Asm2KeycloakZetaTransformation
- **WHEN** `zetaAdapter.execute(ASM2KEYCLOAK, config)` is called with a valid ASM model
- **THEN** `Asm2KeycloakZetaTransformation` SHALL be invoked
- **THEN** the result status SHALL be `PipelineStatus.SUCCESS`

#### Scenario: ESM2UI executes Esm2UiZetaTransformation
- **WHEN** `zetaAdapter.execute(ESM2UI, config)` is called with a valid ESM model
- **THEN** `Esm2UiZetaTransformation` SHALL be invoked
- **THEN** the result status SHALL be `PipelineStatus.SUCCESS`

#### Scenario: JSL2PSM executes Jsl2PsmZetaTransformation
- **WHEN** `zetaAdapter.execute(JSL2PSM, config)` is called with a valid JSL model
- **THEN** `Jsl2PsmZetaTransformation` SHALL be invoked
- **THEN** the result status SHALL be `PipelineStatus.SUCCESS`

#### Scenario: Zeta execution failure returns FAILED with error
- **WHEN** a Zeta class throws an exception during execution
- **THEN** the adapter SHALL catch it and return `PipelineStatus.FAILED`
- **THEN** the result SHALL include a `PipelineError` with category `TRANSFORMATION`
