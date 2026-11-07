## ADDED Requirements

### Requirement: Execute Goal Controls the Query Stage by Configuration
The `execute` goal (`PipelineMojo`) SHALL take `ignoreAsm2Query` from the `pipeline.yaml` stage list through `ConfigTranslator`, pass it to the workflow, and save `<name>-query.model` with the other models when the stage ran. `PipelineMojo` SHALL get no new parameter; only the three `default-workflow` mojos get `ignoreAsm2Query`.

#### Scenario: Query stage listed
- **GIVEN** a `pipeline.yaml` listing `ASM2EXPRESSION` and `ASM2QUERY`
- **WHEN** running `mvn pipeline:execute`
- **THEN** the destination directory SHALL contain `<name>-query.model` next to `<name>-asm.model`

#### Scenario: Query stage not listed
- **GIVEN** a `pipeline.yaml` without `ASM2QUERY`
- **WHEN** running `mvn pipeline:execute`
- **THEN** the destination directory SHALL contain no `<name>-query.model`
- **AND** a query file left by an earlier run SHALL be deleted when the ASM model is written

#### Scenario: No query parameter
- **GIVEN** the `execute` goal
- **WHEN** its parameters are listed
- **THEN** there SHALL be no `ignoreAsm2Query` or other query parameter
- **AND** the stage SHALL be controlled by the `ASM2QUERY` entry of `pipeline.yaml` only

#### Scenario: Query stage without expression stage
- **GIVEN** a `pipeline.yaml` listing `ASM2QUERY` but not `ASM2EXPRESSION`
- **WHEN** running `mvn pipeline:execute`
- **THEN** the build SHALL succeed
- **AND** a WARN SHALL state that the expression model is missing
- **AND** no `<name>-query.model` SHALL be written

### Requirement: Default Workflow Mojos Query Parameter
`DefaultWorkflowMojo`, `EsmDefaultWorkflowMojo` and `PsmDefaultWorkflowMojo` of `judo-tatami-workflow-pipeline-maven-plugin` SHALL support a Boolean `ignoreAsm2Query` parameter, default `false`, passed to the workflow setup parameters.

#### Scenario: Default settings
- **GIVEN** a project using a `default-workflow` mojo without `ignoreAsm2Query`
- **WHEN** the mojo runs
- **THEN** the output directory SHALL contain `<name>-query.model` next to `<name>-asm.model`

#### Scenario: Query stage disabled
- **GIVEN** a project using a `default-workflow` mojo with `ignoreAsm2Query=true`
- **WHEN** the mojo runs
- **THEN** no query stage SHALL run
- **AND** no `<name>-query.model` SHALL be in the output directory

#### Scenario: Several dialects configured
- **GIVEN** a `default-workflow` mojo configured with more than one RDBMS dialect
- **WHEN** the mojo runs
- **THEN** exactly one `<name>-query.model` SHALL be written
