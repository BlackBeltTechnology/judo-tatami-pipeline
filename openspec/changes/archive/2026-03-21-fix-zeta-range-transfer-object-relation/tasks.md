## 1. Fix Range TransferObjectRelation Guard

- [x] 1.1 Remove EntityType exclusion from `shouldCreateRangeTransferObjectRelation` guard in `ServiceRules.java`

## 2. Add Range Property to Default TO Relations

- [x] 2.1 Create `getDefaultTOPSMRangeEquivalent()` helper method in `ServiceRules.java` (mirrors `getDefaultTOPSMDefaultEquivalent()` pattern)
- [x] 2.2 Add range setting to `setDefaultTORelationBaseProperties()` using `EsmUtils.isGetRangeSupported()` guard
- [x] 2.3 Add range setting to `setDefaultTORelationBasePropertiesForTwoWay()` using same pattern

## 3. Fix TransferObjectRelation Equivalent Lookup

- [x] 3.1 Add TransferObjectType branch to `getPSMTransferObjectRelationEquivalent()` in `OperationRules.java` using `ctx.executeParentRule()` dispatch

## 4. Verification

- [x] 4.1 Compile the module with `mvn compile -pl judo-tatami-esm2psm`
- [x] 4.2 Run all non-external unit tests and verify no regressions
- [x] 4.3 Run external model tests for SetActionTest and OperationParametersTest and verify ETL-ZETA equivalence
