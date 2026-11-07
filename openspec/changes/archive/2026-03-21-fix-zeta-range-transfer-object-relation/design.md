## Context

The ZETA transformation engine replicates ETL (Epsilon Transformation Language) behavior in Java. The ETL `CreateTransferObjectRelationForDefaultTransferObjectType` rule sets `t.range = s.getPSMRangeEquivalent()` when `s.isGetRangeSupported()`, and the `CreateRangeTransferObjectRelation` rule fires for any `TransferObjectType` container (which includes `EntityType` via inheritance).

The ZETA implementation had two gaps:
1. The `shouldCreateRangeTransferObjectRelation` guard explicitly excluded `EntityType`, but ETL's guard (`s.eContainer.isKindOf(ESM!TransferObjectType)`) includes EntityType since it extends TransferObjectType.
2. The `setDefaultTORelationBaseProperties()` and `setDefaultTORelationBasePropertiesForTwoWay()` helpers did not set the `range` property on the TransferObjectRelation.

Additionally, `getPSMTransferObjectRelationEquivalent()` in `OperationRules.java` did not handle TransferObjectType containers (only EntityType).

## Goals / Non-Goals

**Goals:**
- Achieve ETL-ZETA model equivalence for all compatible test models
- Follow existing ZETA patterns (helper methods, guard methods, `ctx.executeParentRule()`)

**Non-Goals:**
- Fixing stale test models (21 models with removed `targetDefinedCRUD`/`PerformableAction` features)
- Performance optimization of the range resolution

## Decisions

**1. Create `getDefaultTOPSMRangeEquivalent()` helper instead of reusing `getPSMRangeEquivalent()`**
- The existing `getPSMRangeEquivalent()` only checks `TransferObjectType` with `getMapping()`, which returns `null` for `EntityType` (EntityType is always considered "mapped" implicitly)
- A new helper mirrors the `getDefaultTOPSMDefaultEquivalent()` pattern: explicitly handles EntityType first (always NavigationProperty), then falls through to TransferObjectType mapping check
- Alternative: modify `getPSMRangeEquivalent()` to handle EntityType — rejected because it could affect non-default-TO callers

**2. Remove EntityType exclusion from `shouldCreateRangeTransferObjectRelation` guard**
- ETL uses `s.eContainer.isKindOf(ESM!TransferObjectType)` which includes EntityType
- The exclusion was incorrect and caused missing range TransferObjectRelation elements

**3. Use `ctx.executeParentRule()` for TransferObjectType relation lookups in OperationRules**
- `ctx.equivalent()` with suffix constants didn't find results because the rules hadn't been triggered yet
- `ctx.executeParentRule()` with full rule names ensures the rule is executed if not already cached

## Risks / Trade-offs

- [Risk] `getDefaultTOPSMRangeEquivalent()` duplicates logic from `getPSMRangeEquivalent()` → Acceptable duplication since the EntityType handling differs and keeps each caller's contract clear
- [Risk] Removing EntityType exclusion from guard may create extra elements for models that previously didn't have them → Mitigated by ETL comparison tests confirming equivalence
