# Tasks: Pipeline Aggregator

## 1. Project Setup and Structure

- [x] 1.1 Create parent POM for judo-pipeline-aggregator with 6 modules
- [x] 1.2 Create judo-pipeline-api module structure with src/main/java directories
- [x] 1.3 Create judo-pipeline-core module structure with src/main/java directories
- [x] 1.4 Create judo-pipeline-maven-plugin module structure with src/main/java directories
- [x] 1.5 Create judo-pipeline-generators module structure with src/main/java directories
- [x] 1.6 Create judo-pipeline-testing module structure with src/test/java directories
- [x] 1.7 Create judo-pipeline-performance module structure with src/test/java directories
- [x] 1.8 Create judo-pipeline-examples module structure with configs directory
- [x] 1.9 Create judo-pipeline-scripts module structure for bash scripts
- [x] 1.10 Add SnakeYAML dependency for YAML configuration parsing
- [x] 1.11 Add Spring Expression Language dependency for discriminator evaluation
- [x] 1.12 Add JUnit 5 Jupiter dependency for testing
- [x] 1.13 Add AssertJ dependency for assertions

## 2. Core API Implementation (Phase 1)

### 2.1 Core Interfaces and Enums

- [x] 2.1.1 Create `TransformationEngine` enum (ETL, ZETA)
- [x] 2.1.2 Create `PipelineStage` enum with all stage names (ESM2PSM, PSM2ASM, etc.)
- [x] 2.1.3 Create `PipelineStatus` enum (SUCCESS, PARTIAL, FAILED)
- [x] 2.1.4 Create `ComparisonMode` enum (STRICT, STRUCTURAL, LENIENT)
- [x] 2.1.5 Create `ErrorCategory` enum (CONFIG, MODEL, TRANSFORMATION, GENERATOR)

### 2.2 Configuration Model

- [x] 2.2.1 Create `PipelineConfig` class with all configuration properties
- [x] 2.2.2 Create `StageConfig` class for individual stage configuration
- [x] 2.2.3 Create `GeneratorConfig` class for generator configuration
- [x] 2.2.4 Create `ValidationConfig` class for validation configuration
- [x] 2.2.5 Create `MetricsConfig` class for metrics configuration
- [x] 2.2.6 Create `DialectConfig` class for RDBMS dialect configuration

### 2.3 Result and Metrics Models

- [x] 2.3.1 Create `PipelineResult` class with status, errors, and metrics
- [x] 2.3.2 Create `ExecutionResult` class for individual stage results
- [x] 2.3.3 Create `ExecutionMetrics` class with time and memory metrics
- [x] 2.3.4 Create `PipelineError` class with category, message, and location
- [x] 2.3.5 Create `GeneratorResult` class for generator output
- [x] 2.3.6 Create `GeneratedFile` class representing a generated file

### 2.4 Core Pipeline API

- [x] 2.4.1 Create `PipelineAggregator` interface with execute() methods
- [x] 2.4.2 Create `PipelineAggregatorBuilder` for fluent configuration
- [x] 2.4.3 Implement builder validation for required parameters
- [x] 2.4.4 Implement builder with default values for optional parameters
- [x] 2.4.5 Create `PipelineAggregatorImpl` with default constructor
- [x] 2.4.6 Implement `execute()` method for full pipeline execution
- [x] 2.4.7 Implement `executeStage(String stageName)` for selective execution
- [x] 2.4.8 Implement `setEngine(TransformationEngine engine)` for runtime switching
- [x] 2.4.9 Implement thread-safe read operations for concurrent access
- [x] 2.4.10 Implement exception handling for concurrent modifications

## 3. Configuration Loading (Phase 1)

### 3.1 YAML Config Loader

- [x] 3.1.1 Create `YamlConfigLoader` class to parse pipeline.yaml files
- [x] 3.1.2 Implement loading with default configuration when file missing
- [x] 3.1.3 Implement validation of YAML syntax with clear error messages
- [x] 3.1.4 Implement support for empty pipeline.yaml (use defaults)
- [x] 3.1.5 Implement property expansion with ${property.name} syntax
- [x] 3.1.6 Implement Maven project property expansion (${project.basedir}, etc.)
- [x] 3.1.7 Implement nested property expansion (${${nested.property}})
- [x] 3.1.8 Implement undefined property error reporting

### 3.2 Configuration Validation

