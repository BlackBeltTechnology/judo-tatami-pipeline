## ADDED Requirements

### Requirement: Query Model Pipeline Stage
The `PipelineStage` enum SHALL contain `ASM2QUERY`, the stage that builds the logical query model from the ASM, measure and expression models of the same run. The enum SHALL carry no dependency fields; the ordering of the stage SHALL be defined by the workflows.

#### Scenario: Stage is part of the enum
- **WHEN** `PipelineStage.valueOf("ASM2QUERY")` is called
- **THEN** it SHALL return the `ASM2QUERY` constant
- **AND** the existing stage constants SHALL be unchanged

#### Scenario: Stage can be configured and executed through the aggregator
- **GIVEN** a `PipelineConfig` with a stage whose `PipelineStage` is `ASM2QUERY`
- **WHEN** the pipeline is executed
- **THEN** the stage SHALL be treated like any other configured stage
- **AND** a stage that is absent or disabled in the configuration SHALL be skipped
