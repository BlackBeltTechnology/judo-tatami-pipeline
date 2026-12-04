# pipeline-generator-execution Specification

## Purpose
TBD - created by archiving change yaml-pipeline-generators. Update Purpose after archive.
## Requirements
### Requirement: Generators run inside the pipeline workflow
For every enabled entry of `generators:` the pipeline workflow SHALL run one generator Work that renders the
configured templates with the PSM, ESM or UI generator engine on the model held in the `TransformationContext`,
without reading any model file.

#### Scenario: PSM generator on the in-memory PSM model
- **WHEN** `judo-pipeline:execute` runs on an ESM with esm2psm enabled and a generator `engine: psm`,
  `type: psm-sdk-core`, `uris` of the sdk-core templates
- **THEN** the SDK sources are written to the generator's `targetDirectory`
- **AND** no `*-psm.model` file is read during the run

#### Scenario: UI generator on the in-memory UI model
- **WHEN** esm2ui is enabled and a generator `engine: ui` with `applications` naming one application is configured
- **THEN** sources are generated for that application only

#### Scenario: ESM generator
- **WHEN** a generator `engine: esm` is configured
- **THEN** it renders its templates on the loaded ESM model

### Requirement: Layered template URIs
A generator SHALL accept an ordered list of template URIs. A template present in a later URI SHALL override the
same template from an earlier URI; templates missing from later URIs SHALL come from earlier ones.

#### Scenario: Base template plus project override
- **WHEN** `uris` is `[mvn:…judo-ui-react:<v>, ui-overrides]` and `ui-overrides` contains one template of the base
- **THEN** the overridden file is rendered from `ui-overrides` and every other file from the base jar

### Requirement: Generators are scheduled after their dependency stage
A generator SHALL start in the phase that follows the phase of its `after` stage (default `esm2psm` for `psm`,
`esm2ui` for `ui`, `load` for `esm`), in both the parallel and the sequential layout, and never before the model it
reads is produced and validated.

#### Scenario: PSM SDK does not wait for ASM to RDBMS
- **WHEN** the parallel layout runs with a default `psm` generator
- **THEN** the generator starts after PSM validation, runs next to `psm2asm`, and finishes before `asm2rdbms` starts

#### Scenario: Explicit after
- **WHEN** a generator has `after: psm2asm`
- **THEN** it starts only after `psm2asm` has finished

#### Scenario: Disabled after stage keeps the slot
- **WHEN** a generator's `after` stage is disabled but its model is in the context
- **THEN** the generator runs in the slot of that stage

### Requirement: Each generator sees only its own template classes
Helper and context-accessor classes SHALL be looked up only in the generator's own template archives, its
`classpath:` entries and the plugin's own class path, so several template families can run in one pipeline run.

#### Scenario: Four template families in one run
- **WHEN** one run has `psm-sdk-core`, `psm-jaxrs` (explicit `contextAccessor`), `ui-react` and
  `ui-typescript-rest` generators, each template family carrying its own `@ContextAccessor` class
- **THEN** all four generate without a "Multiple instance of class annotated with @ContextAccessor" error

### Requirement: Generators do not bring Epsilon into the pipeline
Running generators SHALL NOT require any Epsilon or ETL artifact on the class path.

#### Scenario: Epsilon-free class path
- **WHEN** PSM, ESM and UI generators run with no `hu.blackbelt.epsilon` or `org.eclipse.epsilon` artifact on the
  class path
- **THEN** they generate their files

### Requirement: Northwind generation through the Maven goal
`judo-pipeline:execute` SHALL generate sources from the Northwind ESM in the default build of
`judo-pipeline-maven-plugin-test`.

#### Scenario: Northwind execute with generators
- **WHEN** the plugin-test module builds
- **THEN** the PSM SDK, JAX-RS, UI React (with an override) and ESM test-template outputs exist next to the saved
  models

### Requirement: Generator failures fail the run
A generator that fails, or whose model is not in the context, SHALL make the pipeline result FAILED and the Maven
goal fail. The transformation models SHALL still be saved. The pipeline result SHALL list one generator result per
configured generator with its status.

#### Scenario: Missing model
- **WHEN** a `ui` generator is configured and esm2ui is disabled
- **THEN** the run fails with a message naming the generator and the missing UI model
- **AND** the PSM/ASM/RDBMS models are saved

#### Scenario: Filter matches nothing
- **WHEN** a generator lists an `applications` entry that is not in the UI model
- **THEN** the run fails naming the generator and the unknown application

#### Scenario: Template error
- **WHEN** a template of a generator fails to render
- **THEN** the run fails and the generator result is FAILED with the error

#### Scenario: Disabled generator
- **WHEN** a generator has `enabled: false`
- **THEN** it does not run and the result lists it as SKIPPED without failing the run

