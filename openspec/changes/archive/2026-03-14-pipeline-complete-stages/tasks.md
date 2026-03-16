## 1. Layer 0 — Failing Tests (TDD Red Phase)

- [ ] 1.1 Update `PipelineStageTest` to assert 12 stages (change `hasSize(3)` to `hasSize(12)` and list all 12 names) — this test now fails
- [ ] 1.2 Create `ZetaAdapterTest` with test skeletons for all 11 Zeta stages — `supports()` assertions (currently fail because stages don't exist on enum yet)
- [ ] 1.3 Create `EtlAdapterTest` with test skeletons asserting `supports()` for all ETL stages (excluding ASM2EXPRESSION)
- [ ] 1.4 Create `JavaAdapterTest` asserting `getEngine()` returns `JAVA`, `supports(ASM2EXPRESSION)` returns true, `supports(ESM2PSM)` returns false
- [ ] 1.5 Create `PipelineAggregatorImplTest` with real assertions: adapter selection by engine, stage-level engine override, UnsupportedOperationException when no adapter matches
- [ ] 1.6 Create `GeneratorAdapterTest` asserting `TemplateGeneratorAdapter.supports("psm-sdk-core")` and `generate()` returns SUCCESS

## 2. Layer 1 — PipelineStage Enum (Green: 12 stages)

- [ ] 2.1 Add `JAVA` value to `TransformationEngine` enum
- [ ] 2.2 Expand `PipelineStage` enum to 12 values: add PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2PSM, JSL2UI (keep ESM2PSM, PSM2ASM, ASM2RDBMS)
- [ ] 2.3 Update Javadoc on `PipelineStage` to document all 12 stages with their dependency order
- [ ] 2.4 Verify `PipelineStageTest` now passes (12 stages present)

## 3. Layer 2a — ZetaTransformationAdapter (all 11 Zeta stages)

- [ ] 3.1 Check which Zeta classes are available on the classpath: Psm2MeasureZetaTransformation, Asm2KeycloakZetaTransformation, Asm2ScriptZeta, Script2OperationZeta, Rdbms2LiquibaseZetaTransformation (judo-tatami-base), Esm2UiZetaTransformation (judo-tatami-client), Jsl2PsmZetaTransformation, Jsl2UiZetaTransformation (judo-tatami-jsl)
- [ ] 3.2 Add missing judo-tatami-base, judo-tatami-client, judo-tatami-jsl dependencies to judo-tatami-workflow-pipeline pom.xml if not already present
- [ ] 3.3 Expand `SUPPORTED_STAGES` set in `ZetaTransformationAdapter` to include all 11 stages (remove ASM2EXPRESSION)
- [ ] 3.4 Add `executePsm2Measure(StageConfig)` method invoking `Psm2MeasureZetaTransformation`
- [ ] 3.5 Add `executeAsm2Keycloak(StageConfig)` method invoking `Asm2KeycloakZetaTransformation`
- [ ] 3.6 Add `executeAsm2Script(StageConfig)` method invoking `Asm2ScriptZeta`
- [ ] 3.7 Add `executeRdbms2Liquibase(StageConfig)` method invoking `Rdbms2LiquibaseZetaTransformation`
- [ ] 3.8 Add `executeScript2Operation(StageConfig)` method invoking `Script2OperationZeta`
- [ ] 3.9 Add `executeEsm2Ui(StageConfig)` method invoking `Esm2UiZetaTransformation`
- [ ] 3.10 Add `executeJsl2Psm(StageConfig)` method invoking `Jsl2PsmZetaTransformation`
- [ ] 3.11 Add `executeJsl2Ui(StageConfig)` method invoking `Jsl2UiZetaTransformation`
- [ ] 3.12 Update the switch-case in `ZetaTransformationAdapter.execute()` to dispatch all 11 cases
- [ ] 3.13 Verify `ZetaAdapterTest` passes for all `supports()` assertions

## 4. Layer 2b — EtlTransformationAdapter (all ETL stages)

- [ ] 4.1 Verify whether `DefaultWorkflowSetupParameters` has `ignoreEsm2Ui`, `ignoreJsl2Psm`, `ignoreJsl2Ui` builder methods (read the actual source)
- [ ] 4.2 If missing ignore flags: add them to `DefaultWorkflowSetupParameters` builder (or document the gap and use a workaround)
- [ ] 4.3 Verify whether `JslDefaultWorkflow` exists (read judo-tatami-jsl or judo-tatami-workflow-pipeline source)
- [ ] 4.4 Expand `SUPPORTED_STAGES` set in `EtlTransformationAdapter` to include all 11 ETL stages (exclude ASM2EXPRESSION)
- [ ] 4.5 Update `configureStageIgnores()` switch to handle all 11 stages — each stage ignores all others
- [ ] 4.6 Update `createWorkflow()` switch: add JSL2PSM and JSL2UI → `JslDefaultWorkflow`, add PSM2MEASURE → `PsmDefaultWorkflow`, add ASM-based stages → `DefaultWorkflow`
- [ ] 4.7 Verify `EtlAdapterTest` passes for all `supports()` assertions

## 5. Layer 2c — JavaTransformationAdapter (new class)

- [ ] 5.1 Find the Java WorkClass for ASM2EXPRESSION in judo-tatami (search for `Expression` in workflow-related classes)
- [ ] 5.2 Create `JavaTransformationAdapter` class in `judo-tatami-workflow-pipeline` implementing `TransformationAdapter`
- [ ] 5.3 Implement `getEngine()` returning `TransformationEngine.JAVA`
- [ ] 5.4 Implement `supports(PipelineStage)` returning `true` only for `ASM2EXPRESSION`
- [ ] 5.5 Implement `execute(ASM2EXPRESSION, config)` invoking the Java WorkClass directly
- [ ] 5.6 Return `ExecutionResult` with JAVA engine, SUCCESS/FAILED status, and timing metrics
- [ ] 5.7 Verify `JavaAdapterTest` passes

## 6. Layer 3 — PipelineAggregatorImpl Wiring

- [ ] 6.1 Add adapter registration to `PipelineAggregatorImpl`: store a `List<TransformationAdapter>` (ETL, Zeta, Java adapters)
- [ ] 6.2 Replace the TODO stub in `executeStageInternal()` with adapter selection logic: find adapter where `getEngine() == engine && supports(stage)`, throw `UnsupportedOperationException` if none found
- [ ] 6.3 Determine engine per stage: use `stageConfig.getEngine()` if non-null, else `this.engine`
- [ ] 6.4 Verify `PipelineAggregatorImplTest` passes: correct adapter selected, stage-level override works, unsupported case throws
- [ ] 6.5 Run existing `PipelineAggregatorTest` (currently all empty bodies) — they should not fail

## 7. Layer 4 — GeneratorAdapter and Pipeline Generator Wiring

- [ ] 7.1 Create `GeneratorAdapter` interface in `judo-pipeline-api` with `generate(GeneratorConfig, TransformationContext)` and `supports(String template)` methods
- [ ] 7.2 Create `GeneratorResult` class with `status` (GeneratorStatus enum), `artifacts` list, and `errorMessage`
- [ ] 7.3 Create `GeneratorStatus` enum with SUCCESS and FAILED values
- [ ] 7.4 Create `TemplateGeneratorAdapter` in `judo-tatami-workflow-pipeline` implementing `GeneratorAdapter`
- [ ] 7.5 Implement `supports("psm-sdk-core")` returning `true` in `TemplateGeneratorAdapter`
- [ ] 7.6 Implement `generate()` in `TemplateGeneratorAdapter` delegating to judo-psm-generator-sdk-core API (or invoke via Maven plugin reflection if no direct Java API)
- [ ] 7.7 Update `PipelineAggregatorImpl.execute()` to run generators after all transformation stages complete (skip generators if any stage is FAILED)
- [ ] 7.8 Update `PipelineResult` to include a `generatorResults` field (list of `GeneratorResult`)
- [ ] 7.9 Verify `GeneratorAdapterTest` passes

## 8. Integration and Cleanup

- [ ] 8.1 Run all tests in `judo-pipeline-api` module and fix any compile errors from enum expansion
- [ ] 8.2 Run all tests in `judo-tatami-workflow-pipeline` module
- [ ] 8.3 Verify `EsmDefaultWorkflowTest` still passes (regression check)
- [ ] 8.4 Update `AGENTS.md` if the transformation table needs any correction based on implementation findings
- [ ] 8.5 Verify no stale references to the 3-stage SUPPORTED_STAGES sets remain in adapters
