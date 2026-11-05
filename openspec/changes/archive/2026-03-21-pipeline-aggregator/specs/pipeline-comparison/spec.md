# Pipeline Comparison Specification

## ADDED Requirements

### Requirement: ETL vs ZETA Comparison
The system SHALL compare outputs from ETL and ZETA transformation engines on the same source model.

#### Scenario: Compare equivalent models
- **GIVEN** a source model that produces identical ETL and ZETA outputs
- **WHEN** running comparison
- **THEN** the result shall be EQUIVALENT
- **AND** no differences shall be reported

#### Scenario: Compare different models
- **GIVEN** a source model that produces different ETL and ZETA outputs
- **WHEN** running comparison with STRICT mode
- **THEN** the result shall be DIFFERENT
- **AND** differences shall be listed with details

#### Scenario: Compare with missing elements in ZETA
- **GIVEN** a source model where ZETA transformation produces fewer elements than ETL
- **WHEN** running comparison
- **THEN** the result shall be DIFFERENT
- **AND** missing elements shall be listed with their types

#### Scenario: Compare with extra elements in ZETA
- **GIVEN** a source model where ZETA transformation produces more elements than ETL
- **WHEN** running comparison
- **THEN** the result shall be DIFFERENT
- **AND** extra elements shall be listed with their types

### Requirement: Comparison Modes
The system SHALL support three comparison modes: STRICT, STRUCTURAL, and LENIENT.

#### Scenario: STRICT mode comparison
- **GIVEN** two models with minor differences (e.g., XMI IDs, ordering)
- **WHEN** comparing with STRICT mode
- **THEN** all differences shall be reported
- **AND** equivalence shall require exact match

#### Scenario: STRUCTURAL mode comparison
- **GIVEN** two models with same structure but different XMI IDs
- **WHEN** comparing with STRUCTURAL mode
- **THEN** XMI ID differences shall be ignored
- **AND** only structural differences shall be reported

#### Scenario: LENIENT mode comparison
- **GIVEN** two models with same structure but minor attribute differences
- **WHEN** comparing with LENIENT mode
- **THEN** XMI ID and ordering differences shall be ignored
- **AND** only significant structural differences shall be reported

#### Scenario: Invalid comparison mode
- **GIVEN** a comparison mode value that is not STRICT, STRUCTURAL, or LENIENT
- **WHEN** attempting comparison
- **THEN** an IllegalArgumentException shall be thrown
- **AND** the error message shall list valid modes

### Requirement: External Model Discovery
The system SHALL auto-discover models from a base directory for comparison testing.

#### Scenario: Discover models from base directory
- **GIVEN** a base directory with model subdirectories
- **AND** each subdirectory contains a model file matching naming convention
- **WHEN** running external model discovery
- **THEN** all models shall be discovered
- **AND** a test shall be created for each discovered model

#### Scenario: Discovery with naming convention
- **GIVEN** a base directory with subdirectories
- **AND** model files named `{name}-esm.model` or similar
- **WHEN** running external model discovery
- **THEN** models shall be discovered by pattern matching
- **AND** the model name shall be derived from directory or file name

#### Scenario: Discovery with no models found
- **GIVEN** a base directory with no model files
- **WHEN** running external model discovery
- **THEN** the test shall be skipped
- **AND** an assumption failure shall be logged with explanation

#### Scenario: Discovery with invalid models
- **GIVEN** a base directory with some valid and some invalid model files
- **WHEN** running external model discovery
- **THEN** valid models shall be tested
- **AND** invalid models shall be skipped with logged warnings

#### Scenario: Custom base directory via system property
- **GIVEN** no default base directory
- **WHEN** setting `judo.test.discovery.basedir` system property
- **THEN** models shall be discovered from the specified directory

### Requirement: Performance Metrics Collection
The system SHALL collect performance metrics (execution time) during comparison.

#### Scenario: Collect ETL execution time
- **GIVEN** a source model
- **WHEN** running ETL transformation
- **THEN** execution time in milliseconds shall be measured
- **AND** time shall be recorded in comparison result

#### Scenario: Collect ZETA execution time
- **GIVEN** a source model
- **WHEN** running ZETA transformation
- **THEN** execution time in milliseconds shall be measured
- **AND** time shall be recorded in comparison result

