# ESM2PSM Service Rules

## Overview

Zeta transformation rules for converting ESM service layer elements (transfer objects, attributes, relations, operations) to PSM service elements.

## ADDED Requirements

### Requirement: REQ-ZSR-001 - CreateMappedTransferObjectType Rule

The system SHALL transform ESM TransferObjectType with entity mapping to PSM MappedTransferObjectType.

#### Scenario: Transform mapped transfer object

**Given** an ESM TransferObjectType "OrderDTO" mapped to entity "Order"
**When** the CreateMappedTransferObjectType rule executes
**Then** a PSM MappedTransferObjectType "OrderDTO" is created with entityType referencing PSM "Order"

### Requirement: REQ-ZSR-002 - CreateUnmappedTransferObjectType Rule

The system SHALL transform ESM TransferObjectType without entity mapping to PSM UnmappedTransferObjectType.

#### Scenario: Transform unmapped transfer object

**Given** an ESM TransferObjectType "ErrorResponse" without entity mapping
**When** the CreateUnmappedTransferObjectType rule executes
**Then** a PSM UnmappedTransferObjectType "ErrorResponse" is created

### Requirement: REQ-ZSR-003 - CreateDefaultMappedTransferObjectTypeForEntity Rule

The system SHALL create default transfer object types for entities that need them.

#### Scenario: Create default transfer object

**Given** an ESM EntityType "Order" requiring a default transfer object
**When** the CreateDefaultMappedTransferObjectTypeForEntity rule executes
**Then** a PSM MappedTransferObjectType is created in "_default_transferobjecttypes/orders/"

### Requirement: REQ-ZSR-004 - CreateQueryCustomizerType Rule

The system SHALL create query customizer types for queryable transfer objects.

#### Scenario: Create query customizer

**Given** an ESM TransferObjectType "OrderDTO" that is queryable
**When** the CreateQueryCustomizerType rule executes
**Then** a PSM UnmappedTransferObjectType "_OrderDTOQueryCustomizer" is created with query attributes

### Requirement: REQ-ZSR-005 - CreateTransferAttributeFromAttribute Rule

The system SHALL transform ESM transfer attributes bound to entity attributes.

#### Scenario: Transform bound transfer attribute

**Given** an ESM DataMember on TransferObjectType bound to entity attribute "name"
**When** the CreateTransferAttributeFromAttribute rule executes
**Then** a PSM TransferAttribute is created with binding to PSM DataProperty "name"

### Requirement: REQ-ZSR-006 - CreateTransferAttributeFromProperty Rule

The system SHALL transform ESM transfer attributes from derived properties.

#### Scenario: Transform derived transfer attribute

**Given** an ESM DataMember with getterExpression "self.order.customer.name"
**When** the CreateTransferAttributeFromProperty rule executes
**Then** a PSM TransferAttribute is created with the getter expression

### Requirement: REQ-ZSR-007 - CreateTransferObjectRelation Rule

The system SHALL transform ESM transfer object relations to PSM TransferObjectRelation.

#### Scenario: Transform transfer relation

**Given** an ESM OneWayRelationMember from "OrderDTO" to "CustomerDTO"
**When** the CreateTransferObjectRelation rule executes
**Then** a PSM TransferObjectRelation is created from "OrderDTO" to "CustomerDTO"

### Requirement: REQ-ZSR-008 - CreateBoundOperation Rule

The system SHALL transform ESM operations bound to entities.

#### Scenario: Transform entity-bound operation

**Given** an ESM Operation "validate" on EntityType "Order"
**When** the CreateBoundOperation rule executes
**Then** a PSM BoundOperation "validate" is created on PSM EntityType "Order"

### Requirement: REQ-ZSR-009 - CreateBoundTransferOperation Rule

The system SHALL transform ESM operations on mapped transfer objects.

#### Scenario: Transform bound transfer operation

**Given** an ESM Operation "updateStatus" on TransferObjectType "OrderDTO"
**When** the CreateBoundTransferOperation rule executes
**Then** a PSM BoundTransferOperation "updateStatus" is created with binding to entity operation

### Requirement: REQ-ZSR-010 - CreateInstanceOperation Rule

The system SHALL transform ESM instance-level operations on entities.

#### Scenario: Transform instance operation

**Given** an ESM Operation with OperationType.INSTANCE on EntityType
**When** the CreateInstanceOperation rule executes
**Then** a PSM InstanceOperation is created

### Requirement: REQ-ZSR-011 - CreateInstanceTransferOperation Rule

The system SHALL transform ESM instance operations on transfer objects.

#### Scenario: Transform instance transfer operation

**Given** an ESM Operation with OperationType.INSTANCE on TransferObjectType
**When** the CreateInstanceTransferOperation rule executes
**Then** a PSM BoundTransferOperation with instance behavior is created

### Requirement: REQ-ZSR-012 - CreateUnboundTransferOperation Rule

The system SHALL transform ESM static (unbound) operations.

#### Scenario: Transform static operation

**Given** an ESM Operation with OperationType.STATIC on TransferObjectType
**When** the CreateUnboundTransferOperation rule executes
**Then** a PSM UnboundOperation is created

### Requirement: REQ-ZSR-013 - CreateParameter Rule

The system SHALL transform ESM operation parameters.

#### Scenario: Transform input parameter

**Given** an ESM Parameter "request" on Operation with cardinality [1..1]
**When** the CreateParameter rule executes
**Then** a PSM Parameter "request" is created with cardinality [1..1]

#### Scenario: Transform output parameter

**Given** an ESM Operation with output type "ResponseDTO"
**When** the CreateParameter rule executes
**Then** the PSM Operation has output referencing PSM "ResponseDTO"

### Requirement: REQ-ZSR-014 - CreateRangeTransferObjectRelation Rule

The system SHALL create range relations for navigable references.

#### Scenario: Create range relation

**Given** an ESM relation "customer" with rangeExpression
**When** the CreateRangeTransferObjectRelation rule executes
**Then** a PSM relation is created with getRange operation

### Requirement: REQ-ZSR-015 - CreateQueryFilterType Lazy Rule

The system SHALL provide a lazy rule to create query filter types.

#### Scenario: Create query filter type on demand

**Given** an ESM TransferObjectType with filterable attributes
**When** the CreateQueryFilterType lazy rule is invoked
**Then** a PSM filter type is created with filter attributes

### Requirement: REQ-ZSR-016 - CreateQuerySeekingType Lazy Rule

The system SHALL provide a lazy rule to create query seeking types for pagination.

#### Scenario: Create query seeking type on demand

**Given** an ESM TransferObjectType with seekable attributes
**When** the CreateQuerySeekingType lazy rule is invoked
**Then** a PSM seeking type is created with seek attributes

## Related Capabilities

- [esm2psm-data-rules](../esm2psm-data-rules/spec.md) - Transfer objects reference entities
- [esm2psm-type-rules](../esm2psm-type-rules/spec.md) - Transfer attributes reference types
