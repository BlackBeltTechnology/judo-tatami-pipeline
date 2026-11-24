## Why

The new `PipelineMojo` (`pipeline:execute` goal) currently uses the deprecated `PipelineAggregatorImpl` which passes `null` to generators and can't run real transformations. The `PipelineFacade` in `judo-pipeline-core` delegates to the real workflow pipeline, but `PipelineMojo` doesn't use it yet. It's also missing critical parameters: ESM model input, save destination, and model save logic.

With generators moving into the workflow as Work classes (see `pipeline-generator-work-classes`), the facade becomes simpler — it only orchestrates workflow execution and model saving. No generator adapter list needed.

## What Changes

- **Update `PipelineMojo`** to use `PipelineFacade` instead of `PipelineAggregator.builder()`. The Mojo creates a `WorkflowFactory` that instantiates `ZetaPipelineWorkflow` or `EpsilonPipelineWorkflow` based on engine config.
- **Add ESM model parameter** (`@Parameter esm`) — accepts file path or `mvn:` URI, matching the legacy `DefaultWorkflowMojo`.
- **Add destination and save parameters** — after pipeline completes, call `DefaultWorkflowSave.saveModels()`.
- **Add `modelVersion` parameter** and classloader setup.
- **Simplify `PipelineFacade`** — remove the generator adapter list and post-pipeline generator loop. Generators are now Work classes inside the workflow. The facade just runs the workflow and exposes `TransformationContext` for model saving.
- **Generator config flows through** — `ConfigTranslator` translates generator entries from `PipelineConfig` into `PipelineParameters.generatorConfigs`, which the workflow reads to create `GeneratorWork` instances.

## Capabilities

### New Capabilities
- `mojo-facade-delegation`: PipelineMojo delegates to PipelineFacade which delegates to the real workflow
- `mojo-esm-input`: PipelineMojo accepts ESM model file or Maven URI as input
- `mojo-model-save`: After pipeline execution, saves all transformed models to destination directory

### Modified Capabilities
- `PipelineFacade.execute()` simplified — no generator adapter loop, just workflow execution

## Impact

- **`judo-pipeline-maven-plugin`**: Rewritten PipelineMojo, new dependency on workflow module.
- **`judo-pipeline-core`**: `PipelineFacade` simplified (generator list removed), `ConfigTranslator` extended for generator config translation.
- **`judo-pipeline-api`**: `PipelineConfig` generators section remains, but generators are consumed by the workflow, not by the facade.
- **Backward compatibility**: `pipeline.yaml` format evolves (generators get `engine`, `after`, `uris` fields — see `pipeline-generator-work-classes`).
