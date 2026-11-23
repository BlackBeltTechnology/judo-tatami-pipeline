# `PipelineMojo.java`

Goal `execute` — the plugin's primary goal. `@Mojo(name = "execute",
defaultPhase = COMPILE, requiresDependencyResolution = COMPILE, threadSafe = true)`.

Runs the full JUDO transformation pipeline from `pipeline.yaml` by delegating to
`PipelineFacade`, which drives `ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow`.
Generators execute as `Work` classes *inside* that workflow, in parallel with the
transformation stages — not as a separate post-pass as in `GenerateMojo`.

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
| `pipeline.modelVersion` | `${project.version}` | Version stamped on saved models. |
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