- [x] 3.2.1 Create `ConfigValidator` class for semantic validation
- [x] 3.2.2 Implement validation of stage dependencies (detect circular deps)
- [x] 3.2.3 Implement validation that asm2rdbms requires at least one dialect
- [x] 3.2.4 Implement validation of engine enum values (ETL, ZETA only)
- [x] 3.2.5 Implement validation of validation framework values (zeta, evl only)
- [x] 3.2.6 Implement validation that generator templates exist

### 3.3 Discriminator Evaluation

- [x] 3.3.1 Create `DiscriminatorEvaluator` class for SpEL expression evaluation
- [x] 3.3.2 Implement `DiscriminatorContext` interface for context variables
- [x] 3.3.3 Create `EsmDiscriminatorContext` with #actorType and #model variables
- [x] 3.3.4 Create `PsmDiscriminatorContext` with #actorType, #model, #entityType variables
- [x] 3.3.5 Create `JslDiscriminatorContext` with #element and #model variables
- [x] 3.3.6 Create `UiDiscriminatorContext` with #actorType, #application, #model variables
- [x] 3.3.7 Implement discriminator evaluation for equality expressions (==, !=)
- [x] 3.3.8 Implement discriminator evaluation for compound expressions (&&, ||)
- [x] 3.3.9 Implement discriminator evaluation with method calls (startsWith, etc.)
- [x] 3.3.10 Implement discriminator evaluation with null checks
- [x] 3.3.11 Implement invalid discriminator expression error handling

### 3.4 Configuration Inheritance

- [x] 3.4.1 Implement stage inheritance of pipeline parallel setting
- [x] 3.4.2 Implement stage override of pipeline parallel setting
- [x] 3.4.3 Implement stage inheritance of pipeline engine setting
- [x] 3.4.4 Implement stage override of pipeline engine setting
- [x] 3.4.5 Implement generator default values for optional fields

## 4. Transformation Engine Adapters (Phase 1)

### 4.1 ETL Transformation Adapter

- [x] 4.1.1 Create `EtlTransformationAdapter` class
- [x] 4.1.2 Implement adapter wrapping `AbstractTatamiPipelineWorkflow`
- [x] 4.1.3 Implement adapter wrapping `DefaultWorkflow` for ESM workflows
- [x] 4.1.4 Implement adapter wrapping `EsmDefaultWorkflow` for ESM2PSM
- [x] 4.1.5 Implement adapter wrapping `PsmDefaultWorkflow` for PSM2ASM
- [x] 4.1.6 Implement execution of ETL pipeline stages
- [x] 4.1.7 Implement ETL-specific parameter handling (traces, cache, etc.)

### 4.2 ZETA Transformation Adapter

- [x] 4.2.1 Create `ZetaTransformationAdapter` class
- [x] 4.2.2 Implement adapter wrapping Zeta transformation framework
- [x] 4.2.3 Implement adapter for Zeta validation framework
- [x] 4.2.4 Implement execution of ZETA pipeline stages
- [x] 4.2.5 Implement ZETA-specific parameter handling (parallel threshold, etc.)

### 4.3 Engine Switching

- [x] 4.3.1 Implement engine switch at runtime via API
- [x] 4.3.2 Implement engine switch via CLI parameter
- [x] 4.3.3 Implement engine switch via YAML configuration
- [x] 4.3.4 Implement engine validation (cannot switch during active transformation)
- [x] 4.3.5 Implement invalid engine value error handling

### 4.4 Parallel Execution

- [x] 4.4.1 Implement parallel execution for independent pipeline stages
- [x] 4.4.2 Implement parallel execution respecting stage dependencies
- [x] 4.4.3 Implement disable parallel execution via configuration
- [x] 4.4.4 Implement thread-safe parallel execution

## 4.5 Stage Gap — TDD Red Phase (Phase 0)

- [x] 4.5.1 Update `PipelineStageTest` to assert 12 stages (change `hasSize(3)` → `hasSize(12)`, list all 12 names) — test must fail
- [x] 4.5.2 Create `ZetaAdapterTest` asserting `supports()` for all 11 Zeta stages and `false` for ASM2EXPRESSION
- [x] 4.5.3 Create `EtlAdapterTest` asserting `supports()` for all 11 ETL stages and `false` for ASM2EXPRESSION
- [x] 4.5.4 Create `JavaAdapterTest` asserting `getEngine()=JAVA`, `supports(ASM2EXPRESSION)=true`, `supports(ESM2PSM)=false`
- [x] 4.5.5 Create `PipelineAggregatorImplTest` with real assertions: adapter selection by engine, stage-level override, UnsupportedOperationException for missing adapter
- [x] 4.5.6 Create `GeneratorAdapterTest` asserting `TemplateGeneratorAdapter.supports("psm-sdk-core")` and `generate()` SUCCESS/FAILED contract

