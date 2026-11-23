# `AbstractPipelineWorkflow.java`

Base workflow orchestrator defining the pipeline stage flow, model loaders (`loadEsmModel`, `loadPsmModel`) and factory hooks for validation/transformation Works across Epsilon and Zeta.
Exports `startPipeline()`, `getTransformationContext()`, `getParameters()`, `getMetrics()`. Subclasses implement `setupWorkParameters()`.

**Stage order (sequential flow):** validateEsm → esm2psm → esm2ui → validatePsm → psm2asm → …

**Parallel flow:** "Source Validations" holds ESM validation only. "ESM Transformations" runs next. New "PSM Validations" stage follows it, so PSM exists when validated.

**Bug fix:** PSM validation used to run in "Source Validations" before `esm2psm`. With ESM input and `validateModels(true)` it always failed ("PSM Model does not found"). PSM validation now runs after `esm2psm`.

See change: split-etl-artifacts.

## Context injection (yaml-pipeline-adoption-blockers D1)

- `protected AbstractPipelineWorkflow(PipelineParameters, TransformationContext)`: `Objects.requireNonNull` on the context; `(PipelineParameters)` delegates with `new TransformationContext(null)`.
- `loadEsmModel` / `loadPsmModel` put the model and set `transformationContext.setModelName(<root namespace model name>)` (as legacy `WorkflowHelper`), so saved files are `<modelName>-esm.model` for every caller. No root element: name untouched.
- Why: `PipelineFacade` hands its context to the factory; a workflow with a private context left the facade (and the mojo save) with an empty context. Tests: `PipelineWorkflowFactoriesTest` (TP-17/18/22/24), `ContextInjectionParityTest` (TP-19/31). See change: yaml-pipeline-adoption-blockers.
