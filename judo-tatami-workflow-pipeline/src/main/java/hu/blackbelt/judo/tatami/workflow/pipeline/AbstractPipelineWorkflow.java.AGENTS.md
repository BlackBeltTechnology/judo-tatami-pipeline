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

## Model version placeholder (yaml-pipeline-output-parity D2)

- `loadEsmModel` replaces the ESM root version when it equals `WorkflowHelper.MODEL_VERSION_PLACEHOLDER`: `root.setVersion(ModelVersions.normalize(parameters.getModelVersion()))`. `parameters` is set by `super(...)` before the subclass constructor loads the ESM, so Zeta and Epsilon workflows both replace it at construction.
- The only `normalize` call of a run: one timestamp for every output. A concrete or null root version is kept (legacy NPE on null is a deliberate divergence). `loadPsmModel` is unchanged (no production PSM entry).
- Tests: `PipelineModelVersionTest` (TP-7/8), `YamlPipelineOutputParityTest` (TP-6). See change: yaml-pipeline-output-parity.