## 4.6 Stage Gap — PipelineStage Enum Expansion (Phase 1)

- [x] 4.6.1 Add `JAVA` value to `TransformationEngine` enum
- [x] 4.6.2 Expand `PipelineStage` enum to 12 values: add PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2PSM, JSL2UI
- [x] 4.6.3 Update Javadoc on `PipelineStage` documenting all 12 stages in dependency order
- [x] 4.6.4 Verify `PipelineStageTest` now passes with 12 stages

## 4.7 Stage Gap — ZetaTransformationAdapter Complete (Phase 1)

- [x] 4.7.1 Check Zeta classpath: verify Psm2MeasureZetaTransformation, Asm2KeycloakZetaTransformation, Asm2ScriptZeta, Script2OperationZeta, Rdbms2LiquibaseZetaTransformation, Esm2UiZetaTransformation, Jsl2PsmZetaTransformation, Jsl2UiZetaTransformation are reachable from judo-tatami-workflow-pipeline
- [x] 4.7.2 Add missing judo-tatami-base, judo-tatami-client, judo-tatami-jsl deps to pom.xml if not present
- [x] 4.7.3 Expand `SUPPORTED_STAGES` in `ZetaTransformationAdapter` to all 11 Zeta stages (exclude ASM2EXPRESSION)
- [x] 4.7.4 Add `executePsm2Measure()` invoking `Psm2MeasureZetaTransformation`
- [x] 4.7.5 Add `executeAsm2Keycloak()` invoking `Asm2KeycloakZetaTransformation`
- [x] 4.7.6 Add `executeAsm2Script()` invoking `Asm2ScriptZeta`
- [x] 4.7.7 Add `executeRdbms2Liquibase()` invoking `Rdbms2LiquibaseZetaTransformation`
- [x] 4.7.8 Add `executeScript2Operation()` invoking `Script2OperationZeta`
- [x] 4.7.9 Add `executeEsm2Ui()` invoking `Esm2UiZetaTransformation`
- [x] 4.7.10 Add `executeJsl2Psm()` invoking `Jsl2PsmZetaTransformation`
- [x] 4.7.11 Add `executeJsl2Ui()` invoking `Jsl2UiZetaTransformation`
- [x] 4.7.12 Update switch-case in `ZetaTransformationAdapter.execute()` to dispatch all 11 cases
- [x] 4.7.13 Verify `ZetaAdapterTest` supports() assertions pass

## 4.8 Stage Gap — EtlTransformationAdapter Complete (Phase 1)

- [x] 4.8.1 Verify which ignore flags exist in `DefaultWorkflowSetupParameters` (check actual builder API)
- [x] 4.8.2 Add missing ignore flags to `DefaultWorkflowSetupParameters` if needed (ignoreEsm2Ui, ignoreJsl2Psm, ignoreJsl2Ui)
- [x] 4.8.3 Verify `JslDefaultWorkflow` exists; note the class name and constructor signature
- [x] 4.8.4 Expand `SUPPORTED_STAGES` in `EtlTransformationAdapter` to all 11 ETL stages (exclude ASM2EXPRESSION)
- [x] 4.8.5 Update `configureStageIgnores()` for all 11 stages — each ignores all others
- [x] 4.8.6 Update `createWorkflow()` to route JSL2PSM + JSL2UI → `JslDefaultWorkflow`, PSM2MEASURE → `PsmDefaultWorkflow`, remaining → `DefaultWorkflow`
- [x] 4.8.7 Verify `EtlAdapterTest` supports() assertions pass

## 4.9 Stage Gap — JavaTransformationAdapter (Phase 1)

