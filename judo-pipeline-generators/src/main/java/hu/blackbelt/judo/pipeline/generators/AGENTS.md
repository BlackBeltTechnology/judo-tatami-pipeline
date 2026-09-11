# AGENTS.md — `hu.blackbelt.judo.pipeline.generators` (judo-pipeline-generators)

`GeneratorEngineAdapter` implementations wrapping the ESM/PSM/UI generator engines,
the JSL router that has no engine of its own, and the template URI resolver.
All three engine adapters invoke their engine reflectively, so the engine JARs are
optional at compile time.

| File | Purpose |
|---|---|
| `EsmGeneratorAdapter.java` | Adapter over `EsmGenerator.execute(EsmGeneratorParameter)`. `supports` matches only `"judo-esm-fullstack-project-template"`. Reads key `"esmModel"`; non-`EsmModel` value yields `failResult`, not an exception. Iterates actor types, filters by SpEL discriminator, writes one sub-directory per actor type. Missing engine class or unparseable discriminator → `PipelineException`. |
| `GeneratorEngineAdapter.java` | Typed extension of the `GeneratorAdapter` SPI, `GeneratorEngineAdapter<T>` where `T` is the discriminator element type. Adds defaults `resolveTargetDir(config, discriminator, baseDir)` (sub-directory named after discriminator element), `failResult(String)`, `successResult(List<String>)`. `generate` receives pipeline's resolved models `Map` as `context`, so implementations extract their own model key. |
| `JslGeneratorAdapter.java` | Router, not an engine — JSL models reach code generation only as PSM or UI. `supports` accepts `judo-jsl-fullstack-project-template`, `judo-jsl-springboot-template`, or any template whose lowercased name contains `"jsl"`. `generate` prefers `uiAdapter` for a UI-bearing template with `"uiModel"`, else `psmAdapter` when `"psmModel"` present, else UI. Neither model → `FAILED` naming `jsl2psm`/`jsl2ui`. |
| `PsmGeneratorAdapter.java` | Adapter over `PsmGenerator.execute(PsmGeneratorParameter)`. `supports` matches `judo-psm-generator-sdk-core`, `-jaxrs`, `-restassured`, `-report`. Reads key `"psmModel"`; non-`PsmModel` value yields `failResult`. Converts the engine's native result into `GeneratorResult` artifacts, falling back to the target directory path when the engine reports none. |
| `TemplateLoader.java` | Resolves a template name to a `URI` for the engine adapters. Exports `resolve(templateName, configMap)` and the config keys `CONFIG_KEY_TEMPLATE_URI = "templateUri"`, `CONFIG_KEY_TEMPLATE_DIR = "templateDir"`. Resolution order: `templateUri`, `templateDir`, classpath `/{name}/template.yaml`, `/{name}/descriptor.yaml`. Caches resolved URIs in plain `HashMap` — not thread-safe. Unresolvable or unreachable URI → `PipelineException`. |
| `UiGeneratorAdapter.java` | Adapter over `UiGenerator.execute(UiGeneratorParameter)`. `supports` matches `judo-ui-react-template`, `judo-ui-typescript-rest-template`, `judo-ui-e2e-template`, `judo-ui-flutter-template`. Reads key `"uiModel"`; a non-`UiModel` value yields `failResult`. Iterates applications (not actor types) and writes one sub-directory per application. |
