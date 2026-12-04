# pipeline-generator-config Specification

## Purpose
TBD - created by archiving change yaml-pipeline-generators. Update Purpose after archive.
## Requirements
### Requirement: Generator configuration keys
A `generators:` entry SHALL support `name`, `engine` (`psm` | `esm` | `ui`), `type`, `uris`, `after`,
`targetDirectory`, `classpath`, `templateParameters`, `actors`, `applications`, `helpers`, `contextAccessor`,
`scanDependencies`, `scanPackages`, `validateChecksum`, `variablePrecedence`, `parameterFiles` and `enabled` as
top-level keys. Keys under the entry's `config:` map SHALL be used when the top-level key is absent.

#### Scenario: rackinspect UI execution expressed in YAML
- **WHEN** an entry has `engine: ui`, `type: ui-react`, two `uris`, `applications: [<actor>]` and seven
  `templateParameters`
- **THEN** the loaded configuration carries all of them unchanged and in order

#### Scenario: config map fallback
- **WHEN** `uris` is given only under `config:`
- **THEN** it is used

### Requirement: Template variables follow the legacy precedence
Template variables SHALL be merged from the sources listed in `variablePrecedence` (default
`projectProperties,templateVariables,propertiesFiles,environmentVariables` — the effective legacy behaviour), a
later source overriding an earlier one, with keys normalized the same way as the legacy generator plugins. A listed
parameter file that does not exist SHALL fail the generator.

#### Scenario: Template parameter overrides project property
- **WHEN** the Maven project defines `apiPrefix=a` and the generator sets `templateParameters.apiPrefix: b`
- **THEN** templates see `apiPrefix` = `b`

#### Scenario: System properties only when listed
- **WHEN** `-DapiPrefix=c` is set and `variablePrecedence` is the default
- **THEN** templates see `apiPrefix` = `b`

### Requirement: Invalid generator entries are rejected before the run
`validate` and `execute` SHALL report an error and not run any stage when an entry has an unknown `engine`, no
`type`, no `uris`, a `discriminator`, an unknown `after` or one earlier than the stage that produces the engine's
model, a duplicate `name`, or the same `targetDirectory` as another enabled generator.

#### Scenario: Legacy template-only entry
- **WHEN** an entry has only `template: judo-psm-generator-sdk-core` and `engine: sdk`
- **THEN** validation fails naming the entry and asking for `engine`, `type` and `uris`

#### Scenario: Too early after
- **WHEN** an entry has `engine: psm` and `after: load`
- **THEN** validation fails naming the entry and the earliest allowed stage

#### Scenario: Shared target directory
- **WHEN** two enabled entries resolve to the same `targetDirectory`
- **THEN** validation fails naming both entries

