# `pipeline.yaml` Reference

This document is the authoritative reference for all fields in `pipeline.yaml`.

---

## Top-Level Structure

```yaml
engine: ZETA            # required
parallel: false         # optional, default: false
modelVersion: ${project.version}   # optional, see "modelVersion"

stages:                 # optional — all stages enabled by default
  - name: <stage-name>
    enabled: <boolean>
    dialects:           # only for asm2rdbms
      - name: <dialect>
        enabled: <boolean>

generators:             # optional, default: [] — see "generators" (JNG-6452)
  - name: <generator-name>      # default <engine>-<type>, -2, -3 on collisions
    engine: psm | esm | ui
    type: <template-descriptor-name>
    uris: [<template-uri>, ...] # later entries override earlier ones
    targetDirectory: <path>
    after: <stage>              # default per engine
    templateParameters: {<key>: <value>}

validation:             # optional
  enabled: <boolean>
  failOnWarning: <boolean>

metrics:                # optional
  enabled: <boolean>
  outputFile: <path>
```

---

## `engine`

**Type**: string (enum)
**Required**: yes
**Values**: `ETL`, `ZETA`

Selects the transformation engine for all pipeline stages.

| Value | Description |
|-------|-------------|
| `ETL` | Epsilon Transformation Language — proven, sequential, rule-based |
| `ZETA` | Judo Zeta Java-native engine — faster, supports parallelism |

```yaml
engine: ZETA
```

CLI override: `-Dpipeline.engine=ETL`

---

## `parallel`

**Type**: boolean
**Required**: no
**Default**: `false`

When `true`, independent pipeline stages run concurrently.
Only supported when `engine: ZETA`. ETL is always sequential.

```yaml
parallel: true
```

CLI override: `-Dpipeline.parallel=true`

---

## `modelVersion`

Optional. The version that replaces the `$MODEL_VERSION_PLACEHOLDER$` version of the root ESM model. It is
written into the ESM, ASM and RDBMS models and into the Liquibase changeset contexts (`full and <version>`). Quote
the value if YAML could read it as a number (`modelVersion: "1.0"`). `${...}` property substitution applies.

The configured value is normalized once per run, when the placeholder is replaced (the rule of the legacy
`judo-tatami-workflow-maven-plugin`):

| Configured value | Model version |
|------------------|---------------|
| `1.2.3` | `1.2.3` |
| `1.0.0-SNAPSHOT` | `1.0.0.<yyyyMMdd_HHmmss>_SNAPSHOT` |
| blank or not set | `1.0.0.<yyyyMMdd_HHmmss>_SNAPSHOT` |

All outputs of one run carry the same string. A root ESM model that already has a concrete version (not the
placeholder) keeps it, whatever is configured. The Maven plugin logs the version the run used:
`ESM model version: <version>`.

### Model version priority

With the Maven plugin the version is taken from the first source that is not blank:

1. `-Dpipeline.modelVersion` / `<modelVersion>` in the plugin configuration
2. `modelVersion` in `pipeline.yaml`
3. `project.version`

Java API users (`PipelineFacade`, `PipelineConfig`) set `modelVersion` in the YAML or on the `PipelineConfig`
builder; with nothing set they get `1.0.0.<yyyyMMdd_HHmmss>_SNAPSHOT`.

---

## `stages`

**Type**: list of stage objects
**Required**: no
**Default**: all known stages enabled

Each entry controls whether a stage runs and how it is configured.

### Stage Fields

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `name` | string | yes | — | Stage identifier (see below) |
| `enabled` | boolean | no | `true` | Whether to run this stage |
| `dialects` | list | no | — | Dialect list (only for `asm2rdbms`) |

### Stage Names

| Name | Input → Output |
|------|---------------|
| `esm2psm` | ESM → PSM |
| `psm2asm` | PSM → ASM |
| `psm2measure` | PSM → Measure |
| `asm2rdbms` | ASM → RDBMS |
| `rdbms2liquibase` | RDBMS → Liquibase |
| `asm2script` | ASM → Script |
| `script2operation` | Script → Operation |
| `esm2ui` | ESM → UI |
| `jsl2ui` | JSL → UI |