- [x] 4.9.1 Find the Java WorkClass for ASM2EXPRESSION (search judo-tatami for Expression-related WorkClass or Step)
- [x] 4.9.2 Create `JavaTransformationAdapter` in `judo-tatami-workflow-pipeline` implementing `TransformationAdapter`
- [x] 4.9.3 Implement `getEngine()` returning `TransformationEngine.JAVA`
- [x] 4.9.4 Implement `supports()` returning `true` only for `ASM2EXPRESSION`
- [x] 4.9.5 Implement `execute(ASM2EXPRESSION, config)` invoking the Java WorkClass directly
- [x] 4.9.6 Return `ExecutionResult` with JAVA engine, correct status, and timing metrics
- [x] 4.9.7 Verify `JavaAdapterTest` passes

## 4.10 Stage Gap — PipelineAggregatorImpl Wiring (Phase 1)

- [x] 4.10.1 Add `List<TransformationAdapter>` field to `PipelineAggregatorImpl` (ETL, Zeta, Java adapters)
- [x] 4.10.2 Replace TODO stub in `executeStageInternal()` with adapter selection: find adapter where `getEngine()==engine && supports(stage)`, throw `UnsupportedOperationException` if none
- [x] 4.10.3 Determine engine per stage: `stageConfig.getEngine()` if non-null, else `this.engine`
- [x] 4.10.4 Verify `PipelineAggregatorImplTest` passes: correct adapter selected, stage override works, unsupported throws
- [x] 4.10.5 Verify existing `PipelineAggregatorTest` (empty bodies) compiles without error

## 4.11 Stage Gap — GeneratorAdapter (Phase 1)

- [x] 4.11.1 Create `GeneratorAdapter` interface in `judo-pipeline-api` with `generate(GeneratorConfig, Object context)` and `supports(String template)` methods
- [x] 4.11.2 Create `GeneratorStatus` enum with SUCCESS and FAILED values
- [x] 4.11.3 Update `GeneratorResult` class to include `status`, `artifacts` list, `errorMessage`
- [x] 4.11.4 Create `TemplateGeneratorAdapter` in `judo-tatami-workflow-pipeline` implementing `GeneratorAdapter`
- [x] 4.11.5 Implement `supports("psm-sdk-core")` returning `true`
- [x] 4.11.6 Implement `generate()` stub (log + return SUCCESS for now — full impl in Phase 3)
- [x] 4.11.7 Update `PipelineAggregatorImpl.execute()` to run generators after all stages succeed (skip on FAILED)
- [x] 4.11.8 Update `PipelineResult` to include `generatorResults` field (already present)
- [x] 4.11.9 Verify `GeneratorAdapterTest` passes

## 5. Maven Plugin Implementation (Phase 2)

### 5.1 Plugin Structure

- [x] 5.1.1 Create Maven plugin descriptor (plugin.xml)
- [x] 5.1.2 Create `PipelineMojo` for execute goal
- [x] 5.1.3 Create `GenerateMojo` for generate goal
- [x] 5.1.4 Create `ValidateMojo` for validate goal
- [x] 5.1.5 Create `CompareMojo` for compare goal
- [x] 5.1.6 Create `BenchmarkMojo` for benchmark goal
- [x] 5.1.7 Bind execute goal to compile phase by default

### 5.2 Plugin Parameters

- [x] 5.2.1 Implement config parameter for pipeline.yaml location
- [x] 5.2.2 Implement engine parameter for engine override
- [x] 5.2.3 Implement stage parameter for single stage execution
- [x] 5.2.4 Implement parallel parameter for parallel execution override
- [x] 5.2.5 Implement comparison mode parameter for compare goal
- [x] 5.2.6 Implement basedir parameter for external models
- [x] 5.2.7 Implement json parameter for JSON output
- [x] 5.2.8 Implement benchmark mode parameter (synthetic, real, both)
- [x] 5.2.9 Implement benchmark sizes parameter (10,100,500,1000)
- [x] 5.2.10 Implement benchmark iterations parameter
- [x] 5.2.11 Implement memory-profiling parameter
- [x] 5.2.12 Implement html parameter for HTML report path

### 5.3 Parameter Aggregation

- [x] 5.3.1 Implement POM default parameters loading
- [x] 5.3.2 Implement YAML config loading
- [x] 5.3.3 Implement CLI parameter loading
- [x] 5.3.4 Implement priority: CLI > YAML > POM defaults
- [x] 5.3.5 Implement parameter aggregation documentation

### 5.4 Generator Goal Parameters

- [x] 5.4.1 Implement generator parameter for specific generator execution
- [x] 5.4.2 Implement discriminator parameter for discriminator override
- [x] 5.4.3 Implement generator name validation

### 5.5 Error Handling and Reporting

