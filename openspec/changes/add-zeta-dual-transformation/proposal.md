# Add Zeta Dual Transformation Mode

## Summary

Introduce Java-based transformations and validations using the Judo Zeta framework alongside existing Epsilon ETL/EVL transformations. This enables dual-mode execution where both transformation engines can run in parallel, with results compared for validation and performance benchmarking.

## Current Status

**ESM2PSM Transformation**: ~82% complete (145/177 rules implemented)
**Missing Rules**: 32 rules need to be extracted from inline implementations
**Performance**: Zeta provides 12-16x speedup over ETL with parallel execution
**Test Coverage**: RackInspect (22,134 elements) - 100% structural equivalence

## Motivation

1. **Performance**: Java transformations are expected to be significantly faster than interpreted Epsilon scripts
2. **Maintainability**: Java code benefits from IDE support, type checking, and standard tooling
3. **Debugging**: Java transformations are easier to debug than Epsilon scripts
4. **Gradual Migration**: Dual mode allows incremental migration while maintaining backward compatibility
5. **Validation**: Running both engines and comparing results ensures correctness during migration

## Scope

### In Scope

1. **Zeta Integration**
   - Add judo-zeta dependency with version property (1.0.0.20251222_175423_ec06d175_feature_JNG_6349_AddZetaValidatiob)
   - Update judo-tatami-base and judo-tatami-core versions
   - Use judo-tatami-core and judo-tatami-util as shared libraries with SNAPSHOT versions
   - Create common module for shared code (to be moved to separate repo later)

2. **Transformation Migration**
   - Convert ESM to PSM transformation (judo-tatami-esm2psm) to Java/Zeta
   - Convert ASM to Script transformation (judo-tatami-asm2script) to Java/Zeta
   - Convert Script to Operation transformation (judo-tatami-script2operation) to Java/Zeta
   - Handle EOL extension operations as `@ExtensionMethod` classes
   - Reuse helper/utils classes from judo-tatami-core and judo-tatami-util

3. **Validation Migration**
   - Convert ESM validation to Java/Zeta constraints and critiques
   - Convert Expression ESM validation to Java/Zeta

4. **Dual Mode Testing**
   - Parameterize existing tests to run with both ETL and Zeta
   - Add model comparison utilities (deep nested element comparison)
   - Compare epsilon and zeta output models with nested elements
   - All existing ETL tests must run with both transformators

5. **Realistic Performance Testing**
   - Create performance tests with 10,000 elements
   - Generate test models programmatically with characteristics matching RackInspect:
     - 70-75 entities
     - 1,000-1,200 attributes
     - 350-450 relationships
     - 100-150 transfer objects
     - 900-1,000 bound operations
   - Compare ETL and Zeta transformation performance
   - Do NOT use RackInspect directly - create test model by test code

6. **Configuration**
   - Add workflow parameters for transformation/validation mode selection
   - Default to Zeta mode with override capability
   - Allow system property override (-Djudo.transformation.mode=ETL)
   - Use constants for constraint names in Zeta transformations

7. **Documentation**
   - Convert AsciiDoc files to Markdown (except pages/ directory)
   - Convert PlantUML diagrams to Mermaid
   - Document all transformation rules in docs/transformation/
   - Update README and existing documentation

### Out of Scope

- Transformations in judo-tatami-base (asm2rdbms, psm2asm, etc.) - separate proposal
- Removing Epsilon support entirely - dual mode maintained
- Changes to metamodels

## Dependencies

### External Dependencies

| Dependency | Version | Purpose |
|------------|---------|---------|
| judo-zeta | 1.0.0.20260101_194517_5ca60796_feature_JNG_6349_AddZetaValidatiob | Zeta transformation framework |
| judo-tatami-base | 1.1.6.20260101_202536_35a4fec2_feature_JNG_6349_AddZetaValidatiob | Base transformations with Zeta support, ModelComparator |
| judo-tatami-core | SNAPSHOT | Core framework with TransformationMode, ZetaTraceLoader |
| judo-tatami-util | SNAPSHOT | Utility classes and helpers |

### Shared Libraries

The following modules from judo-tatami-core and judo-tatami-util are shared libraries:
- `TransformationMode` enum (judo-tatami-core)
- `ZetaTraceLoader` (judo-tatami-core)
- `TransformationContext` (judo-tatami-core)
- `TransformationTraceExtractor` (judo-tatami-util)
- Use existing helper/utils classes - do NOT create new ones

### Internal Dependencies

- Common module must be created first (will be moved to separate repo later)
- Transformation mode infrastructure before individual conversions
- All metamodels accessible from judo-tatami-base project

---

## ESM2PSM Rule Implementation Phases

The phases are organized in **bottom-up dependency order**. Each phase only depends on rules from previous phases. Rules call `equivalent()` or `equivalentDiscriminated()` to reference other rules, creating these dependencies.

### Phase Overview

| Phase | Name | Rules | Status | Priority |
|-------|------|-------|--------|----------|
| 0 | Foundation | 3 | **Complete** | - |
| 1 | Basic Types | 13 | **Complete** | - |
| 2 | Data Rules | 6 | **Complete** | - |
| 3 | Extension Packages | 5 | **Complete** | - |
| 4 | Auto-Generated Types | 4 | **Complete** | - |
| 5 | Entity Data Elements | 8 | **Complete** | - |
| 6 | Transfer Objects | 4 | **Complete** | - |
| 7 | Transfer Attributes | 6 | **Complete** | - |
| 8 | Transfer Relations | 12 | **Complete** | - |
| 9 | Query Types | 12 | **Complete** | - |
| 10 | Derived Elements | 10 | **Complete** | - |
| 11 | Actor Rules | 10 | **Complete** | - |
| 12 | Operations Core | 8 | **Complete** | - |
| 13 | CRUD Operations | 20 | **Complete** | - |
| 14 | Reference Operations | 12 | **Complete** | - |
| 15 | Advanced Operations | 16 | **Complete** | - |
| 16 | Post-Processing | 1 | **Complete** | - |
| 17 | Expression Types | 16 | Missing | High |
| 18 | Cardinality Rules | 6 | Missing | High |
| 19 | Data/Navigation Properties | 2 | Missing | Medium |
| 20 | Parameter Rules | 4 | Missing | Medium |
| 21 | Query Rules | 1 | Missing | Low |
| 22 | Abstract/Base Rules | 3 | Missing | Low |

