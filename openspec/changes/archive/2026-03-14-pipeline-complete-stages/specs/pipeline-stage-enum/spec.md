## MODIFIED Requirements

### Requirement: PipelineStageTest validates all 12 stages
`PipelineStageTest` currently hardcodes `hasSize(3)` and `containsExactly(ESM2PSM, PSM2ASM, ASM2RDBMS)`. These assertions SHALL be updated to reflect the full 12-stage set.

#### Scenario: test asserts exactly 12 enum values
- **WHEN** `PipelineStageTest.shouldHaveAllExpectedStages()` runs
- **THEN** it SHALL assert `hasSize(12)` instead of `hasSize(3)`
- **THEN** it SHALL assert all 12 stage names are present

#### Scenario: existing 3 stages are still present
- **WHEN** the enum is expanded to 12 values
- **THEN** ESM2PSM, PSM2ASM, and ASM2RDBMS SHALL still be valid enum constants
- **THEN** no existing code referencing these 3 stages SHALL break