- [x] 5.5.1 Implement pipeline failure causes build failure
- [x] 5.5.2 Implement validation error reporting
- [x] 5.5.3 Implement generator errors as non-fatal by default
- [x] 5.5.4 Implement failOnError parameter for fatal generator errors
- [x] 5.5.5 Implement clear error messages for debugging

### 5.6 Multi-Module Project Support

- [x] 5.6.1 Implement plugin execution in parent module (all children)
- [x] 5.6.2 Implement plugin execution in single child module
- [x] 5.6.3 Implement pipeline.skip property to skip modules
- [x] 5.6.4 Implement multi-module aggregation of results

### 5.7 Plugin Help and Documentation

- [x] 5.7.1 Implement plugin help goal (pipeline:help)
- [x] 5.7.2 Implement goal-specific help with detail parameter
- [x] 5.7.3 Implement plugin version display
- [x] 5.7.4 Generate plugin documentation from Mojo annotations

## 6. Generator Engine Wrappers (Phase 2)

### 6.1 Generator Adapter Interface

- [x] 6.1.1 Create `GeneratorEngineAdapter<T>` interface
- [x] 6.1.2 Define generate() method accepting GeneratorParameter
- [x] 6.1.3 Define GeneratorResult<T> return type

### 6.2 ESM Generator Adapter

- [x] 6.2.1 Create `EsmGeneratorAdapter` class
- [x] 6.2.2 Implement adapter wrapping `EsmGenerator.execute()`
- [x] 6.2.3 Implement actor type discriminator filtering
- [x] 6.2.4 Implement target directory resolution
- [x] 6.2.5 Implement template loading for ESM templates
- [x] 6.2.6 Implement invalid model error handling

### 6.3 PSM Generator Adapter

- [x] 6.3.1 Create `PsmGeneratorAdapter` class
- [x] 6.3.2 Implement adapter wrapping `PsmGenerator.execute()`
- [x] 6.3.3 Implement actor type discriminator filtering
- [x] 6.3.4 Implement target directory resolution
- [x] 6.3.5 Implement template loading for PSM templates (SDK, JAX-RS, etc.)

### 6.4 JSL Generator Adapter

- [x] 6.4.1 Create `JslGeneratorAdapter` class
- [x] 6.4.2 Implement adapter wrapping JSL generator
- [x] 6.4.3 Implement JSL-specific discriminator context
- [x] 6.4.4 Implement template loading for JSL templates

### 6.5 UI Generator Adapter

- [x] 6.5.1 Create `UiGeneratorAdapter` class
- [x] 6.5.2 Implement adapter wrapping `UiGenerator.execute()`
- [x] 6.5.3 Implement actor type discriminator filtering for UI
- [x] 6.5.4 Implement template loading for UI templates (React, TypeScript, etc.)

### 6.6 Template Loading

- [x] 6.6.1 Create `TemplateLoader` class
- [x] 6.6.2 Implement loading template by name from template projects
- [x] 6.6.3 Implement loading template from custom location
- [x] 6.6.4 Implement template not found error handling
- [x] 6.6.5 Implement invalid template descriptor error handling

### 6.7 Target Directory Resolution

- [x] 6.7.1 Implement target directory resolution with property expansion
- [x] 6.7.2 Implement relative path resolution (relative to project root)
- [x] 6.7.3 Implement absolute path handling

### 6.8 Concurrent Generation

- [x] 6.8.1 Implement parallel generation for multiple discriminators
- [x] 6.8.2 Implement thread-safe generation
- [x] 6.8.3 Implement concurrent shared resource access

### 6.9 Generator Error Handling

- [x] 6.9.1 Implement template error handling (TemplateProcessingException)
- [x] 6.9.2 Implement file write error handling (FileWriteException)
- [x] 6.9.3 Implement discriminator evaluation error handling
- [x] 6.9.4 Implement element exclusion on discriminator failure

### 6.10 Generator Result Aggregation

- [x] 6.10.1 Implement aggregation of results from multiple generators
- [x] 6.10.2 Implement aggregation of successful and failed generators
- [x] 6.10.3 Implement generator result summary output (table with counts and times)

## 7. Comparison and Testing (Phase 3)

### 7.1 Comparison Framework

