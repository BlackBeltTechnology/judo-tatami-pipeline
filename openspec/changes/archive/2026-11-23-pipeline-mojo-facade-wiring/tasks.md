## 1. Simplify PipelineFacade

- [x] 1.1 Remove `List<GeneratorAdapter>` parameter from `PipelineFacade.withEsm()` and `withJsl()` factory methods
- [x] 1.2 Remove post-pipeline generator loop from `PipelineFacade.execute()`
- [x] 1.3 Add `getTransformationContext()` method — stores context created during `execute()`, returns it after
- [x] 1.4 Update `PipelineFacadeTest` — remove generator-related tests (3.4, 3.5, 3.6, 3.7), update factory method calls
- [x] 1.5 Add test — `getTransformationContext()` returns non-null after successful execution
- [x] 1.6 Add test — `getTransformationContext()` returns context after failed execution

## 2. GeneratorWorkConfig Data Class

- [x] 2.1 Create `GeneratorWorkConfig` class in `judo-pipeline-api` — fields: name, engine, type, after, uris (List<String>), targetDirectory, templateParameters (Map<String, String>)
- [x] 2.2 Add `generators` field to `PipelineParameters` — `@Singular("generator") List<GeneratorWorkConfig>`
- [x] 2.3 Update `ConfigTranslator.toPipelineParameters()` — translate `PipelineConfig.generators` into `GeneratorWorkConfig` list on `PipelineParameters`
- [x] 2.4 Write `ConfigTranslatorTest` — verify generator config translation (engine, type, after, uris, templateParameters)

## 3. Maven Artifact Resolver

- [x] 3.1 Create `MavenArtifactResolver` utility in `judo-pipeline-maven-plugin` — resolves file paths directly, `mvn:` URIs via Aether, supports `!path/inside.jar` sub-path extraction
- [x] 3.2 Add Maven component injections to `PipelineMojo` — `RepositorySystem`, `RepositorySystemSession`, `RemoteRepositories`, `PluginDescriptor`

## 4. PipelineMojo — ESM Input and Classloader

- [x] 4.1 Add `@Parameter esm` to `PipelineMojo` — file path or `mvn:` URI string
- [x] 4.2 Add `@Parameter modelVersion` with default `${project.version}`
- [x] 4.3 Add `setContextClassLoader()` — collect URLs from project compile classpath, plugin artifacts, plugin classrealm
- [x] 4.4 Implement ESM model loading — resolve URI, load `EsmModel`, extract model name and version

## 5. PipelineMojo — Facade Wiring

- [x] 5.1 Replace `PipelineAggregator.builder()` with `PipelineFacade.withEsm(config, factory)` — create `WorkflowFactory` lambda selecting `ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow`
- [x] 5.2 Call `setContextClassLoader()` before facade execution

## 6. PipelineMojo — Model Save

- [x] 6.1 Add `@Parameter destination` defaulting to `${project.build.directory}/generated-resources/model`
- [x] 6.2 Add `@Parameter saveModels` defaulting to `true`
- [x] 6.3 Implement save step — after `facade.execute()`, get `TransformationContext`, extract dialect list from `PipelineParameters`, call `DefaultWorkflowSave.saveModels()`
- [x] 6.4 Handle save-on-failure — ALWAYS save partial models on pipeline failure (regardless of `saveModels` flag), then throw `MojoFailureException`

## 7. Dependency Updates

- [x] 7.1 Add `judo-tatami-workflow` dependency to `judo-pipeline-maven-plugin` pom.xml
- [x] 7.2 Verify `mvn compile` succeeds for both `judo-pipeline-core` and `judo-pipeline-maven-plugin`
