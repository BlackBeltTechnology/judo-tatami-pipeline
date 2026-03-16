# Tasks: Implement ESM2PSM Zeta Transformation Rules

## Phase 1: Foundation

### 1.1 Create Package Structure

- [x] Create `zeta/rules/` package under esm2psm
  - Path: `src/main/java/hu/blackbelt/judo/tatami/esm2psm/zeta/rules/`
  - Acceptance: Package exists

- [x] Create `zeta/extensions/` package under esm2psm
  - Path: `src/main/java/hu/blackbelt/judo/tatami/esm2psm/zeta/extensions/`
  - Acceptance: Package exists

### 1.2 Add Zeta Dependencies

- [x] Update pom.xml to include judo-zeta dependencies
  - Add transformation-core dependency
  - Add zeta-annotations dependency
  - Add zeta-common dependency
  - Acceptance: Maven builds successfully

## Phase 2: Extension Methods

### 2.1 Model Extensions

- [x] Create `EsmModelExtensions` class
  - `@ExtensionMethod(Model.class)`
  - Acceptance: Class compiles

- [x] Implement `getPSMEquivalent` for Model
  - `@Cached` annotation for performance
  - Acceptance: Returns correct PSM Model equivalent

### 2.2 Package Extensions

- [x] Create `EsmPackageExtensions` class
  - Acceptance: Class compiles

- [x] Implement `getPSMEquivalent` for Package
  - Acceptance: Returns correct PSM Package equivalent

- [x] Implement `getPSMGeneratedDefaultTransferObjectNamespaceEquivalent`
  - Navigate to model and get default TO root package
  - Acceptance: Returns correct generated package

- [x] Implement `getPSMExtensionNamespaceEquivalent`
  - Navigate to model and get extension root package
  - Acceptance: Returns correct extension package

### 2.3 Entity Extensions

- [x] Create `EsmEntityExtensions` class
  - Acceptance: Class compiles

- [x] Implement entity navigation helpers
  - `getAncestorTypes()` for inheritance
  - `getAllAttributes()` including inherited
  - `getAllRelations()` including inherited
  - Acceptance: All extension methods work

### 2.4 Transfer Object Extensions

- [x] Create `EsmTransferObjectExtensions` class
  - Acceptance: Class compiles

- [x] Implement transfer object helpers
  - `isMapped()` check
  - `getMappedEntity()` navigation
  - Acceptance: All extension methods work

## Phase 3: Namespace Rules

### 3.1 Base Rules

- [x] Create `NamespaceRules` class
  - `@TransformationContext(source = NamedElement.class, target = NamedElement.class)`
  - Acceptance: Class compiles

- [x] Implement `CreateNamedElement` rule (abstract)
  - Map name, documentation
  - Acceptance: Rule executes without error

- [x] Implement `CreateNamespaceElement` rule (abstract, extends CreateNamedElement)
  - Add to parent namespace using getPSMEquivalent()
  - Acceptance: Rule executes without error

### 3.2 Model and Package Rules

- [x] Implement `CreateModel` rule
  - Set id, version
  - Extends CreateNamedElement
  - Acceptance: Model transformed correctly

- [x] Implement `CreatePackage` rule
  - Set id, add to parent
  - Extends CreateNamedElement
  - Acceptance: Packages transformed correctly

### 3.3 Lazy Package Rules

- [x] Implement `CreateGeneratedNavigationRootPackage` rule (lazy)
  - Name: "_generated_navigations"
  - Acceptance: Lazy rule executes on demand

- [x] Implement `CreateGeneratedDefaultTransferObjectTypeRootPackage` rule (lazy)
  - Name: "_default_transferobjecttypes"
  - Acceptance: Lazy rule executes on demand

- [x] Implement `CreateExtensionRootPackage` rule (lazy)
  - Name: "_extension"
  - Acceptance: Lazy rule executes on demand

- [x] Implement `CreateGeneratedDefaultTransferObjectTypePackage` rule (lazy)
  - Uses getPSMGeneratedDefaultTransferObjectNamespaceEquivalent
  - Acceptance: Lazy rule executes on demand

- [x] Implement `CreateExtensionPackage` rule (lazy)
  - Uses getPSMExtensionNamespaceEquivalent
  - Acceptance: Lazy rule executes on demand

