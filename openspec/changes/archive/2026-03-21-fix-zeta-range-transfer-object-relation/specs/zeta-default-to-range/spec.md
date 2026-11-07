## ADDED Requirements

### Requirement: ZETA sets range property on default TransferObjectRelation
The ZETA transformation SHALL set the `range` property on TransferObjectRelation elements created for EntityType default TransferObjectTypes when `EsmUtils.isGetRangeSupported()` returns true. For EntityType containers (always "mapped"), the range SHALL be a NavigationProperty. For mapped TransferObjectType containers, the range SHALL be a NavigationProperty. For unmapped TransferObjectType containers, the range SHALL be a StaticNavigation.

#### Scenario: Range set on OneWayRelationMember default TO relation
- **WHEN** a STORED OneWayRelationMember on an EntityType has `isGetRangeSupported() == true`
- **THEN** the resulting TransferObjectRelation on the default MappedTransferObjectType SHALL have its `range` property set to a NavigationProperty created by `CreateNavigationPropertyForTransferObjectRelationRange`

#### Scenario: Range set on TwoWayRelationMember default TO relation
- **WHEN** a TwoWayRelationMember on an EntityType has `isGetRangeSupported() == true`
- **THEN** the resulting TransferObjectRelation on the default MappedTransferObjectType SHALL have its `range` property set to a NavigationProperty created by `CreateNavigationPropertyForTransferObjectRelationRange`

### Requirement: ZETA creates range TransferObjectRelation for EntityType containers
The `shouldCreateRangeTransferObjectRelation` guard SHALL allow EntityType containers (since EntityType extends TransferObjectType). The guard SHALL return true when the container is any `TransferObjectType` (including EntityType) and `EsmUtils.isGetRangeSupported()` returns true.

#### Scenario: Range TransferObjectRelation created for EntityType relation
- **WHEN** a RelationFeature on an EntityType has `isGetRangeSupported() == true`
- **THEN** a range TransferObjectRelation SHALL be created (guard returns true)

### Requirement: ZETA resolves TransferObjectRelation equivalent for TransferObjectType containers
The `getPSMTransferObjectRelationEquivalent()` method in OperationRules SHALL handle RelationFeature sources whose container is a TransferObjectType (not EntityType) by dispatching to the appropriate rule via `ctx.executeParentRule()` based on member type and binding.

#### Scenario: Unmapped OneWayRelationMember on TransferObjectType resolved
- **WHEN** `getPSMTransferObjectRelationEquivalent()` is called with a non-MAPPED OneWayRelationMember on a TransferObjectType (not EntityType)
- **THEN** it SHALL return the result of `ctx.executeParentRule("CreateTransferObjectRelationFromRelationOrProperty", source)`

#### Scenario: Mapped OneWayRelationMember bound to stored resolved
- **WHEN** `getPSMTransferObjectRelationEquivalent()` is called with a MAPPED OneWayRelationMember bound to a STORED OneWayRelationMember on a TransferObjectType
- **THEN** it SHALL return the result of `ctx.executeParentRule("CreateTransferObjectRelationFromBoundToStoredOneWayRelationMember", source)`
