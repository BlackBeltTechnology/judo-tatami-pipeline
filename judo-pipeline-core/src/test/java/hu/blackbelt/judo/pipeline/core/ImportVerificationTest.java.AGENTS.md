# `ImportVerificationTest.java`

Single-assertion guard that `judo-pipeline-core` can reach the workflow-pipeline types across the module boundary: `AbstractPipelineWorkflow`, `ZetaPipelineWorkflow`, `EpsilonPipelineWorkflow`, `PipelineParameters`, `TransformationContext`.
Compile-time dependency check expressed as a runtime `isNotNull()`; it fails as a build error when a POM dependency or an OSGi export is dropped, long before any behavioural test reaches it.