# ESM2PSM Data Rules

## Overview

Zeta transformation rules for converting ESM data structures (entities, attributes, relations, sequences) to PSM data elements.

## ADDED Requirements

### Requirement: REQ-ZDR-001 - CreateEntityType Rule

The system SHALL transform ESM EntityType to PSM EntityType with abstract flag and inheritance.

#### Scenario: Transform concrete entity

**Given** an ESM EntityType "Order" that is not abstract
**When** the CreateEntityType rule executes
**Then** a PSM EntityType "Order" is created with abstract=false

#### Scenario: Transform abstract entity with inheritance

**Given** an ESM EntityType "AbstractEntity" that is abstract
**And** an ESM EntityType "ConcreteEntity" that extends "AbstractEntity"
**When** the CreateEntityType rules execute
**Then** the PSM "ConcreteEntity" has a supertype reference to PSM "AbstractEntity"

### Requirement: REQ-ZDR-002 - CreatePrimitiveTypedElement Abstract Rule

The system SHALL provide an abstract rule for mapping dataType references on primitive-typed elements.

#### Scenario: Map dataType reference

**Given** an ESM DataMember with dataType referencing StringType
**When** the CreatePrimitiveTypedElement rule executes
**Then** the PSM element has dataType referencing the PSM StringType equivalent

### Requirement: REQ-ZDR-003 - CreateAttribute Rule

The system SHALL transform ESM DataMember to PSM DataProperty with all properties.

#### Scenario: Transform required identifier attribute

**Given** an ESM DataMember "id" that is required and an identifier
**When** the CreateAttribute rule executes
**Then** a PSM DataProperty "id" is created with required=true and identifier=true

#### Scenario: Transform derived attribute with expression

**Given** an ESM DataMember "fullName" with getterExpression "self.firstName + ' ' + self.lastName"
**When** the CreateAttribute rule executes
**Then** a PSM DataProperty "fullName" is created with the getter expression

### Requirement: REQ-ZDR-004 - CreateContainment Rule

The system SHALL transform ESM containment relations to PSM ContainmentRelation.

#### Scenario: Transform containment relation

**Given** an ESM OneWayRelationMember with RelationKind.COMPOSITION from Order to OrderItem
**When** the CreateContainment rule executes
**Then** a PSM ContainmentRelation is created from Order to OrderItem

### Requirement: REQ-ZDR-005 - CreateAssociationEndWithoutPartner Rule

The system SHALL transform ESM one-way association relations to PSM AssociationEnd.

#### Scenario: Transform one-way association

**Given** an ESM OneWayRelationMember with RelationKind.ASSOCIATION from Order to Customer
**When** the CreateAssociationEndWithoutPartner rule executes
**Then** a PSM AssociationEnd is created without partner reference

### Requirement: REQ-ZDR-006 - CreateAssociationEndWithPartner Rule

The system SHALL transform ESM two-way association relations to PSM AssociationEnd with partner.

#### Scenario: Transform two-way association

**Given** an ESM TwoWayRelationMember between Order.customer and Customer.orders
**When** the CreateAssociationEndWithPartner rule executes
**Then** PSM AssociationEnds are created with mutual partner references

### Requirement: REQ-ZDR-007 - CreateCardinalityForReferenceTypedElement Rule

The system SHALL set cardinality (lower/upper bounds) on reference-typed elements.

#### Scenario: Transform optional single reference

**Given** an ESM relation with lower=0 and upper=1
**When** the CreateCardinalityForReferenceTypedElement rule executes
**Then** the PSM relation has cardinality [0..1]

#### Scenario: Transform required unbounded collection

**Given** an ESM relation with lower=1 and upper=-1 (unbounded)
**When** the CreateCardinalityForReferenceTypedElement rule executes
**Then** the PSM relation has cardinality [1..*]

### Requirement: REQ-ZDR-008 - CreateEntitySequence Rule

The system SHALL transform entity-level sequences.

#### Scenario: Transform entity sequence

**Given** an ESM Sequence on EntityType "Order" with initial value 1000
**When** the CreateEntitySequence rule executes
**Then** a PSM Sequence is created with initial value 1000 on the PSM Order entity

### Requirement: REQ-ZDR-009 - CreateNamespaceSequence Rule

The system SHALL transform namespace-level sequences.

#### Scenario: Transform namespace sequence

**Given** an ESM Sequence in Package "orders" with initial value 1
**When** the CreateNamespaceSequence rule executes
**Then** a PSM Sequence is created in the PSM "orders" package

## Related Capabilities

- [esm2psm-type-rules](../esm2psm-type-rules/spec.md) - Attributes reference types
- [esm2psm-service-rules](../esm2psm-service-rules/spec.md) - Transfer objects reference entities
