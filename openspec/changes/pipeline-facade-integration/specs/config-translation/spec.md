## ADDED Requirements

### Requirement: Stage enabled/disabled maps to ignore flags
`ConfigTranslator.toPipelineParameters()` SHALL map each `StageConfig.enabled == false` to the corresponding `PipelineParameters.ignore*` flag set to `true`. Stages not present in the config SHALL be treated as disabled (ignored).

#### Scenario: All stages enabled
- **WHEN** PipelineConfig has stages ESM2PSM, PSM2ASM, ASM2RDBMS all with `enabled: true`
- **THEN** PipelineParameters has `ignoreEsm2Psm=false`, `ignorePsm2Asm=false`, `ignoreAsm2Rdbms=false`

#### Scenario: Stage disabled
- **WHEN** PipelineConfig has stage PSM2ASM with `enabled: false`
- **THEN** PipelineParameters has `ignorePsm2Asm=true`

#### Scenario: Stage absent from config
- **WHEN** PipelineConfig has no ASM2KEYCLOAK stage entry
- **THEN** PipelineParameters has `ignoreAsm2Keycloak=true`

### Requirement: Dialect list extracted from ASM2RDBMS stage
`ConfigTranslator` SHALL extract enabled dialect names from the ASM2RDBMS stage's `DialectConfig` list and set them as `PipelineParameters.dialectList`.

#### Scenario: Multiple dialects enabled
- **WHEN** ASM2RDBMS stage has dialects `[{name: hsqldb, enabled: true}, {name: postgresql, enabled: true}, {name: oracle, enabled: false}]`
- **THEN** PipelineParameters has `dialectList = [hsqldb, postgresql]`

#### Scenario: No dialects configured
- **WHEN** ASM2RDBMS stage has no dialect entries
- **THEN** PipelineParameters has `dialectList = [hsqldb]` (default)

#### Scenario: ASM2RDBMS stage disabled
- **WHEN** ASM2RDBMS stage has `enabled: false`
- **THEN** PipelineParameters has `ignoreAsm2Rdbms=true` and `dialectList` is empty or default

### Requirement: Parallel and execution settings mapped
`ConfigTranslator` SHALL map `PipelineConfig.parallel` to `PipelineParameters.runInParallel`, `validation.enabled` to `validateModels`, and `metrics.enabled` to `enableMetrics`.

#### Scenario: Parallel enabled with validation
- **WHEN** PipelineConfig has `parallel=true` and `validation.enabled=true`
- **THEN** PipelineParameters has `runInParallel=true` and `validateModels=true`

#### Scenario: Defaults when validation/metrics not specified
- **WHEN** PipelineConfig has no `validation` or `metrics` section
- **THEN** PipelineParameters has `validateModels=false` and `enableMetrics=true`

### Requirement: Properties mapped to typed parameters
`ConfigTranslator` SHALL extract known property keys from `PipelineConfig.properties` and map them to typed `PipelineParameters` fields (e.g., `stringMaxLength`, `rdbmsTablePrefix`, `rdbmsNameSize`). Unknown properties SHALL be ignored.

#### Scenario: RDBMS properties set
- **WHEN** PipelineConfig has `properties: {rdbmsTablePrefix: "TBL_", rdbmsNameSize: "100"}`
- **THEN** PipelineParameters has `rdbmsTablePrefix="TBL_"` and `rdbmsNameSize=100`

#### Scenario: String max length set
- **WHEN** PipelineConfig has `properties: {stringMaxLength: "1024"}`
- **THEN** PipelineParameters has `stringMaxLength=1024`

#### Scenario: No properties specified
- **WHEN** PipelineConfig has empty or null `properties`
- **THEN** PipelineParameters uses all default values

### Requirement: ESM2PSM generation options mapped
`ConfigTranslator` SHALL extract ESM2PSM-specific generation flags from `PipelineConfig.properties` (e.g., `generateActors`, `generateOperations`, `generateBehaviours`) and map them to the corresponding `PipelineParameters` boolean fields.

#### Scenario: Generation flags disabled
- **WHEN** PipelineConfig has `properties: {generateActors: "false", generateOperations: "false"}`
- **THEN** PipelineParameters has `generateActors=false` and `generateOperations=false`

#### Scenario: Generation flags not specified
- **WHEN** PipelineConfig has no generation flag properties
- **THEN** PipelineParameters uses default values (all `true`)
