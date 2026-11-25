# AGENTS.md — `hu.blackbelt.judo.pipeline.plugin` (judo-pipeline-maven-plugin)

The six Mojos of the `judo-pipeline-maven-plugin` plus the `mvn:` URI resolver they
share. Every Mojo honours `-Dpipeline.skip` and reads `pipeline.yaml` from
`${project.basedir}` unless `-Dpipeline.config` overrides it; they differ in whether
`failOnError` defaults to true.

| File | Purpose |
|---|---|
| `AggregateMojo.java` | Goal `aggregate`, phase `verify`, `aggregator = true`, thread-safe. Walks every reactor project, reads each `target/pipeline-result.json` written by `execute`, writes `${project.build.directory}/pipeline-results-aggregate.json`. JSON parsed and escaped by hand — no JSON library — so unexpected shapes fall back to defaults. `pipeline.failOnError` defaults `false`. |
| `BenchmarkMojo.java` | Goal `benchmark`, `threadSafe = false`; drives `pipeline.benchmarkMode`/`benchmarkSizes`/`benchmarkIterations`/`memoryProfiling`/`htmlReport`/`benchmarkOutput` → see `BenchmarkMojo.java.AGENTS.md` |
| `CompareMojo.java` | Goal `compare`: ETL vs Zeta diff, `pipeline.comparisonMode` `STRICT`/`STRUCTURAL`/`LENIENT`, default `STRUCTURAL`; `failOnError` default `true` → see `CompareMojo.java.AGENTS.md` |
| `GenerateMojo.java` | Goal `generate`, phase `generate-sources`, thread-safe. Runs only the `generators:` block of `pipeline.yaml`, never a transformation stage — regenerates code from existing models. `pipeline.generator` narrows to one template name; `pipeline.discriminator` overrides its expression. `failOnError` defaults `false`. |
| `MavenArtifactResolver.java` | Turns an artifact reference into a local `File`. Exports `resolve(String url)` and static `extractFromArchive(File, String)`. Accepts a plain path (returned as-is), `mvn:groupId:artifactId:version` (via Aether), and `mvn:…!path/inside.jar` (resolved then extracted). Every failure surfaces as `IOException`, never as a Maven exception. |
| `PipelineMojo.java` | Goal `execute`, phase `compile`, thread-safe — the plugin's primary goal. Delegates to `PipelineFacade`. `pipeline.engine` rejects anything but `ETL`/`ZETA`; a failed run saves models regardless of `saveModels`. → see `PipelineMojo.java.AGENTS.md` Workflow factory is `PipelineWorkflowFactories.forEngine(engine, esmModel)` (no inline lambda), so the facade context is the one the workflow filled and is what gets saved. See change: yaml-pipeline-adoption-blockers. `modelVersion` has no `defaultValue`: `applyOverrides` passes raw `ModelVersions.resolve(param, yaml, project.version)` (param > YAML > project, blank = unset); post-run log `ESM model version: <root version>` from the context `EsmModel`; the pre-run log has no version. See change: yaml-pipeline-output-parity. |
| `ValidateMojo.java` | Goal `validate`, phase `validate`, thread-safe. Loads and checks `pipeline.yaml` — stage names, engine values, generator templates — without running a transformation, so it needs no dependency resolution. `failOnError` defaults to `true`, making it the cheap CI pre-check that fails before any model is touched. |