---

### Phase 0: Foundation (Complete)

Base rules that all other rules depend on.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateNamedElement` | NamedElement | NamedElement | **Complete** |
| `CreateNamespaceElement` | NamespaceElement | NamespaceElement | **Complete** |
| `CreateModel` | Model | Model | **Complete** |

**Implementation**: `NamespaceRules.java`

---

### Phase 1: Basic Types (Complete)

Primitive types and enumerations.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateStringType` | StringType | StringType | **Complete** |
| `CreateNumericType` | NumericType | NumericType | **Complete** |
| `CreateBooleanType` | BooleanType | BooleanType | **Complete** |
| `CreateDateType` | DateType | DateType | **Complete** |
| `CreateTimeType` | TimeType | TimeType | **Complete** |
| `CreateTimestampType` | TimestampType | TimestampType | **Complete** |
| `CreateXMLType` | XMLType | XMLType | **Complete** |
| `CreateCustomType` | CustomType | CustomType | **Complete** |
| `CreatePasswordType` | PasswordType | PasswordType | **Complete** |
| `CreateBinaryType` | BinaryType | BinaryType | **Complete** |
| `CreateEnumerationType` | EnumerationType | EnumerationType | **Complete** |
| `CreateEnumerationMember` | EnumerationMember | EnumerationMember | **Complete** |
| `CreatePackage` | Package | Package | **Complete** |

**Implementation**: `TypeRules.java`, `NamespaceRules.java`

---

### Phase 2: Data Rules (Complete)

Entity types and basic data elements.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateEntityType` | EntityType | EntityType | **Complete** |
| `CreateAttribute` | DataMember | Attribute | **Complete** |
| `CreateDataProperty` | DataMember | DataProperty | **Complete** |
| `CreateSequence` | Sequence | Sequence | **Complete** |
| `CreateMeasure` | Measure | Measure | **Complete** |
| `CreateUnit` | Unit | Unit | **Complete** |

**Implementation**: `DataRules.java`, `MeasureRules.java`

---

### Phase 3: Extension Packages (Complete)

Extension and generated packages for auto-generated types.

| Rule | Source Type | Target Type | Dependencies | Status |
|------|------------|-------------|--------------|--------|
| `CreateExtensionRootPackage` | Model | Package | CreateModel | **Complete** |
| `CreateGeneratedNavigationRootPackage` | Model | Package | CreateModel | **Complete** |
| `CreateGeneratedDefaultTransferObjectTypeRootPackage` | Model | Package | CreateModel | **Complete** |
| `CreateExtensionPackage` | Package | Package | CreateExtensionRootPackage | **Complete** |
| `CreateGeneratedDefaultTransferObjectTypePackage` | Package | Package | CreateGeneratedDefaultTransferObjectTypeRootPackage | **Complete** |

**Notes**: All `@lazy` rules - invoked via `equivalent()` when needed.

**Implementation**: `NamespaceRules.java`

---

### Phase 4: Auto-Generated Types (Complete)

Auto-generated primitive types used by query customizers and operations.

| Rule | Source Type | Target Type | Dependencies | Status |
|------|------------|-------------|--------------|--------|
| `CreateAutoGeneratedBooleanType` | Model | BooleanType | CreateExtensionRootPackage | **Complete** |
| `CreateAutoGeneratedIntegerType` | Model | NumericType | CreateExtensionRootPackage | **Complete** |
| `CreateAutoGeneratedLongType` | Model | NumericType | CreateExtensionRootPackage | **Complete** |
| `CreateAutoGeneratedStringType` | Model | StringType | CreateExtensionRootPackage | **Complete** |

**Notes**: Required by query customizers, filter types, and metadata types.

**Implementation**: `TypeRules.java`

---

### Phase 5: Entity Data Elements (Complete)

Containment, association ends, and navigation properties.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateContainment` | OneWayRelationMember | Containment | **Complete** |
| `CreateAssociationEndWithoutPartner` | OneWayRelationMember | AssociationEnd | **Complete** |
| `CreateAssociationEndWithPartner` | TwoWayRelationMember | AssociationEnd | **Complete** |
| `CreateNavigationProperty` | OneWayRelationMember | NavigationProperty | **Complete** |
| `CreateStaticNavigation` | StaticNavigation | StaticNavigation | **Complete** |
| `CreateStaticData` | StaticData | StaticData | **Complete** |
| `CreateCardinalityForReferenceTypedElement` | ReferenceTypedElement | Cardinality | **Complete** |
| `CreatePrimitiveTypedElement` | DataMember | PrimitiveTypedElement | **Complete** |

**Implementation**: `DataRules.java`

---

### Phase 6: Transfer Objects (Complete)

