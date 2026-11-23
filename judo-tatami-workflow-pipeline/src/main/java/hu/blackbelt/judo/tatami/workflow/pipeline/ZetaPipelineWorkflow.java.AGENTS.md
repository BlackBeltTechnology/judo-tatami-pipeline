# `ZetaPipelineWorkflow.java`

Full-pipeline workflow executing exclusively with Zeta transformations and Zeta validations.
Extends `AbstractPipelineWorkflow`; configures context with `TransformationMode.ZETA` parameters and binds Zeta validation work classes (`AsmValidationZetaWork`, `ExpressionValidationOnAsmZetaWork`, `PsmValidationZetaWork`).
Gracefully skips validations when Zeta validation throws `UnsupportedOperationException`.

## Context injection

`ZetaPipelineWorkflow(PipelineParameters, EsmModel, TransformationContext)`: runs over the caller's context (null → `NullPointerException`); the two-argument ctor keeps a private context. Tests: `PipelineWorkflowFactoriesTest` (TP-18/22/24). See change: yaml-pipeline-adoption-blockers.
