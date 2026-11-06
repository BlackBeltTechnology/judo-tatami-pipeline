# Pipeline API Specification

## ADDED Requirements

### Requirement: Builder Pattern for Pipeline Aggregator Construction
The API SHALL provide a builder pattern for constructing PipelineAggregator instances with fluent configuration.

#### Scenario: Build aggregator with all parameters
- **GIVEN** a source model and configuration
- **WHEN** constructing PipelineAggregator using builder
- **THEN** all parameters shall be configurable via fluent builder methods
- **AND** the builder shall validate required parameters before build

#### Scenario: Build aggregator with minimal parameters
- **GIVEN** only a source model
- **WHEN** constructing PipelineAggregator using builder
- **THEN** sensible defaults shall be applied for optional parameters
- **AND** the build shall succeed without explicit configuration

#### Scenario: Builder validation on missing required parameters
- **GIVEN** a builder without required parameters set
- **WHEN** calling build()
- **THEN** an IllegalArgumentException shall be thrown
- **AND** the error message shall list the missing required parameters

### Requirement: Transformation Engine Switching
The API SHALL support switching between ETL and ZETA transformation engines at runtime.

#### Scenario: Switch to ZETA engine
- **GIVEN** a PipelineAggregator with default engine
- **WHEN** setting engine to TransformationEngine.ZETA
- **THEN** all subsequent transformations shall use ZETA engine

#### Scenario: Switch to ETL engine
- **GIVEN** a PipelineAggregator with ZETA engine
- **WHEN** setting engine to TransformationEngine.ETL
- **THEN** all subsequent transformations shall use ETL engine

#### Scenario: Invalid engine switch during active transformation
- **GIVEN** a PipelineAggregator with transformation in progress
- **WHEN** attempting to switch engine
- **THEN** an IllegalStateException shall be thrown
- **AND** the error message shall indicate that engine cannot be changed during active transformation

### Requirement: Full Pipeline Execution
The API SHALL execute the complete transformation pipeline from source to all configured targets.

#### Scenario: Execute full pipeline with ZETA
- **GIVEN** a PipelineAggregator configured with ZETA engine and valid source model
- **WHEN** calling execute()
- **THEN** all enabled stages shall be executed in dependency order
- **AND** the result shall contain outputs from each stage
- **AND** metrics shall be collected for each stage

#### Scenario: Execute full pipeline with ETL
- **GIVEN** a PipelineAggregator configured with ETL engine and valid source model
- **WHEN** calling execute()
- **THEN** all enabled stages shall be executed in dependency order
- **AND** the result shall contain outputs from each stage

#### Scenario: Full pipeline execution with stage failure
- **GIVEN** a PipelineAggregator with a stage configured to fail
- **WHEN** calling execute()
- **THEN** the pipeline shall abort at the failing stage
- **AND** the result shall have status FAILED
- **AND** the result shall contain error details

#### Scenario: Full pipeline execution with disabled stages
- **GIVEN** a PipelineAggregator with some stages disabled in configuration
- **WHEN** calling execute()
- **THEN** only enabled stages shall be executed
- **AND** disabled stages shall be skipped

### Requirement: Selective Stage Execution
The API SHALL support executing individual pipeline stages.

#### Scenario: Execute single stage
- **GIVEN** a PipelineAggregator with configured stages
- **WHEN** calling executeStage("esm2psm")
- **THEN** only the ESM2PSM stage shall be executed
- **AND** other stages shall not be executed

#### Scenario: Execute multiple stages in sequence
- **GIVEN** a PipelineAggregator with configured stages
- **WHEN** calling executeStage("esm2psm") then executeStage("psm2asm")
- **THEN** both stages shall be executed in order
- **AND** outputs from first stage shall be available to second stage

#### Scenario: Execute stage with invalid name
- **GIVEN** a PipelineAggregator
- **WHEN** calling executeStage("invalid-stage-name")
- **THEN** an IllegalArgumentException shall be thrown
- **AND** the error message shall list valid stage names

#### Scenario: Execute stage without required inputs
- **GIVEN** a PipelineAggregator without prior stage execution
- **WHEN** calling executeStage for a stage requiring inputs from previous stage
- **THEN** an IllegalStateException shall be thrown
- **AND** the error message shall indicate missing required inputs

### Requirement: Parallel Pipeline Execution
The API SHALL support parallel execution of independent pipeline stages.

#### Scenario: Execute parallelizable stages in parallel
- **GIVEN** a PipelineAggregator with parallel enabled
- **AND** stages configured that have no dependencies
- **WHEN** calling execute()
- **THEN** independent stages shall execute in parallel
- **AND** execution time shall be less than sequential execution