- [x] 7.1.1 Create `PipelineComparator` class
- [x] 7.1.2 Create `ComparisonResult` class with status and differences
- [x] 7.1.3 Implement ETL vs ZETA comparison for single model
- [x] 7.1.4 Implement comparison result aggregation for multiple models
- [x] 7.1.5 Implement comparison for equivalent models (EQUIVALENT status)
- [x] 7.1.6 Implement comparison for different models (DIFFERENT status)
- [x] 7.1.7 Implement detection of missing elements in ZETA output
- [x] 7.1.8 Implement detection of extra elements in ZETA output

### 7.2 Comparison Modes

- [x] 7.2.1 Implement STRICT mode (exact match required)
- [x] 7.2.2 Implement STRUCTURAL mode (ignore XMI IDs, ordering)
- [x] 7.2.3 Implement LENIENT mode (ignore minor differences)
- [x] 7.2.4 Implement invalid comparison mode error handling

### 7.3 External Model Discovery

- [x] 7.3.1 Create `ExternalModelDiscovery` class
- [x] 7.3.2 Implement model discovery from base directory
- [x] 7.3.3 Implement naming convention pattern matching ({name}-esm.model, etc.)
- [x] 7.3.4 Implement handling when no models found (skip with assumption)
- [x] 7.3.5 Implement handling of invalid models (skip with warning)
- [x] 7.3.6 Implement custom base directory via system property

### 7.4 Performance Metrics Collection

- [x] 7.4.1 Implement ETL execution time measurement
- [x] 7.4.2 Implement ZETA execution time measurement
- [x] 7.4.3 Implement speedup ratio calculation (ETL / ZETA)
- [x] 7.4.4 Implement metrics recording for transformation failures

### 7.5 Comparison Result Output

- [x] 7.5.1 Implement console table output (Model, ETL, ZETA, Result, Diffs columns)
- [x] 7.5.2 Implement JSON output to target/comparison-results.json
- [x] 7.5.3 Implement JSON structure with timestamp, mode, and per-model results
- [x] 7.5.4 Implement JSON differences array with element details

### 7.6 JUnit TestFactory Pattern

- [x] 7.6.1 Create `ExternalModelDiscoveryComparisonTest` class
- [x] 7.6.2 Implement @TestFactory method for dynamic test generation
- [x] 7.6.3 Implement one DynamicTest per discovered model
- [x] 7.6.4 Implement final summary test (printSummaryAndWriteJson)
- [x] 7.6.5 Implement test tagging with "comparison" and "performance"

### 7.7 Model Loading Error Handling

- [x] 7.7.1 Implement metamodel incompatibility handling (skip test)
- [x] 7.7.2 Implement file read error handling (skip test)
- [x] 7.7.3 Implement continue testing after one model fails

### 7.8 Properties File Integration

- [x] 7.8.1 Implement loading of external-model-tests.properties
- [x] 7.8.2 Implement merge of discovered models with properties config
- [x] 7.8.3 Implement properties override of discovered config
- [x] 7.8.4 Implement properties add additional models

### 7.9 Cross-Module Comparison

- [x] 7.9.1 Implement ESM2PSM stage comparison
- [x] 7.9.2 Implement PSM2ASM stage comparison
- [x] 7.9.3 Implement comparison of multiple stages in sequence

### 7.10 Bash Script Integration

- [x] 7.10.1 Create run-comparison.sh script
- [x] 7.10.2 Implement --mode parameter (STRICT, STRUCTURAL, LENIENT)
- [x] 7.10.3 Implement --basedir parameter for custom models directory
- [x] 7.10.4 Implement --perf-only parameter (disable comparison)
- [x] 7.10.5 Implement --module parameter for single module execution
- [x] 7.10.6 Implement --json parameter for JSON stdout output
- [x] 7.10.7 Implement --help parameter
- [x] 7.10.8 Implement auto-detection of default models directory
- [x] 7.10.9 Implement Maven test invocation with performance profile
- [x] 7.10.10 Implement cross-module summary with pass/fail counts

### 7.11 Difference Reporting

- [x] 7.11.1 Implement reporting of missing elements in ZETA
- [x] 7.11.2 Implement reporting of extra elements in ZETA
- [x] 7.11.3 Implement reporting of attribute value differences
- [x] 7.11.4 Implement reporting of reference differences

### 7.12 Memory Profiling

- [x] 7.12.1 Implement enable memory profiling option
- [x] 7.12.2 Implement peak memory usage measurement
- [x] 7.12.3 Implement memory reduction calculation
- [x] 7.12.4 Implement disable memory profiling by default

