## MODIFIED Requirements

### Requirement: Generator Goal Parameters
The generate goal SHALL support parameters for filtering and configuring generators: `pipeline.generator` selects
generators by `name` (comma-separated), `pipeline.destination` and `pipeline.modelName` select the saved models,
`pipeline.failOnError` (default `true`) makes a failed generator fail the build.

#### Scenario: Generate all generators
- **GIVEN** a `pipeline.yaml` with multiple generators configured
- **WHEN** running `mvn pipeline:generate`
- **THEN** all enabled generators shall be executed on the models of `destination`

#### Scenario: Generate specific generator
- **GIVEN** a `pipeline.yaml` with multiple generators configured
- **WHEN** running `mvn pipeline:generate -Dpipeline.generator=psm-sdk`
- **THEN** only the generator named `psm-sdk` shall be executed

#### Scenario: Generate with discriminator override
- **GIVEN** a `pipeline.yaml` with generators
- **WHEN** running `mvn pipeline:generate -Dpipeline.discriminator=...` (the override is removed)
- **THEN** the plugin shall fail
- **AND** the error message shall point to `actors` / `applications`

#### Scenario: Invalid generator name
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:generate -Dpipeline.generator=invalid-generator`
- **THEN** the plugin shall fail with clear error message
- **AND** the error message shall list valid generator names

#### Scenario: Model name selection
- **GIVEN** `destination` holds exactly one `*-psm.model`
- **WHEN** running `mvn pipeline:generate` with a `psm` generator and no `pipeline.modelName`
- **THEN** that model shall be used
- **AND** none or several candidates shall be an error naming the directory

## ADDED Requirements

### Requirement: The execute goal supplies the generator environment
`judo-pipeline:execute` SHALL give the workflow the module base directory, the project properties, a Maven-backed
artifact resolver that includes transitive dependencies, and the plugin class loader, and SHALL fail before any stage
when a template artifact (a `@ContextAccessor` class) is on the plugin class path.

#### Scenario: Template artifact as plugin dependency
- **GIVEN** a template jar with a `@ContextAccessor` class listed as a plugin dependency
- **WHEN** a generator is enabled and `execute` starts
- **THEN** it shall fail naming the class and its jar
- **AND** the message shall say to list template artifacts in `uris` / `classpath`

### Requirement: Failures fail the build and are reported
The plugin SHALL provide clear error messages and build integration. A failed generator SHALL fail the build by
default.

#### Scenario: Pipeline failure causes build failure
- **GIVEN** a Maven project with failing pipeline
- **WHEN** running `mvn pipeline:execute`
- **THEN** the build shall fail
- **AND** the error message shall indicate the pipeline stage that failed

#### Scenario: Validation errors reported clearly
- **GIVEN** a Maven project with validation errors
- **WHEN** running `mvn pipeline:validate`
- **THEN** the build shall fail
- **AND** validation errors shall be listed in build output

#### Scenario: Generator errors are fatal by default
- **GIVEN** a Maven project with multiple generators
- **AND** one generator fails
- **WHEN** running `mvn pipeline:generate` or `mvn pipeline:execute`
- **THEN** the build shall fail
- **AND** the failed generators shall be listed with their errors
- **AND** with `execute` every model shall have been saved first

#### Scenario: Generator errors are non-fatal when configured
- **GIVEN** a Maven project with `failOnError=false` configured
- **AND** one generator fails
- **WHEN** running `mvn pipeline:generate`
- **THEN** the build shall succeed
- **AND** the generator error shall be logged as a warning

#### Scenario: Generator results are logged
- **GIVEN** a pipeline run with generators
- **WHEN** the run completes
- **THEN** one line per configured generator shall show its status `OK`, `FAILED` or `SKIPPED`

## REMOVED Requirements

### Requirement: Error Handling and Reporting
**Reason**: Its generator scenarios ("non-fatal by default", PARTIAL status) contradict the new behaviour; the requirement is replaced by "Failures fail the build and are reported" with the unchanged pipeline and validation scenarios.
**Migration**: Use `-Dpipeline.failOnError=false` for the former non-fatal behaviour of `generate`.
