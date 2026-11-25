# Pipeline Configuration Specification

## Purpose

Defines the `pipeline.yaml` format, its sections (engine, stages, generators, validation, metrics), property expansion, validation and inheritance.

## Requirements

### Requirement: YAML Configuration File Format
The system SHALL load pipeline configuration from a YAML file named `pipeline.yaml`.

#### Scenario: Load valid pipeline configuration
- **GIVEN** a valid `pipeline.yaml` file exists
- **WHEN** loading the configuration
- **THEN** all configuration sections shall be parsed successfully
- **AND** a PipelineConfig object shall be created

#### Scenario: Missing pipeline configuration file
- **GIVEN** no `pipeline.yaml` file exists
- **WHEN** loading the configuration
- **THEN** default configuration shall be used
- **AND** a warning shall be logged indicating default values are used

#### Scenario: Invalid YAML syntax
- **GIVEN** a `pipeline.yaml` file with invalid YAML syntax
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the exception shall include the line number of the syntax error
- **AND** the exception shall include a description of the syntax error

#### Scenario: Empty pipeline configuration
- **GIVEN** an empty `pipeline.yaml` file
- **WHEN** loading the configuration
- **THEN** default configuration shall be used
- **AND** no exception shall be thrown

### Requirement: Pipeline Section Configuration
The `pipeline` section SHALL define engine selection, parallel execution, and stage definitions.

#### Scenario: Configure ZETA engine
- **GIVEN** a `pipeline.yaml` with `engine: ZETA`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getEngine() shall return TransformationEngine.ZETA

#### Scenario: Configure ETL engine
- **GIVEN** a `pipeline.yaml` with `engine: ETL`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getEngine() shall return TransformationEngine.ETL

#### Scenario: Configure unknown engine
- **GIVEN** a `pipeline.yaml` with `engine: UNKNOWN`
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall list valid engine values (ETL, ZETA)

#### Scenario: Enable parallel execution
- **GIVEN** a `pipeline.yaml` with `parallel: true`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.isParallel() shall return true

#### Scenario: Disable parallel execution
- **GIVEN** a `pipeline.yaml` with `parallel: false`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.isParallel() shall return false

#### Scenario: Missing parallel configuration
- **GIVEN** a `pipeline.yaml` without `parallel` field
- **WHEN** loading the configuration
- **THEN** PipelineConfig.isParallel() shall return the default value (true)

### Requirement: Stage Configuration
The `stages` section SHALL define transformation stages with enabled status, engine selection, and stage-specific parameters.

#### Scenario: Configure enabled stage
- **GIVEN** a `pipeline.yaml` with stage `esm2psm` and `enabled: true`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getStage("esm2psm").isEnabled() shall return true

#### Scenario: Configure disabled stage
- **GIVEN** a `pipeline.yaml` with stage `esm2psm` and `enabled: false`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getStage("esm2psm").isEnabled() shall return false

#### Scenario: Stage inherits engine from pipeline
- **GIVEN** a `pipeline.yaml` with `engine: ZETA` and stage without explicit engine
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getStage("esm2psm").getEngine() shall return ZETA

#### Scenario: Stage overrides pipeline engine
- **GIVEN** a `pipeline.yaml` with `engine: ZETA` and stage with `engine: ETL`
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getStage("esm2psm").getEngine() shall return ETL

#### Scenario: Configure stage with dialects
- **GIVEN** a `pipeline.yaml` with stage `asm2rdbms` and dialects configured
- **WHEN** loading the configuration
- **THEN** PipelineConfig.getStage("asm2rdbms").getDialects() shall return configured dialects
- **AND** each dialect shall have its own enabled status

#### Scenario: Invalid stage name
- **GIVEN** a `pipeline.yaml` with invalid stage name
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall list valid stage names

### Requirement: Generator Configuration
The `generators` section SHALL define code generators with engine, template, discriminator, and target directory.

#### Scenario: Configure generator with discriminator
- **GIVEN** a `pipeline.yaml` with generator configured
- **AND** discriminator expression is provided
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getDiscriminator() shall return the expression
- **AND** GeneratorConfig.getEngine() shall return the configured engine

#### Scenario: Configure generator without discriminator
- **GIVEN** a `pipeline.yaml` with generator configured
- **AND** no discriminator is provided
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getDiscriminator() shall return null
- **AND** all elements shall be included in generation

#### Scenario: Configure generator with target directory
- **GIVEN** a `pipeline.yaml` with generator and `targetDirectory` specified
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getTargetDirectory() shall return the specified path
- **AND** the path shall support property expansion (e.g., `${project.basedir}`)

#### Scenario: Configure generator with template
- **GIVEN** a `pipeline.yaml` with generator and `template` specified
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getTemplate() shall return the template name

