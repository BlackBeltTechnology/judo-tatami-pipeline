## MODIFIED Requirements

### Requirement: Generator Configuration
The `generators` section SHALL define code generators with `engine` (`psm` | `esm` | `ui`), `type`, an ordered list of
template `uris` and a `targetDirectory`; it MAY define `name`, `after`, `classpath`, `templateParameters`, `actors`,
`applications`, `helpers`, `contextAccessor`, `scanDependencies`, `scanPackages`, `validateChecksum`,
`variablePrecedence`, `parameterFiles` and `enabled`. Keys under the entry's `config:` map SHALL be used when the
top-level key is absent. The legacy `template` and `discriminator` keys are no longer a way to select templates or
elements.

#### Scenario: Configure generator with discriminator
- **GIVEN** a `pipeline.yaml` with a generator that has a `discriminator` expression
- **WHEN** loading the configuration
- **THEN** the loader shall still read the value
- **AND** validation shall reject it with a message to use `actors` / `applications`

#### Scenario: Configure generator without discriminator
- **GIVEN** a `pipeline.yaml` with a generator and neither `actors` nor `applications`
- **WHEN** loading the configuration
- **THEN** all actors or applications of the model shall be included in generation

#### Scenario: Configure generator with layered uris
- **GIVEN** a `pipeline.yaml` with a generator `engine: ui`, `type: ui-react` and two `uris`
- **WHEN** loading the configuration
- **THEN** `GeneratorConfig` shall carry both `uris` unchanged and in order
- **AND** a template of a later URI shall override the same template of an earlier one when generating

#### Scenario: Configure generator with actors or applications
- **GIVEN** a `pipeline.yaml` with a generator and `applications: [Admin]`
- **WHEN** loading the configuration
- **THEN** `GeneratorConfig.getApplications()` shall return `[Admin]`

#### Scenario: Configure generator with target directory
- **GIVEN** a `pipeline.yaml` with generator and `targetDirectory` specified
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getTargetDirectory() shall return the specified path
- **AND** the path shall support property expansion (e.g., `${project.basedir}`)
- **AND** a relative path shall be resolved against the module base directory when the generator runs

#### Scenario: Configure generator with template
- **GIVEN** a `pipeline.yaml` with a generator that has only the legacy `template` key
- **WHEN** validating the configuration
- **THEN** an error shall ask to set `engine`, `type` and `uris`

#### Scenario: Configure generator with template parameters
- **GIVEN** a `pipeline.yaml` with generator and `templateParameters`
- **WHEN** loading the configuration
- **THEN** the parameters shall be carried unchanged and in order

#### Scenario: Configure generator with additional config
- **GIVEN** a `pipeline.yaml` with generator and `config` section with custom values (for example `uris`)
- **AND** no top-level key of the same name
- **WHEN** loading the configuration
- **THEN** GeneratorConfig.getConfig() shall return the custom configuration map
- **AND** the `config` value shall be used for the missing top-level key

#### Scenario: Default generator name
- **GIVEN** a generator without `name`
- **WHEN** translating the configuration
- **THEN** the name shall be `<engine>-<type>`
- **AND** a second and third entry with the same default shall get `-2` and `-3`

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
- **GIVEN** a `pipeline.yaml` with a generator whose `uris` entry cannot be resolved (unknown artifact, missing directory)
- **WHEN** the generator runs
- **THEN** the generator shall be FAILED
- **AND** the error message shall name the URI

#### Scenario: Validate discriminator expression syntax
- **GIVEN** a `pipeline.yaml` with a generator that has a `discriminator`
- **WHEN** validating the configuration
- **THEN** an error naming the generator shall be reported
- **AND** the message shall say to use `actors` / `applications`; no expression is evaluated

#### Scenario: Validate generator entry
- **GIVEN** a `pipeline.yaml` with a generator that has an unknown `engine`, no `type`, no `uris`, an unknown `after`,
  a duplicate `name`, or the same `targetDirectory` as another enabled generator
- **WHEN** validating the configuration (`validate`, `execute`, `generate`)
- **THEN** an error naming the entry shall be reported before any stage runs

#### Scenario: Validate generator after against the produced model
- **GIVEN** a generator with `engine: psm` and `after: load`
- **WHEN** validating the configuration
- **THEN** the error shall name the generator and the earliest allowed stage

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
- **GIVEN** a `pipeline.yaml` with minimal generator configuration (`engine`, `type`, `uris`, `targetDirectory`)
- **WHEN** loading the configuration
- **THEN** default values shall be applied for optional fields (`after` by engine, `scanDependencies` and
  `validateChecksum` true, `enabled` true, the default variable precedence)
- **AND** the generator shall be executable with defaults