Transfer object type creation.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateMappedTransferObjectType` | TransferObjectType | MappedTransferObjectType | **Complete** |
| `CreateUnmappedTransferObjectType` | TransferObjectType | UnmappedTransferObjectType | **Complete** |
| `CreateDefaultMappedTransferObjectTypeForEntity` | EntityType | MappedTransferObjectType | **Complete** |
| `CreateFilterExpressionForMappedTransferObjectType` | Mapping | LogicalExpressionType | **Complete** |

**Implementation**: `ServiceRules.java`

---

### Phase 7: Transfer Attributes (Complete)

Transfer attributes for data member exposure in transfer objects.

| Rule | Source Type | Target Type | Dependencies | Status |
|------|------------|-------------|--------------|--------|
| `CreateTransferAttributeFromAttribute` | DataMember | TransferAttribute | CreatePrimitiveTypedElement | **Complete** |
| `CreateTransferAttributeFromBound` | DataMember | TransferAttribute | CreateAttribute, CreateDataProperty | **Complete** |
| `CreateTransferAttributeFromProperty` | DataMember | TransferAttribute | CreateDataPropertyForTransferAttributeBinding | **Complete** |
| `CreateTransferAttributeForDefaultValue` | DataMember | TransferAttribute | getPSMDefaultEquivalent | **Complete** |
| `CreateTransferAttributeFromAttributeForDefaultTransferObjectType` | DataMember | TransferAttribute | CreateAttribute | **Complete** |
| `CreateTransferAttributeFromPropertyForDefaultTransferObjectType` | DataMember | TransferAttribute | CreateDataProperty | **Complete** |

**Implementation**: `ServiceRules.java`

---

### Phase 8: Transfer Relations (Complete)

Transfer object relations for navigation.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateTransferObjectRelationFromRelationOrProperty` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationFromBoundToStoredOneWayRelationMember` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationFromBoundToDerivedOneWayRelationMember` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationFromBoundToTwoWayRelationMember` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationForDefaultTransferObjectTypeFromOneWayRelationMemberContainment` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationForDefaultTransferObjectTypeFromOneWayRelationMemberNotContainment` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationForDefaultTransferObjectTypeFromOneWayRelationMemberProperty` | OneWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateTransferObjectRelationForDefaultTransferObjectTypeFromTwoWayRelationMember` | TwoWayRelationMember | TransferObjectRelation | **Complete** |
| `CreateRangeTransferObjectRelation` | RelationFeature | TransferObjectRelation | **Complete** |
| `CreateRangeTransferObjectRelationForInputParameter` | Parameter | TransferObjectRelation | **Complete** |
| `CreateDefaultTransferObjectRelation` | RelationFeature | TransferObjectRelation | **Complete** |

**Implementation**: `ServiceRules.java`

---

### Phase 9: Query Types (Complete)

Query customizers, filter types, and ordering.

| Rule | Source Type | Target Type | Dependencies | Status |
|------|------------|-------------|--------------|--------|
| `CreateQueryCustomizerType` | TransferObjectType | UnmappedTransferObjectType | CreateAutoGeneratedStringType | **Complete** |
| `CreateQueryOrderingType` | TransferObjectType | UnmappedTransferObjectType | CreateQueryOrderingEnumeration | **Complete** |
| `CreateQueryOrderingEnumeration` | TransferObjectType | EnumerationType | CreateExtensionPackage | **Complete** |
| `CreateQueryOrderingEnumerationMember` | DataMember | EnumerationMember | CreateQueryOrderingEnumeration | **Complete** |
| `CreateQueryCustomizerAttribute` | DataMember | TransferObjectRelation | CreateQueryFilterType | **Complete** |
| `CreateQueryFilterType` | Primitive | UnmappedTransferObjectType | CreateStringOperationEnumeration | **Complete** |
| `CreateQuerySeekingType` | TransferObjectType | UnmappedTransferObjectType | CreateAutoGeneratedIntegerType | **Complete** |
| `CreateStringOperationEnumeration` | Model | EnumerationType | CreateExtensionRootPackage | **Complete** |
| `CreateNumericOperationEnumeration` | Model | EnumerationType | CreateExtensionRootPackage | **Complete** |
| `CreateBooleanOperationEnumeration` | Model | EnumerationType | CreateExtensionRootPackage | **Complete** |
| `CreateEnumerationOperationEnumeration` | Model | EnumerationType | CreateExtensionRootPackage | **Complete** |
| `CreateGetRangeInputType` | RelationFeature | UnmappedTransferObjectType | CreateQueryCustomizerType | **Complete** |

**Implementation**: `TypeRules.java`, `ServiceRules.java`

---

### Phase 10: Derived Elements (Complete)

Derived data properties and navigation properties for bindings.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateDataPropertyForTransferAttributeBinding` | DataMember | DataProperty | **Complete** |
| `CreateStaticDataForTransferAttributeBinding` | DataMember | StaticData | **Complete** |
| `CreateNavigationPropertyForTransferObjectRelationBinding` | OneWayRelationMember | NavigationProperty | **Complete** |
| `CreateStaticNavigationForExposedGraph` | OneWayRelationMember | StaticNavigation | **Complete** |
| `CreateNavigationPropertyForTransferObjectRelationRange` | RelationFeature | NavigationProperty | **Complete** |
| `CreateStaticNavigationForTransferObjectRelationRange` | RelationFeature | StaticNavigation | **Complete** |
| `CreateNavigationPropertyForInputParameterRange` | Parameter | NavigationProperty | **Complete** |
| `CreateStaticNavigationForInputParameterRange` | Parameter | StaticNavigation | **Complete** |
| `CreateDataPropertyForTransferAttributeDefaultValue` | DataMember | DataProperty | **Complete** |
| `CreateStaticDataForTransferAttributeDefaultValue` | DataMember | StaticData | **Complete** |
| `CreateNavigationPropertyForTransferObjectRelationDefaultValue` | RelationFeature | NavigationProperty | **Complete** |
| `CreateStaticNavigationForTransferObjectRelationDefaultValue` | RelationFeature | StaticNavigation | **Complete** |

**Implementation**: `ServiceRules.java`

---

### Phase 11: Actor Rules (Complete)

Actor types, principals, and metadata.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateActorType` | ActorType | ActorType | **Complete** |
| `CreateMappedActorType` | ActorType | MappedActorType | **Complete** |
| `CreateActorTypeClaim` | Claim | TransferAttribute | **Complete** |
| `CreateMetadataType` | ActorType | UnmappedTransferObjectType | **Complete** |
| `CreateMetadataSecurityType` | ActorType | UnmappedTransferObjectType | **Complete** |
| `CreateAccessTransferObjectRelationWithoutBinding` | Access | TransferObjectRelation | **Complete** |
| `CreateAccessTransferObjectRelationWithBinding` | Access | TransferObjectRelation | **Complete** |

**Implementation**: `ActorRules.java`

---

### Phase 12: Operations Core (Complete)

Core operation rules.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateOperationBody` | Operation | OperationBody | **Complete** |
| `CreateBoundOperation` | Operation | BoundOperation | **Complete** |
| `CreateUnboundOperation` | Operation | UnboundOperation | **Complete** |
| `CreateParameter` | Parameter | Parameter | **Complete** |
| `CreateCardinalityForParameter` | Parameter | Cardinality | **Complete** |
| `CreateBoundTransferOperation` | Operation | BoundTransferOperation | **Complete** |
| `CreateBoundTransferOperationInDefaultTransferObjectType` | Operation | BoundTransferOperation | **Complete** |
| `CreateUnboundTransferOperationInDefaultTransferObjectType` | Operation | UnboundOperation | **Complete** |

