# Pipeline Generators Specification

## Purpose

Defines how pipeline generators produce source code from the models (generator Works, template URIs, target directories, errors and result aggregation).
## Requirements
### Requirement: Target Directory Resolution
The system SHALL resolve target directories with property expansion.

#### Scenario: Resolve target directory with property expansion
- **GIVEN** a target directory with `${project.basedir}` reference
- **WHEN** loading the configuration in the Maven plugin
- **THEN** the property shall be expanded to the actual project base directory from the project's model properties

#### Scenario: Resolve relative target directory
- **GIVEN** a relative target directory path
- **WHEN** running the generator
- **THEN** the path shall be resolved relative to the base directory of the module that runs the goal

#### Scenario: Resolve absolute target directory
- **GIVEN** an absolute target directory path
- **WHEN** running the generator
- **THEN** the absolute path shall be used as-is

### Requirement: Generator Error Handling
The system SHALL handle generator errors gracefully.

#### Scenario: Generator with template error
- **GIVEN** a template with syntax error
- **WHEN** executing generator
- **THEN** the generator result shall be FAILED with the template name and error location
- **AND** the transformations of the run shall still finish and the models shall be saved

#### Scenario: Generator with file write error
- **GIVEN** a target directory that cannot be written
- **WHEN** executing generator
- **THEN** the generator result shall be FAILED with the target path and the reason

#### Scenario: Generator with discriminator evaluation error
- **GIVEN** a generator with a legacy `discriminator`
- **WHEN** the configuration is validated
- **THEN** it shall be rejected before any stage runs (no expression is evaluated)

#### Scenario: Generator with missing model
- **GIVEN** a generator whose model is not in the context
- **WHEN** executing generator
- **THEN** the generator result shall be FAILED naming the generator and the missing model

#### Scenario: Generator with unknown actor or application
- **GIVEN** a generator listing an `actors` or `applications` entry that is not in the model
- **WHEN** executing generator
- **THEN** the generator result shall be FAILED naming the entry

### Requirement: Generator Result Aggregation
The system SHALL aggregate results from all generator executions.

#### Scenario: Aggregate results from multiple generators
- **GIVEN** multiple generator configurations
- **WHEN** executing the pipeline
- **THEN** `PipelineResult.generatorResults` shall contain one `GeneratorResult` per configured generator
- **AND** each result shall carry the name, status, generated files, execution time and error

#### Scenario: Aggregate successful and failed generators
- **GIVEN** multiple generator configurations
- **AND** some generators succeed, some fail
- **WHEN** executing the pipeline
- **THEN** the pipeline result status shall be FAILED
- **AND** successful generator outputs shall be included
- **AND** failed generator errors shall be included

#### Scenario: Skipped generators
- **GIVEN** a generator with `enabled: false`, or whose phase was never reached because a transformation failed
- **WHEN** executing the pipeline
- **THEN** its result shall be SKIPPED

#### Scenario: Write generator result summary
- **GIVEN** generator execution complete
- **WHEN** the plugin reports the run
- **THEN** one line per generator shall be logged with its status

