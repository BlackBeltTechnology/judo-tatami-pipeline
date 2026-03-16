# Zeta Validation Specification

## Overview

This specification defines the requirements for Java-based model validations using the Zeta framework as an alternative to Epsilon EVL.

## ADDED Requirements

### Requirement: REQ-ZV-001 - ESM Zeta Validation

The system SHALL provide a Java/Zeta implementation of ESM model validation.

#### Scenario: Constraint validation
- Given: An ESM model with constraint violations
- When: Zeta ESM validation is executed
- Then: All constraint violations are detected
- And: Error messages match EVL validation output

#### Scenario: Critique validation
- Given: An ESM model with critique-level issues
- When: Zeta ESM validation is executed
- Then: All critique issues are detected as warnings
- And: Warning messages match EVL validation output

#### Scenario: Valid model
- Given: A valid ESM model
- When: Zeta ESM validation is executed
- Then: No errors or warnings are reported

### Requirement: REQ-ZV-002 - Expression ESM Zeta Validation

The system SHALL provide a Java/Zeta implementation of Expression ESM validation.

#### Scenario: Expression validation
- Given: An ESM model with expressions
- When: Zeta expression validation is executed
- Then: Invalid expressions are detected
- And: Results match EVL validation output

### Requirement: REQ-ZV-003 - Validation Annotations

Zeta validations SHALL use standardized annotations.

#### Scenario: Constraint annotation
- Given: A validation method for error-level checks
- When: The method is annotated with @Constraint
- Then: The constraint name and message are captured
- And: Violations are reported as errors

#### Scenario: Critique annotation
- Given: A validation method for warning-level checks
- When: The method is annotated with @Critique
- Then: The critique name and message are captured
- And: Violations are reported as warnings

#### Scenario: Guard annotation
- Given: A validation rule with preconditions
- When: The guard condition is false
- Then: The validation rule is skipped

### Requirement: REQ-ZV-004 - Validation Context

Zeta validations SHALL have access to a validation context.

#### Scenario: Model access
- Given: A validation is executing
- When: The validation needs model elements
- Then: The context provides access to all model contents

#### Scenario: Related element access
- Given: A validation checks relationships between elements
- When: The validation needs related elements
- Then: The context provides navigation methods

### Requirement: REQ-ZV-005 - Validation Result Format

Zeta validation results SHALL be compatible with EVL results.

#### Scenario: Error reporting
- Given: A Zeta validation finds errors
- When: Results are collected
- Then: Errors include element reference, constraint name, and message
- And: Format is compatible with existing error handling

#### Scenario: Warning reporting
- Given: A Zeta validation finds warnings
- When: Results are collected
- Then: Warnings include element reference, critique name, and message

### Requirement: REQ-ZV-006 - Constraint Name Constants

Validation constraint names SHALL be defined as constants.

#### Scenario: ESM constraint constants
- Given: ESM validation constraints are defined
- When: Constraint names are referenced
- Then: Constants from EsmConstraintNames class are used

#### Scenario: Consistent naming
- Given: A constraint is used in multiple places
- When: The constraint name is needed
- Then: The same constant is used everywhere
- And: Names are consistent between EVL and Zeta implementations
