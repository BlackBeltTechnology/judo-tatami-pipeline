# `hu.blackbelt.judo.pipeline.core` — core unit tests

Tests the translation and execution layer: `ConfigTranslator` (declarative
`PipelineConfig` → `PipelineParameters`) and `PipelineFacade` (the
`PipelineAggregator` implementation), plus a compile-time reachability guard for
the `judo-tatami-workflow-pipeline` types. No real transformation runs — the
workflow is always a lambda `WorkflowFactory`.

| File | Purpose |
|---|---|
| `ConfigTranslatorTest.java` | Pins `ConfigTranslator`'s `PipelineConfig` → `PipelineParameters` mapping → see `ConfigTranslatorTest.AGENTS.md`. |
| `ImportVerificationTest.java` | Single-assertion guard that `judo-pipeline-core` can reach the workflow-pipeline types across the module boundary: `AbstractPipelineWorkflow`, `ZetaPipelineWorkflow`, `EpsilonPipelineWorkflow`, `PipelineParameters`, `TransformationContext`. Compile-time dependency check expressed as a runtime `isNotNull()`; it fails as a build error when a POM dependency or an OSGi export is dropped, long before any behavioural test reaches it. |
| `PipelineFacadeTest.java` | Spec for `PipelineFacade.withEsm(config, factory)` — creation order, null rejection, failure containment, context lifecycle → see `PipelineFacadeTest.AGENTS.md`. |
