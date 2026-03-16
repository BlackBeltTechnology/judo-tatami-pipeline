# Tasks: Modernize Zeta Transformation Patterns

## Status: COMPLETED

**Date**: 2026-01-03
**Goal**: Eliminate `setElementId()` calls by using `ctx.createTarget()` with automatic ID generation.

---

## Completed Work

### Zeta Framework Updated (1.0.0-SNAPSHOT)
- Implemented `setIncludeElementNameInStructuredIds(boolean)` - defaults to `false`
- Implemented `registerResource(String alias, ResourceSet resourceSet)`
- Implemented `setPreferredSourceAlias(String alias)`

### Esm2PsmZeta.java Configuration
```java
ctx.setUseStructuredIds(true);
ctx.registerResource("esm", esmModel.getResourceSet());
ctx.setPreferredSourceAlias("esm");
ctx.setIncludeElementNameInStructuredIds(false);
```

### Rule Files Updated
All `setElementId()` calls removed from:
- TypeRules.java (12 rules)
- NamespaceRules.java (7 rules)
- MeasureRules.java (6 rules)
- DataRules.java (12 rules)
- ServiceRules.java (41 rules)
- ActorRules.java (6 rules)
- ExpressionTypeRules.java (helper methods)

### Helper Methods Updated
- `createForNamespaceElement()` - now uses `ctx.createTarget()`
- `createForNamedElement()` - now uses `ctx.createTarget()`

### Test Results
All 101 tests pass with the new automatic ID generation.

---

## Zeta Framework Issues (Must Be Fixed First)

### Issue 1: Element Name Prefix in Structured IDs

**Current behavior with `ctx.createTarget()`:**
```
xml/(source/_MaJNYeiFEfCKeN0VGO_Tbg)/XMLType
^^^
element name prefix - NOT WANTED
```

**Expected (ETL-compatible):**
```
(esm/_MaJNYeiFEfCKeN0VGO_Tbg)/XMLType
```

**Root Cause**: The framework's `generateStructuredId()` method includes `getContainerName()` which returns the source element's `name` attribute value.

**Required Fix**: Add configuration option to exclude container name from structured IDs:
```java
// Proposed API
ctx.setIncludeContainerNameInStructuredIds(false);  // default: true for backwards compatibility
```

### Issue 2: Source Alias Configuration

**Current behavior:**
```
xml/(source/_MaJNYeiFEfCKeN0VGO_Tbg)/XMLType
    ^^^^^^
    hardcoded "source" - SHOULD BE "esm"
```

**Expected:**
```
(esm/_MaJNYeiFEfCKeN0VGO_Tbg)/XMLType
 ^^^
 configured alias
```

**Required Fix**: Implement source alias configuration methods:
```java
// Proposed API (documented in tasks.md but NOT IMPLEMENTED in framework)
ctx.registerResource("esm", esmModel.getResourceSet());
ctx.setPreferredSourceAlias("esm");
```

**Note**: These methods are referenced in documentation but do NOT exist in the current Zeta framework version `1.0.0.20260102_171606_8417bc25`.

---

## Test Evidence

**Test file**: `EsmType2PsmTypeTest#testCreateXMLType`

**Modified rule** (TypeRules.java):
```java
@TransformRule(name = SUFFIX_XML_TYPE)  // "XMLType"
public TransformFunction<XMLType, hu.blackbelt.judo.meta.psm.type.XMLType> createXMLType() {
    return (source, ctx) -> {
        // Using createTarget() instead of create() + setElementId()
        hu.blackbelt.judo.meta.psm.type.XMLType target = ctx.createTarget(...);
        // NO setElementId() call
        return target;
    };
}
```

**Generated output** (`CreateXMLType-zeta-psm.model`):
```xml
<elements xsi:type="type:XMLType"
          xmi:id="xml/(source/_MaJNYeiFEfCKeN0VGO_Tbg)/XMLType"
          name="xml"/>
```

**Expected output:**
```xml
<elements xsi:type="type:XMLType"
          xmi:id="(esm/_MaJNYeiFEfCKeN0VGO_Tbg)/XMLType"
          name="xml"/>
```

