# `ZetaPipelineWorkflow.java`

Full-pipeline workflow executing exclusively with Zeta transformations and Zeta validations.
Extends `AbstractPipelineWorkflow`; configures context with `TransformationMode.ZETA` parameters and binds Zeta validation work classes (`AsmValidationZetaWork`, `ExpressionValidationOnAsmZetaWork`, `PsmValidationZetaWork`).
Gracefully skips validations when Zeta validation throws `UnsupportedOperationException`.