## 8. Performance and Benchmarks (Phase 4)

### 8.1 Synthetic Model Generation

- [x] 8.1.1 Create `SyntheticModelGenerator` class
- [x] 8.1.2 Create `ModelSizeProfile` configuration class
- [x] 8.1.3 Create `EntityBuilder` for building synthetic entities
- [x] 8.1.4 Implement generate synthetic ESM model
- [x] 8.1.5 Implement generate synthetic PSM model
- [x] 8.1.6 Implement generation with custom entity count
- [x] 8.1.7 Implement generation with custom attribute count
- [x] 8.1.8 Implement generation with custom relation count
- [x] 8.1.9 Implement generation with inheritance depth
- [x] 8.1.10 Implement validation that generated models pass validation

### 8.2 Performance Benchmark Execution

- [x] 8.2.1 Create `PipelinePerformanceBenchmark` class
- [x] 8.2.2 Implement benchmark single model size with ETL
- [x] 8.2.3 Implement benchmark single model size with ZETA
- [x] 8.2.4 Implement benchmark multiple sizes (10, 100, 500, 1000)
- [x] 8.2.5 Implement warmup iterations (discard results)
- [x] 8.2.6 Implement measurement iterations with median calculation

### 8.3 Real Model Benchmarking

- [x] 8.3.1 Implement benchmark real models from directory
- [x] 8.3.2 Implement auto-discover real models
- [x] 8.3.3 Implement skip invalid real models with warnings

### 8.4 Performance Metrics Collection

- [x] 8.4.1 Create `PerformanceMetricsCollector` class
- [x] 8.4.2 Implement execution time measurement in milliseconds
- [x] 8.4.3 Implement peak memory usage measurement in MB
- [x] 8.4.4 Implement CPU usage measurement (optional)
- [x] 8.4.5 Implement throughput calculation (elements per second)

### 8.5 Benchmark Result Aggregation

- [x] 8.5.1 Implement aggregation of synthetic model results by size
- [x] 8.5.2 Implement aggregation of real model results by name
- [x] 8.5.3 Implement pairing of ETL and ZETA results
- [x] 8.5.4 Implement speedup calculation for each run
- [x] 8.5.5 Implement calculation of overall statistics (average, best, worst)

### 8.6 Performance Report Output

- [x] 8.6.1 Implement JSON report generation
- [x] 8.6.2 Implement HTML report generation
- [x] 8.6.3 Implement HTML bar chart for execution time comparison
- [x] 8.6.4 Implement HTML line chart for speedup trend
- [x] 8.6.5 Implement HTML detailed table with metrics
- [x] 8.6.6 Implement HTML summary section with overall stats

### 8.7 Bash Script for Benchmarks

- [x] 8.7.1 Create run-benchmark.sh script
- [x] 8.7.2 Implement --mode parameter (synthetic, real, both)
- [x] 8.7.3 Implement --sizes parameter for entity counts
- [x] 8.7.4 Implement --basedir parameter for real models directory
- [x] 8.7.5 Implement --iterations parameter
- [x] 8.7.6 Implement --memory-profiling parameter
- [x] 8.7.7 Implement --html parameter for HTML report path
- [x] 8.7.8 Implement --help parameter
- [x] 8.7.9 Implement default mode (both synthetic and real)

### 8.8 Memory Profiling

- [x] 8.8.1 Create `MemoryProfiler` class
- [x] 8.8.2 Implement enable memory profiling option
- [x] 8.8.3 Implement memory profiling during transformation
- [x] 8.8.4 Implement memory reduction percentage calculation
- [x] 8.8.5 Implement documentation of profiling overhead

### 8.9 JUnit Integration for Benchmarks

- [x] 8.9.1 Create `PipelinePerformanceBenchmark` test class
- [x] 8.9.2 Implement @ParameterizedTest with entityCount values
- [x] 8.9.3 Implement test tagging with "performance"
- [x] 8.9.4 Implement test timeout handling
- [x] 8.9.5 Configure Maven performance profile to include performance tests

### 8.10 Performance Baseline Tracking

- [x] 8.10.1 Implement baseline results saving to file
- [x] 8.10.2 Implement comparison against baseline
- [x] 8.10.3 Implement performance regression detection (20% slower threshold)
- [x] 8.10.4 Implement regression highlighting in report

### 8.11 Concurrent Benchmark Execution

