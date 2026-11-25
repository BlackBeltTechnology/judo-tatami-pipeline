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

---

## Migrating the Generator Plugins (`judo-psm-generator-maven-plugin`, `judo-ui-generator-maven-plugin`, `judo-esm-generator-maven-plugin`)

`judo-pipeline:execute` and `judo-pipeline:generate` run the same Handlebars generator engines as the legacy
generator plugins, so each legacy `generate` `<execution>` becomes one `generators:` entry. Every rackinspect
`generate` execution is expressible. See change: yaml-pipeline-generators (JNG-6452).

### Mapping a legacy `<execution>` to YAML

| Legacy `<configuration>` | `generators:` entry |
|--------------------------|---------------------|
| plugin (`psm` / `ui` / `esm` generator) | `engine: psm` / `ui` / `esm` |
| `<type>` | `type` |
| `<uris><uri>…` (`mvn:…`, `${override-dir}/ui-react`) | `uris` (same order: base first, overrides last; `mvn:` version via `${…-version}`) |
| `<destination>` | `targetDirectory` |
| `<templateParameters>` | `templateParameters` |
| `<actors>` (ESM / PSM) | `actors` |
| `<applications>` (UI) | `applications` |
| `<discriminator>` | removed — `actors` / `applications` |
| `<contextAccessor>`, `<helpers>`, `<scanPackages>`, `<scanDependencies>` | same names |
| `<validateChecksum>` | `validateChecksum` |
| `<variablePrecedence>`, `<parameterFiles>` | `variablePrecedence`, `parameterFiles` |
| `<psm>` / `<ui>` / `<esm>` model input | none — `execute` uses the models of the run; `generate` reads them from `destination` |
| `checksum`, `resetChecksum`, `synchronizeGitignore` goals | **not covered** — stay on the legacy plugins |

```xml
<!-- before: judo-ui-generator-maven-plugin -->
<configuration>
  <uris>
    <uri>mvn:hu.blackbelt.judo.generator:judo-ui-react:${judo-ui-react-template-version}</uri>
    <uri>${override-dir}/ui-react</uri>
  </uris>
  <type>ui-react</type>
  <applications>${actor-name}</applications>
  <destination>${basedir}</destination>
  <templateParameters><appScope>${appScope}</appScope></templateParameters>
</configuration>
```

```yaml
# after: pipeline.yaml
generators:
  - name: ui-react
    engine: ui
    type: ui-react
    uris:
      - mvn:hu.blackbelt.judo.generator:judo-ui-react:${judo-ui-react-template-version}
      - ${project.basedir}/generator-overrides/ui-react
    applications: [Admin]
    targetDirectory: ${project.basedir}
    templateParameters:
      appScope: ${appScope}
```

### Class path rule

Each generator has its **own class loader** over its `mvn:` template archives, their transitive compile/runtime
dependencies (for example `judo-ui-react` → `judo-ui-typescript-rest-commons`, which carries the UI helpers) and the
optional `classpath:` list; the plugin class path is the parent. Consequences:

- Do **not** add template artifacts as `<dependencies>` of the plugin. A `@ContextAccessor` class in the plugin
  realm fails the run, naming its jar.
- Legacy plugins saw the whole module compile class path. A helper jar that is neither in a template archive's
  dependency closure nor in `classpath:` is no longer visible: list it in `classpath` as a `mvn:` coordinate.
- Template archives are extracted once per run into `target/pipeline-templates/<groupId>/<artifactId>/<version>/`.
- The `jaxrs-api` templates use helpers of the `jaxrs-impl` artifact (`namedElementRestPath`): list every artifact
  the legacy `<uris>` listed (`-common`, `-api`, `-impl`, `-osgi`).

### Multi-module layouts

Legacy projects run generators in several modules (`sdk`, `rest`, `frontend-react/<actor>`, `e2e/<actor>`), each
with its own `${basedir}` and properties. Two layouts work:

1. **`execute` once, `generate` per module (legacy-like).** The model module runs `execute` (models only, or with
   generators); each consumer module runs `generate` with `pipeline.destination` pointing to the model module's
   `destination` and `pipeline.generator=<name>`. Base directory, project properties and class path are those of the
   consumer module, so module-local `${…}` values and relative `targetDirectory` values behave as before. The
   consumer module needs its own YAML (or the shared one) with the entries it selects.
2. **One-shot `execute`.** All generators run in the model module and write into sibling modules through explicit
   `targetDirectory` values (`${project.basedir}/../sdk/target/generated-sources`). Project properties are those of
   the model module (module-local properties such as `override-dir` must move into the YAML or `templateParameters`).

### Deviations from the legacy plugins

| Topic | Legacy | Pipeline |
|-------|--------|----------|
| Variable sources | `systemProperties` read nothing (effective list `projectProperties,templateVariables,propertiesFiles,environmentVariables`) | default list is that *effective* list; `systemProperties` reads `System.getProperties()` only when listed |
| `parameterFiles` | default `judo-version.properties,generator-parameter.properties` under `target/fullstack-project`; a missing file is a WARN | default empty; a listed file that does not exist **fails** the generator |
| `actors` / `applications` typo | zero files, success | the generator fails naming the unknown entry |
| Failed generator | build fails at that execution | the transformations still finish and all models are saved, then the build fails |
| `engine: jsl`, `engine: sdk`, `template:`-only, `discriminator` | accepted, never generated | validation error with a pointed message |
| Epsilon | engines brought `epsilon-runtime-execution`, `poi`, `commons-collections`, the Northwind demo model | engines are Epsilon-free; external users of the engine artifacts declare what they use |

### `generate` goal changes

| Before | Now |
|--------|-----|
| `failOnError` default `false` (green build, no files) | default `true`; `-Dpipeline.failOnError=false` restores it |
| `pipeline.generator` matched the template name | matches the generator `name`; a value that matches nothing is an error |
| `pipeline.discriminator` | removed — setting it is an error (use `actors` / `applications`) |
| `ServiceLoader<GeneratorAdapter>` (no adapter was ever registered) | removed; `GeneratorAdapter`, `judo-pipeline-generators`, `PipelineAggregator(Impl)` are `@Deprecated(forRemoval = true)` |
| models passed as `null` | models loaded from `destination` (`<modelName>-psm.model`, `-esm.model`, `-ui.model`) |
