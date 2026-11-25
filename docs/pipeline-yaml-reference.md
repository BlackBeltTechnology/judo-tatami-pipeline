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

generators:             # optional, default: []
  - name: <generator-name>
    enabled: <boolean>
    template: <template-name>
    discriminator: <SpEL-expression>
    targetDirectory: <path>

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

Generators run **after** all stages succeed. They produce source code or other artefacts
from the transformed models.

### Generator Fields

| Field | Type | Required | Default | Description |
|-------|------|----------|---------|-------------|
| `name` | string | yes | — | Unique generator identifier |
| `enabled` | boolean | no | `true` | Whether to run this generator |
| `template` | string | yes | — | Template identifier (determines which adapter handles it) |
| `discriminator` | string | no | `"true"` | SpEL expression to filter actors |
| `targetDirectory` | string | no | `${project.build.directory}/generated-sources` | Output directory |

### Built-in Templates

| Template | Description |
|----------|-------------|
| `psm-sdk-core` | Java SDK core classes |
| `psm-jaxrs` | JAX-RS REST API server stubs |
| `psm-restassured` | RestAssured test client |
| `judo-ui-react` | React UI components |

### Example

```yaml
generators:
  - name: sdk-core
    template: psm-sdk-core
    discriminator: "${actorType == 'USER'}"
    targetDirectory: "${project.build.directory}/generated-sources/sdk"
  - name: rest-api
    template: psm-jaxrs
    targetDirectory: "${project.build.directory}/generated-sources/api"
```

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

Paths support Maven property substitution for `${project.build.directory}` and similar
Maven model properties.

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
    enabled: true
    template: psm-sdk-core
    targetDirectory: ${project.build.directory}/generated-sources/sdk
  - name: rest-api
    enabled: true
    template: psm-jaxrs
    targetDirectory: ${project.build.directory}/generated-sources/api
  - name: rest-tests
    enabled: true
    template: psm-restassured
    targetDirectory: ${project.build.directory}/generated-test-sources/restassured

validation:
  enabled: true
  failOnWarning: false

metrics:
  enabled: true
  outputFile: ${project.build.directory}/pipeline-metrics.json
```
