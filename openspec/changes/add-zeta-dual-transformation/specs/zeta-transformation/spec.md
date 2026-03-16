# Zeta Transformation Specification

## Overview

This specification defines the requirements for Java-based model transformations using the Zeta framework as an alternative to Epsilon ETL.

## ADDED Requirements

### Requirement: REQ-ZT-001 - ESM to PSM Zeta Transformation

The system SHALL provide a Java/Zeta implementation of the ESM to PSM transformation.

#### Scenario: Basic model transformation
- Given: A valid ESM model
- When: The Zeta ESM2PSM transformation is executed
- Then: A valid PSM model is produced
- And: The output is structurally identical to ETL output

#### Scenario: Namespace transformation
- Given: An ESM model with packages
- When: The transformation executes
- Then: PSM packages are created with correct hierarchy
- And: Package names and documentation are preserved

#### Scenario: Entity transformation
- Given: An ESM model with entity types
- When: The transformation executes
- Then: PSM entity types are created
- And: Inheritance relationships are preserved
- And: Attributes and relations are transformed

#### Scenario: Transfer object transformation
- Given: An ESM model with transfer object types
- When: The transformation executes
- Then: PSM transfer objects are created
- And: Transfer attributes and relations are transformed
- And: Operations are transformed

### Requirement: REQ-ZT-002 - ASM to Script Zeta Transformation

The system SHALL provide a Java/Zeta implementation of the ASM to Script transformation.

#### Scenario: Script generation
- Given: A valid ASM model
- When: The Zeta ASM2Script transformation is executed
- Then: Script model elements are generated
- And: The output matches ETL output

### Requirement: REQ-ZT-003 - Script to Operation Zeta Transformation

The system SHALL provide a Java/Zeta implementation of the Script to Operation transformation.

#### Scenario: Operation binding
- Given: A valid Script model
- When: The Zeta Script2Operation transformation is executed
- Then: Operations are bound correctly
- And: The output matches ETL output

### Requirement: REQ-ZT-004 - Transformation Rule Annotations

Zeta transformations SHALL use standardized annotations.

#### Scenario: TransformRule annotation
- Given: A transformation rule method
- When: The method is annotated with @TransformRule
- Then: The rule name and description are captured
- And: The rule is registered with the transformation registry

#### Scenario: Abstract rule annotation
- Given: A base rule that should not execute directly
- When: The method is annotated with @Abstract
- Then: The rule is only executed when extended by another rule

#### Scenario: Lazy rule annotation
- Given: A rule that should execute on demand
- When: The method is annotated with @Lazy
- Then: The rule only executes when explicitly requested via equivalent()

#### Scenario: Extends annotation
- Given: A rule that inherits from another rule
- When: The method is annotated with @Extends("ParentRule")
- Then: The parent rule executes first
- And: The child rule receives the parent's output

### Requirement: REQ-ZT-005 - Extension Method Support

Zeta transformations SHALL support extension methods equivalent to EOL operations.

#### Scenario: ExtensionMethod annotation
- Given: A class with extension methods for an EClass
- When: The class is annotated with @ExtensionMethod(TargetClass.class)
- Then: Methods in the class extend the target EClass

#### Scenario: Cached extension method
- Given: An extension method annotated with @Cached
- When: The method is called multiple times with the same object
- Then: The result is cached and returned without re-execution

### Requirement: REQ-ZT-006 - Transformation Context

Zeta transformations SHALL have access to a transformation context.

#### Scenario: Source model access
- Given: A transformation is executing
- When: The transformation needs source model elements
- Then: The context provides access to all source model contents

#### Scenario: Target element creation
- Given: A transformation rule is executing
- When: The rule needs to create a target element
- Then: The context provides factory methods for target elements

#### Scenario: Equivalent resolution
- Given: A transformation needs to find the target for a source element
- When: equivalent() is called on the context
- Then: The matching target element is returned
- And: Lazy rules are triggered if necessary

### Requirement: REQ-ZT-007 - Transformation Trace

Zeta transformations SHALL produce transformation traces compatible with ETL traces.

#### Scenario: Trace generation
- Given: A Zeta transformation completes
- When: Trace creation is enabled
- Then: A trace model is produced
- And: The trace format matches ETL trace format

#### Scenario: Trace resolution
- Given: A transformation trace exists
- When: The trace is resolved against source and target models
- Then: EObject mappings are correctly established

### Requirement: REQ-ZT-008 - Constraint Name Constants

Constraint and rule names SHALL be defined as constants for reference consistency.

#### Scenario: Constant usage
- Given: A constraint is defined
- When: The constraint name is referenced
- Then: A constant from the appropriate constants class is used
- And: The same constant is used in all references