**Implementation**: `OperationRules.java`

---

### Phase 13: CRUD Operations (Complete)

Create, Read, Update, Delete operations.

**List Operations (3 rules)** - All **Complete**:
- `CreateListOperationForRelation`
- `CreateListTransferOperationForRelation`
- `CreateListUnboundOperation`

**Create Operations (6 rules)** - All **Complete**:
- `CreateCreateOperationForRelationFeature`
- `CreateCreateTransferOperationForRelationFeature`
- `CreateCreateUnboundOperationForAccess`
- `CreateValidateCreateOperationForRelationFeature`
- `CreateValidateCreateTransferOperationForRelationFeature`
- `CreateValidateCreateUnboundOperationForAccess`

**Update Operations (6 rules)** - All **Complete**:
- `CreateUpdateOperationForTransferObjectType`
- `CreateUpdateTransferOperationForTransferObjectType`
- `CreateValidateUpdateOperationForTransferObjectType`
- `CreateValidateUpdateTransferOperationForTransferObjectType`
- `CreateRefreshOperationForTransferObjectType`
- `CreateRefreshTransferOperationForTransferObjectType`

**Delete Operations (2 rules)** - All **Complete**:
- `CreateDeleteOperationForTransferObjectType`
- `CreateDeleteTransferOperationForTransferObjectType`

**Implementation**: `OperationRules.java`

---

### Phase 14: Reference Operations (Complete)

Operations for managing references.

| Rule | Source Type | Target Type | Status |
|------|------------|-------------|--------|
| `CreateSetReferenceOperationForRelationFeature` | RelationFeature | BoundOperation | **Complete** |
| `CreateSetReferenceTransferOperationForRelationFeature` | RelationFeature | BoundTransferOperation | **Complete** |
| `CreateUnsetReferenceOperationForRelationFeature` | RelationFeature | BoundOperation | **Complete** |
| `CreateUnsetReferenceTransferOperationForRelationFeature` | RelationFeature | BoundTransferOperation | **Complete** |
| `CreateAddReferenceOperationForRelationFeature` | RelationFeature | BoundOperation | **Complete** |
| `CreateAddReferenceTransferOperationForRelationFeature` | RelationFeature | BoundTransferOperation | **Complete** |
| `CreateRemoveReferenceOperationForRelationFeature` | RelationFeature | BoundOperation | **Complete** |
| `CreateRemoveReferenceTransferOperationForRelationFeature` | RelationFeature | BoundTransferOperation | **Complete** |
| `CreateGetRangeReferenceTransferOperationForRelationFeature` | RelationFeature | UnboundOperation | **Complete** |
| `CreateGetRangeReferenceTransferOperationForInputParameter` | Parameter | UnboundOperation | **Complete** |
| `CreateRangeTransferObjectRelationForInputParameter` | Parameter | TransferObjectRelation | **Complete** |
| `CreateGetRangeInputTypeForInputParameter` | Parameter | UnmappedTransferObjectType | **Complete** |

**Implementation**: `OperationRules.java`, `ServiceRules.java`

---

### Phase 15: Advanced Operations (Complete)

Template, export, upload, metadata, and validation operations.

**Template/Metadata Operations (5 rules)** - All **Complete**:
- `CreateGetTemplateTransferOperation`
- `CreateGetMetadataOperationForActorType`
- `CreateGetMetadataOperationOutputParameterForActorType`
- `CreateGetPrincipalOperationForActorType`
- `CreateGetPrincipalOperationOutputParameterForActorType`

**Export Operations (3 rules)** - All **Complete**:
- `CreateExportOperationForRelation`
- `CreateExportTransferOperationForRelation`
- `CreateExportUnboundOperation`

**Upload Operations (2 rules)** - All **Complete**:
- `CreateUploadTokenType`
- `CreateGetUploadTokenOperation`

**Instance/Validation Operations (6 rules)** - All **Complete**:
- `CreateValidateUnboundOperationForOperation`
- `CreateInstanceOperation`
- `CreateInstanceTransferOperation`
- `CreateInstanceTransferOperationParameter`
- `CreateInstanceTransferOperationCardinality`
- `CreateInPlaceUnboundOperation`

**Implementation**: `OperationRules.java`, `TypeRules.java`

---

### Phase 16: Post-Processing (Complete)

Post-processing logic executed after all rules complete.

| Component | Description | Status |
|-----------|-------------|--------|
| `Esm2PsmPostProcessor` | TO inheritance handling | **Complete** |
| Attribute inheritance | Copy parent attributes to subclasses | **Complete** |
| Relation inheritance | Copy parent relations to subclasses | **Complete** |
| Operation inheritance | Copy clonable operations to subclasses | **Complete** |
| QueryCustomizer inheritance | Copy query ordering members to subclasses | **Complete** |
| Behaviour owner fixup | Update behaviour owners after cloning | **Complete** |

**Implementation**: `Esm2PsmPostProcessor.java`

---

## Remaining Work: Extract Inline Rules

The following 32 rules are currently implemented inline within other rules and need to be extracted as separate @TransformRule methods to match ETL structure exactly.

### Phase 17: Expression Type Rules (Missing - 16 rules)

These rules create expression types (DataExpressionType, ReferenceExpressionType, LogicalExpressionType).
They are called via `equivalent()` from accessor rules and must be implemented first.

**Dependencies**: None (leaf rules)

