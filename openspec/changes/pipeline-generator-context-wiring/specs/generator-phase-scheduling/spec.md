## ADDED Requirements

### Requirement: Generators scheduled into parallel phases based on `after` dependency
`AbstractPipelineWorkflow` SHALL create `GeneratorWork` instances from `PipelineParameters.generators` and schedule them into the parallel phase that runs immediately after the stage named in the `after` field.

#### Scenario: PSM generator runs alongside psm2asm
- **WHEN** a generator has `after: "esm2psm"` and `engine: "psm"`
- **THEN** the `GeneratorWork` is placed in the same parallel phase as `psm2asm` and `psm2measure`
- **AND** it starts executing as soon as Phase 2 (esm2psm) completes

#### Scenario: ESM generator runs in early phase
- **WHEN** a generator has no `after` field (or `after: null`)
- **THEN** the `GeneratorWork` is placed in Phase 1 (alongside ESM validation)
- **AND** it starts executing immediately since EsmModel is available from the start

#### Scenario: UI generator runs after esm2ui
- **WHEN** a generator has `after: "esm2ui"`
- **THEN** the `GeneratorWork` is placed in Phase 7 (post-processing phase)

#### Scenario: Multiple generators in same phase
- **WHEN** two generators have `after: "esm2psm"` (sdk and rest)
- **THEN** both `GeneratorWork` instances run in parallel in Phase 4

#### Scenario: Generator with disabled dependency stage
- **WHEN** a generator has `after: "esm2psm"` but `esm2psm` stage is disabled (ignored)
- **THEN** the generator is skipped with a warning
