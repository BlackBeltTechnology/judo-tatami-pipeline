# `PipelineFacadeTest.java`

Spec for `PipelineFacade.withEsm(PipelineConfig, WorkflowFactory)` — the entry
point `PipelineMojo` and the Java API both go through. The `WorkflowFactory` is
always a lambda, so no transformation runs; the test observes ordering and error
handling only.

- **Creation order.** A recording factory appends `"workflow-created"` then the
  returned workflow appends `"pipeline-started"`; `execute()` must produce
  exactly that sequence and a `PipelineStatus.SUCCESS` result. Asserted for a
  `ZETA` config and again for an `ETL` config — engine selection must not change
  the facade's own control flow.
- **Null rejection.** `withEsm(config, null)` and `withEsm(null, factory)` both
  throw `IllegalArgumentException`, and the message names the offending
  parameter (`"factory"` / `"config"`). Validation happens at construction, not
  at `execute()`.
- **Failure containment.** A workflow whose `start()` throws
  `IllegalStateException` must NOT propagate. `execute()` returns
  `PipelineStatus.FAILED` with exactly one `PipelineError`, category
  `ErrorCategory.TRANSFORMATION`, message containing the cause text. Callers may
  rely on `execute()` never throwing for a transformation failure.
- **Context lifecycle.** `getTransformationContext()` returns `null` before
  `execute()`, and a non-null `TransformationContext` after — after a *failed*
  run too, so a caller can inspect partial models produced before the failure.

`@BeforeEach` builds `defaultConfig`: `ZETA`, `parallel=false`, single enabled
`ESM2PSM` stage. Tests that need another shape build their own.

## Failure handling tests (yaml-pipeline-adoption-blockers)

`saveOnFailureWritesEsm` (TP-20), `runtimeExceptionBecomesFailed` + `failedReportBecomesFailed` (TP-21), `reportStatusDecidesTheResult`. Uses `NorthwindEsmModel.fullDemo()` and `DefaultWorkflowSave`. See change: yaml-pipeline-adoption-blockers.
