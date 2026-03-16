# ESM2PSM Namespace Rules

## Overview

Zeta transformation rules for converting ESM namespace elements (Model, Package) to PSM namespace elements.

## ADDED Requirements

### Requirement: REQ-ZNR-001 - CreateNamedElement Abstract Rule

The system SHALL provide an abstract transformation rule that maps ESM NamedElement properties to PSM NamedElement.

#### Scenario: Transform named element with name and documentation

**Given** an ESM NamedElement with name "Customer" and documentation "Customer entity"
**When** the CreateNamedElement rule executes
**Then** the PSM NamedElement has name "Customer" and documentation "Customer entity"

### Requirement: REQ-ZNR-002 - CreateNamespaceElement Abstract Rule

The system SHALL provide an abstract transformation rule that maps ESM NamespaceElement to PSM NamespaceElement and adds it to the parent namespace.

#### Scenario: Transform namespace element and add to parent

**Given** an ESM NamespaceElement inside a Package "orders"
**When** the CreateNamespaceElement rule executes
**Then** the PSM NamespaceElement is added to the PSM equivalent of the "orders" package

### Requirement: REQ-ZNR-003 - CreateModel Rule

The system SHALL transform ESM Model to PSM Model with id and version properties.

#### Scenario: Transform model with version

**Given** an ESM Model with id "demo" and version "1.0.0"
**When** the CreateModel rule executes
**Then** the PSM Model has id "(esm/demo)/Model" and version "1.0.0"

### Requirement: REQ-ZNR-004 - CreatePackage Rule

The system SHALL transform ESM Package to PSM Package and add it to the parent namespace.

#### Scenario: Transform package in model

**Given** an ESM Package "orders" in a Model
**When** the CreatePackage rule executes
**Then** the PSM Package "orders" is created with id "(esm/{packageId})/Package" and added to the PSM Model

### Requirement: REQ-ZNR-005 - CreateGeneratedNavigationRootPackage Lazy Rule

The system SHALL provide a lazy rule to create the "_generated_navigations" package on demand.

#### Scenario: Create navigation root package on demand

**Given** an ESM Model
**When** the CreateGeneratedNavigationRootPackage lazy rule is invoked via equivalent()
**Then** a PSM Package "_generated_navigations" is created and added to the PSM Model

### Requirement: REQ-ZNR-006 - CreateGeneratedDefaultTransferObjectTypeRootPackage Lazy Rule

The system SHALL provide a lazy rule to create the "_default_transferobjecttypes" package on demand.

#### Scenario: Create default TO root package on demand

**Given** an ESM Model
**When** the CreateGeneratedDefaultTransferObjectTypeRootPackage lazy rule is invoked
**Then** a PSM Package "_default_transferobjecttypes" is created and added to the PSM Model

### Requirement: REQ-ZNR-007 - CreateExtensionRootPackage Lazy Rule

The system SHALL provide a lazy rule to create the "_extension" package on demand.

#### Scenario: Create extension root package on demand

**Given** an ESM Model
**When** the CreateExtensionRootPackage lazy rule is invoked
**Then** a PSM Package "_extension" is created and added to the PSM Model

### Requirement: REQ-ZNR-008 - CreateGeneratedDefaultTransferObjectTypePackage Lazy Rule

The system SHALL provide a lazy rule to create nested default TO packages mirroring the ESM package structure.

#### Scenario: Create default TO package for nested ESM package

**Given** an ESM Package "orders" in Model
**When** the CreateGeneratedDefaultTransferObjectTypePackage lazy rule is invoked
**Then** a PSM Package "orders" is created inside "_default_transferobjecttypes"

### Requirement: REQ-ZNR-009 - CreateExtensionPackage Lazy Rule

The system SHALL provide a lazy rule to create extension packages mirroring the ESM package structure.

#### Scenario: Create extension package for nested ESM package

**Given** an ESM Package "orders" in Model
**When** the CreateExtensionPackage lazy rule is invoked
**Then** a PSM Package "orders" is created inside "_extension"

## Related Capabilities

- [esm2psm-type-rules](../esm2psm-type-rules/spec.md) - Type rules depend on namespace rules for package creation
- [esm2psm-data-rules](../esm2psm-data-rules/spec.md) - Data rules add entities to namespaces
