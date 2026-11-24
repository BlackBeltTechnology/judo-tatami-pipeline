# `EpsilonPipelineWorkflow.java`

Full-pipeline workflow executing with Epsilon ETL transformations and EVL validations. Extends `AbstractPipelineWorkflow`.
Lives in core module `judo-tatami-workflow-pipeline` (artifactId `judo-tatami-workflow-pipeline`, renamed from `judo-tatami-workflow`). Core carries no Epsilon engine; class has no Epsilon import.

- `setupWorkParameters()` puts `TransformationMode.ETL` per Work. Includes `psmValidationWorkParameter`, `asmValidationWorkParameter`, `expressionValidationOnAsmWorkParameter` (validation Works default to ZETA since the split).
- Only selects the ETL engine per Work; engines resolve at runtime via `EtlEngineRegistry` / ServiceLoader.
- Needs `judo-tatami-workflow-pipeline-etl` (aggregate, `<type>pom</type>`) on classpath. Else `EtlEngineMissingException` naming the missing artifact.
- Instantiated by `PipelineMojo` (judo-pipeline-maven-plugin). For `engine: ETL` the aggregate must be a plugin dependency.
- Validation order set by `AbstractPipelineWorkflow` (ESM validation → esm2psm → PSM validation).
- Covered by `EpsilonPipelineEtlValidationTest` (judo-pipeline-testing): each EVL engine called exactly once.

See change: split-etl-artifacts.

## Context injection

`EpsilonPipelineWorkflow(PipelineParameters, EsmModel, TransformationContext)`: runs over the caller's context (null → `NullPointerException`); the two-argument ctor keeps a private context. Test: `ContextInjectionParityTest` (TP-19). See change: yaml-pipeline-adoption-blockers.
