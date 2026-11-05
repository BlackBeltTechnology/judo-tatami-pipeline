## ADDED Requirements

### Requirement: Generators defined dynamically in pipeline.yaml
Generators SHALL be fully defined in `pipeline.yaml` with `engine`, `type`, `after`, `uris`, `targetDirectory`, and `templateParameters` fields. No hardcoded template names in the workflow code.

#### Scenario: PSM SDK generator from YAML
- **WHEN** pipeline.yaml contains:
  ```yaml
  generators:
    - name: sdk-generation
      engine: psm
      type: psm-sdk-core
      after: esm2psm
      targetDirectory: target/generated-sources/sdk
      uris:
        - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:1.0.0"
      templateParameters:
        apiPrefix: com.example.api
  ```
- **THEN** a `GeneratorWork` is created with these parameters
- **AND** it executes `PsmGenerator` with the specified template URIs and parameters

#### Scenario: Multiple generators of same engine type
- **WHEN** pipeline.yaml defines two `engine: psm` generators (sdk and rest) with different URIs
- **THEN** two separate `GeneratorWork` instances are created
- **AND** both run in the same parallel phase

#### Scenario: No generators configured
- **WHEN** pipeline.yaml has no `generators` section
- **THEN** no `GeneratorWork` instances are created
- **AND** the pipeline runs transformations only

### Requirement: Generator config fields parsed from YAML
`YamlConfigLoader` SHALL parse generator entries with fields: `name`, `engine`, `type`, `after`, `uris` (list), `targetDirectory`, `templateParameters` (map).

#### Scenario: All fields parsed
- **WHEN** a generator entry has all fields populated
- **THEN** `GeneratorConfig` contains all values correctly typed

#### Scenario: Optional fields defaulted
- **WHEN** `name` is omitted
- **THEN** it defaults to `engine + "-" + type` (e.g., "psm-psm-sdk-core")
- **WHEN** `after` is omitted
- **THEN** it defaults to null (earliest phase)
- **WHEN** `templateParameters` is omitted
- **THEN** it defaults to empty map
