## ADDED Requirements

### Requirement: Query Model Stage Mapping
`ConfigTranslator.toPipelineParameters` SHALL map the `ASM2QUERY` stage to `ignoreAsm2Query` with the same rule as every other stage: an absent or disabled stage sets `ignoreAsm2Query` to `true`, an enabled stage sets it to `false`.

#### Scenario: Stage listed and enabled
- **GIVEN** a `PipelineConfig` that lists `PSM2ASM`, `PSM2MEASURE`, `ASM2EXPRESSION` and `ASM2QUERY`, all enabled
- **WHEN** the config is translated
- **THEN** `ignoreAsm2Query` SHALL be `false`
- **AND** `ignoreAsm2Expression` SHALL be `false`

#### Scenario: Stage omitted
- **GIVEN** a `PipelineConfig` without the `ASM2QUERY` stage
- **WHEN** the config is translated
- **THEN** `ignoreAsm2Query` SHALL be `true`

#### Scenario: Stage disabled
- **GIVEN** a `PipelineConfig` with `ASM2QUERY` and `enabled: false`
- **WHEN** the config is translated
- **THEN** `ignoreAsm2Query` SHALL be `true`

#### Scenario: Query stage without the expression stage
- **GIVEN** a `PipelineConfig` that lists `ASM2QUERY` but not `ASM2EXPRESSION`
- **WHEN** the config is translated
- **THEN** `ignoreAsm2Query` SHALL be `false` and `ignoreAsm2Expression` SHALL be `true`
- **AND** the translation SHALL NOT fail; the workflow skips the stage

### Requirement: Stage Names Accepted by the Loader
`YamlConfigLoader` SHALL accept exactly the stages `ConfigTranslator` maps plus `asm2query`, case-insensitively. It SHALL throw `ConfigException` "not supported by this workflow" for `jsl2psm` and `jsl2ui`, and one naming the stage for an unknown name. It SHALL read each stage's settings under its original key. The "Valid stages" message of `PipelineAggregatorImpl` SHALL list the same set.

#### Scenario: Every mapped stage name is accepted
- **GIVEN** a map-form YAML whose `stages` contain every stage `ConfigTranslator` maps (`esm2psm`, `psm2asm`, `psm2measure`, `asm2expression`, `asm2keycloak`, `asm2script`, `asm2rdbms`, `rdbms2liquibase`, `script2operation`, `esm2ui`), in lower case
- **WHEN** `YamlConfigLoader` loads it
- **THEN** the load SHALL succeed
- **AND** `PipelineConfig.getStage(name)` SHALL return a stage for each name

#### Scenario: Query stage name
- **GIVEN** a map-form YAML with the stage `asm2query`
- **WHEN** `YamlConfigLoader` loads it
- **THEN** the load SHALL succeed
- **AND** the stage SHALL be `PipelineStage.ASM2QUERY`

#### Scenario: Unsupported JSL stage
- **GIVEN** a map-form YAML with the stage `jsl2psm` (or `jsl2ui`)
- **WHEN** `YamlConfigLoader` loads it
- **THEN** a `ConfigException` SHALL be thrown
- **AND** the message SHALL say the stage is "not supported by this workflow"

#### Scenario: Unknown stage name
- **GIVEN** a map-form YAML with a stage name that is none of the accepted stages
- **WHEN** `YamlConfigLoader` loads it
- **THEN** a `ConfigException` SHALL be thrown
- **AND** the message SHALL name the stage

#### Scenario: Upper-case stage key keeps its settings
- **GIVEN** a map-form YAML with the key `ASM2RDBMS`, `enabled: false` and a `dialects` entry `hsqldb`
- **WHEN** `YamlConfigLoader` loads it
- **THEN** the stage SHALL have `enabled` `false`
- **AND** its dialects SHALL contain `hsqldb`

#### Scenario: Aggregator message lists the same stages
- **WHEN** `PipelineAggregatorImpl` rejects an unknown stage name
- **THEN** the "Valid stages" message SHALL list the same accepted set as `YamlConfigLoader`

### Requirement: Example Configuration Is Bootable
All six `judo-pipeline-examples/configs/*.yaml` SHALL be in the loader's map form and each SHALL load. `pipeline-full.yaml` SHALL list every stage the runtime file contract needs (`esm2psm`, `psm2asm`, `psm2measure`, `asm2expression`, `asm2rdbms`, `rdbms2liquibase`), the existing keycloak and script stages, and `asm2query`, all enabled, so that the Zeta output boots with the Guice `JudoModelLoader` from the persisted query model.

#### Scenario: Every example configuration loads
- **GIVEN** each of the six `judo-pipeline-examples/configs/*.yaml`
- **WHEN** `YamlConfigLoader` loads it
- **THEN** the load SHALL succeed

#### Scenario: Full example configuration
- **GIVEN** `pipeline-full.yaml`
- **WHEN** `YamlConfigLoader` loads it
- **THEN** it SHALL list `asm2expression` and `asm2query`, both enabled
- **AND** it SHALL list every stage of the runtime file contract

#### Scenario: Zeta output boots
- **GIVEN** the Zeta pipeline run on the Northwind ESM model with `pipeline-full.yaml`
- **WHEN** the output directory is loaded with Guice `JudoModelLoader.loadFromDirectory` with `loadKeycloak=false` and `<name>-query.model` is restored with `QueryModelPersistence`
- **THEN** the loader SHALL succeed
- **AND** the query file SHALL be present with 0 unresolved references
- **AND** `loadKeycloak=false` SHALL be used because the loader's Keycloak branch reads the Liquibase file, an existing bug out of scope

#### Scenario: Configuration without the query stage
- **GIVEN** a map-form YAML like `pipeline-full.yaml` without `asm2query`
- **WHEN** the pipeline runs and the models are saved
- **THEN** no `*-query.model` file SHALL be in the output
