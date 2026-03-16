## Why

The pipeline currently only handles 3 of the 12 transformation stages (ESM2PSM, PSM2ASM, ASM2RDBMS), and the `PipelineAggregatorImpl.executeStageInternal()` is a TODO stub that returns placeholder results without executing any real transformation. The adapters need to cover all stages from judo-tatami, judo-tatami-base, judo-tatami-client, and judo-tatami-jsl, plus template-driven SDK/UI generation must be wired into the pipeline. This is required for the pipeline to be production-ready.

## What Changes

- Expand `PipelineStage` enum from 3 to 12 values: ESM2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2PSM, JSL2UI
- Add `JavaTransformationAdapter` (Option B) for ASM2EXPRESSION which has no ETL file and no Zeta class — uses Java WorkClass directly
- Expand `ZetaTransformationAdapter` to support all 9 Zeta stages with corresponding Zeta classes
- Expand `EtlTransformationAdapter` to support all ETL-compatible stages via `DefaultWorkflowSetupParameters` ignore flags
- Wire `PipelineAggregatorImpl.executeStageInternal()` to actual adapters (remove TODO stub)
- Add `GeneratorAdapter` interface and implementations for template-driven generation (ESM→SDK, PSM→SDK, JSL→SDK, UI)
- All implementation via TDD: write failing tests first, then implement

## Capabilities

### New Capabilities

- `pipeline-stages`: Full 12-stage pipeline enum definition covering all transformations from all 4 tatami repos
- `java-transformation-adapter`: New adapter type for Java-based transformations without ETL/Zeta — initial use case: ASM2EXPRESSION
- `zeta-adapter-complete`: ZetaTransformationAdapter covering all 9 Zeta-capable stages (PSM2MEASURE, ASM2KEYCLOAK, ASM2SCRIPT, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2PSM, JSL2UI + existing 3)
- `etl-adapter-complete`: EtlTransformationAdapter covering all ETL-compatible stages
- `pipeline-aggregator-wiring`: PipelineAggregatorImpl selects the right adapter per stage and executes it
- `generator-adapter`: GeneratorAdapter interface + TemplateGeneratorAdapter implementation for SDK/UI code generation as post-transformation pipeline step

### Modified Capabilities

- `pipeline-stage-enum`: Enum changes from 3 values to 12 — existing tests must be updated to reflect the full set

## Impact

- **judo-pipeline-api**: `PipelineStage.java`, `PipelineAggregatorImpl.java`, new `JavaTransformationAdapter.java`, new `GeneratorAdapter.java`, new `TemplateGeneratorAdapter.java`
- **judo-tatami-workflow-pipeline**: `EtlTransformationAdapter.java`, `ZetaTransformationAdapter.java`
- **Tests**: `PipelineStageTest.java`, `PipelineAggregatorTest.java` (currently empty stubs), new `ZetaAdapterTest.java`, `EtlAdapterTest.java`, `JavaAdapterTest.java`, `GeneratorAdapterTest.java`
- **Dependencies**: judo-tatami, judo-tatami-base, judo-tatami-client, judo-tatami-jsl (all must be on classpath in workflow module)
- **No breaking API changes**: PipelineAggregator interface unchanged; PipelineStage enum gains new values (additive)
