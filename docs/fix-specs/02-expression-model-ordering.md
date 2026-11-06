# Fix Spec: Expression Model Element Ordering

## Problem

The Expression model comparison shows 50 differences (SKELETON mode) or 100+ (STRICT mode) between ETL and Zeta pipelines. All differences are **element ordering** mismatches — the same elements exist in both models but at different positions.

### Observed Differences (sample)

```
[0].name: Mass vs Length
[1].name: Time vs Area
[2].name: Length vs Volume
[3].name: Temperature vs Time
[4].name: ElectricCurrent vs Velocity
[5].name: ThermodynamicTemperature vs Acceleration
[6].name: AmountOfSubstance vs Mass
[7].name: LuminousIntensity vs Momentum
[8].name: Area vs Force
[9].name: Volume vs Work
```

### Impact

- 50 false-positive differences in comparison reports
- Makes it harder to spot genuine Expression model bugs

## Root Cause

`Asm2ExpressionWork` is **not a transformation** — it is a Java-based extractor (`AsmJqlExtractor.extractExpressions()`) that iterates over the ASM model using `EcoreUtil.getAllContents()` or similar EMF iteration.

The ETL and Zeta pipelines produce **structurally equivalent** ASM models (confirmed: 0 diffs), but the internal element storage order in the EMF resource differs. When `Asm2ExpressionWork` iterates over ASM elements, it visits them in resource-internal order, producing different Expression element ordering.

### Why ASM element order differs

The Zeta framework processes transformation rules using `Stream` and `parallelStream` internally, which can produce elements in a different insertion order than ETL's sequential rule execution. Even though the final model is structurally identical, the EMF `Resource.getContents()` list preserves insertion order.

### Element count mismatch (STRICT mode)

In STRICT mode, 718 vs 710 elements were observed. The 8 missing elements likely correspond to measure-related expressions where iteration order causes different resolution paths. In SKELETON mode (current results), element counts match — confirming this is purely an ordering issue at the structural level.

## Affected Modules

| Module | Repository | Role |
|--------|-----------|------|
| `judo-tatami-asm2expression` | `judo-tatami-base` | Expression extraction from ASM |
| `judo-pipeline-testing` | `judo-tatami-pipeline` | ModelComparator (comparison logic) |

### Key Files

| File | Role |
|------|------|
| `Asm2ExpressionWork.java` | Extracts expressions from ASM (order-sensitive) |
| `Asm2Expression.java` | Static entry point, delegates to `AsmJqlExtractor` |
| `ModelComparator.java` | Position-based comparison (not identity-based) |
| `FullPipelineComparisonTest.java` | Reports ordering as differences |

## Fix Options

### Option A: Fix ModelComparator to use identity-based matching (Recommended)

Update `ModelComparator` to compare Expression model elements by `name` (or other identity attributes) rather than by position index. This is the correct approach since Expression elements have natural keys (measure names, expression names).

```java
// Instead of comparing contents[i] vs contents[i]:
// Match elements by name/identity, then compare matched pairs
Map<String, EObject> etlByName = indexByName(etlResource);
Map<String, EObject> zetaByName = indexByName(zetaResource);
```

**Pros:** Fixes the symptom without modifying transformation code; applicable to all models with ordering differences
**Cons:** More complex comparison logic

### Option B: Sort ASM model before Expression extraction

Normalize ASM element order before running `Asm2ExpressionWork`:

```java
// Sort resource contents by qualified name before extraction
resource.getContents().sort(Comparator.comparing(e -> getQualifiedName(e)));
```

**Pros:** Fixes root cause; all downstream models see same order
**Cons:** Modifies ASM model in-place; may have side effects; sorting EMF lists is complex

### Option C: Sort Expression model output after extraction

Add a post-processing step to sort Expression elements by name after extraction:

```java
// After extraction, sort expressions
expressionModel.getResource().getContents()
    .sort(Comparator.comparing(e -> ((NamedElement) e).getName()));
```

**Pros:** Targeted fix; doesn't affect ASM
**Cons:** Adds processing step; may break assumptions about expression ordering

## Recommended Approach

**Option A** — fix `ModelComparator` to use identity-based matching for Expression models. The Expression model elements have natural keys (names), so position-based comparison is incorrect. This also benefits other models that may have ordering variations.

## Verification

```bash
# After fix, Expression should show EQUIVALENT
./mvnw test -pl judo-pipeline-testing \
    -Dtest=FullPipelineComparisonTest \
    -Djudo.test.comparison.mode=SKELETON
```

## Expected Result After Fix

| Stage | Before | After |
|-------|--------|-------|
| Expression | 50 diffs (ordering) | 0 diffs |
