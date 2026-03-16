# Dual Transformation Mode Specification

## Overview

This specification defines the dual transformation mode capability that allows running both Epsilon ETL and Zeta Java transformations in parallel, with result comparison for validation.

## ADDED Requirements

### Requirement: REQ-DTM-001 - Transformation Mode Selection

The system SHALL support selecting the transformation execution mode via configuration parameter.

#### Scenario: Default mode is Zeta
- Given: A transformation workflow is configured
- When: No explicit transformation mode is specified
- Then: The transformation executes using Zeta engine

#### Scenario: Epsilon mode selection
- Given: A transformation workflow is configured
- When: transformationMode is set to "epsilon"
- Then: The transformation executes using Epsilon ETL engine

#### Scenario: Zeta mode selection
- Given: A transformation workflow is configured
- When: transformationMode is set to "zeta"
- Then: The transformation executes using Zeta Java engine

#### Scenario: Dual mode selection
- Given: A transformation workflow is configured
- When: transformationMode is set to "dual"
- Then: The transformation executes using both engines and compares results

### Requirement: REQ-DTM-002 - Validation Mode Selection

The system SHALL support selecting the validation execution mode via configuration parameter.

#### Scenario: Default validation mode is Zeta
- Given: A validation workflow is configured
- When: No explicit validation mode is specified
- Then: The validation executes using Zeta engine

#### Scenario: Epsilon validation mode
- Given: A validation workflow is configured
- When: validationMode is set to "epsilon"
- Then: The validation executes using Epsilon EVL engine

#### Scenario: Zeta validation mode
- Given: A validation workflow is configured
- When: validationMode is set to "zeta"
- Then: The validation executes using Zeta Java validators

### Requirement: REQ-DTM-003 - Model Comparison in Dual Mode

When dual mode is selected, the system SHALL compare output models from both engines.

#### Scenario: Identical outputs pass
- Given: Dual transformation mode is enabled
- When: Both engines produce structurally identical output models
- Then: The transformation completes successfully
- And: The Zeta output is used as the result

#### Scenario: Different outputs fail
- Given: Dual transformation mode is enabled
- When: Engines produce structurally different output models
- Then: The transformation fails with comparison error
- And: Differences are reported in detail

### Requirement: REQ-DTM-004 - Transformation Mode Enum

The system SHALL provide a `TransformationMode` enum with values: EPSILON, ZETA, DUAL.

#### Scenario: Enum values accessible
- Given: The common module is available
- When: Code references TransformationMode
- Then: All three values (EPSILON, ZETA, DUAL) are available

### Requirement: REQ-DTM-005 - Validation Mode Enum

The system SHALL provide a `ValidationMode` enum with values: EPSILON, ZETA, DUAL.

#### Scenario: Enum values accessible
- Given: The common module is available
- When: Code references ValidationMode
- Then: All three values (EPSILON, ZETA, DUAL) are available

### Requirement: REQ-DTM-006 - Workflow Parameter Integration

Transformation and validation mode SHALL be configurable via workflow parameters.

#### Scenario: Maven plugin configuration
- Given: judo-tatami-workflow-maven-plugin is used
- When: transformationMode and validationMode are specified in configuration
- Then: The workflow uses the specified modes

#### Scenario: Programmatic configuration
- Given: TransformationContext is created programmatically
- When: Mode parameters are set on the context
- Then: The transformation work uses the specified modes

### Requirement: REQ-DTM-007 - Backward Compatibility

Existing workflows without mode configuration SHALL continue to work.

#### Scenario: Legacy workflow execution
- Given: An existing workflow without mode configuration
- When: The workflow is executed
- Then: The workflow completes successfully using default Zeta mode
- And: No code changes are required to existing integrations