#### Scenario: Calculate speedup ratio
- **GIVEN** a comparison with ETL and ZETA execution times
- **WHEN** both transformations complete
- **THEN** speedup ratio shall be calculated (ETL time / ZETA time)
- **AND** speedup shall be recorded in comparison result

#### Scenario: Metrics with transformation failure
- **GIVEN** a transformation that fails with error
- **WHEN** recording metrics
- **THEN** execution time shall still be recorded
- **AND** error status shall be indicated in result

### Requirement: Comparison Result Output
The system SHALL output comparison results in console table and JSON formats.

#### Scenario: Print console table
- **GIVEN** comparison results from multiple models
- **WHEN** printing summary
- **THEN** a formatted table shall be printed with columns: Model, ETL(ms), ZETA(ms), Result, Diffs
- **AND** each row shall show results for one model
- **AND** a summary row shall show totals and pass/fail counts

#### Scenario: Write JSON output file
- **GIVEN** comparison results
- **WHEN** writing JSON output
- **THEN** a file `target/comparison-results.json` shall be created
- **AND** JSON shall contain timestamp, comparison mode, and per-model results
- **AND** each model result shall contain: name, ETL time, ZETA time, result status, differences

#### Scenario: JSON output includes all differences
- **GIVEN** a comparison with differences found
- **WHEN** writing JSON output
- **THEN** differences array shall contain each difference
- **AND** each difference shall include: element type, element identifier, description

### Requirement: TestFactory Pattern for Dynamic Tests
The system SHALL use JUnit 5 @TestFactory for dynamic test generation.

#### Scenario: Generate dynamic test per model
- **GIVEN** multiple discovered models
- **WHEN** creating @TestFactory method
- **THEN** one DynamicTest shall be created per model
- **AND** each test shall have a descriptive display name

#### Scenario: Test runs comparison for single model
- **GIVEN** a dynamic test for a specific model
- **WHEN** the test executes
- **THEN** ETL and ZETA transformations shall be executed for that model
- **AND** outputs shall be compared
- **AND** result shall be recorded

#### Scenario: Summary test runs after all model tests
- **GIVEN** multiple dynamic tests for models
- **WHEN** all model tests complete
- **THEN** a final summary test shall execute
- **AND** summary test shall print console table
- **AND** summary test shall write JSON output

### Requirement: Model Loading Error Handling
The system SHALL handle model loading errors gracefully during discovery testing.

#### Scenario: Skip model with metamodel incompatibility
- **GIVEN** a discovered model file with incompatible metamodel version
- **WHEN** attempting to load the model
- **THEN** the test for that model shall be skipped
- **AND** an assumption shall be failed with explanation of incompatibility

#### Scenario: Skip model with file read error
- **GIVEN** a discovered model file that cannot be read
- **WHEN** attempting to load the model
- **THEN** the test for that model shall be skipped
- **AND** a warning shall be logged with the file path

#### Scenario: Continue testing after one model fails
- **GIVEN** multiple models where one fails during comparison
- **WHEN** running all tests
- **THEN** tests for other models shall continue
- **AND** failed model shall be reported in summary

### Requirement: Properties File Integration
The system SHALL merge discovered models with configurations from properties file.

#### Scenario: Load external-model-tests.properties
- **GIVEN** an `external-model-tests.properties` file exists
- **WHEN** running model discovery
- **THEN** properties file shall be loaded
- **AND** configurations shall be merged with discovered models

#### Scenario: Properties override discovered config
- **GIVEN** a model "northwind" discovered
- **AND** properties file contains custom configuration for "northwind"
- **WHEN** running comparison for "northwind"
- **THEN** properties file configuration shall override defaults

#### Scenario: Properties add additional models
- **GIVEN** discovered models from base directory
- **AND** properties file defines additional models not in base directory
- **WHEN** running comparison
- **THEN** both discovered and properties-defined models shall be tested

### Requirement: Cross-Module Comparison
The system SHALL support comparison across multiple transformation stages.

#### Scenario: Compare ESM2PSM stage
- **GIVEN** a source ESM model
- **WHEN** running comparison for ESM2PSM stage
- **THEN** ETL and ZETA ESM2PSM transformations shall be executed
- **AND** resulting PSM models shall be compared

#### Scenario: Compare PSM2ASM stage
- **GIVEN** a source PSM model
- **WHEN** running comparison for PSM2ASM stage
- **THEN** ETL and ZETA PSM2ASM transformations shall be executed
- **AND** resulting ASM models shall be compared