| Rule | Source Type | Target Type | Called By |
|------|------------|-------------|-----------|
| `CreateGetterExpressionForDataProperty` | DataMember | DataExpressionType | CreateDataProperty |
| `CreateGetterExpressionForStaticData` | StaticData | DataExpressionType | CreateStaticData |
| `CreateGetterExpressionForNavigationProperty` | OneWayRelationMember | ReferenceExpressionType | CreateNavigationProperty |
| `CreateGetterExpressionForStaticNavigation` | StaticNavigation | ReferenceExpressionType | CreateStaticNavigation |
| `CreateGetterExpressionForTransferAttributeDefaultValue` | DataMember | DataExpressionType | CreateStaticDataForTransferAttributeDefaultValue, CreateDataPropertyForTransferAttributeDefaultValue |
| `CreateGetterExpressionForStaticDataAsTransferAttributeBinding` | DataMember | DataExpressionType | CreateStaticDataForTransferAttributeBinding |
| `CreateGetterExpressionForTransferObjectRelationBinding` | OneWayRelationMember | ReferenceExpressionType | CreateNavigationPropertyForTransferObjectRelationBinding |
| `CreateGetterExpressionForTransferObjectRelationDefault` | RelationFeature | ReferenceExpressionType | CreateStaticNavigationForTransferObjectRelationDefaultValue, CreateNavigationPropertyForTransferObjectRelationDefaultValue |
| `CreateGetterExpressionForTransferObjectRelationAnyRange` | RelationFeature | ReferenceExpressionType | CreateNavigationPropertyForTransferObjectRelationRange, CreateStaticNavigationForTransferObjectRelationRange |
| `CreateGetterExpressionForTransferObjectRelationDerivedRange` | RelationFeature | ReferenceExpressionType | CreateNavigationPropertyForTransferObjectRelationRange, CreateStaticNavigationForTransferObjectRelationRange |
| `CreateGetterExpressionForInputParameterAnyRange` | Parameter | ReferenceExpressionType | CreateNavigationPropertyForInputParameterRange, CreateStaticNavigationForInputParameterRange |
| `CreateGetterExpressionForInputParameterDerivedRange` | Parameter | ReferenceExpressionType | CreateNavigationPropertyForInputParameterRange, CreateStaticNavigationForInputParameterRange |
| `CreateGetterExpressionForAccessTransferObjectRelationWithBinding` | Access | ReferenceExpressionType | CreateNavigationPropertyForAccessTransferObjectRelationWithBinding, CreateStaticNavigationForAccessTransferObjectRelationWithBinding |
| `CreateGetterExpressionForExposedGraphSelector` | OneWayRelationMember | ReferenceExpressionType | CreateStaticNavigationForExposedGraph |
| `CreateFilterExpressionForMappedActorType` | ActorType | LogicalExpressionType | CreateMappedActorType |
| `CreateLogicalExpressionTypeForInvariantConstraint` | InvariantConstraint | LogicalExpressionType | CreateInvariantConstraint |

**Implementation**: Add `derived/ExpressionTypeRules.java` (matches `derived/expressionType.etl`)

---

### Phase 18: Cardinality Rules (Missing - 6 rules)

These rules create Cardinality objects for various contexts.
They are called via `equivalent()` from accessor and parameter rules.

**Dependencies**: None (leaf rules)

| Rule | Source Type | Target Type | Called By | ETL File |
|------|------------|-------------|-----------|----------|
| `CreateCardinalityForParameter` | Parameter | Cardinality | CreateParameter | operation.etl |
| `CreateCardinalityForTransferObjectRelationBinding` | ReferenceTypedElement | Cardinality | Navigation binding rules | referenceAccessor.etl |
| `CreateCardinalityForTransferObjectRelationDefault` | ReferenceTypedElement | Cardinality | Navigation default rules | referenceAccessor.etl |
| `CreateCardinalityForTransferObjectRelationRange` | ReferenceTypedElement | Cardinality | Navigation range rules | referenceAccessor.etl |
| `CreateCardinalityForExposedGraphSelector` | ReferenceTypedElement | Cardinality | CreateStaticNavigationForExposedGraph | referenceAccessor.etl |
| `CreateInstanceTransferOperationCardinality` | Parameter | Cardinality | CreateInstanceTransferOperationParameter | operation.etl |

**Implementation**: Add `derived/ReferenceAccessorRules.java` (matches `derived/referenceAccessor.etl`) for TO relation cardinalities, add parameter cardinalities to `OperationRules.java`

---

### Phase 19: Data/Navigation Property Rules (Missing - 2 rules)

These rules create DataProperty and NavigationProperty for derived elements on EntityType.

**Dependencies**: Phase 17 (Expression Types), existing CreateCardinalityForReferenceTypedElement

| Rule | Source Type | Target Type | Dependencies | ETL File |
|------|------------|-------------|--------------|----------|
| `CreateDataProperty` | DataMember | DataProperty | CreateGetterExpressionForDataProperty | primitiveAccessor.etl |
| `CreateNavigationProperty` | OneWayRelationMember | NavigationProperty | CreateGetterExpressionForNavigationProperty | referenceAccessor.etl |

**Implementation**: Add `derived/PrimitiveAccessorRules.java` (matches `derived/primitiveAccessor.etl`), add NavigationProperty to `derived/ReferenceAccessorRules.java`

---

### Phase 20: Parameter Rules (Missing - 4 rules)

These rules create Parameter objects for operations.

**Dependencies**: Phase 18 (Cardinalities)

| Rule | Source Type | Target Type | Dependencies |
|------|------------|-------------|--------------|
| `CreateParameter` | Parameter | Parameter | CreateCardinalityForParameter |
| `CreateInstanceTransferOperationParameter` | Parameter | Parameter | CreateInstanceTransferOperationCardinality |
| `CreateGetMetadataOperationOutputParameterForActorType` | ActorType | Parameter | CreateMetadataType |
| `CreateGetPrincipalOperationOutputParameterForActorType` | ActorType | Parameter | - |

**Implementation**: Add to `OperationRules.java`

---

### Phase 21: Query Rules (Missing - 1 rule)

**Dependencies**: CreateQueryOrderingEnumeration

| Rule | Source Type | Target Type | Dependencies |
|------|------------|-------------|--------------|
| `CreateQueryOrderingEnumerationMember` | DataMember | EnumerationMember | CreateQueryOrderingEnumeration |

**Implementation**: Add to `ServiceRules.java`

---

### Phase 22: Abstract/Base Rules (Missing - 3 rules)

