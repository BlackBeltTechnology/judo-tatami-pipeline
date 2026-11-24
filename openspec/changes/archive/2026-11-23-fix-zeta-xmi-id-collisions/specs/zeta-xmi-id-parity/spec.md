## ADDED Requirements

### Requirement: Zeta XMI ID suffixes SHALL match ETL rule names
The Zeta transformation SHALL use ETL rule names as XMI ID suffixes so that each rule produces a unique ID for the same source element. The ID format SHALL be `(esm/<source-xmi-id>)/<ETL-rule-name>`.

#### Scenario: Two rules transform the same EntityType source
- **WHEN** an ESM EntityType is transformed by both `CreateEntityType` and `CreateDefaultMappedTransferObjectTypeForEntity` rules
- **THEN** the first produces ID `(esm/<id>)/EntityType` and the second produces `(esm/<id>)/DefaultMappedTransferObjectTypeForEntity`, with zero collisions

#### Scenario: No XMI ID collisions during Zeta transformation
- **WHEN** the Zeta transformation runs on the Northwind model
- **THEN** zero "XMI ID COLLISION DETECTED" errors are logged

#### Scenario: Suffix constants match ETL for all rule types
- **WHEN** comparing suffix constants in `Esm2PsmTransformationRuleNames` with ETL rule `setId()` calls
- **THEN** every suffix constant matches the corresponding ETL rule name exactly

### Requirement: Zeta SHALL generate XMI IDs for all operation-related elements
The Zeta transformation SHALL generate XMI IDs for OperationBody, Parameter, and Cardinality elements that match the IDs ETL generates, including simple, composite, and fault parameter IDs.

#### Scenario: CreateParameter generates correct IDs
- **WHEN** an ESM Parameter is transformed by Zeta
- **THEN** the resulting PSM Parameter has XMI ID `(esm/<param-id>)/Parameter` and its Cardinality has `(esm/<param-id>)/CardinalityForParameter`

#### Scenario: BoundTransferOperation fault parameters get correct IDs
- **WHEN** an ESM Operation with faults is transformed to a BoundTransferOperation
- **THEN** each fault Parameter has XMI ID `(esm/<op-id>)/BoundTransferOperationInDefaultTransferObjectType/Fault/<fault-name>` and each fault Cardinality has `(esm/<op-id>)/BoundTransferOperationInDefaultTransferObjectType/Fault/<fault-name>/Cardinality`

#### Scenario: Composite operation body IDs reference transfer object context
- **WHEN** an OperationBody is created in the context of a MappedTransferObjectType
- **THEN** its XMI ID follows the ETL composite pattern `((esm/<op-id>)/OperationBody)_((esm/<to-id>)/MappedTransferObjectType)`

### Requirement: Zeta XMI ID comparison test SHALL pass with zero differences
The `Esm2PsmEtlZetaComparisonTest.compareXmiIds` test SHALL pass with zero XMI ID differences when comparing ETL and Zeta output for any model.

#### Scenario: Northwind model XMI ID comparison passes
- **WHEN** running `Esm2PsmEtlZetaComparisonTest.compareXmiIds` against the Northwind model
- **THEN** the test reports 0 XMI ID differences (currently reports 52)

#### Scenario: External models XMI ID comparison passes
- **WHEN** running `Esm2PsmExternalModelTest` in DUAL mode with XMI ID comparison enabled against all available external models
- **THEN** every model reports 0 XMI ID differences

### Requirement: Structural comparison SHALL not regress
Fixing XMI IDs SHALL NOT change the structural output of the Zeta transformation.

#### Scenario: Structural comparison still passes after XMI ID fixes
- **WHEN** running `Esm2PsmEtlZetaComparisonTest.compareEtlAndZetaTransformations` in STRUCTURAL mode
- **THEN** the test passes with 0 structural differences

#### Scenario: All existing ESM2PSM tests still pass
- **WHEN** running the full `judo-tatami-esm2psm` test suite
- **THEN** all tests pass (except tests explicitly testing XMI ID generation that need updates)
