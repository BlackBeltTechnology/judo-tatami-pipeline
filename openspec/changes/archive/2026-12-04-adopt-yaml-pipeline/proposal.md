## Why

This change is part of the multi-module feature: **adopt-yaml-pipeline**

### Master Feature Context
> Master change for feature `adopt-yaml-pipeline` (JNG-6460, branch `feature/JNG-6460_AdoptYamlPipeline`).
> Module change: `template/judo-esm-fullstack-project-template/openspec/changes/adopt-yaml-pipeline/`
> (template-local capability deltas).

## Why

Generated projects still build their models with the per-module `judo-tatami-workflow` /
`judo-tatami-client-workflow` plugins and run each code generator as a separate `generate` execution in
its module pom. RackInspect (develop `c7e8f227`, "Zeta update", #259) moved all of this into a single
`judo-pipeline-maven-plugin:execute` run driven by `application/model/pipeline.yaml`. Its full build
dropped from about 2:20 to about 1:47. To get there it hand-edited 10 template-generated poms and listed
them in `.generator-ignore`. Every other project would have to repeat that by hand, and RackInspect's
copies will drift from the template.

The upstream blockers are fixed on judo-ng develop:
- JNG-6445: models saved, PSM false positive fixed.
- JNG-6450 / JNG-6451: the UI model is saved and the model version placeholder replaced.
- JNG-6452: generators run inside the pipeline.
- JNG-6454: build performance.
- JNG-6446: the Karaf startup schema check runs without Epsilon.

`versions` develop pins `judo-tatami-pipeline-version` `890915fa` and `judo-zeta-version` `19e56314`. The
template can now emit the pipeline layout itself.

## What Changes

- New generation flag `usePipeline`, **default `true`**; it applies only when the model module is generated.
  `false` emits the current workflow-plugin layout byte for byte, as an escape hatch.
- New template `model/pipeline.yaml.hbs`:
  - all transformation stages on engine `ZETA`, with `asm2rdbms` dialects rendered from the `sqlDialects`
    generation parameter and the `rdbms*` properties;
  - validation bound to `validateModels`;
  - one generator entry per former `generate` execution: `psm-sdk`, `psm-internal`, `psm-rest`, `psm-app`,
    and per actor `ui-react`, `ui-typescript-rest`, `ui-e2e`;
  - each generator keeps its old target directory, so the existing `.generator-ignore` and
    `.generated-files-*` stay valid.
- `model/pom.xml.hbs`, when `usePipeline`:
  - `judo-pipeline-maven-plugin:execute` with `config` = `pipeline.yaml` replaces
    `judo-tatami-workflow-maven-plugin:default-workflow`;
  - `pipeline.validateModels` / `pipeline.validateChecksum` alias properties, so `-DvalidateModels=false` and
    `-DvalidateChecksum=false` still reach the plugin;
  - the node and pnpm properties the UI generators need;
  - the backend model bundle excludes `*-ui.*`.
- `frontend-react/model/pom.xml.hbs` and `e2e/model/pom.xml.hbs`, when `usePipeline`:
  - `judo-tatami-client-workflow` is removed;
  - `maven-resources-plugin:copy-resources` copies `<model>-ui.model` / `<model>-ui.json` from the model
    module's output;
  - a `provided` dependency on `<artifactId>-application-model` orders the reactor.
- `sdk`, `internal`, `rest`, `app`, `frontend-react/actor` and `e2e/actor` pom templates, when `usePipeline`:
  - the `generate` executions and their generator-only plugin dependencies are not emitted;
  - `checksum`, `resetChecksum` and `synchronizeGitignore` stay.
- Root `pom.xml.hbs`: the m2e lifecycle mapping for `judo-pipeline-maven-plugin:execute` replaces the two
  workflow-plugin mappings when `usePipeline`.
- `judo.sh.hbs`: the frontend-only build installs `application/model` first, because the UI model now comes
  from there.
- Version wiring:
  - new `judoTatamiPipelineVersion` template parameter;
  - a `<judo-tatami-pipeline-version>` line in `pom.xml.judo-properties-definition.fragment.hbs`;
  - a pin in the template's own pom and the template-test generator configuration.
- Files the pipeline requires: in pipeline mode the template emits `frontend-react/generator-overrides/ui-react/`
  and `ui-typescript/` (with a `gitkeep` placeholder) and a per-actor `generator-parameter.properties`. The
  pipeline fails on a missing template URI or parameter file; the old plugin only warned.
- Build switches: generator `enabled:` aliases map the existing `-DskipGenerateFrontendReact`,
  `-DskipGenerateServices` and `-DskipGenerateE2E` switches and the `judo.sh` frontend-only, `-a` and `-M`
  modes onto the single pipeline run.
- Customisation: every `pipeline.yaml` generator entry is its own overridable fragment (plus an extra-generators
  fragment), and the pipeline-mode model pom gets properties/plugins/profiles fragments, so customisations no
  longer need `.generator-ignore`.
- **BREAKING** for existing generated projects that hand-edited any of the poms above or protected them in
  `.generator-ignore`. Their regenerate output changes shape. Migration: drop **all** affected entries from
  `.generator-ignore` together (partial protection leaves a build that generates nothing) and regenerate;
  re-apply genuine customisations through template fragments. `usePipeline=false` keeps the old layout.

Out of scope, stays project-specific: RackInspect's scheduler `osgi-liquibase` swap, its test-pom query-model
settings, the removal of its ai_service frontend module, its Karaf `epsilon-runtime` fragment, and its guice
generation on psm-internal (its own #38; it moves into an overridden generator fragment on migration).

### Scope expansion (re-plan 2026-12-04, after SHIP_IT_BLOCKED at stop-gate M1.0)

Making the template-test invoker really build generated Northwind (task 1.0) exposed a pre-existing **esm2ui**
defect in judo-tatami-client, present in both the ETL and the Zeta engine. The JNG-6004 "recursive outputs" rule
makes an operation's input-form call action on an (inherited) output page target **that output page itself**.
The rule was meant only for parameterless re-runs. judo-ui-react then emits a call to an opener that does not
exist (TS2552) for Northwind actors `internal_user` and `auth_internal_user`.

Diagnosis spike: `.orchestra/features/adopt-yaml-pipeline/spike-root-cause.md`. User decisions 2026-12-04:
expand the scope; after the spike, the corrected scope below (it replaces the first proposal to change
judo-ui-react-template). The feature therefore also:
- fixes the rule in **judo-tatami-client** (rank 8) in ETL and Zeta together: self-target only operations without
  input. This is one guard per engine, with an ETL+Zeta dual regression test on Northwind. Blast radius: 2
  Northwind actions; 0 changes in the judo-tatami-tests models and RackInspect.
- rebuilds **judo-tatami-pipeline** (rank 10) against the fixed judo-tatami-client, because pipeline-mode projects
  run esm2ui inside `judo-pipeline-maven-plugin`;
- routes the feature versions into the template-test and judo-tatami-tests generation (master D10).

judo-ui-react-template is **not** changed.

## Capabilities

### New Capabilities
- `model-build-pipeline`: How a generated project builds its models and runs its code generators. One YAML
  pipeline run in the model module, its generator targets, the UI model hand-off to frontend-react and e2e,
  and the `usePipeline=false` fallback.

- `esm2ui-operation-call-targets`: an input-form (or input-selector) call action never targets its containing
  output page. The JNG-6004 self-target stays only for operations without input. Added by the 2026-12-04 scope expansion.

### Modified Capabilities
None at the superproject level. The template module's own specs change in the module change
(`template/judo-esm-fullstack-project-template/openspec/changes/adopt-yaml-pipeline/`):
- `template-helpers`: a new `usePipeline` generation flag whose default is `true`, unlike the other optional
  flags.
- `template-resources`: the registry declares `model/pipeline.yaml`, conditional on `usePipeline`; the root
  pom carries the pipeline m2e mapping and `judo-tatami-pipeline-version`.
- `template-test`: the Northwind generated-project build runs through the YAML pipeline by default, and the
  `usePipeline=false` layout still generates.

## Impact

- **Templates** (`judo-esm-fullstack-project-template-application`):
  - `model/pom.xml.hbs`, new `model/pipeline.yaml.hbs`;
  - `frontend-react/model/pom.xml.hbs`, `e2e/model/pom.xml.hbs`;
  - `sdk`, `internal`, `rest`, `app` `pom.xml.hbs`;
  - `frontend-react/actor/pom.xml.hbs`, `e2e/actor/pom.xml.hbs`;
  - `pom.xml.judo-properties-definition.fragment.hbs`;
  - `fullstack-project.yaml` registration.
- **Templates** (`-root`): `pom.xml.hbs` (m2e mapping, version property), `judo.sh.hbs`.
- **judo-tatami-client** (esm2ui, ETL + Zeta): one guard per engine on the JNG-6004 self-target rule + ETL/Zeta
  dual regression test.
- **judo-tatami-pipeline**: `judo-tatami-client-version` bump; plugin test asserts the fixed targets.
- **Helpers** (`-common`): `StoredVariableHelper.USE_PIPELINE` and `shouldUsePipeline()`.
- **Build**: the template pom and `judo-esm-fullstack-project-template-test/pom.xml` get a
  `judo-tatami-pipeline-version` pin and a `judoTatamiPipelineVersion` parameter. The generated project gains
  a dependency on `hu.blackbelt.judo.tatami:judo-pipeline-maven-plugin`.
- **Downstream**:
  - RackInspect can delete its hand-maintained `pipeline.yaml` and 10 `.generator-ignore` pom entries once it
    regenerates on the released template.
  - Other projects pick up the pipeline on their next template bump.
- **Rollback**: set `usePipeline=false` in `generator-parameter.properties` (per project) or revert the
  template version. No runtime or database impact: the model files produced are equal to the workflow
  plugins' output, as RackInspect's old-vs-new comparison showed (DB files equal up to table and foreign-key
  order, UI model equal except the version field).


### Module-Specific Context (judo-tatami-pipeline)
# judo-tatami-pipeline — module agent doctrine

## Module purpose

`judo-tatami-pipeline` is the composition layer that turns the estate's
individual tatami transformations into one runnable end-to-end pipeline. A
declarative `pipeline.yaml` names an ordered set of `PipelineStage` values
(`ESM2PSM`, `JSL2PSM`, `PSM2ASM`, `PSM2MEASURE`, `ASM2EXPRESSION`, `ASM2QUERY`,
`ASM2KEYCLOAK`, `ASM2SCRIPT`, `ASM2RDBMS` with its per-dialect fan-out,
`RDBMS2LIQUIBASE`, `SCRIPT2OPERATION`, `ESM2UI`, `JSL2UI`) plus the code
generators to run afterwards; `YamlConfigLoader` parses it into a
`PipelineConfig`, `ConfigValidator` rejects it early, and `PipelineFacade` (the
`PipelineAggregator` implementation in `judo-pipeline-core`) translates that
config into `PipelineParameters` via `ConfigTranslator`, builds the concrete
workflow through `WorkflowFactory`, and runs it with `WorkflowRunner` on top of
`judo-tatami-core`'s workflow engine and shared `TransformationContext`.

**Input** is a source model — an ESM or JSL model file — plus `pipeline.yaml`.
**Output** is a `PipelineResult` carrying the overall `PipelineStatus`
(`SUCCESS` / `PARTIAL` / `FAILED`), a per-stage `ExecutionResult` with
`ExecutionMetrics`, the generated files, and categorised `PipelineError`s
(`ErrorCategory` = `CONFIG` / `MODEL` / `TRANSFORMATION` / `GENERATOR`) — plus
the derived models (PSM, ASM, Measure, Expression, Keycloak, Script, RDBMS,
Liquibase, UI) left in the `TransformationContext` for the caller to save, and
whatever the generators wrote to disk.

**Invocation** is either the Maven plugin `judo-pipeline-maven-plugin` — goals
`pipeline:execute`, `pipeline:generate`, `pipeline:validate`, `pipeline:compare`,
`pipeline:benchmark`, `pipeline:aggregate`, backed by `PipelineMojo`,
`GenerateMojo`, `ValidateMojo`, `CompareMojo`, `BenchmarkMojo`, `AggregateMojo`
— or the Java API directly through `PipelineAggregator` /
`PipelineFacade.withEsm(...)` / `PipelineFacade.withJsl(...)`.

**This repository is an aggregator, not a transformation implementation.** The
actual rules live elsewhere and this project orchestrates them:

| Repo | Contains |
|------|----------|
| `judo-tatami-pipeline` | **This repo** — pipeline orchestration, API, Maven plugin, testing, benchmarking |
| `judo-tatami` | Core framework, ESM pipeline, Script pipeline |
| `judo-tatami-base` | PSM/ASM pipeline (main backend platform) |
| `judo-tatami-client` | UI/client pipeline (ESM→UI) |
| `judo-tatami-jsl` | JSL language front-end (JSL→PSM, JSL→UI) |

Artifact: `judo-tatami-pipeline-parent`, version `${revision}` (currently
`1.1.0-SNAPSHOT`), Java 21, Maven 3.9.4+ with wrapper. Repository:
`BlackBeltTechnology/judo-tatami-pipeline`, licensed EPL-2.0.

## Reactor map

The root `pom.xml` declares its `<modules>` inside the **`modules` profile**,
activated by `skipModules != true` — i.e. active by default, suppressed with
`-DskipModules=true` to build the parent POM alone.

<modules>
  judo-pipeline-api
  judo-pipeline-core
  judo-pipeline-maven-plugin
  judo-pipeline-maven-plugin-test
  judo-pipeline-generators
  judo-tatami-workflow-pipeline
  judo-tatami-workflow-pipeline-generator
  judo-tatami-workflow-pipeline-etl
  judo-pipeline-testing
  judo-pipeline-performance
  judo-pipeline-examples
  judo-pipeline-scripts
</modules>

| Module | Packaging | What it contributes |
|---|---|---|
| `judo-pipeline-api` | jar | The stable public surface every other module compiles against: the `TransformationEngine` (`ETL` \| `ZETA`) and `PipelineStage` enums, the `PipelineStatus`, `ComparisonMode` (`STRICT` \| `STRUCTURAL` \| `LENIENT`) and `ErrorCategory` vocabularies, the config model (`PipelineConfig`, `StageConfig`, `GeneratorConfig`, `DialectConfig`), the result model (`PipelineResult`, `ExecutionResult`, `ExecutionMetrics`), the `GeneratorAdapter` SPI, the per-language `DiscriminatorContext` variants (`Esm…`, `Psm…`, `Jsl…`, `Ui…`), the `PipelineAggregator` contract with `PipelineAggregatorImpl`, and config processing via `YamlConfigLoader`, `ConfigValidator` and `DiscriminatorEvaluator`. |
| `judo-pipeline-core` | jar | The bridge from the YAML-driven API to the workflow pipeline: `PipelineFacade` implements `PipelineAggregator`, `ConfigTranslator` maps `PipelineConfig` → `PipelineParameters`, `WorkflowFactory` picks the Zeta or ETL workflow, `WorkflowRunner` executes it. Generators run as Work classes *inside* the workflow, not as a post-pipeline step; the caller reads the resulting models off `getTransformationContext()`. |
| `judo-pipeline-maven-plugin` | maven-plugin | The build-time entry point — the six Mojos listed above bind the pipeline into a Maven lifecycle and accept `-D` overrides. |
| `judo-pipeline-maven-plugin-test` | jar | Reactor itest, not published (install/deploy skipped): unpacks the Northwind ESM, runs `judo-pipeline:execute` (transformations only, `validation.enabled: true`, dialects `hsqldb`, `postgresql`) with `engine: ZETA`, and `maven-verifier-plugin` checks the model files in `destination` (`src/test/verifier/verification-zeta.xml`). Profile `etl-engine` (off by default) adds an `engine: ETL` execution with the `judo-tatami-workflow-pipeline-etl` plugin dependency (type `pom`) — blocked by ETL `Native(...)` static calls under a plugin class realm, see `AGENTS.md` of the module. See change: yaml-pipeline-adoption-blockers. |
| `judo-pipeline-generators` | jar | **Deprecated (`forRemoval`), superseded by `GeneratorWork` — nothing loads these adapters any more.** Generator engine adapters discovered at runtime: `GeneratorEngineAdapter` as the base, `EsmGeneratorAdapter` / `PsmGeneratorAdapter` / `JslGeneratorAdapter` / `UiGeneratorAdapter` per source language, and `TemplateLoader` for template discovery. |
| `judo-tatami-workflow-pipeline` | bundle (OSGi) | The workflow implementation the facade drives, kept for backward compatibility (artifactId `judo-tatami-workflow-pipeline`, Bundle-SymbolicName `hu.blackbelt.judo.tatami.judo-tatami-workflow-pipeline`; was `judo-tatami-workflow` = same GAV/BSN as `judo-tatami`'s module, installs overwrote each other — renamed, see change: split-etl-artifacts. Superset fork: same 11 `hu.blackbelt.judo.tatami.workflow` classes + `pipeline` package — never put both jars on one classpath; no Epsilon engine — ETL add-ons come via the `-etl` aggregate): `AbstractPipelineWorkflow` with `EpsilonPipelineWorkflow` / `ZetaPipelineWorkflow`, the `DefaultWorkflow` family (`EsmDefaultWorkflow`, `PsmDefaultWorkflow`), the per-engine `EtlTransformationAdapter` / `ZetaTransformationAdapter` / `JavaTransformationAdapter`, and `WorkflowMetrics` with `DefaultWorkflowMetricsCollector`. |
| `judo-tatami-workflow-pipeline-generator` | jar | Plain-jar generator support (not OSGi): the generic `GeneratorWork` that renders PSM/ESM/UI templates on the in-context models, found through `ServiceLoader<GeneratorWorkFactory>` (hook interface + `GeneratorResults` live in the bundle). `GeneratorEnvironment`, `TemplateUriResolver` (`mvn:` extract-once), `GeneratorClassLoaders` (one loader per generator), `PluginRealmGuard`, `GeneratorEngines` (psm/esm/ui dispatch), `GeneratorRunner` (the `generate` goal). Depends on the three Epsilon-free generator engines and `judo-generator-commons` (enforcer bans Epsilon); dependency of `judo-pipeline-maven-plugin`. See change: yaml-pipeline-generators. |
| `judo-tatami-workflow-pipeline-etl` | pom | Aggregate of the 11 optional `-etl` (Epsilon ETL/EVL) add-ons. One `<type>pom</type>` dependency makes `EpsilonPipelineWorkflow` / `engine: ETL` / DUAL runnable; core carries no Epsilon engine, else `EtlEngineMissingException`. Test-scope dep of `judo-pipeline-testing`; plugin dependency for `engine: ETL`. |
| `judo-pipeline-testing` | jar | The ETL↔Zeta equivalence harness: `PipelineComparator` diffs the two engines' outputs into `ComparisonResult` / `ModelDifference`, and `ExternalModelDiscovery` scans directories for model files to feed it. |
| `judo-pipeline-performance` | jar | Benchmarking and profiling: `PipelinePerformanceBenchmark` orchestrates runs into `BenchmarkResult`, `PerformanceMetricsCollector` samples time and memory, `SyntheticModelGenerator` with `ModelSizeProfile` fabricates inputs at chosen scales, `HtmlReportGenerator` renders the report. |
| `judo-pipeline-examples` | jar | Carries no Java — ships the reference `pipeline.yaml` files under `configs/` (`pipeline-full`, `pipeline-minimal`, `pipeline-comparison`, `pipeline-benchmark`, `pipeline-rest-only`, `pipeline-ui-only`) as a resource artifact. |
| `judo-pipeline-scripts` | jar | Carries no Java — packages the shell scripts and utilities for the pipeline (comparison and benchmarking helpers) as a resource artifact. |

Two legacy directories exist on disk but are **not** in the reactor and are not
built: `judo-tatami-workflow-pipeline-maven-plugin` (superseded by
`judo-pipeline-maven-plugin`) and its `-test` companion
`judo-tatami-workflow-pipeline-maven-plugin-test` (superseded by the reactor
module `judo-pipeline-maven-plugin-test`).

`docs/` holds the architecture and guides, `openspec/` holds change management,
and `run-comparison.sh` at the repository root is the comparison helper.

## The `.pi/` scaffold (estate-wide canonical source)

This repository is the **canonical source of the `.pi/` prompts + skills
scaffold** replicated across the estate. `.pi/prompts/` carries the OpenSpec
command prompts (`opsx-new`, `opsx-continue`, `opsx-ff`, `opsx-propose`,
`opsx-apply`, `opsx-verify`, `opsx-sync`, `opsx-archive`, `opsx-bulk-archive`,
`opsx-explore`, `opsx-onboard`) and `.pi/skills/` the matching
`openspec-*-change` skills. Change the scaffold **here** and propagate outward;
editing a downstream copy in place makes it drift from canon. `.pi/dashboard/kb`
holds the local knowledge-base state.

## Pipeline stages

| Stage | Input | Output | Engines |
|-------|-------|--------|---------|
| `esm2psm` | ESM | PSM | ETL, Zeta |
| `jsl2psm` | JSL | PSM | ETL, Zeta |
| `psm2asm` | PSM | ASM | ETL, Zeta |
| `psm2measure` | PSM | Measure | ETL |
| `asm2expression` | ASM | Expression | Java |
| `asm2keycloak` | ASM | Keycloak | ETL |
| `asm2script` | ASM | Script | ETL, Zeta |
| `asm2rdbms` | ASM | RDBMS | ETL, Zeta |
| `rdbms2liquibase` | RDBMS | Liquibase | ETL, Zeta |
| `script2operation` | Script | Operation | Java |
| `esm2ui` | ESM | UI | ETL, Zeta |
| `jsl2ui` | JSL | UI | ETL, Zeta |

### Transformation engines

| Engine | Description |
|--------|-------------|
| `ETL` | Epsilon Transformation Language — proven, sequential, rule-based |
| `ZETA` | Judo Zeta Java-native engine — faster (30-45x), supports parallelism |
| `JAVA` | Pure Java WorkClass-based stages (e.g. `asm2expression`, `script2operation`) |

The engine can be set globally in `pipeline.yaml` or overridden per stage. CLI
override: `-Dpipeline.engine=ETL`.

## Pipeline configuration (`pipeline.yaml`)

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
    dialects:
      - name: hsqldb
        enabled: true
      - name: postgresql
        enabled: true
  - name: rdbms2liquibase
    enabled: true

generators:
  - name: psm-sdk
    engine: psm
    type: psm-sdk-core
    uris:
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:${judo-psm-generator-sdk-core-version}
      - mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-api:${judo-psm-generator-sdk-core-version}
    targetDirectory: ${project.build.directory}/generated-sources/sdk

validation:
  enabled: true
  failOnError: true

metrics:
  enabled: true
  outputFile: ${project.build.directory}/pipeline-metrics.json
```

### Configuration priority chain

```
CLI -D params        (highest)
     ↓
pipeline.yaml
     ↓
pom.xml <configuration>
     ↓
Built-in defaults    (lowest)
```

## Data flow

```
┌──────────────┐
│  pipeline.   │
│   yaml       │
└──────┬───────┘
       │ YamlConfigLoader
       ▼
┌──────────────┐    ┌────────────────────────┐
│ PipelineConfig├───► ConfigValidator         │
└──────┬───────┘    └────────────────────────┘
       │ PipelineAggregatorImpl.execute()
       ▼
┌──────────────────────────────────────────┐
│  Stage Loop (ordered by PipelineStage)   │
│                                          │
│  for each enabled StageConfig:           │
│    EtlTransformationAdapter  OR          │
│    ZetaTransformationAdapter             │
│    → ExecutionResult                     │
└─────────────────────┬────────────────────┘
                      │ (same workflow: generators join the phases)
                      ▼
┌──────────────────────────────────────────┐
│  Generator Loop (inside the workflow)    │
│                                          │
│  AbstractPipelineWorkflow places one     │
│  GeneratorWork per enabled generator in  │
│  the phase after its `after` stage       │
│  (psm 4, ui 3, esm 2 by default; final   │
│  "Generators" phase after asm2query):    │
│    GeneratorWorkFactory (ServiceLoader)  │
│    PsmModel | EsmModel | UiModel from    │
│      TransformationContext (no file)     │
│    own class loader per generator        │
│    Psm|Esm|UiGenerator.generateToDir...  │
│    → GeneratorResults (never fails the   │
│      phase; models are saved first)      │
└─────────────────────┬────────────────────┘
                      │
                      ▼
               PipelineResult
               (status, stages, generatorResults: SUCCESS|FAILED|SKIPPED,
                metrics, errors; FAILED when any generator FAILED)

```

`judo-pipeline:generate` runs the same GeneratorWork on models loaded from
`destination` (GeneratorRunner), in the current module's environment.

## Threading model

When `parallel: true` (ZETA engine only):

- Stages with no inter-dependencies run concurrently in a `ForkJoinPool`
- Stages that consume the output of an earlier stage wait for that stage to
  complete
- Generators run as Works in the phase after their `after` stage (never before their model is produced and
  validated: `esm` 2, `ui` 3, `psm` 4); a generator failure is recorded in `GeneratorResults`, it does not stop
  later phases. In the sequential layout the generator slot follows the `after` stage
- `PerformanceMetricsCollector` is thread-safe; each stage writes to its own
  `ExecutionResult`

## Build commands

```bash
# Full build (tests excluded by default for speed)
mvn install -DskipTests

# Build with unit tests
mvn install

# Build with comparison tests
mvn test -Dgroups=comparison

# Build with performance tests
mvn install -Pperformance

# Run tests only
mvn clean test

# Using wrapper
./mvnw clean install
```

### Maven profiles

| Profile | Purpose |
|---|---|
| `modules` | Active unless `-DskipModules=true`. Supplies the eleven-module reactor listed above. |
| `generate-checksum` | Checksum generation for the built artifacts. |
| `sign-artifacts` | GPG artifact signing via sign-maven-plugin. |
| `release-dummy` | Deploy to local `/tmp/` filesystem (testing). |
| `release-judong` | Deploy to JudoNG Nexus (`nexus.judo.technology`). |
| `release-central` | Deploy to Maven Central via OSSRH. |
| `generate-github-asciidoc-diagrams` | Generate HTML docs with PlantUML diagrams. |
| `update-source-code-license` | Update EPL-2.0 license headers in source files. |
| `performance` | Enables the benchmarking tests in `judo-pipeline-performance`. |

## ETL–Zeta model comparison

`judo-pipeline-testing` compares ETL and Zeta transformation outputs.
`PipelineComparator` does **order-independent** comparison — collections are
matched by identifier, not by position — and reports typed `ModelDifference`
values with context. Comparison modes:

- `STRICT` — all attributes and references must match exactly
- `STRUCTURAL` — element structure must match, annotation differences tolerated
  (default)
- `LENIENT` — major structural elements must match, minor differences allowed

```bash
# Run comparison tests
mvn test -Dgroups=comparison

# Full pipeline comparison
mvn test -pl judo-pipeline-testing -Dtest=FullPipelineComparisonTest

# Using helper script
./run-comparison.sh
```

## Test coverage by module

`judo-pipeline-api` carries the bulk of the unit tests: one per config type
(`PipelineConfig`, `StageConfig`, `DialectConfig`, `GeneratorConfig`,
`GeneratedFile`, `ValidationConfig`, `MetricsConfig`), one per enum
(`PipelineStatus`, `TransformationEngine`, `ComparisonMode`, `ErrorCategory`,
`PipelineStage`), the result and error models (`PipelineResult`,
`ExecutionResult`, `ExecutionMetrics`, `PipelineError`), config processing
(`YamlConfigLoader`, `ConfigValidator`, `ConfigException`,
`DiscriminatorEvaluator`, configuration inheritance), the aggregator itself
(`PipelineAggregator`, `PipelineAggregatorImpl`), and the four
`DiscriminatorContext` variants. `judo-pipeline-core` verifies the facade,
config translation and import wiring. `judo-pipeline-generators` covers the
adapter base, the SPI contract, `GeneratorResult`, the ESM/PSM/JSL adapters and
`TemplateLoader`. `judo-pipeline-testing` holds the comparator unit tests, the
full ETL-vs-Zeta `FullPipelineComparisonTest`, and JSON script-output format
validation. `judo-pipeline-performance` tests benchmark orchestration, metrics
collection, and synthetic model generation with size profiles.
`judo-tatami-workflow-pipeline` tests the ESM/PSM default workflows, the ETL,
Zeta and Java adapters, and one end-to-end integration test.

## Extension points

Generators are configured, not registered: add a `generators:` entry (`engine`, `type`, `uris`, …) and put any
extra helper jar in its `classpath:` list. The deprecated `GeneratorAdapter` SPI is no longer loaded by
`ServiceLoader` (JNG-6452). The one `ServiceLoader` hook is `GeneratorWorkFactory`
(`judo-tatami-workflow-pipeline` interface, `DefaultGeneratorWorkFactory` in `judo-tatami-workflow-pipeline-generator`).

## Technology stack

**Core:** Epsilon Runtime (ETL/EOL model transformation engine), Judo Zeta
(Java-native transformation engine), Eclipse Modeling Framework (EMF) as the
metamodel foundation. **Testing:** JUnit 5, Hamcrest, Mockito. **Build:** Maven
3.9.4+ with wrapper, Lombok annotation processing.

### Key dependency versions

```xml
<epsilon-runtime-version>2.8.0.20251022_112123_14c440b1_develop</epsilon-runtime-version>
<judo-tatami-core-version>1.1.4-SNAPSHOT</judo-tatami-core-version>
<judo-tatami-base-version>1.1.6-SNAPSHOT</judo-tatami-base-version>
<judo-tatami-jsl-version>1.1.4-SNAPSHOT</judo-tatami-jsl-version>
<judo-tatami-client-version>1.1.0-SNAPSHOT</judo-tatami-client-version>
<judo-zeta-version>1.0.0-SNAPSHOT</judo-zeta-version>
<judo-meta-psm-version>1.3.0-SNAPSHOT</judo-meta-psm-version>
<judo-meta-asm-version>1.1.4-SNAPSHOT</judo-meta-asm-version>
<judo-meta-esm-version>1.2.0-SNAPSHOT</judo-meta-esm-version>
<judo-meta-rdbms-version>1.0.2-SNAPSHOT</judo-meta-rdbms-version>
<judo-meta-liquibase-version>1.0.2-SNAPSHOT</judo-meta-liquibase-version>
<judo-meta-ui-version>1.1.0-SNAPSHOT</judo-meta-ui-version>
<judo-meta-script-version>1.0.2-SNAPSHOT</judo-meta-script-version>
<judo-meta-expression-version>1.0.5-SNAPSHOT</judo-meta-expression-version>
<judo-meta-keycloak-version>1.0.1-SNAPSHOT</judo-meta-keycloak-version>
<judo-meta-measure-version>1.0.2-SNAPSHOT</judo-meta-measure-version>
```

## Zeta transformation implementation

The Zeta transformation rules themselves live in the separate transformation
repositories (`judo-tatami-base`, `judo-tatami-client`, `judo-tatami-jsl`); this
project only orchestrates their execution. For rule implementation detail see
`TRANSFORMATION_PATTERNS.md` (ETL-to-Zeta conversion patterns),
`docs/transformation/` (per-stage documentation) and `docs/fix-specs/` (known
ETL-Zeta difference fixes).

### Key Zeta patterns (summary)

1. **Guards**: return `null` from the transform function to skip elements that
   don't match
2. **Inline consolidation**: combine several related ETL rules into a single
   Zeta rule
3. **ID convention**: use the `(psm/{sourceId})/{RuleName}` pattern for
   traceability
4. **`@Extends` with `@Primary` rules**: never use `@Extends` to reference
   another `@Primary` rule — extend `@Abstract` rules instead
5. **Thread-safe collections**: use synchronized helpers when running in
   parallel mode

### Performance

Expected Zeta speedup over ETL — `Psm2Asm`: ~30-45x faster;
`Rdbms2Liquibase`: ~40-50x faster.

## Important notes

1. **This is a pipeline aggregator** — transformation logic lives in separate
   repos (`judo-tatami-base`, etc.)
2. **`pipeline.yaml`** is the primary configuration mechanism for the new
   pipeline
3. **Legacy workflow modules** (`judo-tatami-workflow-pipeline*`) are maintained
   for backward compatibility
4. **ETL files remain the source of truth** for transformation logic in the
   transformation repos
5. **Model comparison** uses `PipelineComparator` with configurable modes
   (`STRICT`, `STRUCTURAL`, `LENIENT`)
6. **Zeta rules must cover all source types** — check both main types and
   subtypes

## Working agreements

1. Read the codebase for the relevant files and think the problem through first.
2. Check in before any major change and let the plan be verified.
3. Give a high-level explanation of what changed at every step.
4. Keep every task and code change as simple as possible — avoid massive or
   complex changes, touch as little code as possible. Everything is about
   simplicity.
5. Maintain a documentation file describing how the architecture works inside and
   out.
6. Never speculate about code you have not opened. If the user references a
   specific file, you MUST read it before answering. Investigate and read the
   relevant files BEFORE answering questions about the codebase; make no claims
   about code before investigating unless you are certain. Give grounded,
   hallucination-free answers.
7. Implement with TDD: write or update tests first to define expected behaviour,
   verify they fail, then write the minimal implementation to make them pass.
8. Apply DRY: extract reusable logic into separate classes, utilities, or
   components; if the same pattern appears in several places, refactor it into a
   shared helper.

## OpenSpec usage

This project uses OpenSpec for change management. See `openspec/AGENTS.md` for
creating proposals, the change workflow, and spec format conventions.

## Documentation

| Document | Description |
|----------|-------------|
| [User Guide](docs/user-guide.md) | Getting started, Maven plugin goals, CLI overrides |
| [API Reference](docs/api-reference.md) | Java API, enums, config classes, SPI interfaces |
| [Pipeline YAML Reference](docs/pipeline-yaml-reference.md) | Complete `pipeline.yaml` schema |
| [Architecture](docs/architecture.md) | Module structure, data flow, threading model |
| [Comparison Guide](docs/comparison-guide.md) | ETL vs Zeta output comparison |
| [Benchmark Guide](docs/benchmark-guide.md) | Performance benchmarking with synthetic models |
| [Migration Guide](docs/migration-guide.md) | Migrating from legacy tatami plugins |
| [Contributing](docs/contributing.md) | TDD guidelines, coding standards, PR checklist |
| [Debugging Guide](docs/debugging-guide.md) | Common issues and how to fix them |
| [Transformation Docs](docs/transformation/) | Per-stage transformation rule documentation |
| [Fix Specs](docs/fix-specs/) | ETL-Zeta difference fix specifications |

## Related projects

- **judo-zeta** — high-performance Zeta validation and transformation framework
- **judo-tatami-core** — shared transformation substrate (workflow engine,
  trace, transformation context)
- **judo-tatami-base** — PSM/ASM pipeline (psm2asm, asm2rdbms, rdbms2liquibase,
  etc.)
- **judo-tatami-client** — UI/client pipeline (esm2ui, ui-validation)
- **judo-tatami-jsl** — JSL language front-end (jsl2psm, jsl2ui)
- **judo-ng/models** — all metamodel definitions: **judo-meta-esm** (Enterprise
  Service Model), **judo-meta-psm** (Platform Specific Model), **judo-meta-asm**
  (Abstract Semantic Model), **judo-meta-rdbms**, **judo-meta-script**,
  **judo-meta-liquibase**, **judo-meta-keycloak**, **judo-meta-measure**,
  **judo-meta-expression** (and its ESM/PSM/ASM variants), **judo-meta-ui**
- **judo-community** — parent aggregator project

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.


## What Changes

Changes specific to `judo-tatami-pipeline` as part of the adopt-yaml-pipeline feature.
See design.md and tasks.md for implementation details.