These are abstract rules that serve as extension points. They may not be strictly necessary
if concrete rules extend CreateNamedElement directly.

| Rule | Source Type | Target Type | Notes |
|------|------------|-------------|-------|
| `CreateAbstractActorType` | ActorType | AbstractActorType | Base for actor type creation |
| `CreateTransferObjectRelation` | RelationFeature | TransferObjectRelation | Abstract base |
| `CreateTransferObjectRelationForDefaultTransferObjectType` | ReferenceTypedElement | TransferObjectRelation | Abstract base |

**Implementation**: Add to `ActorRules.java`, `ServiceRules.java`

---

## Implementation Strategy

### Dependency Resolution

Rules use `ctx.equivalent()` to reference other rules:

```java
// Example: CreateEntityType references CreateDefaultMappedTransferObjectTypeForEntity
target.setDefaultRepresentation(
    ctx.equivalent(source, CREATE_DEFAULT_MAPPED_TRANSFER_OBJECT_TYPE_FOR_ENTITY,
                   MappedTransferObjectType.class));
```

### Guard Implementation

Guards filter which source elements are processed:

```java
@Rule(name = CREATE_BOUND_OPERATION)
@Guard(method = "isBoundOperation")
public TransformFunction<Operation, BoundOperation> createBoundOperation() {
    return (source, ctx) -> { ... };
}

private boolean isBoundOperation(Operation source, TransformationContext ctx) {
    return ctx.getAttribute("generateOperations", Boolean.class)
        && source.getOperationType() != OperationType.STATIC
        && source.eContainer() instanceof EntityType;
}
```

### File Organization (Matching ETL Structure)

```
judo-tatami-esm2psm/src/main/java/hu/blackbelt/judo/tatami/esm2psm/zeta/
├── Esm2PsmPostProcessor.java
├── Esm2PsmTransformationRuleNames.java
├── extensions/
│   ├── EsmModelExtensions.java
│   ├── EsmEntityTypeExtensions.java
│   ├── EsmTransferObjectTypeExtensions.java
│   └── TransformationHelper.java
└── rules/
    ├── namespace/
    │   └── NamespaceRules.java           (namespace.etl)
    ├── type/
    │   └── TypeRules.java                (type.etl)
    ├── data/
    │   ├── DataRules.java                (entityType.etl, primitiveTypedElement.etl, referenceTypedElement.etl)
    │   └── SequenceRules.java            (sequence.etl)
    ├── derived/
    │   ├── ExpressionTypeRules.java      (expressionType.etl) - NEW Phase 17
    │   ├── PrimitiveAccessorRules.java   (primitiveAccessor.etl) - NEW Phase 19
    │   └── ReferenceAccessorRules.java   (referenceAccessor.etl) - NEW Phase 18, 19
    ├── measure/
    │   └── MeasureRules.java             (measure.etl)
    ├── service/
    │   ├── ServiceRules.java             (transferObjectType.etl, transferAttribute.etl, transferObjectRelation.etl)
    │   └── OperationRules.java           (operation.etl)
    ├── actor/
    │   └── ActorRules.java               (actorType.etl)
    └── constraint/
        └── ConstraintRules.java          (invariantConstraint.etl) - if needed
```

**Note**: Current implementation has flat structure. Reorganization to match ETL is optional but recommended for maintainability.

---

## Risks

| Risk | Impact | Mitigation |
|------|--------|------------|
| Semantic differences between ETL and Zeta | High | Dual mode testing, comprehensive comparison |
| Performance regression in edge cases | Medium | Performance tests with large models |
| Breaking existing integrations | High | Maintain backward compatibility, default to Zeta |
| Complex rule inheritance patterns | Medium | Careful mapping of @abstract/@extends patterns |

## Success Criteria

1. **100% Rule Parity**: All 177 ETL rules implemented in Zeta
2. **Structural Equivalence**: ETL and Zeta produce identical model structures
3. **Performance**: Maintain 10-16x speedup over ETL
4. **Tests Pass**: All existing tests pass with both modes
5. **Production Validation**: RackInspect model transforms correctly
6. **No Breaking Changes**: Public APIs remain backward compatible

## Summary

| Metric | Current | Target |
|--------|---------|--------|
| Rules Implemented | 145 | 177 |
| Coverage | 82% | 100% |
| Phases Complete | 16/22 | 22/22 |
| Missing Rules | 32 | 0 |
| Performance vs ETL | 12-16x | 12-16x |

---

## Comprehensive Task List

### Task 1: Phase 17 - Expression Type Rules (16 rules)

Create `derived/ExpressionTypeRules.java` (matches `derived/expressionType.etl`) with the following rules.

**Shared Helper Method**:
```java
private <T extends hu.blackbelt.judo.meta.psm.derived.PrimitiveAccessor> T createExpressionType(
        EObject source, TransformationContext ctx, Class<T> targetClass,
        String expression, String idSuffix) {
    T target = ctx.create(targetClass);
    target.setExpression(expression);
    setElementId(target, source, idSuffix);
    return target;
}
```

Rules:

**1.1 CreateGetterExpressionForDataProperty**
- Source: `DataMember`
- Target: `DataExpressionType`
- Guard: `getterExpression.isDefined() && getterExpression.trim().length() > 0`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForDataProperty`

**1.2 CreateGetterExpressionForStaticData**
- Source: `StaticData`
- Target: `DataExpressionType`
- Guard: `getterExpression.isDefined() && getterExpression.trim().length() > 0`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForStaticData`

**1.3 CreateGetterExpressionForNavigationProperty**
- Source: `OneWayRelationMember`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForNavigationProperty`

**1.4 CreateGetterExpressionForStaticNavigation**
- Source: `StaticNavigation`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForStaticNavigation`

**1.5 CreateGetterExpressionForTransferAttributeDefaultValue**
- Source: `DataMember`
- Target: `DataExpressionType`
- Sets: `expression = source.defaultExpression`
- ID: `(esm/<id>)/GetterExpressionForTransferAttributeDefaultValue`

