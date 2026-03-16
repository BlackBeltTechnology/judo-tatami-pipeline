# Remove @Primary Annotations from Zeta Transformations

## Summary

Refactor all Zeta transformation rules to:
1. Remove `@Primary` annotations from all transformation rules
2. Use named `ctx.equivalent(source, ruleName)` (2-argument form) instead of `ctx.equivalent(source, targetClass)`
3. Add comments documenting differences from ETL transformation patterns

## Motivation

### Current State

The current Zeta transformation implementation uses `@Primary` annotations to mark rules as the primary transformation for a given source type:

```java
@TransformRule(name = CREATE_MODEL)
@Transform(type = Model.class)
@Primary  // <-- Marks this as primary rule for Model.class
@Extends(CREATE_NAMED_ELEMENT)
public TransformFunction<Model, Model> createModel() {
    return (source, ctx) -> { /* ... */ };
}
```

And uses type-based `equivalent()` calls:

```java
// Current pattern
ctx.equivalent(source, hu.blackbelt.judo.meta.psm.namespace.Model.class);
```

### Problems

1. **`@Primary` is implicit and unnecessary** - The combination of `@Transform(type = X.class)` and a single `TransformFunction<X, Y>` for that type already defines the primary rule. The `@Primary` annotation is redundant.

2. **Type-based `equivalent()` is ambiguous** - When multiple rules can transform the same source type (e.g., via guards), `ctx.equivalent(source, TargetType.class)` may resolve to the wrong rule if guards are not mutually exclusive.

3. **Named equivalent is more explicit** - Using `ctx.equivalent(source, RULE_NAME)` (2-argument form) makes the dependency clear and matches ETL's `s.equivalent("RuleName")` pattern exactly.

4. **Documentation gaps** - ETL-to-Zeta differences are not documented inline, making maintenance harder.

### Benefits

1. **Cleaner code** - Removes redundant annotations
2. **Explicit dependencies** - Named equivalent calls make transformation order clear
3. **Better maintainability** - Inline ETL differences are documented
4. **Reduced ambiguity** - Named equivalent avoids guard-related resolution issues

## Current State Analysis

### @Primary Annotations Found

| File | Count |
|------|-------|
| TypeRules.java | 13 |
| MeasureRules.java | 7 |
| ActorRules.java | 8 |
| NamespaceRules.java | 2 |
| OperationRules.java | 38 |
| ServiceRules.java | 15 |
| DataRules.java | 10 |
| **Total** | **~95** |

### equivalent() Calls Found

| Pattern | Count | Example |
|---------|-------|---------|
| `ctx.equivalent(source, TargetClass.class)` | ~50+ | `ctx.equivalent(source, Model.class)` |
| `ctx.equivalent(source, RuleName)` | 0 | Not currently used |
| `ctx.equivalent(source.eContainer(), TargetClass.class)` | ~10+ | `ctx.equivalent(esmEnumType, EnumerationType.class)` |

## Proposed Changes

### 1. Remove @Primary Annotations

Remove all `@Primary` annotations from rule classes. The `@Transform(type = X.class)` combined with a single `TransformFunction<X, Y>` already defines which rule handles each source type.

```java
// Before:
@TransformRule(name = CREATE_MODEL)
@Transform(type = Model.class)
@Primary
@Extends(CREATE_NAMED_ELEMENT)
public TransformFunction<Model, Model> createModel() { ... }

// After:
@TransformRule(name = CREATE_MODEL)
@Transform(type = Model.class)
@Extends(CREATE_NAMED_ELEMENT)
public TransformFunction<Model, Model> createModel() { ... }
```

### 2. Use Named equivalent() Calls

Replace type-based `ctx.equivalent(source, TargetClass.class)` with named `ctx.equivalent(source, RULE_NAME)` (2-argument form):

```java
// Before:
hu.blackbelt.judo.meta.psm.namespace.Model psmModel =
    ctx.equivalent(source, hu.blackbelt.judo.meta.psm.namespace.Model.class);

// After:
hu.blackbelt.judo.meta.psm.namespace.Model psmModel =
    ctx.equivalent(source, CREATE_MODEL);
```

### 3. Add ETL Difference Comments

Add inline comments documenting where Zeta differs from ETL:

