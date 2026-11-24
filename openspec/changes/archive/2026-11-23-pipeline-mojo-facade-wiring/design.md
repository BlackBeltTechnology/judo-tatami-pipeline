## Context

`PipelineMojo` currently constructs a deprecated `PipelineAggregatorImpl` that iterates stages via `TransformationAdapter` stubs and passes `null` to generators. The real transformation logic lives in `AbstractPipelineWorkflow` subclasses (`ZetaPipelineWorkflow`, `EpsilonPipelineWorkflow`), wired by `PipelineFacade`.

The legacy `DefaultWorkflowMojo` handles ESM model loading (file or `mvn:` URI), classloader setup, workflow execution, and model saving via `DefaultWorkflowSave.saveModels()`. We replicate this in `PipelineMojo` using the facade.

With generators becoming Work classes inside the workflow (separate change), `PipelineFacade` no longer needs a generator adapter list. It simply: translates config → creates workflow → runs it → exposes context for saving.

## Goals / Non-Goals

**Goals:**
- Make `PipelineMojo` functional for real ESM-based pipelines
- Accept same model input patterns as legacy plugin (file path, `mvn:` URI)
- Save all transformed models to destination directory
- Simplify `PipelineFacade` to remove generator adapter loop
- Flow generator config from `PipelineConfig` through to `PipelineParameters`

**Non-Goals:**
- Implementing generator Work classes (separate change: `pipeline-generator-work-classes`)
- JSL model support (future change)
- Changing the workflow engine or flow scheduling

## Decisions

### 1. WorkflowFactory created inside PipelineMojo

**Decision:** The Mojo constructs a `WorkflowFactory` lambda that captures the ESM model and creates the right workflow class based on engine config.

**Rationale:** The Mojo has the engine config and the model. The facade stays engine-agnostic.

### 2. PipelineFacade simplified — no generator adapter list

**Decision:** Remove `List<GeneratorAdapter>` from `PipelineFacade` constructor and the post-pipeline generator loop from `execute()`. Generators are Work classes inside the workflow, scheduled by `AbstractPipelineWorkflow.startPipeline()`.

The facade becomes:
1. Translate config → `PipelineParameters` (including generator configs)
2. Create `TransformationContext`
3. Call `WorkflowFactory.create(params, context).run()`
4. Return `PipelineResult`

**Rationale:** Generators run in parallel with transformations inside the workflow. Running them as a sequential post-step was slower and prevented in-memory model reuse.

### 3. ESM model loaded by the Mojo

**Decision:** The Mojo loads the ESM model (from file or URI) and passes `EsmModel` to the workflow constructor. Maven-specific concern (Aether URI resolution) stays in the Mojo.

### 4. ConfigTranslator extended for generator configs

**Decision:** `ConfigTranslator.toPipelineParameters()` translates `PipelineConfig.generators` into a list of `GeneratorWorkConfig` objects on `PipelineParameters`. The workflow reads these to create `GeneratorWork` instances.

`PipelineParameters` gains:
```java
@Singular("generator")
private List<GeneratorWorkConfig> generators;
```

Where `GeneratorWorkConfig` holds: engine, type, after, uris, targetDirectory, templateParameters.

### 5. PipelineFacade exposes TransformationContext

**Decision:** Add `getTransformationContext()` to `PipelineFacade` for model saving after execution.

### 6. Classloader setup reused from legacy

**Decision:** Copy the `setContextClassLoader()` pattern from `DefaultWorkflowMojo`.

## Risks / Trade-offs

**[Risk] Classloader complexity** → Copy proven pattern from `DefaultWorkflowMojo`. Test with Northwind ESM.

**[Risk] `PipelineFacade` API break** → The `withEsm(config, factory, generatorAdapters)` signature changes to `withEsm(config, factory)`. Since the facade was just created and has no external consumers yet, this is safe.

**[Trade-off] PipelineFacade gains state (TransformationContext field)** → Acceptable: facade is single-use per Mojo execution.