**1.6 CreateGetterExpressionForStaticDataAsTransferAttributeBinding**
- Source: `DataMember`
- Target: `DataExpressionType`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForStaticDataAsTransferAttributeBinding`

**1.7 CreateGetterExpressionForTransferObjectRelationBinding**
- Source: `OneWayRelationMember`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForTransferObjectRelationBinding`

**1.8 CreateGetterExpressionForTransferObjectRelationDefault**
- Source: `RelationFeature`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.defaultExpression`
- ID: `(esm/<id>)/GetterExpressionForTransferObjectRelationDefault`

**1.9 CreateGetterExpressionForTransferObjectRelationAnyRange**
- Source: `RelationFeature`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.target.mapping.target.getNamespaceElementFQName()`
- ID: `(esm/<id>)/GetterExpressionForTransferObjectRelationAnyRange`

**1.10 CreateGetterExpressionForTransferObjectRelationDerivedRange**
- Source: `RelationFeature`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.rangeExpression`
- ID: `(esm/<id>)/GetterExpressionForTransferObjectRelationDerivedRange`

**1.11 CreateGetterExpressionForInputParameterAnyRange**
- Source: `Parameter`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.target.mapping.target.getNamespaceElementFQName()`
- ID: `(esm/<id>)/GetterExpressionForInputParameterAnyRange`

**1.12 CreateGetterExpressionForInputParameterDerivedRange**
- Source: `Parameter`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.rangeExpression`
- ID: `(esm/<id>)/GetterExpressionForInputParameterDerivedRange`

**1.13 CreateGetterExpressionForAccessTransferObjectRelationWithBinding**
- Source: `Access`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForAccessTransferObjectRelationWithBinding`

**1.14 CreateGetterExpressionForExposedGraphSelector**
- Source: `OneWayRelationMember`
- Target: `ReferenceExpressionType`
- Sets: `expression = source.getterExpression`, `parameterType = source.input.getPSMTransferObjectTypeEquivalent()`
- ID: `(esm/<id>)/GetterExpressionForExposedGraphSelector`

**1.15 CreateFilterExpressionForMappedActorType**
- Source: `ActorType`
- Target: `LogicalExpressionType`
- Sets: `expression = source.isActiveExpression`
- ID: `(esm/<id>)/FilterExpressionForMappedActorType`

**1.16 CreateLogicalExpressionTypeForInvariantConstraint**
- Source: `InvariantConstraint`
- Target: `LogicalExpressionType`
- Sets: `expression = source.expression`
- ID: `(esm/<id>)/LogicalExpressionTypeForInvariantConstraint`

---

### Task 2: Phase 18 - Cardinality Rules (6 rules)

Create `derived/ReferenceAccessorRules.java` (matches `derived/referenceAccessor.etl`) for TO relation cardinalities.
Add parameter cardinalities to `OperationRules.java`.

**Shared Helper Method**:
```java
private Cardinality createCardinality(EObject source, TransformationContext ctx,
        int lower, int upper, String idSuffix) {
    Cardinality target = ctx.create(Cardinality.class);
    target.setLower(lower);
    target.setUpper(upper);
    setElementId(target, source, idSuffix);
    return target;
}
```

Rules:

**2.1 CreateCardinalityForParameter**
- Source: `Parameter`
- Target: `Cardinality`
- Guard: `generateOperations`
- Sets: `upper = source.upper`, `lower = source.lower`
- ID: `(esm/<id>)/CardinalityForParameter`

**2.2 CreateCardinalityForTransferObjectRelationBinding**
- Source: `ReferenceTypedElement`
- Target: `Cardinality`
- Sets: `upper = source.upper`, `lower = source.lower`
- ID: `(esm/<id>)/CardinalityForTransferObjectRelationBinding`

**2.3 CreateCardinalityForTransferObjectRelationDefault**
- Source: `ReferenceTypedElement`
- Target: `Cardinality`
- Sets: `upper = source.upper`, `lower = 0`
- ID: `(esm/<id>)/CardinalityForTransferObjectRelationDefault`

**2.4 CreateCardinalityForTransferObjectRelationRange**
- Source: `ReferenceTypedElement`
- Target: `Cardinality`
- Sets: `lower = 0`, `upper = -1`
- ID: `(esm/<id>)/CardinalityForTransferObjectRelationRange`

**2.5 CreateCardinalityForExposedGraphSelector**
- Source: `ReferenceTypedElement`
- Target: `Cardinality`
- Sets: `upper = source.upper`, `lower = source.lower`
- ID: `(esm/<id>)/CardinalityForExposedGraphSelector`

**2.6 CreateInstanceTransferOperationCardinality**
- Source: `Parameter`
- Target: `Cardinality`
- Sets: `lower = source.lower`, `upper = source.upper`
- ID: `(esm/<id>)/InstanceTransferOperationCardinality`

---

### Task 3: Phase 19 - Data/Navigation Property Rules (2 rules)

Create `derived/PrimitiveAccessorRules.java` (matches `derived/primitiveAccessor.etl`) for CreateDataProperty.
Add CreateNavigationProperty to `derived/ReferenceAccessorRules.java`.

**3.1 CreateDataProperty**
- Source: `DataMember`
- Target: `DataProperty`
- Extends: `CreatePrimitiveTypedElement`
- Guard: `source.eContainer instanceof EntityType && source.memberType == MemberType.DERIVED`
- Sets: `getterExpression = ctx.equivalent(source, "CreateGetterExpressionForDataProperty")`
- Adds to: `source.eContainer.getPSMEquivalent().dataProperties`
- ID: `(esm/<id>)/DataProperty`

**3.2 CreateNavigationProperty**
- Source: `OneWayRelationMember`
- Target: `NavigationProperty`
- Extends: `CreateNamedElement`
- Guard: `source.eContainer instanceof EntityType && source.memberType == MemberType.DERIVED`
- Sets: `cardinality = ctx.equivalent(source, "CreateCardinalityForReferenceTypedElement")`, `getterExpression = ctx.equivalent(source, "CreateGetterExpressionForNavigationProperty")`, `target = source.target.getPSMEquivalent()`
- Adds to: `source.eContainer.getPSMEquivalent().navigationProperties`
- ID: `(esm/<id>)/NavigationProperty`