### Dialect Fields (for `asm2rdbms`)

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `name` | string | yes | — | RDBMS dialect (`hsqldb`, `postgresql`, `mysql`, etc.) |
| `enabled` | boolean | no | `true` | Whether to generate for this dialect |

### Example — Custom Stage Selection

```yaml
stages:
  - name: esm2psm
    enabled: true
  - name: psm2asm
    enabled: true
  - name: asm2rdbms
    enabled: true
    dialects:
      - name: hsqldb
        enabled: true
      - name: postgresql
        enabled: false   # generate later
  - name: esm2ui
    enabled: false       # UI disabled for now
```

---

## `generators`

**Type**: list of generator objects
**Required**: no
**Default**: `[]` (no generators)

Every enabled entry becomes one generator Work **inside** the pipeline workflow. It renders Handlebars templates
with the PSM, ESM or UI generator engine on the model that is already in memory (no model file is read) and writes
the sources to `targetDirectory`. Generators start in the phase after their `after` stage (see the phase table), not
after the whole pipeline. See change: yaml-pipeline-generators.

### Generator Fields

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `name` | string | no | `<engine>-<type>`; a 2nd, 3rd… generator with the same default gets `-2`, `-3` | Unique identifier; used by `pipeline.generator` of the `generate` goal and in results |
| `engine` | string | yes | — | `psm`, `esm` or `ui` (`jsl` is rejected: "JSL generators are not supported by the YAML pipeline") |
| `type` | string | yes | — | Descriptor name of the template (the `<type>.yaml` inside the template archive), e.g. `psm-sdk-core`, `psm-jaxrs`, `ui-react` |
| `uris` | list of string | yes | — | Ordered template locations; a template present in a later entry overrides the same template of an earlier one (base first, project overrides last) |
| `classpath` | list of string | no | `[]` | Extra `mvn:` artifacts added to the generator's own class loader (helper jars outside the templates' dependency closure) |
| `after` | string | no | `esm2psm` (psm), `esm2ui` (ui), `load` (esm) | Stage after which the generator runs: `load` or a stage name (case-insensitive); `jsl2psm` / `jsl2ui` are rejected |
| `targetDirectory` | string | yes | — | Output directory; a relative path resolves against the module base directory (`${project.basedir}`) |
| `templateParameters` | map | no | `{}` | Template variables (`apiPrefix`, `appScope`, …) |
| `actors` | list of string | no | all | ESM / PSM generators: only these actor types (`ns::Name`); a name that matches nothing fails the generator |
| `applications` | list of string | no | all | UI generators: only these applications (FQName); a name that matches nothing fails the generator |
| `helpers` | list of string | no | `[]` | Extra helper class names |
| `contextAccessor` | string | no | scanned | Explicit `@ContextAccessor` class (e.g. `hu.blackbelt.judo.psm.generator.jaxrs.api.StoredVariableHelper`); required when the template archives carry several |
| `scanDependencies` | boolean | no | `true` | Include the dependencies of the template archives in the helper scan |
| `scanPackages` | list of string | no | all | Restrict the helper scan to these packages |
| `validateChecksum` | boolean | no | `true` | Keep hand-edited generated files (`.generated-files*` checksum files) |
| `variablePrecedence` | list of string | no | `projectProperties,templateVariables,propertiesFiles,environmentVariables` | Sources of the template variables; a later source overrides an earlier one; `systemProperties` is read only when listed |
| `parameterFiles` | list of string | no | `[]` | Properties files; resolved against the base directory, then the target directory; a listed file that does not exist fails the generator |
| `enabled` | boolean | no | `true` | `false` is the only non-failing way to switch a generator off (result `SKIPPED`) |

The legacy `template`, `discriminator` and `config:` map are still parsed: `config:` keys are a fallback for the
top-level keys; a `template:`-only entry or a `discriminator` is a validation error (use `engine`/`type`/`uris`
and `actors`/`applications`).

### Template URIs

