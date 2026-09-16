# AGENTS.md — `judo-tatami-workflow-pipeline/src/main/java/hu/blackbelt/judo/tatami/workflow/pipeline`

Pipeline workflow implementations and configuration parameter models comparing Epsilon ETL and Zeta transformation engines.

| File | Purpose |
| --- | --- |
| `AbstractPipelineWorkflow.java` | Base workflow orchestrator defining pipeline stage flow, model loaders (`loadEsmModel`, `loadPsmModel`), and factory hooks for validation and transformation works across Epsilon and Zeta engines. Exports `startPipeline()`, `getTransformationContext()`, `getParameters()`, `getMetrics()`. Subclasses must implement `setupWorkParameters()`. |
| `EpsilonPipelineWorkflow.java` | Full-pipeline workflow executing exclusively with Epsilon ETL transformations and EVL validations. Extends `AbstractPipelineWorkflow`; configures context with `TransformationMode.ETL` parameters and instantiates EVL validation work classes (`EsmValidationWork`, `PsmValidationWork`, `AsmValidationWork`, `ExpressionValidationOnAsmWork`). |
| `PipelineParameters.java` | Configuration record and builder for pipeline execution parameters. Holds model validation flags, stage ignore toggles, RDBMS dialect lists, table/column naming constraints, and generator options. Exports `pipelineParameters()` builder; `dialectList` must not be null. |
| `ZetaPipelineWorkflow.java` | Zeta-only full-pipeline workflow; extends `AbstractPipelineWorkflow` with `TransformationMode.ZETA`, binds `AsmValidationZetaWork`/`ExpressionValidationOnAsmZetaWork`/`PsmValidationZetaWork` → see `ZetaPipelineWorkflow.java.AGENTS.md` |