#### Scenario: Compare multiple stages in sequence
- **GIVEN** a source ESM model
- **WHEN** running comparison for ESM2PSM and PSM2ASM stages
- **THEN** ESM2PSM shall be compared first
- **AND** PSM2ASM shall be compared using output from ESM2PSM

### Requirement: Comparison Test Tagging
The system SHALL tag comparison tests for selective execution.

#### Scenario: Tests tagged with "comparison"
- **GIVEN** comparison test methods
- **WHEN** inspecting test tags
- **THEN** tests shall be tagged with "comparison"

#### Scenario: Tests tagged with "performance"
- **GIVEN** comparison test methods that collect metrics
- **WHEN** inspecting test tags
- **THEN** tests shall be tagged with "performance"

#### Scenario: Exclude comparison tests from default Maven run
- **GIVEN** Maven configured with `<excludedGroups>performance</excludedGroups>`
- **WHEN** running `mvn test`
- **THEN** comparison tests shall be excluded
- **AND** tests shall only run with `mvn test -Pperformance`

### Requirement: Bash Script Integration
The system SHALL provide a bash script `run-comparison.sh` for executing comparisons.

#### Scenario: Run comparison script with defaults
- **GIVEN** the run-comparison.sh script exists
- **AND** default models directory exists
- **WHEN** running `./run-comparison.sh`
- **THEN** comparison tests shall run with default settings
- **AND** results shall be printed to console

#### Scenario: Run comparison script with custom mode
- **GIVEN** the run-comparison.sh script exists
- **WHEN** running `./run-comparison.sh --mode=STRUCTURAL`
- **THEN** comparison tests shall run with STRUCTURAL mode

#### Scenario: Run comparison script with custom basedir
- **GIVEN** the run-comparison.sh script exists
- **WHEN** running `./run-comparison.sh --basedir=/path/to/models`
- **THEN** comparison tests shall use the specified base directory

#### Scenario: Run comparison script with JSON output
- **GIVEN** the run-comparison.sh script exists
- **WHEN** running `./run-comparison.sh --json`
- **THEN** comparison results shall be output as JSON to stdout

#### Scenario: Run comparison script for single module
- **GIVEN** the run-comparison.sh script exists
- **WHEN** running `./run-comparison.sh --module=esm2psm`
- **THEN** only the ESM2PSM comparison test shall run

#### Scenario: Run comparison script with help
- **GIVEN** the run-comparison.sh script exists
- **WHEN** running `./run-comparison.sh --help`
- **THEN** usage information shall be displayed
- **AND** available options shall be listed

### Requirement: Difference Reporting
The system SHALL provide detailed difference reporting for model comparisons.

#### Scenario: Report element missing in ZETA
- **GIVEN** an element exists in ETL output but not in ZETA output
- **WHEN** reporting differences
- **THEN** difference shall indicate "MISSING" in ZETA
- **AND** element type and identifier shall be included

#### Scenario: Report extra element in ZETA
- **GIVEN** an element exists in ZETA output but not in ETL output
- **WHEN** reporting differences
- **THEN** difference shall indicate "EXTRA" in ZETA
- **AND** element type and identifier shall be included

#### Scenario: Report attribute value difference
- **GIVEN** an element exists in both outputs but with different attribute values
- **WHEN** reporting differences
- **THEN** difference shall indicate "ATTRIBUTE_DIFFERENCE"
- **AND** attribute name and both values shall be included

#### Scenario: Report reference difference
- **GIVEN** an element has different target references in ETL vs ZETA
- **WHEN** reporting differences
- **THEN** difference shall indicate "REFERENCE_DIFFERENCE"
- **AND** reference name and both targets shall be included

### Requirement: Memory Profiling During Comparison
The system SHALL optionally collect memory usage metrics during comparison.

#### Scenario: Enable memory profiling
- **GIVEN** comparison tests with memory profiling enabled
- **WHEN** running transformations
- **THEN** peak memory usage shall be measured
- **AND** memory usage shall be recorded in results

#### Scenario: Disable memory profiling by default
- **GIVEN** comparison tests without memory profiling configuration
- **WHEN** running transformations
- **THEN** memory usage shall not be measured
- **AND** performance impact shall be minimal