| Form | Resolution |
|------|------------|
| `mvn:<groupId>:<artifactId>:<version>[!<subdir>]` | Resolved through the Maven build (with its transitive compile/runtime dependencies), extracted once per run to `target/pipeline-templates/<g>/<a>/<v>/` |
| `file:<url>` or an absolute path | Used as is |
| anything else | A path relative to the module base directory |

Each generator gets **its own class loader** over its `mvn:` template archives and their dependencies (plus
`classpath:` entries); the plugin class path is the parent. Template artifacts must therefore be listed in `uris` /
`classpath`, not as plugin `<dependencies>` (a `@ContextAccessor` class found in the plugin realm fails the run).
Helper jars that are neither in a template archive's dependency closure nor in `classpath` are not visible
(legacy plugins saw the whole module class path).

### Phase table (parallel layout)

| # | Phase | Works | Generators placed here |
|---|-------|-------|------------------------|
| 1 | Source Validations | validateEsm | — |
| 2 | ESM Transformations | esm2psm, esm2ui | `esm` (default, `after: load`) |
| 3 | PSM Validations | validatePsm | `ui` (default, `after: esm2ui`) |
| 4 | PSM Transformations | psm2asm, psm2measure | `psm` (default, `after: esm2psm`) |
| 5 | ASM Validations | validateAsm | `after: psm2asm` / `psm2measure` |
| 6 | ASM Transformations | asm2expression, asm2keycloak, asm2script, asm2rdbms×dialect | |
| 7 | Expression validation, RDBMS/Script post-processing | rdbms2liquibase×dialect | |
| 8 | asm2query | asm2query | |
| 9 | Generators (final) | — | `after` in phase 7 or `asm2query` |

A generator starts with the phase after the phase of its `after` stage, but never before the **minimum phase** of its
engine (the model is produced *and validated*): `esm` 2, `ui` 3, `psm` 4. A default `psm` generator therefore starts
next to `psm2asm`. A generator of phases 2–7 does **not** hold its phase open: the following phases run while it
generates, and the pipeline waits for all generators at its end (also when a stage failed, so no generator writes
after `execute` returned). A generator Work that throws fails the pipeline there. The works after phase 4 never read
the PSM or UI model. Phase 9 generators run as before, after `asm2query`. Generators on the same model still run their
engine one at a time (the engines are not thread safe on a shared model).

In the sequential layout the generator slot is right after the `after` stage's last Work and not before the minimum
phase's validation; a disabled `after` stage keeps its slot, and a slow generator delays the next stage.

Every run logs a `Pipeline timeline` table at INFO (start / end / duration in seconds of each phase, transformation,
validation and generator), and each generator logs `generator <name> timing: prepare …, wait for <engine> model …,
engine …, <n> files` (prepare = template uris, class loader, helpers; wait = blocked by another generator on the same
model). Use it to find what holds the model module on the build's critical path.

### Validation errors

`validate`, `execute` and `generate` reject (before any stage runs): unknown or missing `engine`, no `type`, empty
`uris`, a `discriminator`, an unknown `after` / `jsl2psm` / `jsl2ui` / an `after` earlier than the stage that
produces the engine's model (e.g. `engine: psm, after: load`), a duplicate explicit `name`, two enabled generators
with the same `targetDirectory`. A generator whose model is not in the context (its stage is disabled or failed)
fails at run time: `generator '<name>': <engine> model not available (stage '<after>' disabled or failed)`.

### Results

`PipelineResult.generatorResults` carries one `GeneratorResult` per configured generator: `generatorName`,
`status` (`SUCCESS`, `FAILED`, `SKIPPED` — disabled, or its phase was never reached), `generatedFiles`,
`executionTimeMs`, `error`. A failing generator does **not** stop the transformations: every model is saved first,
then the run is `FAILED` and `judo-pipeline:execute` throws, listing the failed generators.

### Example