## Phase 4: Type Rules

### 4.1 Primitive Types

- [x] Create `TypeRules` class
  - Acceptance: Class compiles

- [x] Implement `CreateXMLType` rule
  - Map xmlNameSpace, xmlElement
  - Acceptance: XMLType transforms correctly

- [x] Implement `CreateCustomType` rule
  - Acceptance: CustomType transforms correctly

- [x] Implement `CreatePasswordType` rule
  - Acceptance: PasswordType transforms correctly

- [x] Implement `CreateBinaryType` rule
  - Map maxFileSize, mimeTypes
  - Acceptance: BinaryType transforms correctly

- [x] Implement `CreateStringType` rule
  - Map maxLength, regExp
  - Acceptance: StringType transforms correctly

- [x] Implement `CreateNumericType` rule
  - Map precision, scale
  - Acceptance: NumericType transforms correctly

- [x] Implement `CreateBooleanType` rule
  - Acceptance: BooleanType transforms correctly

- [x] Implement `CreateDateType` rule
  - Acceptance: DateType transforms correctly

- [x] Implement `CreateTimestampType` rule
  - Map baseUnit with DurationType conversion
  - Acceptance: TimestampType transforms correctly

- [x] Implement `CreateTimeType` rule
  - Map baseUnit with DurationType conversion
  - Acceptance: TimeType transforms correctly

### 4.2 Enumeration Types

- [x] Implement `CreateEnumerationType` rule
  - Acceptance: EnumerationType transforms correctly

- [x] Implement `CreateEnumerationMember` rule
  - Map ordinal, add to parent enum
  - Acceptance: EnumerationMember transforms correctly

### 4.3 Auto-Generated Types (Lazy)

- [x] Implement `CreateAutoGeneratedBooleanType` rule (lazy)
  - Name: "_BooleanType"
  - Acceptance: Lazy rule works

- [x] Implement `CreateAutoGeneratedIntegerType` rule (lazy)
  - Name: "_IntegerType", precision=9, scale=0
  - Acceptance: Lazy rule works

- [x] Implement `CreateAutoGeneratedLongType` rule (lazy)
  - Name: "_LongType", precision=18, scale=0
  - Acceptance: Lazy rule works

- [x] Implement `CreateAutoGeneratedStringType` rule (lazy)
  - Name: "_StringType", uses stringMaxLength parameter
  - Acceptance: Lazy rule works

## Phase 5: Data Rules

### 5.1 Entity Type Rules

- [x] Create `DataRules` class
  - Acceptance: Class compiles

- [x] Implement `CreateEntityType` rule
  - Handle abstract entities
  - Handle generalizations (extends)
  - Set mapping
  - Acceptance: Entities transform with inheritance

### 5.2 Attribute Rules

- [x] Implement `CreatePrimitiveTypedElement` rule (abstract)
  - Map dataType reference
  - Acceptance: Abstract rule works

- [x] Implement `CreateAttribute` rule
  - Extends CreatePrimitiveTypedElement
  - Map required, identifier, derived expression
  - Acceptance: Attributes transform correctly

### 5.3 Relation Rules

- [x] Implement `CreateContainment` rule
  - Map target, cardinality
  - Acceptance: Containments transform correctly

- [x] Implement `CreateAssociationEndWithoutPartner` rule
  - One-way associations
  - Acceptance: One-way relations transform

- [x] Implement `CreateAssociationEndWithPartner` rule
  - Two-way associations
  - Acceptance: Two-way relations transform

- [x] Implement `CreateCardinalityForReferenceTypedElement` rule (lazy, greedy)
  - Set lower, upper bounds
  - Acceptance: Cardinality is set correctly

### 5.4 Sequence Rules

- [x] Implement `CreateEntitySequence` rule
  - Entity-level sequences
  - Acceptance: Entity sequences transform

- [x] Implement `CreateNamespaceSequence` rule
  - Namespace-level sequences
  - Acceptance: Namespace sequences transform

## Phase 6: Service Rules

### 6.1 Transfer Object Type Rules

- [x] Create `ServiceRules` class
  - Acceptance: Class compiles

- [x] Implement `CreateMappedTransferObjectType` rule
  - Map to entity, handle mapping
  - Acceptance: Mapped TOs transform