---

### Task 4: Phase 20 - Parameter Rules (4 rules)

Add to `OperationRules.java`:

**4.1 CreateParameter**
- Source: `Parameter`
- Target: `Parameter`
- Extends: `CreateNamedElement`
- Guard: `generateOperations`
- Sets: `cardinality = ctx.equivalent(source, "CreateCardinalityForParameter")`, `type = source.target.getPSMTransferObjectTypeEquivalent()`, `wrapAsOptional = false`
- Adds to: operation's input/output/faults based on role
- ID: `(esm/<id>)/Parameter`

**4.2 CreateInstanceTransferOperationParameter**
- Source: `Parameter`
- Target: `Parameter`
- Extends: `CreateNamedElement`
- Sets: `type = source.target.getPSMTransferObjectTypeEquivalent()`, `wrapAsOptional = false`, `cardinality = ctx.equivalent(source, "CreateInstanceTransferOperationCardinality")`
- ID: `(esm/<id>)/CreateInstanceTransferOperationInput`

**4.3 CreateGetMetadataOperationOutputParameterForActorType**
- Source: `ActorType`
- Target: `Parameter`
- Guard: `generateBehaviours`
- Sets: `name = "output"`, `type = ctx.equivalent(source, "CreateMetadataType")`, inline cardinality (0..1), `wrapAsOptional = false`
- Adds to: `ctx.equivalent(source, "CreateGetMetadataOperationForActorType").output`
- ID: `(esm/<id>)/GetMetadataOperationOutputParameterForActorType`

**4.4 CreateGetPrincipalOperationOutputParameterForActorType**
- Source: `ActorType`
- Target: `Parameter`
- Guard: `generateBehaviours && source.principal.isDefined()`
- Sets: `name = "output"`, `type = source.principal.getPSMTransferObjectTypeEquivalent()`, `wrapAsOptional = false`, inline cardinality (0..1)
- Adds to: `ctx.equivalent(source, "CreateGetPrincipalOperationForActorType").output`
- ID: `(esm/<id>)/GetPrincipalOperationOutputParameterForActorType`

---

### Task 5: Phase 21 - Query Rules (1 rule)

Add to `ServiceRules.java`:

**5.1 CreateQueryOrderingEnumerationMember**
- Source: `DataMember`
- Target: `EnumerationMember`
- Guard: `generateBehaviours && source.eContainer instanceof TransferObjectType && source.eContainer.mapping.isDefined() && source.isSortable()`
- Sets: `name = source.name`, `ordinal = -1` (calculated in post-processing)
- Adds to: `ctx.equivalent(source.eContainer, "CreateQueryOrderingEnumeration").members`
- ID: `(esm/<id>)/QueryOrderingEnumerationMember`

---

### Task 6: Phase 22 - Abstract/Base Rules (3 rules)

**6.1 CreateAbstractActorType** (Add to `ActorRules.java`)
- Source: `ActorType`
- Target: `AbstractActorType`
- Extends: `CreateNamespaceElement`
- Guard: `generateActors`
- Sets: `transferObjectType = source.principal.getPSMTransferObjectTypeEquivalent()`, `realm = source.realm` (if not anonymous)
- Note: This is a base rule for actor creation

**6.2 CreateTransferObjectRelation** (Add to `ServiceRules.java`)
- Abstract rule - serves as base for transfer object relation rules
- May not need explicit implementation if concrete rules extend CreateNamedElement

**6.3 CreateTransferObjectRelationForDefaultTransferObjectType** (Add to `ServiceRules.java`)
- Abstract rule - serves as base for default TO relation rules
- May not need explicit implementation if concrete rules extend CreateNamedElement

---

### Task 7: Update Existing Rules to Use Extracted Rules

After implementing Phases 17-22, update existing rules to call the new rules via `ctx.equivalent()`:

1. Update `CreateDataPropertyForTransferAttributeBinding` to call `CreateGetterExpressionForDataProperty`
2. Update `CreateStaticDataForTransferAttributeBinding` to call `CreateGetterExpressionForStaticDataAsTransferAttributeBinding`
3. Update `CreateNavigationPropertyForTransferObjectRelationBinding` to call `CreateGetterExpressionForTransferObjectRelationBinding` and `CreateCardinalityForTransferObjectRelationBinding`
4. Update `CreateStaticNavigationForExposedGraph` to call `CreateGetterExpressionForExposedGraphSelector` and `CreateCardinalityForExposedGraphSelector`
5. Update `CreateMappedActorType` to call `CreateFilterExpressionForMappedActorType`
6. Update all range navigation rules to call appropriate cardinality and expression rules

---

### Task 8: Register New Rule Classes

Update `Esm2PsmZeta.java` to register new rule classes:

```java
private void registerTransformations() {
    // Existing registrations...

    // Phase 17: Expression Types (derived/expressionType.etl)
    registry.register(ExpressionTypeRules.class);

    // Phase 18-19: Reference/Primitive Accessors (derived/*.etl)
    registry.register(ReferenceAccessorRules.class);
    registry.register(PrimitiveAccessorRules.class);

    // Phase 20-22: Added to existing OperationRules, ServiceRules, ActorRules
}
```

---

### Task 9: Add Rule Name Constants

Update `Esm2PsmTransformationRuleNames.java` with constants for all new rules:

```java
// Phase 17: Expression Types
public static final String CREATE_GETTER_EXPRESSION_FOR_DATA_PROPERTY = "CreateGetterExpressionForDataProperty";
public static final String CREATE_GETTER_EXPRESSION_FOR_STATIC_DATA = "CreateGetterExpressionForStaticData";
// ... (all 16 expression type rules)

// Phase 18: Cardinalities
public static final String CREATE_CARDINALITY_FOR_PARAMETER = "CreateCardinalityForParameter";
// ... (all 6 cardinality rules)

// Phase 19-22: Remaining rules
// ...
```

---

### Task 10: Test and Validate

1. Run RackInspect comparison test to verify structural equivalence
2. Run all existing unit tests with both ETL and Zeta modes
3. Verify performance remains at 12-16x speedup
4. Check for any new differences in model comparison
