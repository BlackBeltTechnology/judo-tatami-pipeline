# AGENTS.md — `hu.blackbelt.judo.pipeline.plugin` (judo-pipeline-maven-plugin)

The six Mojos of the `judo-pipeline-maven-plugin` plus the `mvn:` URI resolver they
share. Every Mojo honours `-Dpipeline.skip` and reads `pipeline.yaml` from
`${project.basedir}` unless `-Dpipeline.config` overrides it; they differ in whether
`failOnError` defaults to true.

| File | Purpose |
|---|---|
| `AggregateMojo.java` | Goal `aggregate`, phase `verify`, `aggregator = true`, thread-safe. Walks every reactor project, reads each `target/pipeline-result.json` written by `execute`, writes `${project.build.directory}/pipeline-results-aggregate.json`. JSON parsed and escaped by hand — no JSON library — so unexpected shapes fall back to defaults. `pipeline.failOnError` defaults `false`. |
| `BenchmarkMojo.java` | Goal `benchmark`, phase `verify`, `requiresDependencyResolution = COMPILE`, and the only Mojo here declared `threadSafe = false`. Parameters: `pipeline.benchmarkMode` (`synthetic`/`real`/`both`, default `synthetic`), `pipeline.benchmarkSizes` (default `10,100,500,1000`), `pipeline.benchmarkIterations` (default `3`), `pipeline.memoryProfiling`, `pipeline.htmlReport` (skipped when unset), `pipeline.benchmarkOutput`. |
| `CompareMojo.java` | Goal `compare`, phase `verify`, thread-safe. Runs the pipeline in both ETL and Zeta mode and diffs the resulting models to prove Zeta matches the ETL baseline. `pipeline.comparisonMode` takes `STRICT`/`STRUCTURAL`/`LENIENT`, default `STRUCTURAL`; `pipeline.basedir` roots relative model paths; `pipeline.json` switches stdout to JSON. `failOnError` defaults `true`, so any difference breaks the build. |
| `GenerateMojo.java` | Goal `generate`, phase `generate-sources`, thread-safe. Runs only the `generators:` block of `pipeline.yaml`, never a transformation stage — regenerates code from existing models. `pipeline.generator` narrows to one template name; `pipeline.discriminator` overrides its expression. `failOnError` defaults `false`. |
| `MavenArtifactResolver.java` | Turns an artifact reference into a local `File`. Exports `resolve(String url)` and static `extractFromArchive(File, String)`. Accepts a plain path (returned as-is), `mvn:groupId:artifactId:version` (via Aether), and `mvn:…!path/inside.jar` (resolved then extracted). Every failure surfaces as `IOException`, never as a Maven exception. |
| `PipelineMojo.java` | Goal `execute`, phase `compile`, thread-safe — the plugin's primary goal. Delegates to `PipelineFacade`. `pipeline.engine` rejects anything but `ETL`/`ZETA`; a failed run saves models regardless of `saveModels`. → see `PipelineMojo.java.AGENTS.md` |
| `ValidateMojo.java` | Goal `validate`, phase `validate`, thread-safe. Loads and checks `pipeline.yaml` — stage names, engine values, generator templates — without running a transformation, so it needs no dependency resolution. `failOnError` defaults to `true`, making it the cheap CI pre-check that fails before any model is touched. |