- [x] Implement `CreateUnmappedTransferObjectType` rule
  - No entity mapping
  - Acceptance: Unmapped TOs transform

- [x] Implement `CreateDefaultMappedTransferObjectTypeForEntity` rule
  - Create default TO for entity
  - Acceptance: Default TOs created

- [x] Implement `CreateQueryCustomizerType` rule (greedy)
  - Query customizer generation
  - Acceptance: Query customizers created

- [x] Implement `CreateQueryFilterType` rule (lazy, greedy)
  - Filter type generation
  - Acceptance: Filter types created

- [x] Implement `CreateQuerySeekingType` rule (lazy, greedy)
  - Seeking type generation
  - Acceptance: Seeking types created

### 6.2 Transfer Attribute Rules

- [x] Implement `CreateTransferAttributeFromAttribute` rule
  - Map from entity attribute
  - Acceptance: Transfer attributes from entity transform

- [x] Implement `CreateTransferAttributeForDefaultValue` rule
  - Default value attributes
  - Acceptance: Default value attributes transform

- [x] Implement `CreateTransferAttributeFromBound` rule
  - Bound property mapping
  - Acceptance: Bound attributes transform

- [x] Implement `CreateTransferAttributeFromProperty` rule
  - Derived property mapping
  - Acceptance: Property attributes transform

### 6.3 Transfer Relation Rules

- [x] Implement `CreateTransferObjectRelation` rule (abstract)
  - Base relation rule
  - Acceptance: Abstract rule works

- [x] Implement `CreateRangeTransferObjectRelation` rule (greedy)
  - Range relation creation
  - Acceptance: Range relations created

- [x] Implement `CreateDefaultTransferObjectRelation` rule (greedy)
  - Default relation creation
  - Acceptance: Default relations created

- [x] Implement `CreateTransferObjectRelationFromRelationOrProperty` rule
  - From entity relation
  - Acceptance: Relations from entity transform

### 6.4 Operation Rules

- [x] Implement `CreateBoundOperation` rule
  - Entity-bound operations
  - Acceptance: Bound operations transform

- [x] Implement `CreateBoundTransferOperation` rule
  - Transfer object bound operations
  - Acceptance: Bound transfer operations transform

- [x] Implement `CreateInstanceOperation` rule
  - Instance-level operations
  - Acceptance: Instance operations transform

- [x] Implement `CreateInstanceTransferOperation` rule
  - Instance transfer operations
  - Acceptance: Instance transfer operations transform

- [x] Implement `CreateUnboundTransferOperation` rule
  - Unbound (static) operations
  - Acceptance: Unbound operations transform

- [x] Implement `CreateOperationBody` rule (lazy, greedy)
  - Operation body creation
  - Acceptance: Operation bodies created

- [x] Implement `CreateParameter` rule
  - Input/output parameters
  - Acceptance: Parameters transform correctly

## Phase 7: Measure Rules

- [x] Create `MeasureRules` class
  - Acceptance: Class compiles

- [x] Implement `CreateMeasure` rule
  - Base measure transformation
  - Acceptance: Measures transform

- [x] Implement `CreateDerivedMeasure` rule
  - Derived measure with definition
  - Acceptance: Derived measures transform

- [x] Implement `CreateUnit` rule
  - Unit transformation
  - Acceptance: Units transform

- [x] Implement `CreateDurationUnit` rule
  - Duration units
  - Acceptance: Duration units transform

- [x] Implement `CreateMeasureDefinitionTerm` rule
  - Definition terms
  - Acceptance: Terms transform

- [x] Implement `CreateMeasuredType` rule
  - Measured type transformation
  - Acceptance: Measured types transform

## Phase 8: Actor Rules

- [x] Create `ActorRules` class
  - Acceptance: Class compiles

- [x] Implement `CreateAbstractActorType` rule (abstract)
  - Base actor type
  - Acceptance: Abstract rule works

- [x] Implement `CreateActorType` rule
  - Concrete actor type
  - Acceptance: Actor types transform

- [x] Implement `CreateMappedActorType` rule
  - Mapped actor type
  - Acceptance: Mapped actors transform

- [x] Implement `CreateActorTypeWithoutPrincipal` rule
  - Actor without principal
  - Acceptance: Works correctly