#### Scenario: Configure generator with additional config
- **GIVEN** a `pipeline.yaml` with generator and `config` section with custom values
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getConfig() shall return the custom configuration map

### Requirement: Validation Configuration
The `validation` section SHALL define validation framework and enabled status.

#### Scenario: Enable Zeta validation
- **GIVEN** a `pipeline.yaml` with `validation.framework: zeta`
- **WHEN** loading the configuration
- **THEN** ValidationConfig.getFramework() shall return "zeta"

#### Scenario: Enable EVL validation
- **GIVEN** a `pipeline.yaml` with `validation.framework: evl`
- **WHEN** loading the configuration
- **THEN** ValidationConfig.getFramework() shall return "evl"

#### Scenario: Disable validation
- **GIVEN** a `pipeline.yaml` with `validation.enabled: false`
- **WHEN** loading the configuration
- **THEN** ValidationConfig.isEnabled() shall return false

#### Scenario: Invalid validation framework
- **GIVEN** a `pipeline.yaml` with `validation.framework: invalid`
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall list valid framework values (zeta, evl)

### Requirement: Metrics Configuration
The `metrics` section SHALL define metrics collection enabled status and output location.

#### Scenario: Enable metrics with output file
- **GIVEN** a `pipeline.yaml` with `metrics.enabled: true` and `output` specified
- **WHEN** loading the configuration
- **THEN** MetricsConfig.isEnabled() shall return true
- **AND** MetricsConfig.getOutput() shall return the specified path

#### Scenario: Disable metrics
- **GIVEN** a `pipeline.yaml` with `metrics.enabled: false`
- **WHEN** loading the configuration
- **THEN** MetricsConfig.isEnabled() shall return false

#### Scenario: Metrics output without explicit path
- **GIVEN** a `pipeline.yaml` with `metrics.enabled: true` and no `output` specified
- **WHEN** loading the configuration
- **THEN** MetricsConfig.getOutput() shall return the default path

### Requirement: Property Expansion
The configuration SHALL support property expansion using `${property.name}` syntax.

#### Scenario: Expand Maven project properties
- **GIVEN** a `pipeline.yaml` with `${project.basedir}` reference
- **WHEN** loading the configuration in Maven context
- **THEN** the property shall be expanded to the actual project base directory
- **AND** the expanded value shall be available in PipelineConfig

#### Scenario: Expand custom properties
- **GIVEN** a `pipeline.yaml` with `${custom.property}` reference
- **AND** the custom property is provided via system properties or properties file
- **WHEN** loading the configuration
- **THEN** the property shall be expanded to the provided value

#### Scenario: Undefined property reference
- **GIVEN** a `pipeline.yaml` with `${undefined.property}` reference
- **AND** the property is not defined
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall indicate the undefined property

#### Scenario: Nested property expansion
- **GIVEN** a `pipeline.yaml` with `${${nested.property}}` reference
- **WHEN** loading the configuration
- **THEN** properties shall be expanded recursively
- **AND** the final expanded value shall be used

### Requirement: Configuration Validation
The system SHALL validate configuration semantics after loading.

#### Scenario: Validate stage dependencies
- **GIVEN** a `pipeline.yaml` with stages configured
- **WHEN** loading the configuration
- **THEN** stage dependencies shall be validated
- **AND** circular dependencies shall result in ConfigException

#### Scenario: Validate dialect configuration
- **GIVEN** a `pipeline.yaml` with `asm2rdbms` stage enabled
- **AND** no dialects configured
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall indicate that at least one dialect is required

#### Scenario: Validate generator template exists
- **GIVEN** a `pipeline.yaml` with generator configuration
- **AND** the specified template does not exist
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall indicate the template was not found

#### Scenario: Validate discriminator expression syntax
- **GIVEN** a `pipeline.yaml` with discriminator expression
- **AND** the expression has invalid SpEL syntax
- **WHEN** loading the configuration
- **THEN** a ConfigException shall be thrown
- **AND** the error message shall indicate the syntax error

### Requirement: Configuration Inheritance
The system SHALL support configuration inheritance and overrides.

#### Scenario: Stage inherits pipeline parallel setting
- **GIVEN** a `pipeline.yaml` with `parallel: true`
- **AND** a stage without explicit `parallel` setting
- **WHEN** loading the configuration
- **THEN** StageConfig.isParallel() shall return true (inherited from pipeline)

#### Scenario: Stage overrides pipeline parallel setting
- **GIVEN** a `pipeline.yaml` with `parallel: true`
- **AND** a stage with `parallel: false`
- **WHEN** loading the configuration
- **THEN** StageConfig.isParallel() shall return false (override)

#### Scenario: Generator uses default values
- **GIVEN** a `pipeline.yaml` with minimal generator configuration (only name and template)
- **WHEN** loading the configuration
- **THEN** default values shall be applied for optional fields
- **AND** the generator shall be executable with defaults
