# AGENTS.md — `hu.blackbelt.judo.pipeline.core` (judo-pipeline-core)

Bridge between the YAML-driven `PipelineConfig` API and the workflow pipeline:
config translation, the executing façade, and the two seams that make it testable.

| File | Purpose |
|---|---|
| `ConfigTranslator.java` | Stateless mapper turning `PipelineConfig` into workflow `PipelineParameters`. Exports static `toPipelineParameters(PipelineConfig)`. Each `PipelineStage` becomes an `ignoreXxx` flag — stage absent from config counts as ignored, so an empty stage list disables everything. Dialects come only from `ASM2RDBMS` stage, falling back to `DEFAULT_DIALECT = "hsqldb"`. `ASM2QUERY` maps to `ignoreAsm2Query` (absent or disabled = ignored, like every stage). See change: persisted-query-model. |
| `PipelineFacade.java` | `PipelineAggregator` delegating a whole run to the workflow. Built via `withEsm` / `withJsl`; null config or factory → `IllegalArgumentException`. `executeStage` and `setEngine` throw `UnsupportedOperationException` — engine comes from config only. → see `PipelineFacade.java.AGENTS.md` |
| `WorkflowFactory.java` | `@FunctionalInterface` seam creating the runnable workflow. Exports `create(PipelineParameters, TransformationContext)` returning a `WorkflowRunner`. Production callers supply a `ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow`; tests stub it, which is why `PipelineFacade` takes it as a constructor argument rather than instantiating a workflow. |
| `WorkflowRunner.java` | `@FunctionalInterface` wrapper over `AbstractPipelineWorkflow.startPipeline()`. Exports `run()` returning a `WorkReport` that may be null even on success — callers must not treat null as failure. Failure is signalled by `IllegalStateException`, the only exception `PipelineFacade.execute()` catches. |
| `package-info.java` | Package javadoc declaring `hu.blackbelt.judo.pipeline.core` as the façade layer over the workflow pipeline. Carries no types. |