```java
// Before:
@TransformRule(name = CREATE_MODEL)
@Transform(type = Model.class)
@Extends(CREATE_NAMED_ELEMENT)
public TransformFunction<Model, Model> createModel() {
    return (source, ctx) -> {
        hu.blackbelt.judo.meta.psm.namespace.Model target =
                createForNamedElement(source, ctx, hu.blackbelt.judo.meta.psm.namespace.Model.class);
        target.setVersion(source.getVersion());
        return target;
    };
}

// After:
/**
 * ETL: rule CreateModel extends CreateNamedElement { ... }
 * ZETA: Uses ctx.createTarget() with automatic ID generation via structured IDs
 */
@TransformRule(name = CREATE_MODEL)
@Transform(type = Model.class)
@Extends(CREATE_NAMED_ELEMENT)
public TransformFunction<Model, Model> createModel() {
    return (source, ctx) -> {
        hu.blackbelt.judo.meta.psm.namespace.Model target =
                createForNamedElement(source, ctx, hu.blackbelt.judo.meta.psm.namespace.Model.class);
        // ZETA: ctx.createTarget() auto-generates ID "(esm/<id>)/Model"
        // ETL: Explicit setId("(esm/" + s.getId() + ")/Model")
        target.setVersion(source.getVersion());
        return target;
    };
}
```

## File-by-File Changes

### NamespaceRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateModel | `ctx.equivalent(source, Model.class)` | `ctx.equivalent(source, CREATE_MODEL)` |
| CreatePackage | `ctx.equivalent(source, Model/Package.class)` | `ctx.equivalent(source, CREATE_MODEL)` |

### TypeRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateXMLType | - | - |
| CreateCustomType | - | - |
| ... | | |
| CreateEnumerationMember | `ctx.equivalent(esmEnumType, EnumerationType.class)` | `ctx.equivalent(esmEnumType, CREATE_ENUMERATION_TYPE)` |

### MeasureRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateMeasure | `ctx.equivalent(container, Measure.class)` | `ctx.equivalent(container, CREATE_MEASURE)` |
| CreateUnit | `ctx.equivalent(container, Measure.class)` | `ctx.equivalent(container, CREATE_UNIT)` |

### DataRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateAttribute | `ctx.equivalent(source.getOwner(), EntityType.class)` | `ctx.equivalent(source.getOwner(), CREATE_ENTITY_TYPE)` |
| CreateContainment | `ctx.equivalent(source.getPartner(), AssociationEnd.class)` | `ctx.equivalent(source.getPartner(), CREATE_ASSOCIATION_END)` |

### ServiceRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateTransferAttribute | `ctx.equivalent(boundMember, Attribute.class)` | `ctx.equivalent(boundMember, CREATE_ATTRIBUTE)` |
| CreateTransferObjectRelation | `ctx.equivalent(boundRel, Containment.class)` | `ctx.equivalent(boundRel, CREATE_CONTAINMENT)` |

### OperationRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateBoundOperation | `ctx.equivalent(resolvedBinding, BoundOperation.class)` | `ctx.equivalent(resolvedBinding, CREATE_BOUND_OPERATION)` |
| CreateTransferOperation* | `ctx.equivalent(source, TransferObjectRelation.class)` | `ctx.equivalent(source, CREATE_TRANSFER_OBJECT_RELATION)` |

### ActorRules.java

| Rule | Current equivalent() | Named equivalent() (2-arg) |
|------|---------------------|---------------------------|
| CreateActorType | `ctx.equivalent(actor, ActorType.class)` | `ctx.equivalent(actor, CREATE_ACTOR_TYPE)` |
| CreateMappedActorType | `ctx.equivalent(actor, MappedActorType.class)` | `ctx.equivalent(actor, CREATE_MAPPED_ACTOR_TYPE)` |

## Implementation Strategy

### Phase 1: NamespaceRules and TypeRules

Start with simpler rules that have fewer dependencies.

### Phase 2: MeasureRules and DataRules

Medium complexity with some equivalent() calls.

### Phase 3: ServiceRules and OperationRules

Most complex with many equivalent() calls (40+ occurrences).

### Phase 4: ActorRules and ExpressionTypeRules

Finalize with actor rules and expression types.

## Testing

1. **All existing tests must pass** - No behavioral change expected
2. **ETL/Zeta comparison tests** - Verify structural equivalence is maintained
3. **Performance tests** - Verify no regression in transformation speed

## Risk Assessment