- [x] Implement `CreateActorTypeClaim` rule
  - Actor claims
  - Acceptance: Claims transform

- [x] Implement `CreateMetadataType` rule (lazy)
  - Metadata type creation
  - Acceptance: Metadata types created

- [x] Implement `CreateMetadataSecurityType` rule (lazy)
  - Security metadata
  - Acceptance: Security metadata created

- [x] Implement `CreateGetMetadataOperationForActorType` rule (greedy)
  - Get metadata operation
  - Acceptance: Operations created

- [x] Implement `CreateGetPrincipalOperationForActorType` rule (greedy)
  - Get principal operation
  - Acceptance: Operations created

## Phase 9: Constraint Rules

- [x] Create `ConstraintRules` class (implemented in DataRules)
  - Acceptance: Class compiles

- [x] Implement `CreateInvariantConstraint` rule
  - Invariant constraints
  - Acceptance: Invariants transform

## Phase 10: Executor Integration

### 10.1 Update Esm2PsmZeta

- [x] Implement `Esm2PsmZeta.execute()` method
  - Create TransformationRegistry
  - Register all rule classes
  - Register all extension classes
  - Create TransformationContext
  - Execute transformation
  - Acceptance: Zeta transformation executes

- [x] Integrate with `Esm2Psm.executeZetaTransformation()`
  - Remove fallback to ETL
  - Call Esm2PsmZeta.execute()
  - Convert result to Esm2PsmTransformationTrace
  - Acceptance: Zeta mode works without fallback

### 10.2 Update Esm2PsmDual

- [x] Implement dual mode comparison
  - Execute both ETL and Zeta
  - Compare results using ModelComparator
  - Report differences
  - Acceptance: Dual mode detects differences

## Phase 11: Testing

### 11.1 Unit Tests

- [ ] Create `NamespaceRulesTest`
  - Test CreateModel, CreatePackage
  - Test lazy package rules
  - Acceptance: All namespace rules tested

- [ ] Create `TypeRulesTest`
  - Test all primitive types
  - Test enumeration rules
  - Acceptance: All type rules tested

- [ ] Create `DataRulesTest`
  - Test entity transformation
  - Test attribute/relation transformation
  - Acceptance: All data rules tested

- [ ] Create `ServiceRulesTest`
  - Test transfer object transformation
  - Test operation transformation
  - Acceptance: All service rules tested

### 11.2 Integration Tests

- [x] Run existing tests with ZETA mode
  - EsmNamespace2PsmNamespaceTest
  - EsmType2PsmTypeTest
  - EsmStrucutre2PsmDataTest
  - EsmStructure2PsmServiceTest
  - EsmMeasure2PsmMeasureTest
  - EsmAccesspoint2PsmAccesspointTest
  - EsmOperation2PsmOperationTest
  - Acceptance: All existing tests pass with ZETA mode (97 tests pass)

- [x] Verify Esm2PsmEquivalenceTest passes
  - ETL vs ZETA produce identical output
  - Acceptance: No differences detected

### 11.3 Performance Tests

- [x] Run RealisticPerformanceTest with real Zeta
  - Measure actual Zeta performance (not fallback)
  - Acceptance: Performance data available

- [x] Compare with ETL baseline
  - Document performance difference
  - Acceptance: Results documented (see below)

## Performance Benchmark Results

### Northwind Model (Small Model - 836 ESM Elements)
| Metric | ETL | ZETA (parallel=false) | Improvement |
|--------|-----|----------------------|-------------|
| **Execution Time** | 2,676ms | 34ms | **81x faster** |
| **Throughput** | 312 elem/s | 25,333 elem/s | 81x |

### RackInspect Model (Large Production Model - 8,095 ESM Elements)
| Metric | ETL | ZETA (parallel=false) | ZETA (parallel=true) |
|--------|-----|----------------------|----------------------|
| **Execution Time** | 14,409ms | 1,385ms | 2,060ms |
| **Throughput** | 562 elem/s | 5,845 elem/s | 3,930 elem/s |
| **Speedup** | - | **10.4x faster** | 6.4x faster |

### Key Findings

