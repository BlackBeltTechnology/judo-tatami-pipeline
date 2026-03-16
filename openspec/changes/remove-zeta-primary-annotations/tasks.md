# Tasks: Remove @Primary Annotations from Zeta Transformations

## Pre-requisites

- [ ] Verify Zeta API supports named `ctx.equivalent(source, ruleName)` (2-argument) signature
  - Location: Check `TransformationContext` interface
  - Acceptance: API method exists with correct signature

## Phase 1: NamespaceRules.java

- [ ] Remove `@Primary` from `createModel()` rule (line 134)
- [ ] Remove `@Primary` from `createPackage()` rule (line 174)
- [ ] Update `ctx.equivalent(source, Model.class)` to named form (line 232)
- [ ] Update `ctx.equivalent(source, Model.class)` to named form (line 273)
- [ ] Update `ctx.equivalent(source, Model.class)` to named form (line 314)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 2: TypeRules.java

- [ ] Remove `@Primary` from 13 transformation rules
  - [ ] createXMLType (line 75)
  - [ ] createCustomType (line 112)
  - [ ] createPasswordType (line 145)
  - [ ] createBinaryType (line 180)
  - [ ] createStringType (line 223)
  - [ ] createNumericType (line 262)
  - [ ] createBooleanType (line 299)
  - [ ] createDateType (line 332)
  - [ ] createTimestampType (line 366)
  - [ ] createTimeType (line 403)
  - [ ] createEnumerationType (line 439)
  - [ ] createEnumerationMember (line 474)
  - [ ] createMeasuredType (line 876 - already noted as @Lazy, not @Primary)
- [ ] Update `ctx.equivalent(esmEnumType, EnumerationType.class)` to named form (line 490)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 3: MeasureRules.java

- [ ] Remove `@Primary` from 7 transformation rules
  - [ ] createMeasure (line 77)
  - [ ] createDerivedMeasure (line 126)
  - [ ] createUnit (line 179)
  - [ ] createDurationUnit (line 238)
  - [ ] createMeasureDefinitionTerm (line 302)
  - [ ] createUnit (duplicate, line 363)
- [ ] Update `ctx.equivalent(container, Measure.class)` to named form (line 198)
- [ ] Update `ctx.equivalent(container, Measure.class)` to named form (line 257)
- [ ] Update `ctx.equivalent(source.getUnit(), Unit.class)` to named form (line 314)
- [ ] Update `ctx.equivalent(container, Measure.class)` to named form (line 321)
- [ ] Update `ctx.equivalent(source.getStoreUnit(), Unit.class)` to named form (line 379)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 4: DataRules.java

- [ ] Remove `@Primary` from 10 transformation rules
  - [ ] createEntityType (line 91)
  - [ ] createAttribute (line 186)
  - [ ] createContainment (line 264)
  - [ ] createAssociationEndWithoutPartner (line 318)
  - [ ] createAssociationEndWithPartner (line 374)
  - [ ] createDataProperty (line 462)
  - [ ] createNavigationProperty (line 509)
  - [ ] createStaticData (line 584)
  - [ ] createStaticNavigation (line 647)
- [ ] Update `ctx.equivalent(source.getPartner(), AssociationEnd.class)` to named form (line 392)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 5: ServiceRules.java

- [ ] Remove `@Primary` from 15 transformation rules
  - [ ] createMappedTransferObjectType (line 102)
  - [ ] createQueryCustomizerType (line 175)
  - [ ] createQuerySeekingType (line 226)
  - [ ] createQueryOrderingEnumeration (line 340)
  - [ ] createQueryFilterType (line 532)
  - [ ] createTransferAttribute (line 843)
  - [ ] createTransferAttributeFromBound (line 878)
  - [ ] createTransferAttributeForDefaultValue (line 930)
  - [ ] createTransferObjectRelation (line 1150)
  - [ ] createTransferObjectRelationFromBound (line 1205)
  - [ ] createRangeTransferObjectRelation (line 1246)
  - [ ] createDefaultTransferObjectRelation (line 1280)
  - [ ] createDefaultMappedTransferObjectTypeForEntity (line 2813)
  - [ ] createBoundTransferOperationInDefaultTransferObjectType (line 2864)
  - [ ] createUnboundTransferOperationInDefaultTransferObjectType (line 3012)
