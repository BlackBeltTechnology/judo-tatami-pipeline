## 1. POM and Project Setup

- [x] 1.1 Rename root pom.xml `artifactId` from `judo-tatami-parent` to `judo-tatami-pipeline-parent`
- [x] 1.2 Update `<name>` element in root pom.xml to match new artifactId
- [x] 1.3 Add missing Work class dependencies to `judo-tatami-workflow-pipeline/pom.xml` (judo-tatami-base modules: psm-validation, asm-validation, expression-psm-validation, expression-asm-validation, and their Zeta variants)
- [x] 1.4 Verify `judo-tatami-test-utils` dependency is available in `judo-pipeline-testing/pom.xml` for ModelComparator

## 2. AbstractPipelineWorkflow - Shared Base Class

- [x] 2.1 Create `PipelineParameters.java` with all configuration fields: validateModels, ignore flags per stage, dialectList, RDBMS naming config, ESM2PSM generation options, enableMetrics, runInParallel
- [x] 2.2 Create `AbstractPipelineWorkflow.java` with shared logic: model loading helpers, stage ordering using SequentialFlow/ParallelFlow, output model extraction methods
- [x] 2.3 Define abstract factory methods in base class: `createEsm2PsmWork()`, `createPsm2AsmWork()`, `createPsmValidation()`, `createAsmValidation()`, etc. for each stage
- [x] 2.4 Implement stage ordering in base class: Validations → Source2PSM → PSM2ASM+PSM2Measure → ASM validations → ASM2Expression+ASM2Keycloak+ASM2Script+ASM2RDBMS → RDBMS2Liquibase+Script2Operation
- [x] 2.5 Implement dialect loop in base class: create RDBMS and Liquibase Work instances per dialect using abstract factory methods

## 3. EpsilonPipelineWorkflow

- [x] 3.1 Create `EpsilonPipelineWorkflow.java` extending `AbstractPipelineWorkflow`
- [x] 3.2 Implement factory methods using ETL Work classes: `Esm2PsmWork(ctx, param.transformationMode(ETL))`, `Psm2AsmWork(ctx, param.transformationMode(ETL))`, etc.
- [x] 3.3 Implement validation factory methods using EVL classes: `PsmValidationWork(ctx)`, `AsmValidationWork(ctx)`, `ExpressionValidationOnAsmWork(ctx)`, `EsmValidationWork(ctx, param.validationMode(EPSILON))`

## 4. ZetaPipelineWorkflow

- [x] 4.1 Create `ZetaPipelineWorkflow.java` extending `AbstractPipelineWorkflow`
- [x] 4.2 Implement factory methods using Zeta Work classes: `Esm2PsmWork(ctx, param.transformationMode(ZETA))`, `Psm2AsmWork(ctx, param.transformationMode(ZETA))`, etc.
- [x] 4.3 Implement validation factory methods using Zeta classes: `PsmValidationZetaWork(ctx)`, `AsmValidationZetaWork(ctx)`, `ExpressionValidationOnAsmZetaWork(ctx)`, `EsmValidationWork(ctx, param.validationMode(ZETA))`
- [x] 4.4 Add UnsupportedOperationException handling wrapper for validation Work classes that catches, logs warning, and continues

## 5. Full Pipeline Comparison Test

- [x] 5.1 Create `FullPipelineComparisonTest.java` in `judo-pipeline-testing` with Northwind model test
- [x] 5.2 Implement test that runs `EpsilonPipelineWorkflow` and `ZetaPipelineWorkflow` with same input model
- [x] 5.3 Implement per-stage model comparison using ModelComparator: PSM, ASM, Measure, RDBMS, Liquibase, Keycloak, Script, Expression
- [x] 5.4 Add comparison result tracking: stage name, status (EQUIVALENT/DIFFERENT/SKIPPED), timing, speedup ratio, difference count
- [x] 5.5 Add JSON results output to `target/comparison-results.json`
- [x] 5.6 Add external model discovery support via `--basedir` system property using `@TestFactory` dynamic tests
- [x] 5.7 Add summary table printing after all comparisons

## 6. Comparison Script

- [x] 6.1 Rewrite `run-comparison.sh` to build SNAPSHOT dependencies in correct order (judo-zeta → judo-meta-esm/psm/ui → judo-tatami → judo-tatami-base → judo-tatami-client → judo-tatami-pipeline)
- [x] 6.2 Add `--skip-build` flag to skip SNAPSHOT dependency builds
- [x] 6.3 Update Maven test execution to run `FullPipelineComparisonTest`
- [x] 6.4 Add per-stage summary table with Stage, Result, ETL Time, ZETA Time, Speedup, Differences columns
- [x] 6.5 Keep existing `--mode`, `--basedir`, `--json`, `--perf-only` flags

## 7. Testing and Verification

- [x] 7.1 Run `./mvnw clean install -DskipTests` to verify the project compiles with renamed artifactId and new dependencies
- [x] 7.2 Run the full pipeline comparison test with Northwind model using EpsilonPipelineWorkflow to verify ETL pipeline executes end-to-end
- [x] 7.3 Run the full pipeline comparison test using ZetaPipelineWorkflow to verify Zeta pipeline executes end-to-end
- [x] 7.4 Run comparison (Epsilon vs Zeta) and review per-stage results
- [x] 7.5 Test `run-comparison.sh` end-to-end with `--skip-build` flag
