# AGENTS.md — `judo-tatami-workflow-pipeline/src/main/java/hu/blackbelt/judo/tatami/workflow/pipeline`

Pipeline workflow implementations and configuration parameter models comparing Epsilon ETL and Zeta transformation engines.

| File | Purpose |
| --- | --- |
| `AbstractPipelineWorkflow.java` | Base workflow orchestrator: stage flow, model loaders, factory hooks; `startPipeline()`. PSM validation now runs after `esm2psm` (sequential order; parallel "PSM Validations" stage; "Source Validations" = ESM only) → see `AbstractPipelineWorkflow.java.AGENTS.md`. See change: split-etl-artifacts. |
| `EpsilonPipelineWorkflow.java` | ETL-mode full-pipeline workflow; selects `TransformationMode.ETL` per Work incl. PSM/ASM/expression validation. No Epsilon import; needs `judo-tatami-workflow-pipeline-etl` aggregate on classpath else `EtlEngineMissingException` → see `EpsilonPipelineWorkflow.java.AGENTS.md`. See change: split-etl-artifacts. |
| `PipelineParameters.java` | Configuration record and builder for pipeline execution parameters. Holds model validation flags, stage ignore toggles, RDBMS dialect lists, table/column naming constraints, and generator options. Exports `pipelineParameters()` builder; `dialectList` must not be null. |
| `ZetaPipelineWorkflow.java` | Zeta-only full-pipeline workflow; extends `AbstractPipelineWorkflow` with `TransformationMode.ZETA`, binds `AsmValidationZetaWork`/`ExpressionValidationOnAsmZetaWork`/`PsmValidationZetaWork` → see `ZetaPipelineWorkflow.java.AGENTS.md` |
