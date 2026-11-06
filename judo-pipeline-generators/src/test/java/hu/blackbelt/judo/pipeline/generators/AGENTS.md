# `hu.blackbelt.judo.pipeline.generators` — generator adapter tests

Tests the `GeneratorEngineAdapter` implementations without the generator engines
on the test classpath: every `generate()` test therefore asserts the *failure
contract* (a `FAILED` `GeneratorResult`, never a thrown exception) and the
template-matching / routing logic, which is where the real branching lives.

| File | Purpose |
|---|---|
| `EsmGeneratorAdapterTest.java` | Spec for `EsmGeneratorAdapter`. `supports()` matches `judo-esm-fullstack-project-template` and, case-insensitively, any name containing `esm`; null and empty are false. `generate()` returns `GeneratorStatus.FAILED` naming the missing ESM model when the context lacks `esmModel`, is null, or is not a `Map` — it never throws. |
| `GeneratorEngineAdapterTest.java` | Contract test for the `GeneratorEngineAdapter<T>` interface defaults via an inner `TestAdapter`. `failResult(msg)` → `FAILED`, message carried, artifacts empty not null. `successResult(paths)` → `SUCCESS`, empty list allowed. `resolveTargetDir()` honours an absolute `targetDirectory`, defaults when it is empty or null, resolves a relative value against the base dir. |
| `JslGeneratorAdapterTest.java` | Spec for `JslGeneratorAdapter`, which is a *router*, not a generator. `supports()` matches explicit JSL templates and any name containing `jsl`; null is false. `generate()` delegates to the injected `PsmGeneratorAdapter` or `UiGeneratorAdapter` by model presence; when both `psmModel` and `uiModel` exist the **template name decides**. Neither model, or a null context, yields `FAILED`. |
| `PsmGeneratorAdapterTest.java` | Spec for `PsmGeneratorAdapter`. `supports()` matches the known PSM template names and, case-insensitively, any name containing `psm`; null is false. With no PSM generator engine on the classpath, `generate()` returns `FAILED` with an explanatory message for a missing `psmModel`, a null context, and an empty context map. |
| `TemplateLoaderTest.java` | Spec for `TemplateLoader` — resolves a generator template URI from the config map or the classpath → see `TemplateLoaderTest.AGENTS.md`. |
