## 1. Module Wiring

- [x] 1.1 Add `judo-tatami-workflow-pipeline` as a dependency of `judo-pipeline-core` in its `pom.xml`
- [x] 1.2 Verify `judo-pipeline-core` can import `AbstractPipelineWorkflow`, `ZetaPipelineWorkflow`, `EpsilonPipelineWorkflow`, `PipelineParameters`, and `TransformationContext`

## 2. ConfigTranslator

- [x] 2.1 Write `ConfigTranslatorTest` in `judo-pipeline-core` — test stage enabled/disabled → ignore flag mapping for all stage types
- [x] 2.2 Write `ConfigTranslatorTest` scenarios for dialect list extraction (multiple enabled, none configured, stage disabled)
- [x] 2.3 Write `ConfigTranslatorTest` scenarios for parallel, validation, metrics settings, and defaults
- [x] 2.4 Write `ConfigTranslatorTest` scenarios for properties mapping (RDBMS config, stringMaxLength, ESM2PSM generation flags, defaults)
- [x] 2.5 Implement `ConfigTranslator.toPipelineParameters(PipelineConfig)` — pass all tests

## 3. Facade Implementation

- [x] 3.1 Write `PipelineFacadeTest` — test ESM factory method creates and runs `ZetaPipelineWorkflow` (using a mock or test model)
- [x] 3.2 Write `PipelineFacadeTest` — test ETL engine selection creates `EpsilonPipelineWorkflow`
- [x] 3.3 Write `PipelineFacadeTest` — test null source model throws `IllegalArgumentException`
- [x] 3.4 Write `PipelineFacadeTest` — test generators receive `TransformationContext` as context parameter (not null)
- [x] 3.5 Write `PipelineFacadeTest` — test generators skipped when workflow fails
- [x] 3.6 Write `PipelineFacadeTest` — test unmatched generator template is skipped without failing pipeline
- [x] 3.7 Write `PipelineFacadeTest` — test `PipelineResult` combines workflow status and generator results
- [x] 3.8 Implement `PipelineFacade` (or new `PipelineAggregatorImpl`) in `judo-pipeline-core` — pass all tests

## 4. Cleanup

- [x] 4.1 Remove `PipelineAggregatorImpl` from `judo-pipeline-api` (or deprecate with `@Deprecated`)
- [x] 4.2 Update `PipelineAggregatorImplTest` in `judo-pipeline-api` — remove or relocate tests that tested the old stage-dispatch logic
- [x] 4.3 Update `judo-pipeline-maven-plugin` dependency to use `judo-pipeline-core` instead of directly constructing the old `PipelineAggregatorImpl`
