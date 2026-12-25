# Pipeline Maven Plugin Specification

## Purpose

Defines the goals and parameters of `judo-pipeline-maven-plugin` (execute, generate, validate, compare, benchmark, aggregate) and how they integrate with the Maven build.
## Requirements
### Requirement: Plugin Goal Structure
The plugin SHALL provide five main goals: execute, generate, validate, compare, and benchmark.

#### Scenario: Execute goal invocation
- **GIVEN** a Maven project with pipeline plugin configured
- **WHEN** running `mvn pipeline:execute`
- **THEN** the pipeline shall be executed according to configuration
- **AND** build shall succeed if pipeline succeeds
- **AND** build shall fail if pipeline fails

#### Scenario: Generate goal invocation
- **GIVEN** a Maven project with pipeline plugin configured
- **WHEN** running `mvn pipeline:generate`
- **THEN** all configured code generators shall be executed
- **AND** generated files shall be created in target directories

#### Scenario: Validate goal invocation
- **GIVEN** a Maven project with pipeline plugin configured
- **WHEN** running `mvn pipeline:validate`
- **THEN** validation framework (Zeta or EVL) shall be executed
- **AND** validation errors shall be reported

#### Scenario: Compare goal invocation
- **GIVEN** a Maven project with pipeline plugin configured
- **WHEN** running `mvn pipeline:compare`
- **THEN** ETL and ZETA transformations shall be executed
- **AND** outputs shall be compared
- **AND** comparison results shall be reported

#### Scenario: Benchmark goal invocation
- **GIVEN** a Maven project with pipeline plugin configured
- **WHEN** running `mvn pipeline:benchmark`
- **THEN** performance benchmarks shall be executed
- **AND** benchmark results shall be reported

### Requirement: Configuration File Parameter
The plugin SHALL support a `config` parameter to specify the pipeline configuration file.

#### Scenario: Use default config file
- **GIVEN** a Maven project with `pipeline.yaml` in project root
- **WHEN** running plugin without specifying config parameter
- **THEN** `pipeline.yaml` shall be used automatically

#### Scenario: Use custom config file
- **GIVEN** a Maven project with custom config file location
- **WHEN** running `mvn pipeline:execute -Dconfig=custom-pipeline.yaml`
- **THEN** the specified config file shall be loaded

#### Scenario: Config file does not exist
- **GIVEN** a Maven project without config file
- **WHEN** running `mvn pipeline:execute -Dconfig=nonexistent.yaml`
- **THEN** the plugin shall fail with clear error message
- **AND** the error message shall indicate the file was not found

### Requirement: Engine Parameter
The plugin SHALL support an `engine` parameter to override the transformation engine.

#### Scenario: Override engine via CLI
- **GIVEN** a `pipeline.yaml` with `engine: ZETA`
- **WHEN** running `mvn pipeline:execute -Dengine=ETL`
- **THEN** the ETL engine shall be used instead of ZETA

#### Scenario: Engine parameter takes precedence over config
- **GIVEN** a `pipeline.yaml` with `engine: ZETA`
- **AND** POM configuration with `<engine>ETL</engine>`
- **WHEN** running `mvn pipeline:execute -Dengine=ZETA`
- **THEN** the CLI parameter (ZETA) shall take precedence

#### Scenario: Invalid engine value
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:execute -Dengine=INVALID`
- **THEN** the plugin shall fail with clear error message
- **AND** the error message shall list valid engine values

### Requirement: Stage Parameter
The plugin SHALL support a `stage` parameter to execute a single pipeline stage.

#### Scenario: Execute single stage
- **GIVEN** a Maven project with configured pipeline
- **WHEN** running `mvn pipeline:execute -Dstage=esm2psm`
- **THEN** only the ESM2PSM stage shall be executed
- **AND** other stages shall be skipped

#### Scenario: Execute stage with dependencies
- **GIVEN** a Maven project where PSM2ASM depends on ESM2PSM
- **WHEN** running `mvn pipeline:execute -Dstage=psm2asm`
- **THEN** the plugin shall fail with clear error message
- **AND** the error message shall indicate that ESM2PSM must be executed first

#### Scenario: Invalid stage name
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:execute -Dstage=invalid-stage`
- **THEN** the plugin shall fail with clear error message
- **AND** the error message shall list valid stage names

### Requirement: Parallel Parameter
The plugin SHALL support a `parallel` parameter to control parallel execution.

#### Scenario: Enable parallel execution via CLI
- **GIVEN** a `pipeline.yaml` with `parallel: false`
- **WHEN** running `mvn pipeline:execute -Dparallel=true`
- **THEN** parallel execution shall be enabled for this execution

#### Scenario: Disable parallel execution via CLI
- **GIVEN** a `pipeline.yaml` with `parallel: true`
- **WHEN** running `mvn pipeline:execute -Dparallel=false`
- **THEN** parallel execution shall be disabled for this execution

#### Scenario: Parallel parameter takes precedence
- **GIVEN** a `pipeline.yaml` with `parallel: true`
- **AND** POM configuration with `<parallel>false</parallel>`
- **WHEN** running `mvn pipeline:execute -Dparallel=true`
- **THEN** the CLI parameter shall take precedence

### Requirement: Parameter Aggregation Priority
The plugin SHALL aggregate parameters from three sources with CLI taking highest priority.

#### Scenario: POM default only
- **GIVEN** a POM with default parameters
- **AND** no `pipeline.yaml` exists
- **AND** no CLI parameters provided
- **WHEN** running plugin
- **THEN** POM defaults shall be used

