# `hu.blackbelt.judo.pipeline.core` — core unit tests

Tests the translation and execution layer: `ConfigTranslator` (declarative
`PipelineConfig` → `PipelineParameters`) and `PipelineFacade` (the
`PipelineAggregator` implementation), plus a compile-time reachability guard for
the `judo-tatami-workflow-pipeline` types. No real transformation runs — the
workflow is always a lambda `WorkflowFactory`.

| File | Purpose |
|---|---|
| `ConfigTranslatorTest.java` | Pins `ConfigTranslator`'s `PipelineConfig` → `PipelineParameters` mapping → see `ConfigTranslatorTest.AGENTS.md`. `QueryStageMapping` nested class: `ASM2QUERY` enabled / absent / disabled / without `ASM2EXPRESSION` → `ignoreAsm2Query`. See change: persisted-query-model. |
| `ImportVerificationTest.java` | Compile-time reachability guard for workflow-pipeline types (`AbstractPipelineWorkflow`, `ZetaPipelineWorkflow`, `EpsilonPipelineWorkflow`, `PipelineParameters`, `TransformationContext`) across the module boundary → see `ImportVerificationTest.java.AGENTS.md` |
| `ModelVersionConfigTest.java` | TP-11: YAML `modelVersion: ${project.version}` expands, reaches `PipelineParameters` raw; absent key = null; `PipelineConfig.equals`/`hashCode`/`toString` include `modelVersion`. See change: yaml-pipeline-output-parity. |
| `PersistedQueryBootTest.java` | TP-60: Zeta pipeline with the shipped `pipeline-full.yaml` on Northwind, saved; Guice `JudoModelLoader.loadFromDirectory(..., loadKeycloak=false)` succeeds, `-query.model` restores via `QueryModelPersistence.load` with 0 unresolved references and matching stamps, `QueryModelLoadOrBuild` mode `LOAD` restores it. Test-scope `judo-runtime-core-guice`. See change: persisted-query-model. |
| `PipelineWorkflowFactoriesTest.java` | TP-17/18/22/23/24 on Northwind: facade over `PipelineWorkflowFactories.forEngine(ZETA, esm)` saves every context model under the model name (no `null-`); factory fills the passed context and a wrapping factory's marker is in it during the run; null context → `NullPointerException`; `DefaultWorkflowSave` of an empty context warns; YAML pipeline validates PSM after esm2psm and before psm2asm (timed works + "PSM Validations" phase order, both modes). See change: yaml-pipeline-adoption-blockers. |
| `QueryStagePipelineTest.java` | TP-3/4/5/56: YAML → `YamlConfigLoader` → `ConfigTranslator` → `ZetaPipelineWorkflow` → `DefaultWorkflowSave` on Northwind; query file written with `asm2query`+`asm2expression`, none when the stage is omitted, skipped (WARN) without `psm2asm` or without `asm2expression`, in both modes. See change: persisted-query-model. |
| `PipelineFacadeTest.java` | Spec for `PipelineFacade.withEsm(config, factory)` — creation order, null rejection, failure containment, context lifecycle → see `PipelineFacadeTest.AGENTS.md`. TP-20/21: save-on-failure writes the ESM from the facade context; non-`IllegalStateException` and returned FAILED report → FAILED `TRANSFORMATION` result, context kept. See change: yaml-pipeline-adoption-blockers. |
| `YamlPipelineOutputParityTest.java` | TP-3/4/5/6: Zeta facade over Northwind: esm2ui on saves `-ui.model` + `-ui.json`, off saves no `-ui.*`; run reported FAILED after esm2ui still saves `-ui.model`; `modelVersion` in {1.2.3, 1.0.0-SNAPSHOT, blank, null}: no placeholder in any saved file, one identical version in ESM/ASM/RDBMS/Liquibase. See change: yaml-pipeline-output-parity. |
