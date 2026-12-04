## MODIFIED Requirements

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

## REMOVED Requirements

### Requirement: Generator Engine Adapter Interface
**Reason**: Generators run as one generic `GeneratorWork` in `judo-tatami-workflow-pipeline-generator`; the reflection adapters (`judo-pipeline-generators`, `GeneratorAdapter`, `GeneratorEngineAdapter`) were never registered or given a model and are `@Deprecated(forRemoval = true)`.
**Migration**: Configure a `generators:` entry (`engine`, `type`, `uris`); see `pipeline-generator-execution`.

### Requirement: ESM Generator Adapter
**Reason**: Replaced by `GeneratorWork` with `engine: esm` on the in-memory ESM model.
**Migration**: `engine: esm`, `type`, `uris` (template jars or directories).

### Requirement: PSM Generator Adapter
**Reason**: Replaced by `GeneratorWork` with `engine: psm` on the in-memory PSM model; the single hard-coded template name is replaced by an ordered `uris` list.
**Migration**: `engine: psm`, `type: psm-sdk-core` / `psm-jaxrs` / …, `uris`.

### Requirement: JSL Generator Adapter
**Reason**: JSL generators are not supported by the YAML pipeline; validation rejects `engine: jsl`.
**Migration**: Use the PSM or UI generator on the model produced by the JSL stages, or the legacy JSL generator plugin.

### Requirement: UI Generator Adapter
**Reason**: Replaced by `GeneratorWork` with `engine: ui` on the in-memory UI model (kept in the context since JNG-6450).
**Migration**: `engine: ui`, `type: ui-react` / `ui-typescript-rest` / …, `uris`, `applications`.

### Requirement: Discriminator Evaluation
**Reason**: SpEL discriminators are not part of the YAML pipeline; validation rejects `discriminator`.
**Migration**: Select elements with `actors` (ESM, PSM) or `applications` (UI).

### Requirement: Discriminator Context Variables
**Reason**: Follows the removal of discriminator evaluation.
**Migration**: Template variables come from `templateParameters`, project properties, `parameterFiles` and environment variables (`variablePrecedence`).

### Requirement: Template Loading
**Reason**: Templates are not looked up by name; they are located by an ordered list of `uris` (`mvn:`, `file:`, absolute or module-relative) resolved by `TemplateUriResolver`.
**Migration**: `uris`; see `pipeline-generator-config` (layered URIs) and `pipeline-generator-execution`.

### Requirement: Concurrent Generation
**Reason**: Parallelism is between generator Works of one phase (own class loader and target directory each), not per ActorType inside one generator; engine access to a shared model is synchronized.
**Migration**: None; configure several generators.
