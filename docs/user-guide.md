# Pipeline Aggregator User Guide

The **judo-tatami-pipeline** aggregator provides a unified, engine-agnostic API to run the full
JUDO transformation pipeline — from ESM/JSL source models all the way through code generation.

## Table of Contents

1. [Quick Start](#quick-start)
2. [Core Concepts](#core-concepts)
3. [Maven Plugin](#maven-plugin)
4. [Pipeline Configuration (`pipeline.yaml`)](#pipeline-configuration)
5. [Running Transformations](#running-transformations)
6. [Running Generators](#running-generators)
7. [Comparing ETL vs Zeta Output](#comparing-etl-vs-zeta-output)
8. [Performance Benchmarks](#performance-benchmarks)
9. [Multi-Module Projects](#multi-module-projects)
10. [Troubleshooting](#troubleshooting)

---

## Quick Start

Add the plugin to your `pom.xml`:

```xml
<build>
  <plugins>
    <plugin>
      <groupId>hu.blackbelt.judo.tatami</groupId>
      <artifactId>judo-pipeline-maven-plugin</artifactId>
      <version>${judo-tatami-pipeline.version}</version>
      <executions>
        <execution>
          <goals><goal>execute</goal></goals>
        </execution>
      </executions>
    </plugin>
  </plugins>
</build>
```

Place a `pipeline.yaml` in your project root:

```yaml
engine: ZETA
parallel: true

stages:
  - name: esm2psm
    enabled: true
  - name: psm2asm
    enabled: true
  - name: asm2rdbms
    enabled: true

generators: []
```

Run:

```bash
mvn pipeline:execute
```

---

## Core Concepts

### Transformation Engines

| Engine | Description |
|--------|-------------|
| `ETL`  | Epsilon Transformation Language — proven, rule-based, sequential |
| `ZETA` | Java-native transformation engine — faster, parallelizable |

The engine is set globally in `pipeline.yaml` and can be overridden per-run via `-Dpipeline.engine=ETL`.

### Pipeline Stages

Each stage transforms one model into another:

| Stage           | Input  | Output   |
|-----------------|--------|----------|
| `esm2psm`       | ESM    | PSM      |
| `psm2asm`       | PSM    | ASM      |
| `psm2measure`   | PSM    | Measure  |
| `asm2rdbms`     | ASM    | RDBMS    |
| `rdbms2liquibase`| RDBMS | Liquibase|
| `asm2script`    | ASM    | Script   |
| `script2operation`| Script | Operation |
| `esm2ui`        | ESM    | UI       |
| `jsl2ui`        | JSL    | UI       |

### Generators

Generators take a fully transformed model and produce source code or other artefacts.
They run **after** all transformation stages complete successfully.

Built-in generator templates: `psm-sdk-core`, `psm-jaxrs`, `psm-restassured`.

---

## Maven Plugin

### Goals

| Goal                | Phase     | Description |
|---------------------|-----------|-------------|
| `pipeline:execute`  | `compile` | Run the full pipeline |
| `pipeline:generate` | `compile` | Run generators only |
| `pipeline:validate` | `validate`| Validate models without transforming |
| `pipeline:compare`  | `test`    | Compare ETL vs Zeta output |
| `pipeline:benchmark`| `test`    | Run performance benchmarks |
| `pipeline:aggregate`| `verify`  | Aggregate results across reactor modules |
| `pipeline:help`     | (any)     | Show help |

### Common Parameters

| Parameter | Property | Default | Description |
|-----------|----------|---------|-------------|
| `config`  | `pipeline.config` | `pipeline.yaml` | Path to config file |
| `engine`  | `pipeline.engine` | from config | Override engine |
| `parallel`| `pipeline.parallel` | from config | Override parallelism |
| `modelVersion` | `pipeline.modelVersion` | YAML `modelVersion`, then `project.version` | Model version written into the models |
| `skip`    | `pipeline.skip` | `false` | Skip all pipeline goals |
| `failOnError` | `pipeline.failOnError` | `true` | Fail build on errors |
| `writeResult` | `pipeline.writeResult` | `true` | Write per-module result JSON |

### CLI Overrides

Parameters can be overridden at the command line:

```bash
mvn pipeline:execute -Dpipeline.engine=ETL -Dpipeline.parallel=false
mvn pipeline:execute -Dpipeline.config=configs/my-pipeline.yaml
mvn pipeline:execute -Dpipeline.skip=true
```

---

## Pipeline Configuration

The `pipeline.yaml` file controls all aspects of the pipeline run.

### Top-Level Fields

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `engine` | `ETL`\|`ZETA` | `ZETA` | Transformation engine |
| `parallel` | boolean | `false` | Enable parallel stage execution |
| `stages` | list | all enabled | Stage configurations |
| `generators` | list | `[]` | Generator configurations |
| `validation` | object | disabled | Validation settings |
| `metrics` | object | disabled | Metrics output settings |
| `modelVersion` | string | `project.version` (Maven) | Version that replaces the ESM version placeholder |

### Stage Configuration

```yaml
stages:
  - name: asm2rdbms
    enabled: true
    dialects:
      - name: hsqldb
        enabled: true
      - name: postgresql
        enabled: false
```

### Generator Configuration

```yaml
generators:
  - name: psm-sdk-core
    enabled: true
    template: psm-sdk-core
    discriminator: "${actorType == 'USER'}"
    targetDirectory: "${project.build.directory}/generated-sources/sdk"
```

### Metrics Configuration

```yaml
metrics:
  enabled: true
  outputFile: ${project.build.directory}/pipeline-metrics.json
```

---

## Running Transformations

### Full pipeline

```bash
mvn pipeline:execute
```

### Saved model files

`pipeline:execute` saves the models of the run into `destination` (default
`${project.build.directory}/generated-resources/model`), named `<modelName>-<kind>`: `-esm.model`, `-psm.model`,
`-asm.model`, `-measure.model`, `-expression.model`, `-rdbms_<dialect>.model`,
`-liquibase_<dialect>.changelog.xml`, the transformation traces and so on. When the `esm2ui` stage is enabled the
saved files also include the UI model, in the same names and formats as the legacy
`judo-tatami-client-workflow-maven-plugin`:

- `<modelName>-ui.model` — the UI model (XMI)
- `<modelName>-ui.json` — the UI applications (JSON)

If saving the UI model or its JSON export fails, a `WARN` log line names the file and the exception; the other
models are still saved.

### Single stage

```bash
mvn pipeline:execute -Dpipeline.stage=esm2psm
```

### Skip a module

```xml
<properties>
  <pipeline.skip>true</pipeline.skip>
</properties>
```

---

## Running Generators

Generators run automatically after all stages succeed. To run generators only:

```bash
mvn pipeline:generate
```

To run a specific generator:

```bash
mvn pipeline:generate -Dpipeline.generator=psm-sdk-core
```

---

## Comparing ETL vs Zeta Output

Use the `compare` goal to validate that Zeta produces the same output as ETL:

```bash
mvn pipeline:compare
mvn pipeline:compare -Dpipeline.comparisonMode=STRUCTURAL
mvn pipeline:compare -Dpipeline.basedir=src/test/resources/models
```

Comparison modes:

| Mode | Description |
|------|-------------|
| `STRICT` | Element order and values must match exactly |
| `STRUCTURAL` | Structure and values must match; order ignored |
| `LENIENT` | Only structure must match; values may differ |

---

## Performance Benchmarks

```bash
mvn pipeline:benchmark
mvn pipeline:benchmark -Dpipeline.benchmarkMode=synthetic
mvn pipeline:benchmark -Dpipeline.benchmarkSizes=10,100,500
mvn pipeline:benchmark -Dpipeline.benchmarkIterations=10
mvn pipeline:benchmark -Dpipeline.memoryProfiling=true
mvn pipeline:benchmark -Dpipeline.html=target/benchmark.html
```

Results are written to `target/benchmark-pipeline-metrics.json` and optionally an HTML report.

---

## Multi-Module Projects

In a Maven multi-module project, the `execute` goal runs per-module. Each module writes
its result to `target/pipeline-result.json`.

To aggregate all module results at the parent level, bind `pipeline:aggregate` to `verify`:

```xml
<!-- In parent pom.xml -->
<plugin>
  <groupId>hu.blackbelt.judo.tatami</groupId>
  <artifactId>judo-pipeline-maven-plugin</artifactId>
  <executions>
    <execution>
      <id>aggregate</id>
      <goals><goal>aggregate</goal></goals>
    </execution>
  </executions>
</plugin>
```

The aggregate report is written to `target/pipeline-results-aggregate.json`.

---

## Troubleshooting

### Build fails with "Pipeline execution failed"

Check:
1. The model file exists and is readable.
2. The `engine` in `pipeline.yaml` matches the transformation implementation available.
3. Use `-Dpipeline.failOnError=false` to get full details before failing.

### Stage is unexpectedly skipped

Verify `enabled: true` in the stage config. All stages are enabled by default but can be
disabled explicitly. Also check `-Dpipeline.stage` is not set to a single stage.

### Comparison shows differences

Run with `LENIENT` mode first to verify structural equivalence:
```bash
mvn pipeline:compare -Dpipeline.comparisonMode=LENIENT
```

If LENIENT passes but STRICT fails, the engines agree on structure but differ in element
ordering or attribute values — typically benign.

### Memory issues with large models

Enable memory profiling to diagnose:
```bash
mvn pipeline:benchmark -Dpipeline.memoryProfiling=true
```

Consider running with increased heap: `MAVEN_OPTS="-Xmx4g" mvn pipeline:execute`.
