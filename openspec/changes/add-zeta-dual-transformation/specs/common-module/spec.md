# Common Module Specification

## Overview

This specification defines the requirements for the new judo-tatami-common module that contains shared code for dual transformation mode support.

## ADDED Requirements

### Requirement: REQ-CM-001 - Module Structure

The system SHALL provide a judo-tatami-common Maven module.

#### Scenario: Module creation
- Given: The project is built
- When: The common module is included
- Then: The module compiles successfully
- And: The module is available as a dependency

#### Scenario: Package structure
- Given: The common module exists
- When: The package structure is examined
- Then: Classes are in hu.blackbelt.judo.tatami.common package

#### Scenario: OSGi bundle
- Given: The common module is built
- When: The artifact is examined
- Then: It is packaged as an OSGi bundle
- And: Exports the common package

### Requirement: REQ-CM-002 - TransformationMode Enum

The module SHALL provide a TransformationMode enumeration.

#### Scenario: Enum values
- Given: TransformationMode is accessed
- When: Values are enumerated
- Then: EPSILON, ZETA, and DUAL values are available

#### Scenario: Default value
- Given: TransformationMode is used
- When: A default is needed
- Then: ZETA is the recommended default

### Requirement: REQ-CM-003 - ValidationMode Enum

The module SHALL provide a ValidationMode enumeration.

#### Scenario: Enum values
- Given: ValidationMode is accessed
- When: Values are enumerated
- Then: EPSILON, ZETA, and DUAL values are available

#### Scenario: Default value
- Given: ValidationMode is used
- When: A default is needed
- Then: ZETA is the recommended default

### Requirement: REQ-CM-004 - Model Comparator

The module SHALL provide a ModelComparator utility.

#### Scenario: Structural comparison
- Given: Two EMF models to compare
- When: ModelComparator.compare() is called
- Then: A ComparisonResult is returned
- And: Differences are identified

#### Scenario: Element matching by ID
- Given: Elements with XMI IDs
- When: Models are compared
- Then: Elements are matched by ID
- And: Unmatched elements are reported

#### Scenario: Attribute comparison
- Given: Matched elements
- When: Attributes are compared
- Then: Differing attribute values are reported
- And: Attribute names and values are included in report

#### Scenario: Reference comparison
- Given: Matched elements with references
- When: References are compared
- Then: Differing reference targets are reported
- And: Reference names are included in report

### Requirement: REQ-CM-005 - Comparison Result

The ModelComparator SHALL return structured comparison results.

#### Scenario: No differences
- Given: Identical models
- When: Comparison completes
- Then: ComparisonResult.getDifferences() returns empty list
- And: ComparisonResult.isIdentical() returns true

#### Scenario: With differences
- Given: Models with differences
- When: Comparison completes
- Then: ComparisonResult.getDifferences() returns non-empty list
- And: Each difference includes type, location, and details

### Requirement: REQ-CM-006 - Performance Metrics

The module SHALL provide performance measurement utilities.

#### Scenario: Timing capture
- Given: A transformation to measure
- When: PerformanceMetrics is used
- Then: Start and end times are captured
- And: Duration is calculated in milliseconds

#### Scenario: Memory measurement
- Given: Memory tracking is enabled
- When: Transformation completes
- Then: Memory usage before and after is captured
- And: Memory delta is calculated

#### Scenario: Metrics reporting
- Given: Metrics are captured
- When: Report is requested
- Then: Formatted timing and memory information is returned

### Requirement: REQ-CM-007 - Transformation Result Wrapper

The module SHALL provide a unified transformation result type.

#### Scenario: Result creation
- Given: A transformation completes
- When: TransformationResult is created
- Then: Output model is wrapped
- And: Execution mode is recorded
- And: Timing metrics are included

#### Scenario: Dual mode result
- Given: Dual mode transformation completes
- When: TransformationResult is created
- Then: Both outputs are available
- And: Comparison result is included

### Requirement: REQ-CM-008 - Module Dependencies

The common module SHALL have minimal dependencies.

#### Scenario: EMF dependency
- Given: The module compiles
- Then: org.eclipse.emf.ecore is a dependency
- And: org.eclipse.emf.common is a dependency

#### Scenario: No transformation framework dependency
- Given: The module compiles
- Then: The module does NOT depend on epsilon-runtime
- And: The module does NOT depend on judo-zeta directly