#### Scenario: Parallel execution respects stage dependencies
- **GIVEN** a PipelineAggregator with parallel enabled
- **AND** stages with dependencies (e.g., PSM2ASM depends on ESM2PSM)
- **WHEN** calling execute()
- **THEN** dependent stages shall execute after their dependencies complete
- **AND** independent stages shall execute in parallel

#### Scenario: Disable parallel execution
- **GIVEN** a PipelineAggregator with parallel disabled
- **WHEN** calling execute()
- **THEN** all stages shall execute sequentially
- **AND** stages shall execute in dependency order

### Requirement: Pipeline Result Reporting
The API SHALL provide comprehensive results including outputs, metrics, and errors.

#### Scenario: Successful pipeline result
- **GIVEN** a PipelineAggregator with successful pipeline execution
- **WHEN** examining PipelineResult
- **THEN** status shall be SUCCESS
- **AND** stageResults shall contain results for each executed stage
- **AND** metrics shall contain execution times and memory usage
- **AND** errors shall be empty

#### Scenario: Failed pipeline result
- **GIVEN** a PipelineAggregator with failed pipeline execution
- **WHEN** examining PipelineResult
- **THEN** status shall be FAILED
- **AND** errors shall contain details of the failure
- **AND** stageResults shall contain results up to the point of failure

#### Scenario: Partial pipeline result
- **GIVEN** a PipelineAggregator with some stages failing but others succeeding
- **WHEN** examining PipelineResult
- **THEN** status shall be PARTIAL
- **AND** stageResults shall contain both successful and failed stages
- **AND** errors shall contain details of failures

### Requirement: Execution Metrics Collection
The API SHALL collect execution metrics including time, memory, and CPU usage when enabled.

#### Scenario: Collect metrics with successful execution
- **GIVEN** a PipelineAggregator with metrics enabled
- **WHEN** executing pipeline successfully
- **THEN** ExecutionMetrics shall contain time per stage
- **AND** ExecutionMetrics shall contain peak memory usage
- **AND** ExecutionMetrics shall contain total pipeline time

#### Scenario: Metrics disabled
- **GIVEN** a PipelineAggregator with metrics disabled
- **WHEN** executing pipeline
- **THEN** ExecutionMetrics shall be null or empty

#### Scenario: Metrics with failed execution
- **GIVEN** a PipelineAggregator with metrics enabled
- **WHEN** pipeline execution fails
- **THEN** ExecutionMetrics shall still be available
- **AND** metrics shall include data up to the point of failure

### Requirement: Thread Safety
The PipelineAggregator SHALL be thread-safe for concurrent read operations but not for concurrent modifications.

#### Scenario: Concurrent read operations
- **GIVEN** a PipelineAggregator being executed in one thread
- **WHEN** another thread reads configuration or results
- **THEN** read operations shall succeed without interference
- **AND** no race conditions shall occur

#### Scenario: Concurrent modification attempts
- **GIVEN** a PipelineAggregator being executed in one thread
- **WHEN** another thread attempts to modify configuration
- **THEN** a ConcurrentModificationException shall be thrown
- **OR** the modification shall be queued and applied after current execution completes

#### Scenario: Multiple sequential executions
- **GIVEN** a PipelineAggregator
- **WHEN** executing pipeline multiple times sequentially
- **THEN** each execution shall be independent
- **AND** results from one execution shall not affect another

### Requirement: Error Handling and Reporting
The API SHALL provide detailed error information for debugging and troubleshooting.

#### Scenario: Configuration error at build time
- **GIVEN** invalid configuration (e.g., invalid YAML)
- **WHEN** building PipelineAggregator
- **THEN** a ConfigException shall be thrown
- **AND** the exception shall include location of error in configuration
- **AND** the exception shall suggest how to fix the error

#### Scenario: Model loading error
- **GIVEN** a PipelineAggregator configured with non-existent model file
- **WHEN** attempting to load the model
- **THEN** a ModelLoadingException shall be thrown
- **AND** the exception shall include the file path
- **AND** the exception shall include the reason for failure

#### Scenario: Transformation error
- **GIVEN** a PipelineAggregator with valid model
- **WHEN** a transformation stage throws an exception
- **THEN** a TransformationException shall be thrown
- **AND** the exception shall include the stage name
- **AND** the exception shall include the original cause

#### Scenario: Graceful degradation for non-critical errors
- **GIVEN** a PipelineAggregator with non-critical errors (e.g., warning during transformation)
- **WHEN** executing pipeline
- **THEN** the pipeline shall complete with status PARTIAL
- **AND** warnings shall be available in PipelineResult
- **AND** warnings shall not cause pipeline failure
