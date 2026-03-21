## ADDED Requirements

### Requirement: README identifies the project correctly
The root `README.md` SHALL identify the project as "judo-tatami-pipeline" (not "judo-tatami") and SHALL display the correct CI badge URL for this repository.

#### Scenario: Project name displayed
- **WHEN** a user opens README.md
- **THEN** the title is "judo-tatami-pipeline" and the badge links to this project's CI workflow

### Requirement: README lists all modules
The README SHALL list all Maven modules in the project grouped by category (new pipeline modules vs legacy workflow modules), with a one-line description for each.

#### Scenario: Module table present
- **WHEN** a user reads the module structure section
- **THEN** they see all 11 modules (8 new + 3 legacy) with descriptions

### Requirement: README lists all 12 pipeline stages
The README SHALL list all 12 pipeline stages with their input/output model types.

#### Scenario: Stage table present
- **WHEN** a user reads the pipeline stages section
- **THEN** they see a table with all 12 stages: ESM2PSM, JSL2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2UI

### Requirement: README documents transformation engines
The README SHALL list the three transformation engines: ETL, ZETA, and JAVA, with a brief description of each.

#### Scenario: Engine section present
- **WHEN** a user reads the transformation engines section
- **THEN** they see ETL, ZETA, and JAVA with descriptions (not "EPSILON" or "DUAL")

### Requirement: README includes quick start
The README SHALL include a minimal quick start showing a `pipeline.yaml` snippet and Maven plugin configuration.

#### Scenario: Quick start present
- **WHEN** a user reads the quick start section
- **THEN** they see a working pipeline.yaml example and a pom.xml plugin configuration snippet

### Requirement: README links to detailed documentation
The README SHALL link to all docs in the `docs/` directory: user guide, API reference, comparison guide, benchmark guide, migration guide, pipeline YAML reference, architecture, contributing, and debugging guide.

#### Scenario: Documentation index present
- **WHEN** a user reads the documentation section
- **THEN** they see links to all 9 docs files with brief descriptions

### Requirement: README includes build instructions
The README SHALL include build instructions (mvn install, with and without tests).

#### Scenario: Build section present
- **WHEN** a user reads the building section
- **THEN** they see commands for building with and without tests

### Requirement: Stale .adoc files are removed
The root `README.adoc`, `CONTRIBUTING.adoc`, `judo-tatami-workflow-pipeline-maven-plugin/README.adoc`, and the entire `judo-tatami-workflow-pipeline-maven-plugin-docs/` directory SHALL be deleted.

#### Scenario: No stale .adoc files remain
- **WHEN** the change is applied
- **THEN** `README.adoc`, `CONTRIBUTING.adoc`, `judo-tatami-workflow-pipeline-maven-plugin/README.adoc` do not exist and `judo-tatami-workflow-pipeline-maven-plugin-docs/` directory does not exist

### Requirement: Legacy plugin README points to new docs
The `judo-tatami-workflow-pipeline-maven-plugin/README.md` SHALL clearly state this is the legacy plugin and link to `docs/migration-guide.md` and `docs/user-guide.md`.

#### Scenario: Legacy plugin README updated
- **WHEN** a user opens `judo-tatami-workflow-pipeline-maven-plugin/README.md`
- **THEN** they see it labeled as "Legacy" and are directed to the new unified plugin documentation

### Requirement: Transformation docs use correct engine naming
Files in `docs/transformation/` SHALL use "ETL" (not "EPSILON") and "ZETA" (not "DUAL") when referring to transformation engines, and SHALL reference `judo-pipeline-maven-plugin` (not `judo-tatami-workflow-maven-plugin`).

#### Scenario: Engine naming corrected
- **WHEN** a user reads any file in `docs/transformation/`
- **THEN** they see "ETL" and "ZETA" as engine names and `judo-pipeline-maven-plugin` as the plugin name
