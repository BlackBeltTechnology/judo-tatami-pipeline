## 1. Implementation
- [x] 1.1 `judo-tatami-workflow-pipeline` depends on `judo-tatami-client-workflow` (root pom dependencyManagement entry)
- [x] 1.2 `DefaultWorkflowSave.saveModels` saves the UI model, WARN on failure
- [x] 1.3 `ModelVersions`, `PipelineParameters.modelVersion`, `PipelineConfig.modelVersion`, `YamlConfigLoader`, `ConfigTranslator`
- [x] 1.4 `AbstractPipelineWorkflow.loadEsmModel` replaces the placeholder
- [x] 1.5 `PipelineMojo` source order and post-run log
- [x] 1.6 `judo-pipeline-maven-plugin-test` modelVersion execution + verifier checks

## 2. Tests
- [x] 2.1 Unit: UiModelSaveTest, ModelVersionsTest, PipelineModelVersionTest (workflow-pipeline)
- [x] 2.2 Unit: YamlPipelineOutputParityTest, ModelVersionConfigTest (core)
- [x] 2.3 Unit: UiModelSaveParityTest (testing, ETL)

## 3. Docs
- [x] 3.1 pipeline-yaml-reference, user-guide, migration-guide
