# `hu.blackbelt.judo.pipeline.core` — core unit tests

Tests the translation and execution layer: `ConfigTranslator` (declarative
`PipelineConfig` → `PipelineParameters`) and `PipelineFacade` (the
`PipelineAggregator` implementation), plus a compile-time reachability guard for
the `judo-tatami-workflow-pipeline` types. No real transformation runs — the
workflow is always a lambda `WorkflowFactory`.

| File | Purpose |
|---|---|
| `ConfigTranslatorTest.java` | Pins `ConfigTranslator`'s `PipelineConfig` → `PipelineParameters` mapping → see `ConfigTranslatorTest.AGENTS.md`. |
| `ImportVerificationTest.java` | Compile-time reachability guard for workflow-pipeline types (`AbstractPipelineWorkflow`, `ZetaPipelineWorkflow`, `EpsilonPipelineWorkflow`, `PipelineParameters`, `TransformationContext`) across the module boundary → see `ImportVerificationTest.java.AGENTS.md` |
| `PipelineFacadeTest.java` | Spec for `PipelineFacade.withEsm(config, factory)` — creation order, null rejection, failure containment, context lifecycle → see `PipelineFacadeTest.AGENTS.md`. |
