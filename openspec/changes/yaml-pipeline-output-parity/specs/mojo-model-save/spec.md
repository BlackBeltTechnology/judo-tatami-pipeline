## ADDED Requirements

### Requirement: The pipeline saves the UI model
When the workflow context holds a `UiModel`, the pipeline save SHALL write `<modelName>-ui.model` and
`<modelName>-ui.json` into `destination`. The file names and content format SHALL be the same as those written by
`judo-tatami-client-workflow-maven-plugin`. This SHALL apply on the success path and on the partial-save failure path.

#### Scenario: esm2ui enabled
- **WHEN** `judo-pipeline:execute` runs with `esm2ui: { enabled: true }`, saving enabled, and the run succeeds
- **THEN** `destination` contains `<modelName>-ui.model` and `<modelName>-ui.json`
- **AND** `<modelName>-ui.model` loads as a `UiModel` with the same `Application` count as the legacy client workflow
  output for the same ESM

#### Scenario: Both engines
- **WHEN** the run uses the ETL engine (ETL aggregate on the classpath) with esm2ui enabled
- **THEN** the same two UI files are written

#### Scenario: No UI model in the context
- **WHEN** the run has `esm2ui` disabled and nothing else put a `UiModel` into the context, and `destination` was empty
- **THEN** `destination` contains no `-ui.model` and no `-ui.json` file

#### Scenario: Failure after esm2ui
- **WHEN** the workflow fails after `Esm2UiWork` put the UI model into the context
- **THEN** `destination` contains `<modelName>-ui.model`

### Requirement: A failed UI save is reported
When saving the UI model or its JSON export fails, the pipeline SHALL log a WARN that names the file and the cause,
and SHALL continue saving the other models.

#### Scenario: JSON export throws
- **WHEN** the UI JSON export throws during the pipeline save
- **THEN** a WARN line names `<modelName>-ui.json` and the exception
- **AND** the other model files are still saved