1. **All 40 element types match exactly** between ETL and Zeta outputs
2. **100% structural equivalence** verified via ModelComparator
3. **Performance scales with model size**: Smaller models show higher speedup ratios
4. **Sequential mode (parallel=false) is more reliable** than parallel mode

## Parallel Mode Race Condition Investigation

### Status: IN PROGRESS

A race condition exists in parallel mode when processing `EnumerationMember` elements from the same parent `EnumerationType`.

### Error
```
ClassCastException: EnumerationTypeImpl cannot be cast to Model
```

### Root Cause Analysis

The race condition occurs in `ElementResolutionCache` when multiple threads call `ctx.equivalent(esmEnumType)` concurrently:

1. Thread A and B both call `equivalent(esmEnumType)` for different `EnumerationMember` children
2. Both threads call `getEquivalent(esmEnumType, EnumerationType.class)`
3. Both read `primaryCache.get(esmEnumType)` → null (race)
4. Both read `typeCache.get(esmEnumType)` → null (race)
5. Both execute `getOrCreate()` with **different lock keys**:
   - Thread A: `(esmEnumType, "CreateEnumerationType")`
   - Thread B: `(esmEnumType, "CreateEnumerationType")`
6. Both create targets and write to cache
7. Cache corruption occurs → wrong type returned → ClassCastException

### Lock Key Mismatch Problem

**`TransformationContext.equivalent()` uses different lock keys:**

```java
// Line 1026: getEquivalent() uses lock for (source, PRIMARY_LOCK_KEY)
T cached = resolutionCache.getEquivalent(source, targetType);

// Line 1100: executingLazyRules uses (source, canonicalRuleName) as key
RuleCacheKey key = new RuleCacheKey(source, canonicalRuleName);

// Line 1115: Different lock!
ReentrantLock lock = getLockFor(source, canonicalRuleName);
```

This causes Thread A and Thread B to acquire **different locks**, both execute the rule concurrently, and corrupt the cache.

### Fix Required

Wrap the entire `equivalent()` body in a single lock per `(source, targetType)` pair:

```java
public <T extends EObject> T equivalent(EObject source, Class<T> targetType) {
    String lockKey = source + ":" + targetType.getSimpleName();
    ReentrantLock lock = getLockFor(source, lockKey);
    lock.lock();
    try {
        // Existing equivalent() logic here (getEquivalent + rule execution)
    } finally {
        lock.unlock();
    }
}
```

### Current Workaround

Use `parallel=false` in `external-model-tests.properties`:
```properties
rackinspect=...;parallel=false
```

This provides reliable **10.4x speedup** over ETL.

## Summary

**Status: MOSTLY COMPLETE - Parallel Mode Blocked by Race Condition**

- **145 transformation rules** implemented across 8 rule classes
- **7 extension classes** with helper methods
- **99 core tests pass** with sequential mode
- **100% structural equivalence** between ETL and Zeta outputs
- **Sequential mode (parallel=false)** works reliably with 10-81x speedup
- **Parallel mode (parallel=true)** has race condition in Zeta framework (being fixed)

### Remaining Work

1. **Fix Zeta framework race condition** - Lock key mismatch in `TransformationContext.equivalent()`
2. **Test parallel mode** after Zeta fix
3. **Update performance benchmarks** with parallel mode results

## Dependencies

```mermaid
graph TD
    P1[Phase 1: Foundation] --> P2[Phase 2: Extensions]
    P2 --> P3[Phase 3: Namespace Rules]
    P3 --> P4[Phase 4: Type Rules]
    P4 --> P5[Phase 5: Data Rules]
    P5 --> P6[Phase 6: Service Rules]
    P4 --> P7[Phase 7: Measure Rules]
    P5 --> P8[Phase 8: Actor Rules]
    P5 --> P9[Phase 9: Constraint Rules]
    P6 --> P10[Phase 10: Executor]
    P7 --> P10
    P8 --> P10
    P9 --> P10
    P10 --> P11[Phase 11: Testing]
```

## Parallelizable Work

After Phase 3 (Namespace Rules):
- Phase 4 (Type Rules) and Phase 5 (Data Rules) can proceed in parallel
- Phase 7 (Measure Rules) can proceed after Phase 4
- Phase 8 (Actor Rules) and Phase 9 (Constraint Rules) can proceed after Phase 5
