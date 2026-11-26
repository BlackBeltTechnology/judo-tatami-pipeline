# `PipelineMojo.java`

Goal `execute` — the plugin's primary goal. `@Mojo(name = "execute",
defaultPhase = COMPILE, requiresDependencyResolution = COMPILE, threadSafe = true)`.

Runs the full JUDO transformation pipeline from `pipeline.yaml` by delegating to
`PipelineFacade`, which drives `ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow`.
Configured generators are created and run by the workflow (`GeneratorWork`, placed by `after`), starting with their
phase and running beside the later phases (joined at the end; see change: JNG-6454), on the in-memory models of the context; this goal only supplies the Maven inputs. `GenerateMojo` runs them separately on saved models.

## Injected components

`MavenProject`, `RepositorySystem` (`@Component`), `RepositorySystemSession`,
`${project.remoteProjectRepositories}` and the `PluginDescriptor`. The repository
trio is handed to `MavenArtifactResolver` so `mvn:` model URIs resolve against the
build's own repositories. The plugin descriptor's realm is installed as the thread
context classloader before execution, so reflectively loaded generator engines
resolve from the plugin classpath.

## Parameters

| Property | Default | Effect |
|---|---|---|
| `pipeline.config` | `${project.basedir}/pipeline.yaml` | Config file to load. |
| `pipeline.esm` | — | ESM model path or `mvn:` URI. |
| `pipeline.engine` | — | Overrides engine; anything but `ETL`/`ZETA` → `MojoExecutionException`. |
| `pipeline.parallel` | — | Overrides the config's parallel flag. `Boolean`, so unset means "do not override". |
| `pipeline.modelVersion` | — | Version that replaces `$MODEL_VERSION_PLACEHOLDER$`. Unset or blank → YAML `modelVersion`, then `project.version` (`ModelVersions.resolve`); the raw value is normalized once in the workflow. |
| `pipeline.destination` | `${project.build.directory}/generated-resources/model` | Where models are written. |
| `pipeline.saveModels` | `true` | Gates saving on success only — a failed run always saves, for debugging. |
| `pipeline.writeResult` | `true` | Emits `target/pipeline-result.json`, the input `AggregateMojo` consumes. |
| `pipeline.failOnError` | `true` | Pipeline failure → `MojoFailureException`. |
| `pipeline.skip` | `false` | Skips execution entirely. |

## Contracts

- YAML load failure and ESM load failure raise `MojoExecutionException`; a pipeline
  that ran but failed raises `MojoFailureException` (only when `failOnError`).
- `writeResult` JSON is hand-escaped via a private `esc(String)`; the goal carries
  no JSON library, matching `AggregateMojo`'s hand-rolled reader.
- Turning off `writeResult` silently disables reactor aggregation downstream.

## Workflow factory (yaml-pipeline-adoption-blockers D2)

Step 6 is `PipelineWorkflowFactories.forEngine(engineToUse, esmModel)`. The facade passes its context into the workflow, so `facade.getTransformationContext()` holds the models and the save step (step 9) writes them; before, the lambda ignored the context and the save wrote nothing useful. A resolver registration (pipeline-generator-context-wiring 8.2) wraps this factory. Proof: `judo-pipeline-maven-plugin-test` (TP-26). See change: yaml-pipeline-adoption-blockers.

## Model version (yaml-pipeline-output-parity D3)

`@Parameter(property = "pipeline.modelVersion")` has no `defaultValue` (it would hide the YAML key). `applyOverrides` sets `PipelineConfig.modelVersion` to `ModelVersions.resolve(modelVersion, yaml.getModelVersion(), project.getVersion())`, raw; the workflow normalizes it once. The pre-run log line drops the version; after `facade.execute()` the mojo logs `ESM model version: <root version of the context EsmModel>` (the version actually used, a concrete ESM version wins). Legacy `-DmodelVersion` is not read: use `-Dpipeline.modelVersion`. Itest: `judo-pipeline-maven-plugin-test` execution `execute-northwind-zeta-model-version` (TP-9). See change: yaml-pipeline-output-parity.

## Generators (yaml-pipeline-generators D1b, D4)

When at least one generator is enabled (`GeneratorSupport.hasEnabledGenerators(parameters.getGenerators())`): `PluginRealmGuard.check(PipelineMojo.class.getClassLoader())` runs first (a `@ContextAccessor` class in the realm → `MojoExecutionException` naming the jar), `GeneratorSupport.environment(project, resolver, realm)` builds the `GeneratorEnvironment` and the `WorkflowFactory` is wrapped: `context.put(environment)` then delegate. No generators → no guard, no environment, no change. `reportResult` logs `Generator [OK|FAILED|SKIPPED] <name>`; the failure message appends `(failed generators: a, b)` and the `GENERATOR` errors. Models are saved before the throw (a FAILED result always saves). See change: yaml-pipeline-generators. Itest: `judo-pipeline-maven-plugin-test` execution `execute-northwind-zeta-generators` (TP-26: SDK, JAX-RS, React base + override dir, esm test template in one run) and `generate-northwind-zeta-sdk` (TP-27). The plugin expands YAML `${...}` from the project's model properties only (`buildPropertyMap`), not from `-D` user properties; the itest copies its YAML through resource filtering for that reason. Docs: `docs/pipeline-yaml-reference.md`, `docs/user-guide.md`, `docs/migration-guide.md`.

- Generator entries are validated with `ConfigValidator.validateGenerators` right after config load; any error → `MojoExecutionException` listing them, before any stage. See change: yaml-pipeline-generators (rank-10 review fix).
