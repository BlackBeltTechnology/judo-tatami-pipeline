# AGENTS.md — `hu.blackbelt.judo.pipeline.generators` (judo-pipeline-generators)

`GeneratorEngineAdapter` implementations wrapping the ESM/PSM/UI generator engines,
the JSL router that has no engine of its own, and the template URI resolver.
All three engine adapters invoke their engine reflectively, so the engine JARs are
optional at compile time.

| File | Purpose |
|---|---|
| `EsmGeneratorAdapter.java` | Adapter over `EsmGenerator.execute(EsmGeneratorParameter)`. `supports` matches only `"judo-esm-fullstack-project-template"`. Reads key `"esmModel"`; non-`EsmModel` value yields `failResult`, not an exception. Iterates actor types, filters by SpEL discriminator, writes one sub-directory per actor type. Missing engine class or unparseable discriminator → `PipelineException`. @Deprecated(forRemoval = true), points to `GeneratorWork` (judo-tatami-workflow-pipeline-generator). See change: yaml-pipeline-generators (D7). |
| `GeneratorEngineAdapter.java` | Typed extension of `GeneratorAdapter` SPI; adds `resolveTargetDir(config, discriminator, baseDir)`, `failResult(String)`, `successResult(List<String>)` defaults → see `GeneratorEngineAdapter.java.AGENTS.md` @Deprecated(forRemoval = true), points to `GeneratorWork` (judo-tatami-workflow-pipeline-generator). See change: yaml-pipeline-generators (D7). |
| `JslGeneratorAdapter.java` | Router to `uiAdapter`/`psmAdapter`; no model → `FAILED` `jsl2psm`/`jsl2ui` → see `JslGeneratorAdapter.java.AGENTS.md` @Deprecated(forRemoval = true), points to `GeneratorWork` (judo-tatami-workflow-pipeline-generator). See change: yaml-pipeline-generators (D7). |
| `PsmGeneratorAdapter.java` | Adapter over `PsmGenerator.execute(PsmGeneratorParameter)`. `supports` matches `judo-psm-generator-sdk-core`, `-jaxrs`, `-restassured`, `-report`. Reads key `"psmModel"`; non-`PsmModel` value yields `failResult`. Converts the engine's native result into `GeneratorResult` artifacts, falling back to the target directory path when the engine reports none. @Deprecated(forRemoval = true), points to `GeneratorWork` (judo-tatami-workflow-pipeline-generator). See change: yaml-pipeline-generators (D7). |
| `TemplateLoader.java` | `resolve(templateName, configMap)` → `URI` via `templateUri`/`templateDir`/classpath; `HashMap` cache not thread-safe → see `TemplateLoader.java.AGENTS.md` @Deprecated(forRemoval = true), points to `GeneratorWork` (judo-tatami-workflow-pipeline-generator). See change: yaml-pipeline-generators (D7). |
| `UiGeneratorAdapter.java` | Adapter over `UiGenerator.execute(UiGeneratorParameter)`. `supports` matches `judo-ui-react-template`, `judo-ui-typescript-rest-template`, `judo-ui-e2e-template`, `judo-ui-flutter-template`. Reads key `"uiModel"`; a non-`UiModel` value yields `failResult`. Iterates applications (not actor types) and writes one sub-directory per application. @Deprecated(forRemoval = true), points to `GeneratorWork` (judo-tatami-workflow-pipeline-generator). See change: yaml-pipeline-generators (D7). |
