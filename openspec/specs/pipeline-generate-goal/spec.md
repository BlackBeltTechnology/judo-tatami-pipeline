# pipeline-generate-goal Specification

## Purpose
TBD - created by archiving change yaml-pipeline-generators. Update Purpose after archive.
## Requirements
### Requirement: The generate goal renders from saved models
`judo-pipeline:generate` SHALL load the models the selected generators need from the `destination` directory and
run them with the same generator implementation as `execute`.

#### Scenario: Generate after execute
- **WHEN** `execute` saved the Northwind models and `generate` runs with the same YAML
- **THEN** the generated files equal those of a combined `execute` run

#### Scenario: Unknown generator filter
- **WHEN** `pipeline.generator` names no configured generator
- **THEN** the goal fails listing the configured names

#### Scenario: Missing model file
- **WHEN** `<model>-ui.model` is absent and a `ui` generator is selected
- **THEN** the goal fails naming the missing file

### Requirement: The generate goal fails by default
`generate` SHALL fail the build on any generator error unless `pipeline.failOnError` is `false`.

#### Scenario: Default
- **WHEN** a generator fails and `failOnError` is not set
- **THEN** the build fails