- [ ] Update `ctx.equivalent(boundMember, Attribute.class)` to named form (line 901)
- [ ] Update `ctx.equivalent(boundMember, DataProperty.class)` to named form (line 907)
- [ ] Update `ctx.equivalent(boundRel, Containment.class)` to named form (line 1218)
- [ ] Update `ctx.equivalent(boundRel, AssociationEnd.class)` to named form (line 1223)
- [ ] Update `ctx.equivalent(boundRel, NavigationProperty.class)` to named form (line 1258)
- [ ] Update `ctx.equivalent(boundRel, AssociationEnd.class)` to named form (line 1292)
- [ ] Update `ctx.equivalent(source, Attribute.class)` to named form (line 2835)
- [ ] Update `ctx.equivalent(source, DataProperty.class)` to named form (line 2878)
- [ ] Update `ctx.equivalent(source, Containment.class)` to named form (line 3023)
- [ ] Update `ctx.equivalent(source, AssociationEnd.class)` to named form (line 3061)
- [ ] Update `ctx.equivalent(source, NavigationProperty.class)` to named form (line 3099)
- [ ] Update `ctx.equivalent(source, AssociationEnd.class)` to named form (line 3139)
- [ ] Update `ctx.equivalent(source, TransferAttribute.class)` to named form (line 3347)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 6: OperationRules.java

- [ ] Remove `@Primary` from 38 transformation rules
  - List operations (lines 88-88)
  - Create operations (lines 137-137)
  - Update operations (lines 193-193)
  - Delete operations (lines 310-310)
  - Transfer operations (lines 412-412)
  - And ~28 more...
- [ ] Update `ctx.equivalent(resolvedBinding, BoundOperation.class)` to named form (line 425)
- [ ] Update `ctx.equivalent(source, TransferObjectRelation.class)` at 4 locations (lines 984, 1059, 1132, 1203)
- [ ] Update `ctx.equivalent(source, TransferObjectRelation.class)` to named form (line 2306)
- [ ] Update `ctx.equivalent(actor, ActorType/MappedActorType.class)` to named form (lines 2968-2972)
- [ ] Update `ctx.equivalent(source, TransferAttribute.class)` to named form (line 3347)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 7: ActorRules.java

- [ ] Remove `@Primary` from 8 transformation rules
  - [ ] createActorType (line 81)
  - [ ] createMappedActorType (line 148)
  - [ ] createAccessRelationWithoutBinding (line 245)
  - [ ] createAccessRelationWithBinding (line 392)
  - [ ] createActorTypeClaim (line 466)
  - [ ] createGetMetadataOperationForActorType (line 561)
  - [ ] createGetPrincipalOperationForActorType (line 672)
  - [ ] createTransferAttributeFromAttribute (line 778)
- [ ] Update `ctx.equivalent(boundAttr, Attribute.class)` to named form (line 873)
- [ ] Update `ctx.equivalent(boundAttr, DataProperty.class)` to named form (line 880)
- [ ] Update `ctx.equivalent(attr, Attribute.class)` to named form (line 890)
- [ ] Update `ctx.equivalent(attr, TransferAttribute.class)` to named form (line 900)
- [ ] Update `ctx.equivalent(attr, DataProperty.class)` to named form (line 908)
- [ ] Update `ctx.equivalent(attr, TransferAttribute.class)` to named form (line 918)
- [ ] Update `ctx.equivalent(actor, ActorType.class)` to named form (line 939)
- [ ] Update `ctx.equivalent(actor, MappedActorType.class)` to named form (line 943)
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Phase 8: ExpressionTypeRules.java

- [ ] Check for `@Primary` annotations (may not have any)
- [ ] Check for `ctx.equivalent()` calls needing named form
- [ ] Add ETL difference comments to each rule
- [ ] Run tests to verify no regression

## Validation Phase

- [ ] Run full test suite (mvn test)
  - Expected: All 100+ tests pass
- [ ] Run ETL/Zeta comparison test
  - Expected: 100% structural equivalence maintained
- [ ] Run performance comparison test
  - Expected: No regression in transformation speed
- [ ] Final code review
  - Verify all @Primary removed
  - Verify all equivalent() calls use named form
  - Verify comments added

## Summary

| Phase | Files | @Primary to Remove | equivalent() to Update |
|-------|-------|-------------------|----------------------|
| 1 | NamespaceRules.java | 2 | 3 |
| 2 | TypeRules.java | 13 | 1 |
| 3 | MeasureRules.java | 7 | 5 |
| 4 | DataRules.java | 10 | 1 |
| 5 | ServiceRules.java | 15 | 14 |
| 6 | OperationRules.java | 38 | 10 |
| 7 | ActorRules.java | 8 | 12 |
| 8 | ExpressionTypeRules.java | 0+ | 0+ |
| **Total** | **8 files** | **~95** | **~46** |

## Notes

