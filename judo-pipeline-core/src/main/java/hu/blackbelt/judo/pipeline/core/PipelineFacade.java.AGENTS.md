# `PipelineFacade.java`

`PipelineAggregator` implementation that delegates a whole run to the workflow
pipeline. Bridge from the YAML-driven `PipelineConfig` API to
`AbstractPipelineWorkflow`.

## Construction

- `PipelineFacade.withEsm(PipelineConfig, WorkflowFactory)` — ESM-rooted pipelines.
- `PipelineFacade.withJsl(PipelineConfig, WorkflowFactory)` — JSL-rooted pipelines.
- Private constructor rejects a null config or factory with `IllegalArgumentException`.
- Both factory methods currently build the same object; the distinction is the
  workflow the caller supplies, not facade behaviour.

## `execute()`

1. `ConfigTranslator.toPipelineParameters(config)` → `PipelineParameters`.
2. Creates one `TransformationContext(null)` and stores it on the instance.
3. `workflowFactory.create(parameters, context)` → `WorkflowRunner`, then `run()`.
   Generators are `Work` classes inside that workflow, not a separate phase here.
4. An `IllegalStateException` from `run()` is caught, logged via `@Slf4j`, and
   converted into one `PipelineError` with category `ErrorCategory.TRANSFORMATION`.
   Any other exception propagates uncaught.
5. Returns a `PipelineResult` whose status is `SUCCESS` or `FAILED` — never
   `PARTIAL` — with **empty** `executionResults` and `generatorResults`. Callers
   must not read per-stage results off the facade result.

## `getTransformationContext()`

Returns null until `execute()` has been called. Afterwards it holds every model
produced before the failure point, so it is the supported way to save models
after a failed run.

## Unsupported operations

- `executeStage(String)` → `UnsupportedOperationException`; use the workflow directly.
- `setEngine(TransformationEngine)` → `UnsupportedOperationException`; engine is a
  config-time choice, not a runtime switch as on `PipelineAggregatorImpl`.

## Failure handling (yaml-pipeline-adoption-blockers D4)

- `workflowFactory.create` and `runner.run()` run in one try: `IllegalStateException` → message as is; any other `RuntimeException` → `<class name>: <message>` + ERROR stack; a returned `WorkReport` with status FAILED → error from `report.getError()` (`IllegalStateException` keeps its message), "Pipeline workflow reported FAILED" when none. All → `PipelineStatus.FAILED` with one `TRANSFORMATION` `PipelineError`. `Error` still propagates. The facade's `TransformationContext` is kept for the caller's save.
- Compatible with pipeline-generator-context-wiring 3.1 (workflow returns FAILED instead of throwing): both paths end FAILED. Tests: `PipelineFacadeTest` TP-20/21. See change: yaml-pipeline-adoption-blockers.
