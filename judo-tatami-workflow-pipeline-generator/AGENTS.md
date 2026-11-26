# AGENTS.md — `judo-tatami-workflow-pipeline-generator`

Plain jar (not an OSGi bundle; same split as `judo-tatami-workflow-pipeline-etl`). Generator support of the pipeline workflow: the generic `GeneratorWork` that renders PSM / ESM / UI templates on the models of the `TransformationContext`. Found by `AbstractPipelineWorkflow` via `ServiceLoader<GeneratorWorkFactory>`; dependency of `judo-pipeline-maven-plugin`. Epsilon-free (engines carry no `epsilon-runtime-execution`).
Implemented: `GeneratorWork` + `DefaultGeneratorWorkFactory` (`META-INF/services`), `GeneratorEnvironment`, `TemplateUriResolver`, `GeneratorClassLoaders`, `PluginRealmGuard`, `GeneratorEngines`, `GeneratorRunner` (generate-goal logic; mojo wiring is later). Tests use the in-memory Northwind models and templates under `src/test/resources/generator-templates`. See change: yaml-pipeline-generators.

| File | Purpose |
| --- | --- |
| `pom.xml` | Jar module. Compile deps: `judo-tatami-workflow-pipeline`, `judo-pipeline-api` (`${revision}`), `judo-psm-generator-engine`, `judo-esm-generator-engine`, `judo-ui-generator-engine`, `judo-generator-commons` (versions from root dependencyManagement; no exclusions needed after D1a). Lombok/slf4j `provided`; junit + assertj test. Listed after `judo-tatami-workflow-pipeline` in the root `modules` profile. See change: yaml-pipeline-generators. |
| `pom.xml` (enforcer) | `maven-enforcer-plugin` `ban-epsilon` (validate, `bannedDependencies`, `searchTransitive`): `hu.blackbelt.epsilon:*`, `org.eclipse.epsilon:*`, `*:*-etl`, `*:*.model.northwind` in compile/runtime fail the build. Northwind ESM model is test scope with Epsilon excluded. Same rule in `judo-pipeline-maven-plugin` and `judo-pipeline-generators`. See change: yaml-pipeline-generators. |
| `src/test/resources/generator-templates/` | Handlebars test templates `{psm,esm,ui}` (descriptor, per-model, per-actor/application, `base/` + `override/`). See change: yaml-pipeline-generators. |
| `src/test/helper-src/` | Sources of two helper jars (`@TemplateHelper` + `@ContextAccessor`, variants `a`, `b`), compiled and jarred at test time by `HelperJars` (javax.tools). See change: yaml-pipeline-generators. |
