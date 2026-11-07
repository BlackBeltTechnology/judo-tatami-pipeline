## ADDED Requirements

### Requirement: Full ESM pipeline produces all model artifacts
The test module SHALL run the full ESM transformation pipeline using Northwind ESM and verify all model artifacts are produced.

#### Scenario: All model files generated
- **WHEN** `mvn compile -Pintegration-test` runs on the test module
- **THEN** the following files exist in `target/generated-resources/model/`:
  - `northwind-psm.model`, `northwind-asm.model`, `northwind-measure.model`
  - `northwind-expression.model`, `northwind-script.model`, `northwind-keycloak.model`
  - `northwind-rdbms_hsqldb.model`, `northwind-rdbms_postgresql.model`
  - `northwind-liquibase_hsqldb.changelog.xml`, `northwind-liquibase_postgresql.changelog.xml`
  - `northwind-script2operation.jar`

### Requirement: Pipeline uses new plugin goal
The test module SHALL use `judo-pipeline-maven-plugin:execute` goal with `pipeline.yaml`.

#### Scenario: New plugin goal invoked
- **WHEN** the test module builds
- **THEN** the `pipeline:execute` goal runs with ESM model and pipeline.yaml config

### Requirement: PSM generators produce SDK and REST sources as parallel Work
The test module SHALL configure PSM generators in `pipeline.yaml` that run as `GeneratorWork` instances inside the workflow, parallel with `psm2asm`.

#### Scenario: SDK sources generated in parallel with psm2asm
- **WHEN** `pipeline.yaml` has a PSM SDK generator with `after: esm2psm`
- **THEN** SDK Java source files are generated under `target/generated-sources/sdk/`
- **AND** generation runs in the same parallel phase as `psm2asm`

#### Scenario: REST sources generated
- **WHEN** `pipeline.yaml` has a PSM REST generator with `after: esm2psm`
- **THEN** REST API source files are generated under `target/generated-sources/rest/`

### Requirement: ESM fullstack template produces project skeleton
The test module SHALL configure the ESM fullstack project template generator to produce an application structure.

#### Scenario: Project skeleton generated
- **WHEN** `pipeline.yaml` has an ESM fullstack generator
- **THEN** the project structure is generated under `target/generated-project/`
- **AND** key directories exist: `sdk/`, `rest/`, `internal/`, `app/`, `model/`

### Requirement: Test module gated behind Maven profile
The test module SHALL only build when the `integration-test` profile is active.

#### Scenario: Default build skips test
- **WHEN** `mvn install` runs without `-Pintegration-test`
- **THEN** the test module is not built

#### Scenario: Integration profile activates test
- **WHEN** `mvn install -Pintegration-test` runs
- **THEN** the test module builds and exercises the full pipeline