---

## Action Items for Zeta Framework

| Priority | Issue | Required API | Status |
|----------|-------|--------------|--------|
| P1 | Remove element name prefix | `setIncludeContainerNameInStructuredIds(false)` | NOT IMPLEMENTED |
| P2 | Configure source alias | `registerResource()` + `setPreferredSourceAlias()` | NOT IMPLEMENTED |

### Zeta Framework Changes Needed

1. **TransformationContext.java**:
   - Add `setIncludeContainerNameInStructuredIds(boolean)` method
   - Add `registerResource(String alias, ResourceSet resourceSet)` method
   - Add `setPreferredSourceAlias(String alias)` method

2. **generateStructuredId() method**:
   - Check `includeContainerNameInStructuredIds` flag before adding container name
   - Use `preferredSourceAlias` instead of hardcoded "source"

---

## Workaround (Current State)

Until Zeta framework is fixed, `setElementId()` calls are REQUIRED for ETL compatibility:

```java
// Current pattern - KEEP until Zeta is fixed
T target = ctx.create(TargetType.class);
// ... set properties ...
setElementId(target, source, SUFFIX_RULE_NAME, ctx);
return target;
```

---

## Completed Work (Rule Name Standardization)

Rule names have been updated from `CREATE_*` to `SUFFIX_*` constants:

| File | Status |
|------|--------|
| TypeRules.java | ✅ Renamed to SUFFIX_* |
| NamespaceRules.java | ✅ Renamed to SUFFIX_* |
| DataRules.java | ✅ Renamed to SUFFIX_* |
| MeasureRules.java | ✅ Renamed to SUFFIX_* |
| Extension methods | ✅ Updated references |

**Note**: `setElementId()` calls were RESTORED because Zeta auto-ID doesn't produce correct format.

---

## Edge Cases: When Structured IDs Fall Back to `_seqN`

Structured IDs only work when ALL conditions are met. Otherwise, the framework falls back to `_seqN` format.

### Fallback Conditions

| Edge Case | Cause | Result ID Format |
|-----------|-------|------------------|
| No `currentSource` | Called outside rule | `_seqN` |
| No `currentExecutingRule` | Called outside rule | Partial structured or `_seqN` |
| Source not in Resource | Detached element | `_<hashcode>` in path |
| No XMI ID on source | Path-based URI fragment | `_<hashcode>` in path |
| Both source & rule null | Completely no context | `_seqN` |

### Code References

1. **No Source Element Context** (`TransformationContext.java:826`):
   ```java
   EObject source = currentSource.get();  // null outside rule execution
   ```

2. **No Rule Name Context**:
   ```java
   TransformRuleDescriptor rule = currentExecutingRule.get();
   String ruleName = rule != null ? rule.getName() : null;
   ```

3. **Both Empty Fallback** (`generateStructuredId():2347-2349`):
   ```java
   if (id.length() == 0) {
       return "_seq" + idSequence.getAndIncrement();
   }
   ```

4. **Source Element Not in Resource** (`getSourceElementId():2246-2248`):
   ```java
   Resource resource = source.eResource();
   if (resource != null) {
       String id = resource.getURIFragment(source);
       ...
   }
   ```

5. **Path-Based URI Fragment** (`getSourceElementId():2249`):
   ```java
   if (id != null && !id.startsWith("/")) {
       return id;
   }
   // Falls back to _ + identity hash code
   ```

### How to Ensure Structured IDs

1. **Set XMI IDs on source elements**:
   ```java
   ((XMIResource) sourceResource).setID(element, "_myId123");
   ```

2. **Only call `createTarget()` within transformation rules** - not in static helpers before executor runs

3. **Use `setPreferredSourceAlias()`** if source elements come from multiple ResourceSets

### Implications for esm2psm

The current `setElementId()` calls may be necessary in cases where:
- Elements are created in helper methods outside rule context
- Source elements might not have XMI IDs
- The transformation uses extension methods that create targets

---

## Why esm2ui Doesn't Need setElementId() But esm2psm Does