- This is a refactoring change with no expected behavioral changes
- All tests should continue to pass after implementation
- The changes improve code clarity and maintainability
- Named equivalent() calls make transformation dependencies explicit

---

# Phase 2: XMI ID Parity Tasks

## Status: In Progress (52% complete - 2,822 remaining differences)

## Completed Tasks

### OperationRules.java ✅
- [x] Add setElementId to createGetMetadataOperationForActorType
- [x] Add setElementId to createGetPrincipalOperationForActorType
- [x] Add setElementId to createDeleteTransferOperationForTransferObjectType
- [x] Add setElementId to createBoundTransferOperationInDefaultTransferObjectType
- [x] Add setElementId to createUnboundTransferOperationInDefaultTransferObjectType
- [x] Add setElementId to createInstanceTransferOperation
- [x] Add setElementId to createInPlaceUnboundOperation
- [x] Add setElementId to createValidateCreateOperationForRelationFeature
- [x] Add setElementId to createValidateUpdateOperationForTransferObjectType
- [x] Add setElementId to createCreateOperationForRelationFeature
- [x] Add setElementId to createSetReferenceOperationForRelationFeature
- [x] Add setElementId to createUnsetReferenceOperationForRelationFeature
- [x] Add setElementId to createAddReferenceOperationForRelationFeature
- [x] Add setElementId to createRemoveReferenceOperationForRelationFeature
- [x] Add setElementId to createRefreshOperationForTransferObjectType
- [x] Add setElementId to createUpdateOperationForTransferObjectType
- [x] Add setElementId to createDeleteOperationForTransferObjectType
- [x] Add setElementId to createListOperationForRelation
- [x] Add setElementId to createGetRangeReferenceTransferOperationForInputParameter
- [x] Add setElementId to createGetTemplateTransferOperation
- [x] Add setElementId to createBoundOperation
- [x] Add setElementId to createOperationBody

### ActorRules.java (Partial) ✅
- [x] Add setElementId to createMetadataType (security relation + cardinality)

## Remaining Tasks

### ServiceRules.java (~60 ctx.create() calls)
- [ ] Add setElementId to createQueryCustomizerType nested elements
- [ ] Add setElementId to createQuerySeekingType nested elements
- [ ] Add setElementId to createQueryOrderingType nested elements
- [ ] Add setElementId to createQueryFilterType nested elements
- [ ] Add setElementId to createTransferAttribute rules
- [ ] Add setElementId to createTransferObjectRelation rules
- [ ] Add setElementId to createRangeTransferObjectRelation
- [ ] Add setElementId to createDefaultTransferObjectRelation rules
- [ ] Run tests to verify no regression

### ActorRules.java (~12 ctx.create() calls remaining)
- [ ] Add setElementId to createAccessRelation (without binding)
- [ ] Add setElementId to createAccessRelation (with binding)
- [ ] Add setElementId to createActorTypeClaim
- [ ] Add setElementId to createNavigationPropertyForAccessBinding
- [ ] Add setElementId to createStaticNavigationForAccessBinding
- [ ] Add setElementId to createTransferAttributeFromAttribute
- [ ] Run tests to verify no regression

### DataRules.java
- [ ] Audit ctx.create() calls for missing setElementId
- [ ] Add setElementId where needed
- [ ] Run tests to verify no regression

### TypeRules.java
- [ ] Audit ctx.create() calls for missing setElementId
- [ ] Add setElementId where needed
- [ ] Run tests to verify no regression

## Final Validation

- [ ] Run full XMI ID comparison test
  - Target: < 500 differences (preferably 0)
- [ ] Verify structural equivalence maintained
- [ ] Verify performance > 15x faster than ETL
- [ ] Code review all changes

## Progress Tracking

| File | ctx.create() | setElementId | Status |
|------|-------------|--------------|--------|
| OperationRules.java | 203 | 120+ | 60% done |
| ServiceRules.java | 80 | 20 | 25% done |
| ActorRules.java | 14 | 2 | 14% done |
| DataRules.java | TBD | TBD | Not started |
| TypeRules.java | TBD | TBD | Not started |

## Command Reference

```bash
# Run XMI ID comparison test
mvn test -Dtest=Esm2PsmEtlZetaComparisonTest#compareXmiIds -Djudo.test.comparison.xmiIds=true -pl .

# Run structural equivalence test
mvn test -Dtest=Esm2PsmEtlZetaComparisonTest#compareEtlAndZetaTransformations -pl .

# Count ctx.create vs setElementId in a file
grep -c "ctx.create(" <file>
grep -c "setElementId" <file>
```
