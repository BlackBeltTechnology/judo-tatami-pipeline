## Why

The ZETA transformation engine produces incorrect PSM models for EntityType default TransferObjectRelations: the `range` property is not set, and range TransferObjectRelations are not created. This causes ETL-ZETA model equivalence failures for models using `isGetRangeSupported()` (e.g., SetActionTest, OperationParametersTest).

## What Changes

- Add `getDefaultTOPSMRangeEquivalent()` helper method in `ServiceRules.java` to resolve the PSM range equivalent for default TO relations, mirroring the existing `getDefaultTOPSMDefaultEquivalent()` pattern
- Add `range` property setting to `setDefaultTORelationBaseProperties()` for OneWayRelationMember default TO relations
- Add `range` property setting to `setDefaultTORelationBasePropertiesForTwoWay()` for TwoWayRelationMember default TO relations
- Fix `shouldCreateRangeTransferObjectRelation` guard to include EntityType containers (previously excluded incorrectly)
- Fix `getPSMTransferObjectRelationEquivalent()` in `OperationRules.java` to handle TransferObjectType relation lookups

## Capabilities

### New Capabilities
- `zeta-default-to-range`: Range property and range TransferObjectRelation support for EntityType default TransferObjectTypes in the ZETA transformation engine

### Modified Capabilities

## Impact

- `ServiceRules.java`: New helper method, modified guard, modified two helper methods
- `OperationRules.java`: Extended relation equivalent lookup to handle TransferObjectType containers
- ETL-ZETA equivalence: SetActionTest and OperationParametersTest now pass (14/15 auto-discovered models equivalent, up from 12/15)

## Known Remaining Gap

The ActionGroupTest model (newly loadable after patching `xsi:type` for `PerformableAction` metamodel change) reveals an additional ZETA gap: `binding` (AssociationEnd) is not set on some TransferObjectRelations for **mapped TransferObjectTypes** (not default-TO EntityType relations). This is a separate issue from the range fix — it concerns `binding` on TO relations bound to stored associations. Three differences found:

- `GalaxyDocumentTransfer.documents.binding`: AssociationEnd:documents vs null
- `GalaxyDocumentTransfer.pictureInfo.binding`: AssociationEnd:picture vs null
- `Sign.creatures.binding`: AssociationEnd:creatures vs null

This gap requires a separate investigation and fix in the ZETA `CreateTransferObjectRelationFromBoundToStoredOneWayRelationMember` rule or equivalent TO relation creation logic.