### Key Difference: Transformation Traces

**esm2psm** has `Esm2PsmTransformationTrace`:
- Stores source→target mapping using XMI IDs as URI fragments
- Persisted to disk and loaded later by downstream transformations
- Used by `psm2asm`, `psm2measure` to resolve cross-model references
- XMI IDs MUST be stable and predictable between ETL and ZETA runs

**esm2ui** has NO TransformationTrace:
- UI model is "terminal" - no further model transformations consume it
- No need to persist source→target mapping
- XMI IDs don't need to match between ETL and ZETA runs

### Transformation Pipeline

```
ESM → PSM → ASM → RDBMS → Liquibase (traces required at each step)
      ↘ Measure

ESM → UI (terminal, no traces)
```

### Technical Evidence

From `TransformationTraceLoader.java:309`:
```java
cache.put(EcoreUtil.getURI(eObject).fragment(), eObject);
```

The trace resolution uses `EcoreUtil.getURI(eObject).fragment()` (which is the XMI ID) as the lookup key. If XMI IDs differ between:
1. ETL run that generated the trace
2. ZETA run that generated the model

Then trace resolution FAILS because the keys don't match.

### Summary

| Transformation | Has TransformationTrace | setElementId() Required | Reason |
|----------------|------------------------|-------------------------|--------|
| esm2psm | YES | YES | Traces use XMI IDs for cross-model references |
| esm2ui | NO | NO | UI model is terminal, no downstream consumers |

---

## Completed Work (Bug Fixes)

### Fixed: @Extends with @Primary Rules

**Issue**: When a `@Primary` rule uses `@Extends` to reference another `@Primary` rule, the framework invokes the parent without guard checking, causing duplicate elements.

**Fixed Rules**:
- [x] `CreateDurationUnit` - Changed from `@Extends(CREATE_UNIT)` to `@Extends(CREATE_NAMED_ELEMENT)`
- [x] `CreateMeasuredType` - Changed from `@Extends(CREATE_NUMERIC_TYPE)` to `@Extends(CREATE_NAMESPACE_ELEMENT)`
- [x] `createModel()` - Updated to use `createForNamedElement()` helper
- [x] `createPackage()` - Updated to use `createForNamedElement()` helper

**Documentation**: Created `docs/zeta-extends-primary-rules.md`

---

## Original Tasks (NOT RECOMMENDED)

The following tasks should NOT be performed because they would break ETL compatibility:

### Phase 1-8: Remove setElementId() calls
- **Status**: NOT RECOMMENDED
- **Reason**: Would produce different XMI IDs than ETL

### Phase 9: Helper Cleanup
- [ ] ~~Deprecate `setElementId()`~~ - KEEP (required for ETL compatibility)
- [ ] ~~Deprecate `setXmiId()`~~ - KEEP (required for ETL compatibility)
- [ ] Review if `createAndRegister()` is still used
- [ ] Review if `createForNamespaceElement()` is still used (YES - used by helper pattern)
- [ ] Review if `createForNamedElement()` is still used (YES - used by helper pattern)

---

## Notes

### Framework Guarantees (Corrected)

- `ctx.createTarget()` auto-generates XMI IDs via `applyXmiIds()` phase, BUT in containment-path format
- `@Lazy` rules are idempotent - framework handles thread-safety (CORRECT)
- Manual `setElementId()` is REQUIRED for ETL-compatible ID format

### CRITICAL Rules (Updated)

1. **Keep `setElementId()` calls** - Required for ETL compatibility
2. **Preserve `equivalent()` calls** - If ETL used `equivalent()`, Zeta MUST use `ctx.equivalent()`
3. **Never use `@Extends` with `@Primary` rules** - Use `@Abstract` rules instead

### Test Commands

```bash
# Verify all tests pass
mvn test -pl judo-tatami-esm2psm

# Compare ETL vs Zeta with ID checking
mvn test -pl judo-tatami-esm2psm -Dtest=RackInspectEsm2PsmComparisonTest -Djudo.test.comparison.xmiIds=true
```
