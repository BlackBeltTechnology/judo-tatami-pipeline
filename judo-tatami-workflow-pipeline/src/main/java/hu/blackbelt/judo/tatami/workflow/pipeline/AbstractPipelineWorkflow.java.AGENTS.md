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

## Generators (yaml-pipeline-generators D1, D3)

- `findGeneratorWorkFactory()` (protected): the factory set with `withGeneratorWorkFactory(GeneratorWorkFactory)` (tests, wrapping callers), else the first `ServiceLoader<GeneratorWorkFactory>` hit in the bundle's class loader, then the thread context class loader; none → `IllegalStateException(NO_GENERATOR_FACTORY_MESSAGE)` ("... `judo-tatami-workflow-pipeline-generator` is not on the class path ...").
- `startPipeline()` calls `createGeneratorWorks()` before `setupWorkParameters()`: only entries with `isEnabled()`; no enabled entry → no factory lookup, no collector, flows unchanged. Creates `GeneratorResults` in the context (kept if the caller already put one), computes phase/slot per generator (`IllegalArgumentException` from the placement → `IllegalStateException("Generator '<name>': ...")` before any stage), then `factory.create(config, context, metrics)`.
- Parallel layout: phase = `GeneratorPlacement.parallelPhase(engine, after)`, appended to the matching `ParallelFlow` (1 Source Validations … 7 Expression Validation/post-processing); phase 9 = extra `ParallelFlow` "Generators" after the `asm2query` step, added only when a generator needs it.
- Parallel layout, generator lane: a phase 2..7 generator is a `GeneratorLane.launcher` member of its phase (starts with the phase, returns at once), not a barrier member; `lane.joinWork()` ("Generators (join)") is the last step; `lane.close()` in `finally` waits for running generators also when a stage failed. Phase 9 generators stay inline. Measured on rackinspect (ZETA, 7 generators): pipeline 68.6 s → 54.5 s, phase 4 25 s → 6 s; generated sources byte-identical. See change: JNG-6454.
- Timing: `PipelineTimeline` wraps every phase (`phase N (wall)`) and Work (both layouts) and logs the `Pipeline timeline` table at INFO after the run, also on failure. See change: JNG-6454.
- Sequential layout: fixed slot order `load, validateEsm, esm2psm, esm2ui, validatePsm, psm2asm, psm2measure, validateAsm, asm2expression, expressionValidation, asm2keycloak, asm2script, script2operation, asm2rdbms, rdbms2liquibase, asm2query` (guarded by a consistency check); a generator goes right after its `after` slot (after the last dialect Work for asm2rdbms/rdbms2liquibase) but not before the engine minimum slot (esm after validateEsm, ui after esm2ui, psm after validatePsm); a disabled stage keeps its slot; same slot = configuration order.
- Tests: `GeneratorSchedulingTest` (TP-19/20/23, recording factory + recording transformation works; lane: `slowGeneratorRunsOffThePhaseBarrier`, `failedGeneratorFailsThePipeline`, `failedTransformationWaitsForGenerators`), `GeneratorResultsTest`, `BundleImportsTest` (TP-25). See change: yaml-pipeline-generators.

## Shared-model adapter pre-warm (adopt-yaml-pipeline D11, JNG-6461)

- `startPipeline()`, after `setupWorkParameters()`, before phases built: `runInParallel` + `EsmModel` in context → `EsmModelCache.getCache(esm.getResourceSet())` once. Installs cache content adapter single-threaded; phase 2 readers (esm2psm, esm2ui, esm generators) never race its install. Needs idempotent registration of feature `judo-meta-esm` (root `pom.xml` pin). Test: `ParallelSharedModelAdaptersTest` (TP-36). See change: adopt-yaml-pipeline.