- [x] 8.11.1 Implement parallel execution for independent benchmarks
- [x] 8.11.2 Implement thread-safe metrics collection

### 8.12 Benchmark Stability

- [x] 8.12.1 Implement warmup iterations to reduce variance
- [x] 8.12.2 Implement median value for final result
- [x] 8.12.3 Implement variance documentation (std dev, min, max)

### 8.13 Resource Cleanup

- [x] 8.13.1 Implement memory cleanup after each benchmark
- [x] 8.13.2 Implement model resource cleanup
- [x] 8.13.3 Implement temporary file cleanup
- [x] 8.13.4 Keep only report files after cleanup

## 9. Test-Driven Development (All Phases)

### 9.1 Unit Tests

- [x] 9.1.1 Write comprehensive unit tests for PipelineAggregator builder (positive, edge, negative cases)
- [x] 9.1.2 Write unit tests for YamlConfigLoader (valid, invalid, empty, missing file cases)
- [x] 9.1.3 Write unit tests for ConfigValidator (all validation scenarios)
- [x] 9.1.4 Write unit tests for DiscriminatorEvaluator (all expression types)
- [x] 9.1.5 Write unit tests for EtlTransformationAdapter
- [x] 9.1.6 Write unit tests for ZetaTransformationAdapter
- [x] 9.1.7 Write unit tests for all GeneratorEngineAdapter implementations
- [x] 9.1.8 Write unit tests for TemplateLoader
- [x] 9.1.9 Write unit tests for PipelineComparator
- [x] 9.1.10 Write unit tests for SyntheticModelGenerator
- [x] 9.1.11 Write unit tests for MemoryProfiler

### 9.2 Integration Tests

- [x] 9.2.1 Write integration tests for full pipeline execution with real models
- [x] 9.2.2 Write integration tests for Maven plugin goals
- [x] 9.2.3 Write integration tests for generator adapters with real templates
- [x] 9.2.4 Write integration tests for comparison framework with real models

### 9.3 Comparison Tests

- [x] 9.3.1 Write ExternalModelDiscoveryComparisonTest with @TestFactory pattern
- [x] 9.3.2 Write comparison tests for ESM2PSM stage
- [x] 9.3.3 Write comparison tests for PSM2ASM stage
- [x] 9.3.4 Write comparison tests for all pipeline stages

### 9.4 Performance Tests

- [x] 9.4.1 Write performance benchmark tests with @ParameterizedTest
- [x] 9.4.2 Write real model benchmark tests
- [x] 9.4.3 Write memory profiling tests

### 9.5 Script Tests

- [x] 9.5.1 Write tests for run-comparison.sh script output
- [x] 9.5.2 Write tests for run-benchmark.sh script output
- [x] 9.5.3 Validate script JSON output format

## 10. Documentation (All Phases)

### 10.1 User Documentation

- [x] 10.1.1 Write user guide for Pipeline Aggregator API
- [x] 10.1.2 Write API reference documentation (javadoc)
- [x] 10.1.3 Write comparison guide for ETL vs ZETA
- [x] 10.1.4 Write benchmark guide for performance testing
- [x] 10.1.5 Write migration guide from existing plugins

### 10.2 Configuration Documentation

- [x] 10.2.1 Create pipeline.yaml schema documentation
- [x] 10.2.2 Create example pipeline configurations (minimal, full, comparison)
- [x] 10.2.3 Document all configuration parameters with examples

### 10.3 Developer Documentation

- [x] 10.3.1 Write architecture overview
- [x] 10.3.2 Write contributor guide with TDD guidelines
- [x] 10.3.3 Write debugging guide for common issues

## 11. Example Configurations

- [x] 11.1 Create pipeline-minimal.yaml example
- [x] 11.2 Create pipeline-full.yaml example
- [x] 11.3 Create pipeline-rest-only.yaml example
- [x] 11.4 Create pipeline-ui-only.yaml example
- [x] 11.5 Create pipeline-comparison.yaml example
- [x] 11.6 Create pipeline-benchmark.yaml example

## 12. Release and Package

- [x] 12.1 Configure Maven release plugin
- [x] 12.2 Configure Maven deployment to repository
- [x] 12.3 Generate Javadoc for all modules
- [x] 12.4 Create source JAR for all modules
- [x] 12.5 Create aggregated Javadoc JAR
- [x] 12.6 Verify GPG signatures for release artifacts
