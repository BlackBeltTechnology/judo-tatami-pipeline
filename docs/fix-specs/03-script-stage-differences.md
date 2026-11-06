# Fix Spec: Script Stage Differences

## Problem

The Script model comparison shows 12 differences between ETL and Zeta pipelines. These are a mix of element ordering mismatches and object identity differences.

### Observed Differences

```
[1].script: Script@1697198592 vs Script@2033716851
[3].script: Script@224181952 vs Script@2044960508
[5].script: Script@1518826789 vs Script@2041092744
[6].thisInstance.typeName.name: OnlineOrder vs OnlineInternationalOrder
[7].script: Script@1691587813 vs Script@1222222935
[7].typeName.name: OnlineOrder vs OnlineInternationalOrder
[8].thisInstance.typeName.name: OnlineInternationalOrder vs OnlineOrder
[9].script: Script@1700395761 vs Script@102927588
[9].typeName.name: OnlineInternationalOrder vs OnlineOrder
[11].script: Script@368257194 vs Script@740019068
```

### Impact

- 12 comparison differences
- Mix of ordering issues and object reference mismatches
- Cannot validate Script model equivalence

## Root Cause

### Primary: Zeta Script transformation not implemented

Both `Asm2ScriptWork` and `Script2OperationWork` fall back to ETL:

```
WARN  Asm2ScriptWork - Zeta transformation not yet implemented, falling back to ETL:
    Zeta ASM to Script transformation not yet implemented.
WARN  Script2OperationWork - Zeta transformation not yet implemented, falling back to ETL:
    Zeta Script to Operation transformation not yet implemented.
```

Both pipelines use the same ETL code for Script, but they operate on **different ASM model instances** (ETL-produced vs Zeta-produced). Since ASM elements are structurally equivalent but have different internal ordering and different Java object references, the Script ETL transformation produces:

1. **Object identity differences** (`Script@xxx vs Script@yyy`): The `script` references point to different Java objects (different ASM model instances)
2. **Ordering differences** (`OnlineOrder vs OnlineInternationalOrder`): ASM element iteration order differs between the two model instances

### Secondary: ModelComparator compares object references

The comparator reports `Script@xxx vs Script@yyy` as differences because it compares object references instead of structural equality for `script` fields.

## Affected Modules

| Module | Repository | Role |
|--------|-----------|------|
| `judo-tatami-asm2script` | `judo-tatami` | ASM to Script transformation (ETL only) |
| `judo-tatami-script2operation` | `judo-tatami` | Script to Operation (ETL only) |

### Key Files

| File | Path |
|------|------|
| `Asm2ScriptWork.java` | `judo-tatami/judo-tatami-asm2script/src/main/java/.../Asm2ScriptWork.java` |
| `Script2OperationWork.java` | `judo-tatami/judo-tatami-script2operation/src/main/java/.../Script2OperationWork.java` |

## Fix Options

### Option A: Fix ModelComparator for Script model (Quick win)

Update `ModelComparator` to:
1. Compare Script elements by structural identity (operation name, type name) not object reference
2. Use order-independent matching for Script model elements

**Pros:** Quick fix, addresses comparison false positives
**Cons:** Doesn't fix the root cause (no Zeta Script transformation)

### Option B: Implement Zeta Script transformation (Long-term)

Implement native Zeta transformations for `Asm2Script` and `Script2Operation` to eliminate the ETL fallback.

**Pros:** Fixes root cause; performance improvement; consistency
**Cons:** Significant effort; requires understanding Script metamodel

### Option C: Normalize ASM model before Script ETL execution (Medium-term)

When running in Zeta mode, sort the ASM model elements before passing to the ETL-based Script transformation. This ensures both pipelines see the same iteration order.

**Pros:** Eliminates ordering differences without implementing Zeta Script
**Cons:** Performance cost of sorting; may have side effects

## Recommended Approach

**Option A** as immediate fix to eliminate false positives in comparison reports.
**Option B** as the long-term goal, to be planned separately.

## Verification

```bash
./mvnw test -pl judo-pipeline-testing \
    -Dtest=FullPipelineComparisonTest \
    -Djudo.test.comparison.mode=SKELETON
```

## Expected Result After Fix

| Stage | Before | After (Option A) | After (Option B) |
|-------|--------|-------------------|-------------------|
| Script | 12 diffs | 0 diffs (comparator fix) | 0 diffs (native Zeta) |
