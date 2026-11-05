## Why

The pipeline has two disconnected layers: a clean YAML-driven API (`PipelineAggregatorImpl`, `PipelineConfig`, `GeneratorAdapter`) and a legacy workflow layer (`AbstractPipelineWorkflow`, `TransformationContext`) where the actual transformations run. The new API iterates stages itself but passes `null` as model context to generators — they can never access the models produced by transformations. Instead of rebuilding stage orchestration in the new API (duplicating parallelism, dependency ordering, model wiring that the workflow already handles), we make the new API a **facade** over the existing workflow, adding generator execution as the new value.

## What Changes

- **Rewrite `PipelineAggregatorImpl`** as a facade: translate `PipelineConfig` → `PipelineParameters`, delegate stage execution to `ZetaPipelineWorkflow` / `EpsilonPipelineWorkflow`, then run generators with the populated `TransformationContext`
- **Add config translation layer**: mechanical mapping from `PipelineConfig` stages (enabled/disabled) to `PipelineParameters` ignore flags, plus properties like dialect list, RDBMS naming config, and ESM2PSM generation options
- **Pass `TransformationContext` to generators**: after workflow completes, pass `workflow.getTransformationContext()` as the `Object context` parameter to `GeneratorAdapter.generate()` — generators cast and extract the models they need
- **Accept source model on the aggregator**: `PipelineAggregatorImpl` takes an `EsmModel` or `JslDslModel` (or URI) so it can construct the appropriate workflow
- **Remove per-stage adapter dispatch**: the aggregator no longer selects `TransformationAdapter` instances per stage — the workflow handles all stage orchestration internally
- **`TransformationAdapter` interface and its implementations (`ZetaTransformationAdapter`, `EtlTransformationAdapter`, `JavaTransformationAdapter`) become unused** by the aggregator — they may be retained for standalone single-stage execution but are no longer part of the main pipeline flow

## Capabilities

### New Capabilities
- `config-translation`: Translate `PipelineConfig` (YAML-driven) to `PipelineParameters` (workflow-driven), mapping enabled/disabled stages to ignore flags, extracting dialects, RDBMS config, ESM2PSM options, and execution settings
- `facade-execution`: `PipelineAggregatorImpl` delegates stage execution to existing workflow classes, then runs generators with the populated `TransformationContext`, returning a unified `PipelineResult`
- `source-model-input`: Aggregator accepts source model (ESM or JSL) from the caller, selects the appropriate workflow family (ESM path vs JSL path), and constructs the workflow

### Modified Capabilities

## Impact

- **`judo-pipeline-api`**: `PipelineAggregatorImpl` rewritten; `PipelineAggregator` interface may gain overloaded `execute()` or new constructor signatures; existing tests that mock `TransformationAdapter` dispatch will need updating
- **`judo-pipeline-generators`**: Generator adapter implementations (`PsmGeneratorAdapter`, `EsmGeneratorAdapter`, etc.) will receive `TransformationContext` as the context parameter — they need to cast and extract models
- **`judo-pipeline-api` → `judo-tatami-workflow-pipeline` dependency**: the API module will need to depend on the workflow module (or an interface extracted from it) to construct workflows — this inverts the current dependency direction and needs careful module structuring
- **`TransformationAdapter` usage**: no longer used by the main pipeline flow; existing implementations remain for potential standalone/testing use
- **No breaking changes to `pipeline.yaml` format** — the config model stays the same, only the execution path changes