```yaml
generators:
  - name: psm-sdk
    engine: psm
    type: psm-sdk-core
    uris:
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:${judo-psm-generator-sdk-core-version}
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-api:${judo-psm-generator-sdk-core-version}
    targetDirectory: ${project.build.directory}/generated-sources/sdk
    templateParameters:
      apiPrefix: com.example.api
  - name: psm-jaxrs
    engine: psm
    type: psm-jaxrs
    uris:
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-jaxrs-common:${judo-psm-generator-jaxrs-version}
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-jaxrs-api:${judo-psm-generator-jaxrs-version}
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-jaxrs-impl:${judo-psm-generator-jaxrs-version}
    contextAccessor: hu.blackbelt.judo.psm.generator.jaxrs.api.StoredVariableHelper
    targetDirectory: ${project.build.directory}/generated-sources/jaxrs
    templateParameters:
      apiPrefix: com.example.api
      implPrefix: com.example.impl
      osgiPrefix: com.example.osgi
  - name: ui-react                 # base template, then the project overrides
    engine: ui
    type: ui-react
    uris:
      - mvn:hu.blackbelt.judo.generator:judo-ui-react:${judo-ui-react-template-version}
      - ${project.basedir}/generator-overrides/ui-react
    applications: [Admin]
    targetDirectory: ${project.basedir}/frontend
```

A complete Northwind run (SDK, JAX-RS, React with an override, ESM test template) is
`judo-pipeline-maven-plugin-test/src/test/pipeline/pipeline-zeta-generators.yaml`.

---

## `validation`

**Type**: object
**Required**: no

Controls model validation behaviour.

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `enabled` | boolean | `true` | Validate models before transforming |
| `failOnWarning` | boolean | `false` | Treat validation warnings as errors |

```yaml
validation:
  enabled: true
  failOnWarning: false
```

---

## `metrics`

**Type**: object
**Required**: no

Controls metrics output.

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `enabled` | boolean | `false` | Collect and output metrics |
| `outputFile` | string | `${project.build.directory}/pipeline-metrics.json` | Output path for metrics JSON |

```yaml
metrics:
  enabled: true
  outputFile: ${project.build.directory}/pipeline-metrics.json
```

The metrics JSON contains per-stage elapsed time, peak memory, and throughput values.

---

## Property Substitution

Values support `${...}` substitution from the Maven project: `project.basedir`, `project.build.directory`,
`project.version`, `project.artifactId`, `project.groupId` and the project's own `<properties>`. Only the model
properties are used: a `-D` override on the command line is **not** visible to the YAML (copy the file with
resource filtering if it must be). An undefined `${...}` is a configuration error.

---

## Configuration Priority

When using the Maven plugin, configuration is resolved with this priority (highest first):

1. CLI `-D` parameters (e.g., `-Dpipeline.engine=ETL`)
2. `pipeline.yaml` values
3. Plugin `<configuration>` in `pom.xml`
4. Built-in defaults

`modelVersion` is the exception: the plugin parameter (`-Dpipeline.modelVersion` or `<modelVersion>`) wins over
`pipeline.yaml`, which wins over `project.version` (see [`modelVersion`](#modelversion)).

---

## Complete Example

```yaml
# pipeline.yaml — full configuration example
engine: ZETA
parallel: true

stages:
  - name: esm2psm
    enabled: true
  - name: psm2asm
    enabled: true
  - name: psm2measure
    enabled: true
  - name: asm2rdbms
    enabled: true
    dialects:
      - name: hsqldb
        enabled: true
      - name: postgresql
        enabled: true
  - name: rdbms2liquibase
    enabled: true
  - name: asm2script
    enabled: true
  - name: script2operation
    enabled: true
  - name: esm2ui
    enabled: true
  - name: jsl2ui
    enabled: false

generators:
  - name: sdk-core
    engine: psm
    type: psm-sdk-core
    uris:
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:${judo-psm-generator-sdk-core-version}
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-api:${judo-psm-generator-sdk-core-version}
    targetDirectory: ${project.build.directory}/generated-sources/sdk
    templateParameters:
      apiPrefix: com.example.api

validation:
  enabled: true
  failOnWarning: false

metrics:
  enabled: true
  outputFile: ${project.build.directory}/pipeline-metrics.json
```
