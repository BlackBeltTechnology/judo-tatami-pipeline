# Migration Guide: Existing Plugins to Pipeline Aggregator

This guide helps projects that currently use the individual tatami transformation
Maven plugins (`judo-tatami-esm2psm`, `judo-tatami-psm2asm`, etc.) migrate to the
unified `judo-pipeline-maven-plugin`.

---

## Why Migrate?

The Pipeline Aggregator provides:

- **Single configuration** — one `pipeline.yaml` instead of per-module plugin config.
- **Unified reporting** — one result JSON per module and an optional aggregate report.
- **Engine switching** — toggle between ETL and Zeta without changing plugin config.
- **Built-in comparison** — validate ETL↔Zeta equivalence with one goal.
- **Built-in benchmarking** — performance metrics without external tooling.

---

## Step 1: Add the Pipeline Plugin

Replace individual transformation plugins with the aggregator:

**Before** (example — multiple individual plugins):

```xml
<plugin>
  <groupId>hu.blackbelt.judo.tatami</groupId>
  <artifactId>judo-tatami-esm2psm-maven-plugin</artifactId>
  <executions>
    <execution>
      <goals><goal>esm2psm</goal></goals>
    </execution>
  </executions>
</plugin>
<plugin>
  <groupId>hu.blackbelt.judo.tatami</groupId>
  <artifactId>judo-tatami-psm2asm-maven-plugin</artifactId>
  <executions>
    <execution>
      <goals><goal>psm2asm</goal></goals>
    </execution>
  </executions>
</plugin>
```

**After**:

```xml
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
```

---

## Step 2: Create `pipeline.yaml`

Create a `pipeline.yaml` in your project root that mirrors your previous plugin config:

```yaml
engine: ETL    # Start with ETL to keep existing behaviour
parallel: false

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

generators: []

metrics:
  enabled: false
```

---

## Step 3: Verify the Build

Run the build and confirm all stages execute:

```bash
mvn compile
```

Check `target/pipeline-result.json` is written with `status: "SUCCESS"`.

---

## Step 4: Switch to Zeta (Optional)

Once the ETL build is stable, switch to Zeta:

1. Update `pipeline.yaml`:
   ```yaml
   engine: ZETA
   parallel: true    # Zeta supports parallel stage execution
   ```

2. Run comparison to validate:
   ```bash
   mvn pipeline:compare -Dpipeline.comparisonMode=STRUCTURAL
   ```

3. If comparisons pass, commit the engine change.

---

## Parameter Mapping

If the existing plugins were configured with parameters, map them to pipeline.yaml equivalents:

| Old Plugin Parameter | Pipeline Equivalent |
|---------------------|---------------------|
| `modelDirectory` | Model path in stage config or `pipeline.basedir` |
| `outputDirectory` | Stage output directory in stage config |
| `dialects` | `stages[].dialects[]` |
| `skip` | `pipeline.skip=true` or `stages[].enabled=false` |
| `failOnError` | `pipeline.failOnError` parameter |
| `-DmodelVersion` / `<modelVersion>` (`judo-tatami-workflow-maven-plugin`) | `-Dpipeline.modelVersion` / `<modelVersion>`, or `modelVersion:` in `pipeline.yaml` |

> **`-DmodelVersion` is not read by `judo-pipeline:execute`.** The legacy server plugin reads `-DmodelVersion`; the
> pipeline plugin reads `-Dpipeline.modelVersion`. A build that still passes `-DmodelVersion` silently gets
> `project.version` instead of the intended version. Rename the property when you switch. The order is
> `-Dpipeline.modelVersion`, then `modelVersion` in `pipeline.yaml`, then `project.version`.

The UI model files (`<modelName>-ui.model`, `<modelName>-ui.json`) written by
`judo-tatami-client-workflow-maven-plugin` are written by `pipeline:execute` too, when the `esm2ui` stage is enabled.

---

## Keeping Individual Plugins During Transition

You can run both the old plugins and the new aggregator simultaneously during transition.
Use `<pipeline.skip>true</pipeline.skip>` in modules that are not yet migrated.

---

## Removing Old Plugins

Once all modules are migrated and all comparison tests pass in STRUCTURAL mode:

1. Remove old plugin dependencies from `pom.xml`.
2. Remove old plugin-specific properties.
3. Keep `judo-pipeline-maven-plugin` as the sole transformation plugin.

---

## Multi-Module Projects

For multi-module projects, add the aggregate goal to the parent POM:

```xml
<!-- In parent pom.xml -->
<plugin>
  <groupId>hu.blackbelt.judo.tatami</groupId>
  <artifactId>judo-pipeline-maven-plugin</artifactId>
  <executions>
    <execution>
      <id>execute</id>
      <goals><goal>execute</goal></goals>
    </execution>
    <execution>
      <id>aggregate</id>
      <goals><goal>aggregate</goal></goals>
    </execution>
  </executions>
</plugin>
```

The aggregate goal collects results from all child modules at the end of the reactor build.