#### Scenario: YAML overrides POM
- **GIVEN** a POM with `<parallel>false</parallel>`
- **AND** a `pipeline.yaml` with `parallel: true`
- **WHEN** running plugin without CLI parameters
- **THEN** the YAML value shall override the POM value

#### Scenario: CLI overrides YAML and POM
- **GIVEN** a POM with `<parallel>false</parallel>`
- **AND** a `pipeline.yaml` with `parallel: true`
- **WHEN** running `mvn pipeline:execute -Dparallel=false`
- **THEN** the CLI parameter shall override both YAML and POM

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

### Requirement: Compare Goal Parameters
The compare goal SHALL support parameters for comparison mode and output format.

#### Scenario: Compare with STRICT mode
- **GIVEN** a Maven project with models
- **WHEN** running `mvn pipeline:compare -Dmode=STRICT`
- **THEN** comparison shall use STRICT mode
- **AND** exact match shall be required

#### Scenario: Compare with STRUCTURAL mode
- **GIVEN** a Maven project with models
- **WHEN** running `mvn pipeline:compare -Dmode=STRUCTURAL`
- **THEN** comparison shall use STRUCTURAL mode
- **AND** structural equivalence shall be sufficient

#### Scenario: Compare with LENIENT mode
- **GIVEN** a Maven project with models
- **WHEN** running `mvn pipeline:compare -Dmode=LENIENT`
- **THEN** comparison shall use LENIENT mode
- **AND** minor differences shall be ignored

#### Scenario: Compare with JSON output
- **GIVEN** a Maven project with models
- **WHEN** running `mvn pipeline:compare -Djson`
- **THEN** comparison results shall be output as JSON
- **AND** JSON shall be written to console and/or file

#### Scenario: Compare with external models directory
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:compare -Dbasedir=/path/to/models`
- **THEN** models from the specified directory shall be used
- **AND** models shall be auto-discovered

### Requirement: Benchmark Goal Parameters
The benchmark goal SHALL support parameters for test mode and model sizes.

#### Scenario: Benchmark with synthetic models
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:benchmark -Dmode=synthetic`
- **THEN** synthetic models shall be generated and benchmarked

#### Scenario: Benchmark with real models
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:benchmark -Dmode=real -Dbasedir=/path/to/models`
- **THEN** real models from the specified directory shall be benchmarked

#### Scenario: Benchmark with custom sizes
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:benchmark -Dsizes=10,100,500,1000`
- **THEN** synthetic models of specified sizes shall be generated

#### Scenario: Benchmark with iterations
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:benchmark -Diterations=5`
- **THEN** each benchmark shall run 5 iterations
- **AND** median values shall be reported

#### Scenario: Benchmark with memory profiling
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:benchmark -Dmemory-profiling`
- **THEN** memory usage shall be profiled and reported

#### Scenario: Benchmark with HTML report
- **GIVEN** a Maven project
- **WHEN** running `mvn pipeline:benchmark -Dhtml=report.html`
- **THEN** an HTML report shall be generated
- **AND** the report shall include charts and tables

### Requirement: Plugin Lifecycle Integration
The plugin SHALL support integration with Maven build lifecycle.

#### Scenario: Bind to compile phase
- **GIVEN** a POM with plugin execution bound to compile phase
- **WHEN** running `mvn compile`
- **THEN** the plugin goal shall execute during compile phase

#### Scenario: Bind to test phase
- **GIVEN** a POM with plugin execution bound to test phase
- **WHEN** running `mvn test`
- **THEN** the plugin goal shall execute during test phase

#### Scenario: Skip with Maven property
- **GIVEN** a Maven project with `pipeline.skip` property set to true
- **WHEN** running plugin goal
- **THEN** the plugin shall be skipped
- **AND** a message shall be logged indicating skip

### Requirement: Multi-Module Project Support
The plugin SHALL support execution in multi-module Maven projects.

#### Scenario: Execute in parent module
- **GIVEN** a multi-module Maven project
- **WHEN** running plugin from parent directory
- **THEN** the plugin shall execute for all child modules

#### Scenario: Execute in single child module
- **GIVEN** a multi-module Maven project
- **WHEN** running `mvn pipeline:execute` from child module directory
- **THEN** the plugin shall execute only for that child module

#### Scenario: Skip module with property
- **GIVEN** a multi-module Maven project
- **AND** one child module has `pipeline.skip=true`
- **WHEN** running plugin from parent directory
- **THEN** the plugin shall skip that child module
- **AND** shall execute for other child modules

### Requirement: Plugin Help and Documentation
The plugin SHALL provide help and documentation for goals and parameters.

#### Scenario: Display plugin help
- **GIVEN** a Maven project with plugin installed
- **WHEN** running `mvn pipeline:help -Ddetail=true`
- **THEN** all goals shall be listed with descriptions
- **AND** all parameters shall be listed with descriptions

#### Scenario: Display goal-specific help
- **GIVEN** a Maven project with plugin installed
- **WHEN** running `mvn pipeline:help -Dgoal=execute -Ddetail=true`
- **THEN** parameters for execute goal shall be listed
- **AND** default values shall be shown

#### Scenario: Display version
- **GIVEN** a Maven project with plugin installed
- **WHEN** running `mvn pipeline:help -Dgoal=execute -Ddetail=false`
- **THEN** plugin version shall be displayed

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

