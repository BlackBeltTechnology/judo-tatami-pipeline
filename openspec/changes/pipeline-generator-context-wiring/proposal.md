## Why

Generators currently run as a sequential post-pipeline step via `GeneratorAdapter` implementations that use reflection. This has three problems:
1. **No parallelism** — PSM generators wait for the entire pipeline (including unrelated ASM→RDBMS stages) before starting
2. **File I/O waste** — generators read models from saved files instead of using the in-memory models already in `TransformationContext`
3. **Reflection fragility** — adapters load generator engine classes via reflection because they can't depend on them at compile time

The solution: **generators become Work classes inside `AbstractPipelineWorkflow`**, scheduled into the right parallel phase based on their model dependency. A PSM SDK generator runs alongside `psm2asm` as soon as the PSM model is ready. An ESM template generator runs alongside `esm2psm`. Models are read directly from `TransformationContext` — zero file I/O, zero duplicate memory.

Additionally, PSM validation is currently scheduled in Phase 1 alongside ESM validation, but the PSM model doesn't exist until `esm2psm` completes in Phase 2. This must be fixed.

## What Changes

- **Create `GeneratorWork`** — a single generic `AbstractTransformationWork` subclass that dispatches to `PsmGenerator`, `EsmGenerator`, or `UiGenerator` based on an `engine` field. Reads models directly from `TransformationContext`. Takes template URIs, target directory, template parameters from a `GeneratorWorkParameter` config object.
- **Update `AbstractPipelineWorkflow.startPipeline()`** — read `GeneratorWorkConfig` list from `PipelineParameters`, create `GeneratorWork` instances, and slot them into parallel phases based on the `after` dependency field.
- **Fix PSM validation placement** — move PSM validation after `esm2psm` (Phase 3 instead of Phase 1).
- **Dynamic generator configuration from `pipeline.yaml`** — generators are fully defined in YAML with `engine`, `type`, `after`, `uris`, `targetDirectory`, and `templateParameters`. No hardcoded template names.

## Capabilities

### New Capabilities
- `generator-work`: Generic Work class that runs generator engines (PSM, ESM, UI) inside the workflow pipeline, reading models from TransformationContext
- `generator-phase-scheduling`: Generators are scheduled into parallel phases based on `after` dependency (e.g., `after: esm2psm` runs alongside `psm2asm`)
- `dynamic-generator-config`: Generator definitions in `pipeline.yaml` with engine, type, URIs, template parameters — fully dynamic, no hardcoded templates

### Modified Capabilities
- `pipeline-phase-layout`: PSM validation moved after esm2psm; generator Work classes added to parallel phases

## Impact

- **`judo-tatami-workflow-pipeline`**: New `GeneratorWork` class. `AbstractPipelineWorkflow.startPipeline()` refactored for new phase layout with generators. New dependencies on generator engines (`judo-psm-generator-engine`, `judo-esm-generator-engine`, `judo-ui-generator-engine`, `judo-generator-commons`).
- **`judo-pipeline-api`**: `GeneratorConfig` gains `engine`, `after` fields (or these live in `GeneratorWorkConfig`).
- **`pipeline.yaml`**: Generator section schema evolves — `engine`, `type`, `after`, `uris`, `templateParameters` fields.
- **`judo-pipeline-generators`**: Module becomes obsolete for the main pipeline flow. Reflection-based adapters no longer needed. Module can be deprecated or repurposed for standalone use.

## Dependencies

- Requires **pipeline-mojo-facade-wiring** for `GeneratorWorkConfig` on `PipelineParameters`.
