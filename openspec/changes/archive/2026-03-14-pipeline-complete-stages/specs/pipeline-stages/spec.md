## ADDED Requirements

### Requirement: PipelineStage enum covers all 12 transformation stages
The `PipelineStage` enum SHALL define exactly 12 values representing all transformation stages across judo-tatami, judo-tatami-base, judo-tatami-client, and judo-tatami-jsl.

The 12 stages SHALL be (in execution dependency order):
- `ESM2PSM` — Enterprise System Model → Platform Specific Model
- `JSL2PSM` — JSL Model → Platform Specific Model (alternative entry point)
- `PSM2ASM` — Platform Specific Model → Abstract Syntax Model
- `PSM2MEASURE` — Platform Specific Model → Measure Model
- `ASM2EXPRESSION` — Abstract Syntax Model → Expression Model
- `ASM2KEYCLOAK` — Abstract Syntax Model → Keycloak Model
- `ASM2SCRIPT` — Abstract Syntax Model → Script Model
- `ASM2RDBMS` — Abstract Syntax Model → RDBMS Model
- `RDBMS2LIQUIBASE` — RDBMS Model → Liquibase Changelog
- `SCRIPT2OPERATION` — Script Model → Operation JAR
- `ESM2UI` — Enterprise System Model → UI Model
- `JSL2UI` — JSL Model → UI Model

#### Scenario: Enum has exactly 12 values
- **WHEN** `PipelineStage.values()` is called
- **THEN** the result SHALL contain exactly 12 elements

#### Scenario: All stage names are accessible by name
- **WHEN** `PipelineStage.valueOf("PSM2MEASURE")` is called
- **THEN** it SHALL return `PipelineStage.PSM2MEASURE` without throwing

#### Scenario: ESM2PSM is available
- **WHEN** `PipelineStage.ESM2PSM` is referenced
- **THEN** it SHALL compile and be a valid enum constant

#### Scenario: All 12 expected stage names are present
- **WHEN** the enum values are iterated
- **THEN** the names SHALL include all of: ESM2PSM, JSL2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2UI