| Risk | Impact | Mitigation |
|------|--------|------------|
| Named equivalent not available in Zeta API | High | Verify API signature before implementation |
| Behavioral change in resolution order | Medium | Test thoroughly; named equivalent should behave same |
| Comment maintenance burden | Low | Single pass adds comments; future changes should maintain |

## Success Criteria

1. All `@Primary` annotations removed from 8 rule files
2. All `ctx.equivalent(source, TargetClass.class)` calls converted to `ctx.equivalent(source, RULE_NAME)` (2-arg form)
3. ETL difference comments added to each rule
4. All 100+ tests pass
5. ETL/Zeta comparison tests pass with no structural differences

## References

- ETL transformation rules: `transformations/psm/modules/**/*.etl`
- Existing Zeta rules: `judo-tatami-esm2psm/src/main/java/hu/blackbelt/judo/tatami/esm2psm/zeta/rules/`
- Transformation rule names: `Esm2PsmTransformationRuleNames.java`

---

## Phase 2: XMI ID Parity (Follow-up Work)

### Background

After completing the @Primary annotation removal, XMI ID comparison tests revealed that ETL and Zeta generate different XMI IDs for the same model elements. ETL generates rule-based IDs like `(esm/<source-id>)/<RuleName>` for every element, while Zeta's `ctx.create()` calls produce derived IDs from parent containers.

### Root Cause

- **ETL Pattern**: Every element gets an explicit ID via `setId("(esm/" + s.getId() + ")/<RuleName>")`
- **Zeta Pattern**: `ctx.create()` (315 calls) produces derived IDs; `ctx.createTarget()` (22 calls) sets proper IDs
- Elements created with `ctx.create()` get IDs like `(esm/<parent-source>)/<ParentRule>/Elements/N` instead of the ETL pattern

### Solution

Add `TransformationHelper.setElementId(target, source, SUFFIX_*, ctx)` calls after each `ctx.create()` call to set ETL-compatible XMI IDs.

### Progress (as of 2026-01-07)

| Milestone | XMI ID Differences | Status |
|-----------|-------------------|--------|
| Initial state | 5,926 | Baseline |
| After Phase 1 (@Primary removal) | 4,022 | 32% improvement |
| After OperationRules.java fixes | 2,929 | 51% improvement |
| **Current state** | **2,822** | **52% improvement** |

### Completed Work

#### OperationRules.java (~120 setElementId calls added)
- ✅ Actor operations (GetMetadata, GetPrincipal)
- ✅ Delete/Update/Refresh operations for TransferObjectType
- ✅ Bound/Unbound transfer operations
- ✅ List/Create/Validate operations for relations
- ✅ Reference operations (Set/Unset/Add/Remove)
- ✅ GetRange and GetTemplate operations
- ✅ BoundOperation and OperationBody

#### ActorRules.java
- ✅ MetadataType security relation and cardinality

### Next Steps (Remaining Work)

#### 1. ServiceRules.java (~60 ctx.create() calls without setElementId)
Priority rules to fix:
- `createQueryCustomizerType` - nested relations/attributes
- `createQuerySeekingType` - nested attributes
- `createQueryOrderingType` - nested attributes
- `createQueryFilterType` - filter attributes
- `createTransferAttribute*` rules
- `createTransferObjectRelation*` rules

#### 2. ActorRules.java (~12 ctx.create() calls remaining)
- Access relation creation
- Claim creation
- Navigation property creation
- Static navigation creation

#### 3. DataRules.java
- Check for ctx.create() calls needing XMI IDs

#### 4. TypeRules.java
- Check for ctx.create() calls needing XMI IDs

### Technical Pattern

For each `ctx.create()` call, add:
```java
// After ctx.create():
SomeType target = ctx.create(SomeType.class);
// Set ETL-compatible XMI ID
TransformationHelper.setElementId(target, source, SUFFIX_RULE_NAME, ctx);
```

SUFFIX constants are defined in `Esm2PsmTransformationRuleNames.java`.

### Verification

After each batch of fixes:
1. Run `mvn test -Dtest=Esm2PsmEtlZetaComparisonTest#compareXmiIds -Djudo.test.comparison.xmiIds=true`
2. Verify structural equivalence is maintained
3. Check performance hasn't regressed (currently 19.21x faster than ETL)

### Success Criteria for Phase 2

1. XMI ID differences reduced to < 500 (preferably 0)
2. All structural equivalence tests pass
3. Performance remains > 15x faster than ETL
