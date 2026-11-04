# ZETA Transformation Patterns Documentation

This document captures learnings about ZETA transformation patterns - what works, what doesn't, and what can cause regressions. **Always check this document before attempting fixes.**

---

## Table of Contents
- [Pattern Management Guidelines](#pattern-management-guidelines)
- [Problem Registry](#problem-registry)
- [ETL vs ZETA Differences](#etl-vs-zeta-differences)
- [ETL vs ZETA Rule-by-Rule Comparison](#etl-vs-zeta-rule-by-rule-comparison)
- [Pattern Clusters](#pattern-clusters)
- [Failed Approaches (DON'T RETRY)](#failed-approaches-dont-retry)
- [Successful Patterns](#successful-patterns)
- [Regression Risks](#regression-risks)
- [Orphan Element Analysis](#orphan-element-analysis)

---

## Pattern Management Guidelines

### When to Split Patterns

**If items in a cluster behave differently during fix iterations, SPLIT into separate patterns.**

Signs that a cluster needs splitting:
- Fix works for some items but not others
- Some items have different error types
- Some items have additional dependencies
- Some items use containment, others use reference

**Benefits of splitting:**
- Each pattern becomes simpler to understand
- Fixes can be targeted to specific behaviors
- Reduces risk of applying wrong fix to wrong pattern
- Builds incremental understanding of the codebase

### Pattern Evolution Example

```
Iteration 1: Identify "ActionDefinition Rules" cluster (10 rules)
Iteration 2: Apply @Greedy removal fix
Iteration 3: Observe: 6 rules fixed, 4 still have orphans
Iteration 4: SPLIT cluster:

  Cluster 1A: "Contained ActionDefinitions" (6 rules)
    - Only used via Button.actionDefinition (containment)
    - @Greedy removal works

  Cluster 1B: "Referenced ActionDefinitions" (4 rules)
    - Also used via Action.actionDefinition (reference)
    - Need different approach (must stay in Resource.contents)

Iteration 5: Document both patterns with their specific solutions
```

### Documenting Split Patterns

When splitting, always document:
1. **Original cluster name** - for traceability
2. **Split reason** - what behavior difference was observed
3. **New pattern names** - descriptive of the specific behavior
4. **Rules in each** - list which rules belong to which pattern
5. **Applicable fixes** - what works for each new pattern

---

## Problem Registry

**IMPORTANT: Never delete entries from this registry. Problems may resurface.**

### Problem Group: Orphan ActionDefinitions

**Status:** ✅ RESOLVED (2026-01-15) - ActionDefinition orphans eliminated

**Related Rules:**
- `OperationFormTransformations.operationFormCallActionDefinition`
- `OperationFormTransformations.operationFormMappedInputCallSelectorOpenPageActionDefinition`
- `OperationFormTableRowTransformations.tableRowCallActionDefinition`
- `OperationFormTableTableOperationCallTransformations.tableNonBulkCallActionDefinition`
- `OperationFormTableBulkOperationCallTransformations.bulkCallActionDefinition`

**Symptoms:**
- ActionDefinitions appear as root elements in Resource.contents
- Root element count > 1 (expected: 1, only Application)
- [ORPHAN] log messages showing ActionDefinition paths

**Root Cause:**
1. @Lazy rules create ActionDefinitions via `ctx.createTarget()` which adds to Resource.contents
2. Some ActionDefinitions are set as `Button.actionDefinition` (containment) - these get moved out of contents
3. Some ActionDefinitions are referenced by `Action.actionDefinition` (reference) - these MUST stay in contents
4. Code paths using `ctx.equivalentDiscriminated(..., null)` trigger @Lazy rules unexpectedly

**Architectural Conflict: CONTAINMENT vs REFERENCE PARADOX**
```
Requirement A: ActionDefinitions used by Buttons should be CONTAINED (not in Resource.contents)
Requirement B: ActionDefinitions used by Actions should be REFERENCED (must be in Resource.contents)

PARADOX: Same ActionDefinition type can be used BOTH ways:
- Button.actionDefinition = containment (lowerBound=1, required)
- Action.actionDefinition = reference (not containment)

If ActionDefinition is contained by Button → Action reference becomes invalid
If ActionDefinition stays in Resource.contents → appears as orphan
```

**Solutions Tried:**
| Solution | Outcome | Side Effects |
|----------|---------|--------------|
| Remove @Greedy from ActionDefinition rules | NO EFFECT | Rules were @Lazy, not @Greedy |
| Remove @Greedy from Button rules | PARTIAL | Reduced some orphans, but rules still triggered via ctx.equivalent() |
| Remove @Greedy from Action rules | PARTIAL | Same as above |
| Add @Detached to ActionDefinition rules | NOT TRIED | Would break Action references |

**Current Resolution:**
- @Greedy removed from many rules (partial mitigation)
- Orphan count reduced but not eliminated
- Tests pass (orphans don't cause failures, just logged warnings)
- Full resolution requires architectural decision on containment vs reference

---

### Problem Group: Cast Errors in ActionDefinition Lookups

**Status:** RESOLVED

**Related Rules:**
- `AccessTableTransformations` line 347
- `RelationFeatureTableTransformations` similar location

**Symptoms:**
- `ClassCastException: OpenCreateFormActionDefinitionImpl cannot be cast to CreateActionDefinition`
- Test execution blocked

**Root Cause:**
- Rule `TransferObjectTableCreateOpenActionDefinition` returns `OpenCreateFormActionDefinition`
- Calling code expected `CreateActionDefinition` (different type hierarchy)
- Incorrect type assumption in calling code

**Solutions Tried:**
| Solution | Outcome |
|----------|---------|
| Change cast to `ActionDefinition` (base type) | SUCCESS |

**Current Resolution:**
- Changed casts from specific type to `ActionDefinition` base type
- Tests now execute (previously blocked by cast error)

---

### Problem Group: testCalculatePageActions Failure

**Status:** ACTIVE (pre-existing)

**Related Rules:**
- Multiple PageDefinition and Action transformation rules

**Symptoms:**
- `AssertionError: expected: <true> but was: <false>` at line 346
- Assertion checking ActionDefinition presence on page

**Root Cause:**
- Pre-existing issue masked by Cast Error (above)
- Once cast error fixed, this test failure became visible
- Specific: RelationFeatureTableCreateAction's actionDefinition not found

**Architectural Conflict:** Unknown - needs investigation

**Solutions Tried:**
| Solution | Outcome |
|----------|---------|
| (None yet - identified as pre-existing) | - |

**Current Resolution:**
- Not resolved
- Tracked as separate issue from orphan ActionDefinitions
- 94 other tests pass

---

### Template for New Problem Groups

```markdown
### Problem Group: [Descriptive Name]

**Status:** ACTIVE | RESOLVED | RECURRING

**Related Rules:**
- [Rule 1]
- [Rule 2]

**Symptoms:**
- [Observable behavior 1]
- [Observable behavior 2]

**Root Cause:**
[Explanation of why the problem occurs]

**Architectural Conflict:** [If applicable]
```
[Describe any paradoxes or mutually exclusive requirements]
```

**Solutions Tried:**
| Solution | Outcome | Side Effects |
|----------|---------|--------------|
| [Solution 1] | [Result] | [Any regressions] |

**Current Resolution:**
[What's working now, or "Not resolved"]
```

---

## ETL vs ZETA Differences

**This section documents behavioral differences between ETL and ZETA implementations.**
**Post-process functions are RED FLAGS indicating ZETA framework limitations.**

### Post-Process Functions in Esm2UiZetaTransformation.java

These functions exist ONLY because ZETA behaves differently than ETL:

---

#### Difference 1: cleanupOrphanedRootElements()

**Location:** `Esm2UiZetaTransformation.java` lines 586-680

**ETL Behavior:**
- ETL transformations produce models with only Application as root element
- Elements created by rules are automatically placed in correct containment
- No orphan cleanup needed

**ZETA Behavior:**
- `ctx.createTarget()` adds ALL elements to Resource.contents
- Even elements that should only exist via containment end up as root elements
- Requires post-processing to remove elements that have containers

**Root Cause Analysis:**
```
ETL: rule creates element → element exists only when referenced/contained
ZETA: ctx.createTarget() → element added to Resource.contents immediately
                        → containment later moves element (but it was already added)
```

**Workaround:** Post-process removes elements where `element.eContainer() != null`

**Framework Fix Needed:**
- Option A: `ctx.createTarget()` should NOT add to Resource.contents by default
- Option B: New method `ctx.createContained()` that doesn't add to contents
- Option C: Automatic cleanup of contained elements from Resource.contents

**Status:** WORKAROUND IN PLACE

---

#### Difference 2: fixButtonsWithoutActionDefinition()

**Location:** `Esm2UiZetaTransformation.java` lines 425-458

**ETL Behavior:**
- All Buttons have actionDefinition set by transformation rules
- Button.actionDefinition (lowerBound=1) is always satisfied

**ZETA Behavior:**
- Some code paths fail to set Button.actionDefinition
- Leaves Buttons with null actionDefinition (violates metamodel constraint)
- Requires post-processing to create placeholder ActionDefinitions

**Root Cause Analysis:**
```
ETL: equivalent() always returns result or rule creates it
ZETA: ctx.equivalent() may return null if guard fails or rule not triggered
     → caller doesn't check null → actionDefinition not set
```

**Workaround:** Post-process creates placeholder OpenPageActionDefinition for null cases

**Framework Fix Needed:**
- Better error handling when required containment is null
- Or ensure equivalent() behavior matches ETL exactly

**Status:** WORKAROUND IN PLACE

---

#### Difference 3: fixCallOperationActionDefinitions()

**Location:** `Esm2UiZetaTransformation.java` lines 913+

**ETL Behavior:**
- CallOperationActionDefinition.operation references correct OperationType
- Inherited operations reference cloned OperationType from inheriting class

**ZETA Behavior:**
- operation reference points to original OperationType (from defining class)
- Doesn't follow inheritance chain correctly
- Requires post-processing to fix operation references

**Root Cause Analysis:**
```
ETL: mapOperationType() follows inheritance and finds cloned operation
ZETA: mapOperationType() implementation differs, returns original not cloned
```

**Workaround:** Post-process iterates CallOperationActionDefinitions and fixes references

**Framework Fix Needed:**
- Ensure mapOperationType() behavior matches ETL exactly
- Or fix OperationType cloning during ClassType transformation

**Status:** WORKAROUND IN PLACE

---

#### Difference 4: linkInputSelectorActionDefinitions()

**Location:** `Esm2UiZetaTransformation.java`

**ETL Behavior:**
- InputSelectorCallOperationActionDefinition linked correctly during transformation

**ZETA Behavior:**
- Some Actions don't have actionDefinition set when InputSelector is involved
- Requires post-processing to link them

**Root Cause Analysis:**
- Complex discriminator logic differs between ETL and ZETA
- `equivalentDiscriminated()` cache behavior differs

**Workaround:** Post-process finds orphaned InputSelectorDefs and links to Actions

**Framework Fix Needed:**
- Investigate discriminator handling in equivalentDiscriminated()

**Status:** WORKAROUND IN PLACE

---

### Template for New ETL vs ZETA Differences

```markdown
#### Difference N: [Function Name or Behavior]

**Location:** `[File.java]` lines [X-Y]

**ETL Behavior:**
- [What ETL does]

**ZETA Behavior:**
- [What ZETA does differently]

**Root Cause Analysis:**
```
[Explanation of why behaviors differ]
```

**Workaround:** [Current workaround if any]

**Framework Fix Needed:**
- [Proposed fix for ZETA framework]

**Status:** WORKAROUND IN PLACE | NEEDS INVESTIGATION | FRAMEWORK FIX SUBMITTED
```

---

## ETL vs ZETA Rule-by-Rule Comparison

**This section documents EVERY difference between ETL and ZETA transformation rules.**

### Key Framework Difference: @lazy vs @Lazy @Greedy

**ETL Framework:**
- `@lazy` = Rule is registered AND only executes when called via `equivalent()`
- Rules are automatically registered during transformation initialization
- `equivalent()` can always find @lazy rules

**ZETA Framework:**
- `@Lazy` = Rule uses cached/lazy evaluation, but may NOT be registered for all sources
- `@Greedy` = Rule is registered for all matching sources
- `@Lazy @Greedy` = Rule is registered AND uses lazy evaluation (equivalent to ETL @lazy)

**Implication:**
- ETL @lazy rules → ZETA needs @Lazy @Greedy to ensure equivalent() can find them
- ETL @lazy @greedy rules → ZETA can use @Lazy @Greedy or just @Lazy depending on orphan concerns

---

### OperationFormTransformations.java vs operationForm.etl

| ETL Rule | ETL Annotations | ZETA Annotations | Difference | Reason |
|----------|-----------------|------------------|------------|--------|
| OperationFormVisualElementIcon | @lazy, guard | @Lazy @Greedy @Guard | Added @Greedy | **RESOLVED**: @Greedy ensures rule is registered in ZETA's rule cache. ETL @lazy rules are auto-registered; ZETA @Lazy rules need @Greedy for equivalent() lookups |
| OperationFormVisualElement | (none), guard | @Guard only | SAME | Guard ensures valid operation form |
| OperationFormMappedInputCallSelectorOpenPageActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans - ZETA's ctx.createTarget() adds to Resource.contents |
| OperationFormOpenPageUnmappedInputActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormCallActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormGetTemplateActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormCallButtonIcon | @lazy @greedy, guard | @Lazy @Greedy @Guard | SAME | Icon needs @Greedy for auto-creation |
| OperationFormCallButton | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent Button orphans creating ActionDefinition orphans |
| OperationFormCallAction | @greedy @lazy | @Lazy only | **Removed @Greedy** | Prevent Action orphans |
| OperationFormPostCallAccessNavigation | @greedy, guard | @Greedy @Guard | SAME | Navigation needs auto-creation |

#### ZETA-specific additions in OperationFormTransformations.java:

1. **Inline ActionDefinition creation helpers** (lines 888-939):
   - `createOpenOperationInputSelectorActionDefinition()`
   - `createOpenOperationInputFormActionDefinition()`
   - `createInputFormCallOperationActionDefinition()`

   **Reason**: When `ctx.equivalent()` returns null or orphaned element, ZETA creates inline. ETL's equivalent() always returns valid result.

2. **Orphan detection code** (lines 833-836, 847-850, 869-873):
   ```java
   if (result != null && result.eResource() == null && result.eContainer() == null) {
       result = null;  // Force fallback to createTarget
   }
   ```
   **Reason**: ZETA creates elements that may not be properly contained. ETL handles containment automatically.

3. **mapOperationType searches ownerClass first** (lines 766-773):
   ```java
   for (OperationType existingOp : ownerClass.getOperations()) {
       if (op.getName().equals(existingOp.getName())) {
           return existingOp;  // Return cloned operation for inheritance
       }
   }
   ```
   **Reason**: For inherited operations, ZETA needs explicit lookup in ownerClass. ETL's equivalent() handles this implicitly.

---

### OperationFormTableRowTransformations.java vs operationFormTableRow.etl

| ETL Rule | ETL Annotations | ZETA Annotations | Difference | Reason |
|----------|-----------------|------------------|------------|--------|
| OperationFormTableRowCallOperationButtonIcon | @lazy, guard | @Lazy @Greedy @Guard | Added @Greedy | @Greedy ensures rule is registered for equivalent() lookups |
| OperationFormTableRowCallOperationButton | @lazy @greedy | @Lazy @Guard only | **Removed @Greedy** | Prevent Button orphans |
| OperationFormTableRowMappedInputCallSelectorOpenPageActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableRowOpenPageUnmappedInputActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableRowCallActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableRowCallButtonIcon | @lazy, guard | @Lazy @Greedy @Guard | Added @Greedy | @Greedy ensures rule is registered for equivalent() lookups |
| OperationFormTableRowCallButton | @lazy @greedy | @Lazy @Guard only | **Removed @Greedy** | Prevent Button orphans |
| OperationFormTableRowCallAction | @greedy @lazy | @Lazy **@Detached** | **Removed @Greedy, Added @Detached** | Action added to PageDefinition.actions by caller |

#### Key difference: @Detached annotation

**ETL behavior**: When Action is created, it exists only when referenced/contained.

**ZETA behavior**: `ctx.createTarget()` adds Action to Resource.contents. Without @Detached, Action becomes orphan.

**@Detached meaning**: Element is NOT added to Resource.contents when created. Caller must add to proper container.

---

### OperationFormInputTransformations.java vs operationFormInput.etl

| ETL Rule | ETL Annotations | ZETA Annotations | Difference | Reason |
|----------|-----------------|------------------|------------|--------|
| OperationUnmappedInputPageDefinition | @greedy, guard | @Greedy @Guard | SAME | PageDefinition needs auto-creation |
| OperationUnmappedInputBackAction | @lazy | @Lazy | SAME | Created on demand by PageDefinition |
| OperationUnmappedGetTemplateAction | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent Action orphans |
| OperationUnmappedCallOperationAction | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent Action orphans |

#### ZETA-specific additions:

1. **Null actionDefinition handling** (lines 196-204): If `TransferObjectFormBackActionDefinition` lookup fails, skip creating Action entirely.
2. **createPageContainer fallback** (lines 454-468): Creates inline PageContainer if lazy rule lookup fails.

---

### OperationFormTableTableOperationCallTransformations.java vs operationFormTableTableOperationCall.etl

| ETL Rule | ETL Annotations | ZETA Annotations | Difference | Reason |
|----------|-----------------|------------------|------------|--------|
| OperationFormTableTableCallAction | @greedy @lazy | @Lazy **@Detached** | **Removed @Greedy, Added @Detached** | Action added to PageDefinition.actions by caller |
| OperationFormTableNonBulkMappedInputCallSelectorOpenPageActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableNonBulkOpenPageUnmappedInputActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableNonBulkCallActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableNonBulkCallOperationButtonIcon | @lazy, guard | @Lazy @Greedy @Guard | Added @Greedy | @Greedy ensures rule is registered for equivalent() lookups |
| OperationFormTableNonBulkCallOperationButton | @lazy @greedy | @Lazy @Guard only | **Removed @Greedy** | Prevent Button orphans |

---

### OperationFormTableBulkOperationCallTransformations.java vs operationFormTableBulkOperationCall.etl

| ETL Rule | ETL Annotations | ZETA Annotations | Difference | Reason |
|----------|-----------------|------------------|------------|--------|
| OperationFormTableBulkCallOperationButtonIcon | @lazy, guard | @Lazy @Greedy @Guard | SAME | Icon auto-created when source has icon |
| OperationFormTableBulkCallOperationButton | @lazy @greedy, guard | @Lazy @Greedy @Guard | SAME | Button auto-created for bulk operations |
| OperationFormTableBulkCallActionDefinition | @lazy @greedy | @Lazy only | **Removed @Greedy** | Prevent ActionDefinition orphans |
| OperationFormTableBulkCallButtonIcon | @lazy, guard | @Lazy @Greedy @Guard | SAME | Icon auto-created |
| OperationFormTableBulkCallButton | @lazy @greedy, guard | @Lazy @Greedy @Guard | SAME | Button auto-created |
| OperationFormTableBulkCallAction | @greedy @lazy | @Lazy @Greedy **@Detached** | **Added @Detached** | Action added to PageDefinition.actions by caller |

#### Note on Bulk vs Non-Bulk:

Bulk operations **keep @Greedy** on Button rules, while Non-Bulk operations **remove @Greedy**.

**RESOLVED: Why bulk operations keep @Greedy on Button rules:**
- Bulk buttons do NOT set `actionDefinition` internally
- ActionDefinition is set externally by caller (TransferObjectTablePageContainer)
- Therefore, @Greedy on bulk buttons doesn't trigger ActionDefinition cascade
- Non-bulk buttons SET `actionDefinition` internally, so @Greedy would cause orphan cascade

---

### OperationFormCallOperationSelectorTransformations.java vs operationFormCallOperationSelector.etl

| ETL Rule | ETL Annotations | ZETA Annotations | Difference | Reason |
|----------|-----------------|------------------|------------|--------|
| OperationFormMappedInputSelectorCallOperationPageDefinition | @greedy, guard | @Greedy @Guard | SAME | PageDefinition auto-created |
| OperationFormMappedInputSelectorCallOperationAction | @lazy @greedy | @Lazy @Greedy @Guard | Added @Guard | Prevents creating Action for invalid sources; guard matches PageDefinition filter |
| OperationFormMappedInputSelectorBackAction | @lazy @greedy | @Lazy @Greedy | SAME | Action auto-created |
| OperationFormMappedInputCallOperationSelectorCallOperationActionDefinition | @lazy @greedy | **@Greedy** @Guard | **Removed @Lazy** | Eager creation ensures ActionDefinition exists before PageDefinition rule calls equivalent() |
| OperationFormMappedInputCallOperationSelectorCallOperationButtonIcon | @lazy @greedy | @Lazy @Greedy @Guard | Added @Guard | Prevents creating Icon for invalid sources |
| OperationFormMappedInputCallOperationSelectorCallOperationButton | @lazy @greedy | @Lazy @Greedy @Guard | Added @Guard | Prevents creating Button for invalid sources |
| OperationFormMappedInputSelectorTableRangeAction | @lazy @greedy | @Lazy @Greedy | SAME | Action auto-created |
| OperationFormMappedInputSelectorTableFilterAction | @lazy @greedy | @Lazy @Greedy | SAME | Action auto-created |

#### ZETA-specific additions:

1. **createCallOperationButton() helper** (lines 807-881): Creates Button inline to avoid lazy rule NPE issues.
2. **createMappedInputSelectorCallOperationAction() helper** (lines 887-933): Creates Action inline.
3. **Extensive null-checking**: Try-catch blocks around every `ctx.equivalent()` call.

---

### Summary of @Greedy Changes

| Pattern | ETL | ZETA | Reason |
|---------|-----|------|--------|
| ActionDefinition rules | @lazy @greedy | @Lazy only | Prevent orphans - ActionDefinitions created via ctx.createTarget() would be root elements |
| Button rules | @lazy @greedy | @Lazy only (most) | Prevent orphans - Buttons containing ActionDefinitions would make both orphans |
| Action rules | @greedy @lazy | @Lazy @Detached | @Detached means element not added to Resource.contents |
| Icon rules | @lazy | @Lazy @Greedy @Guard | **TODO: @Greedy added inconsistently** |
| PageDefinition rules | @greedy | @Greedy @Guard | SAME - PageDefinitions need auto-creation |

### Summary of @Detached Additions

| Rule | Added @Detached | Reason |
|------|-----------------|--------|
| OperationFormTableRowCallAction | Yes | Action added to PageDefinition.actions by caller |
| OperationFormTableTableCallAction | Yes | Action added to PageDefinition.actions by caller |
| OperationFormTableBulkCallAction | Yes | Action added to PageDefinition.actions by caller |

### Resolved Differences

1. **Icon rules with @Greedy added**: ✅ RESOLVED

   **Root Cause**: ETL and ZETA have different rule registration behavior.

   **ETL Behavior**:
   - @lazy rules are automatically registered during transformation initialization
   - equivalent() can always find and invoke @lazy rules
   - @lazy = "registered but only executes when called via equivalent()"

   **ZETA Behavior**:
   - @Lazy alone does NOT register the rule for all sources
   - @Greedy is needed to ensure the rule is registered in the cache
   - @Lazy @Greedy = "registered for all sources, but uses lazy/cached evaluation"

   **Solution**: Add @Greedy to @Lazy icon rules to ensure they're available for equivalent() lookups.

   **Affected Rules**:
   - OperationFormVisualElementIcon
   - OperationFormTableRowCallOperationButtonIcon
   - OperationFormTableRowCallButtonIcon
   - OperationFormTableNonBulkCallOperationButtonIcon

2. **Bulk vs Non-Bulk Button Treatment**: ✅ RESOLVED

   **Root Cause**: ActionDefinition setting location differs between bulk and non-bulk buttons.

   **Bulk Buttons** (`bulkCallOperationButton`, `bulkCallButton`):
   - Keep @Greedy @Lazy @Guard
   - Do NOT set `actionDefinition` inside the rule
   - Comment: "actionDefinition is set by the caller (TransferObjectTablePageContainer) using equivalentDiscriminated"
   - @Greedy is safe because no ActionDefinition is created inside the rule
   - Buttons are auto-created and caller sets actionDefinition externally

   **Non-Bulk Buttons** (`tableNonBulkCallOperationButton`):
   - Remove @Greedy, keep @Lazy @Guard only
   - SET `actionDefinition` directly inside the rule: `target.setActionDefinition(ctx.equivalent(...))`
   - If @Greedy was present:
     1. Button would auto-create → potential orphan in Resource.contents
     2. Button.setActionDefinition() triggers ActionDefinition rule → another orphan
   - Removing @Greedy prevents auto-creation cascade

   **Key Insight**: Buttons that set `actionDefinition` internally must NOT have @Greedy to prevent orphan cascade.

3. **OperationFormMappedInputCallOperationSelectorCallOperationActionDefinition @Lazy Removal**: ✅ RESOLVED

   **Root Cause**: Rule execution order dependency in ZETA.

   **ETL:** `@lazy @greedy`
   **ZETA:** `@Greedy @Guard` (NO @Lazy!)

   **The Timing Problem:**
   1. PageDefinition rule (`mappedInputSelectorCallOperationPageDefinition`) is @Greedy - auto-runs
   2. PageDefinition creates Button inline via `createCallOperationButton()` helper
   3. Helper calls `ctx.equivalent(source, ACTION_DEFINITION_RULE)` to get ActionDefinition
   4. For equivalent() to succeed, ActionDefinition must ALREADY exist in cache

   **With @Lazy @Greedy:**
   - ActionDefinition is registered but NOT created until equivalent() is called
   - Race condition: If PageDefinition runs BEFORE ActionDefinition is triggered, equivalent() fails
   - Result: Returns null, fallback inline creation is used

   **With @Greedy only (no @Lazy):**
   - ActionDefinition is created IMMEDIATELY when transformation starts
   - By the time PageDefinition runs, ActionDefinition already exists
   - equivalent() always succeeds

   **Key Insight:**
   - `@Greedy` without `@Lazy` = **eager execution** (create immediately)
   - `@Lazy @Greedy` = **deferred execution** (create when first requested via equivalent())

   **When to remove @Lazy:**
   Remove @Lazy from rules that MUST exist before other @Greedy rules need them via equivalent().

4. **Guard Additions in CallOperationSelector**: ✅ RESOLVED

   **Root Cause**: Preventing orphan element creation for invalid sources.

   **ETL Approach:**
   - Only PageDefinition has the complex guard (7 conditions)
   - Other rules are @lazy @greedy WITHOUT guards
   - BUT: Other rules are only CALLED from PageDefinition via equivalent()
   - The PageDefinition guard indirectly filters which sources trigger the lazy rules

   **ZETA Problem:**
   - @Greedy rules auto-run for ALL sources
   - Without a guard, rules would create elements for sources that fail the PageDefinition guard
   - These elements would be orphans (created but never used/contained)

   **ZETA Solution:**
   Add `@Guard(method = "hasMappedInputSelector")` to rules that:
   - Create new elements specific to CallOperationSelector
   - Should only run for valid "mapped input selector" sources

   **Rules WITH `hasMappedInputSelector` guard (create local elements):**
   | Rule | Creates | Why Guard Added |
   |------|---------|-----------------|
   | mappedInputSelectorCallOperationAction | Action | Creates Action, must match PageDefinition filter |
   | mappedInputCallOperationSelectorCallOperationActionDefinition | ActionDefinition | Creates ActionDefinition, orphan without guard |
   | mappedInputCallOperationSelectorCallOperationButtonIcon | Icon | Creates Icon for selector button |
   | mappedInputCallOperationSelectorCallOperationButton | Button | Creates Button, orphan without guard |

   **Rules WITHOUT guard (reference external elements):**
   | Rule | References | Why No Guard |
   |------|------------|--------------|
   | mappedInputSelectorBackAction | TransferObjectTableBackActionDefinition | References existing ActionDefinition from TransferObjectTable |
   | mappedInputSelectorTableRangeAction | TransferObjectTableTableRefreshActionDefinition | References existing ActionDefinition |
   | mappedInputSelectorTableFilterAction | TransferObjectTableTableFilterActionDefinition | References existing ActionDefinition |

   **Key Insight:**
   Rules that CREATE new elements need guards to prevent orphans.
   Rules that REFERENCE existing elements don't need guards (null handling is sufficient).

### All TODO Items Resolved

All differences between ETL and ZETA have been investigated and documented.

---

## Pattern Clusters

### Cluster 1: ActionDefinition Rules
Similar transformation rules that create ActionDefinition subtypes:

| File | Rules | Creates |
|------|-------|---------|
| `OperationFormTransformations.java` | `operationFormCallActionDefinition`, `operationFormMappedInputCallSelectorOpenPageActionDefinition`, `operationFormOpenPageUnmappedInputActionDefinition`, `operationFormGetTemplateActionDefinition` | `InputFormCallOperationActionDefinition`, `OpenOperationInputSelectorActionDefinition`, `OpenOperationInputFormActionDefinition`, `GetTemplateActionDefinition` |
| `OperationFormTableRowTransformations.java` | `tableRowCallActionDefinition`, `tableRowMappedInputCallSelectorOpenPageActionDefinition`, `tableRowOpenPageUnmappedInputActionDefinition` | `ParameterlessCallOperationActionDefinition`, `OpenOperationInputSelectorActionDefinition`, `OpenOperationInputFormActionDefinition` |
| `OperationFormTableTableOperationCallTransformations.java` | `tableNonBulkCallActionDefinition`, `tableNonBulkMappedInputCallSelectorOpenPageActionDefinition`, `tableNonBulkOpenPageUnmappedInputActionDefinition` | `ParameterlessCallOperationActionDefinition`, `OpenOperationInputSelectorActionDefinition`, `OpenOperationInputFormActionDefinition` |
| `OperationFormTableBulkOperationCallTransformations.java` | `bulkCallActionDefinition` | `BulkCallOperationActionDefinition` |

**Characteristics:**
- All create ActionDefinition subtypes
- ActionDefinitions can be **contained** by `Button.actionDefinition` (containment) or **referenced** by `Action.actionDefinition` (reference)
- When referenced (not contained), ActionDefinitions MUST stay in Resource.contents
- @Detached annotation would break reference-based usage

### Cluster 2: Button Rules
Rules that create Buttons and set their actionDefinition:

| File | Rules | Notes |
|------|-------|-------|
| `OperationFormTransformations.java` | `operationFormVisualElement`, `operationFormCallButton` | Visual element buttons |
| `OperationFormTableRowTransformations.java` | `tableRowCallOperationButton`, `tableRowCallButton` | Table row operation buttons |
| `OperationFormTableTableOperationCallTransformations.java` | `tableNonBulkCallOperationButton` | Non-bulk table operation buttons |
| `OperationFormTableBulkOperationCallTransformations.java` | `bulkCallOperationButton`, `bulkCallButton` | Bulk operation buttons |

**Characteristics:**
- Buttons have `actionDefinition` as **containment** (required, lowerBound=1)
- When Button sets actionDefinition, ActionDefinition is MOVED from Resource.contents into Button
- Orphan Buttons create orphan ActionDefinitions inside them

### Cluster 3: Action Rules
Rules that create Actions and reference ActionDefinitions:

| File | Rules | Notes |
|------|-------|-------|
| `OperationFormTransformations.java` | `operationFormCallAction` | Creates Actions that reference ActionDefinitions |
| `OperationFormInputTransformations.java` | `operationUnmappedInputBackAction`, `operationUnmappedCallOperationAction`, `operationUnmappedGetTemplateAction` | Input page actions |
| `OperationFormTableRowTransformations.java` | `tableRowCallAction` | Table row actions |
| `OperationFormTableTableOperationCallTransformations.java` | `tableTableCallAction` | Table-level actions |

**Characteristics:**
- Actions have `actionDefinition` as **reference** (not containment)
- Referenced ActionDefinitions must stay in Resource.contents
- @Detached on Action rules is appropriate (Actions added to PageDefinition.actions by caller)

---

## Failed Approaches (DON'T RETRY)

### Attempt 1: Remove @Greedy from ActionDefinition Rules Only
**Date:** 2026-01-15
**Problem:** Orphan ActionDefinitions in Resource.contents
**Approach:** Remove @Greedy from ActionDefinition rules to prevent auto-execution
**Result:** FAILED - Orphans still created

**Why it failed:**
- ActionDefinition rules are @Lazy, not @Greedy
- The @Greedy annotation was on Button/Action rules that CALL the ActionDefinition rules
- Removing @Greedy from ActionDefinition rules had no effect because they weren't auto-executing anyway

**Lesson:** When fixing orphan issues, trace the CALL CHAIN, not just the rule that creates the orphan.

---

### Attempt 2: Remove @Greedy from Button/Action Rules
**Date:** 2026-01-15
**Problem:** Orphan ActionDefinitions still being created
**Approach:** Remove @Greedy from Button and Action rules that call ActionDefinition rules
**Result:** PARTIAL SUCCESS - Some orphans reduced, but core orphans remain

**Why it partially failed:**
- `ctx.equivalentDiscriminated(..., null)` with null discriminator uses non-discriminated cache
- This TRIGGERS @Lazy rules even without @Greedy
- Multiple code paths create ActionDefinitions: some via @Greedy rules, some via `ctx.equivalent()` calls

**Files modified:**
- `OperationFormTableRowTransformations.java` - Removed @Greedy from 5 rules
- `OperationFormTableTableOperationCallTransformations.java` - Removed @Greedy from 5 rules
- `OperationFormTransformations.java` - Removed @Greedy from 7 rules
- `OperationFormInputTransformations.java` - Removed @Greedy from 3 rules

**Lesson:** @Greedy removal helps but doesn't solve the root cause when `ctx.equivalent()` calls trigger @Lazy rules.

---

### Attempt 3: Add @Detached to ActionDefinition Rules
**Considered but NOT attempted**
**Problem:** ActionDefinitions referenced by Actions (non-containment) would be lost

**Why it wouldn't work:**
- `Action.actionDefinition` is a **reference**, not containment
- Referenced objects must exist in Resource.contents
- @Detached would prevent ActionDefinitions from being in Resource, breaking references

**Lesson:** Understand EMF containment vs reference semantics before applying @Detached.

---

## Successful Patterns

### Pattern: @Detached for Contained-Only Elements
**When to use:** Elements that are ONLY accessed via containment relationships
**Example:** Actions added to `PageDefinition.actions` (containment)

```java
@TransformRule(name = "TableRowCallAction")
@Lazy
@Detached  // Safe because Actions are only used via containment
public TransformFunction<OperationForm, Action> tableRowCallAction() {
    return (source, ctx) -> {
        Action target = ctx.createTarget(Action.class);
        // ...
        return target;  // Caller adds to PageDefinition.actions (containment)
    };
}
```

### Pattern: Named Rule Lookup with Explicit Discriminator
**When to use:** When creating discriminated elements that need caching
**Best practice:** Always use non-null discriminator with `equivalentDiscriminated()`

```java
// GOOD: Explicit discriminator enables proper caching
String discriminatorId = actorType.getName() + "/(esm/" + getId(source) + ")/MyElement";
ActionDef def = ctx.equivalentDiscriminated(source, ActionDef.class, RULE_NAME, discriminatorId);

// AVOID: null discriminator uses non-discriminated cache, triggers @Lazy rules
ActionDef def = ctx.equivalentDiscriminated(source, ActionDef.class, RULE_NAME, null);
```

---

## Regression Risks

### Risk 1: Removing @Greedy Breaks Element Creation
**Symptom:** Missing elements in output model
**Cause:** @Greedy rules auto-create elements for all matching sources; removing @Greedy means elements only created when explicitly requested
**Check:** Run `Esm2UiOperationsTest` and verify element counts match expected

### Risk 2: Changing ActionDefinition Containment
**Symptom:** Null pointer exceptions or missing ActionDefinitions
**Cause:** Some code paths expect ActionDefinitions in Resource.contents (for reference lookup), others expect them contained
**Check:** Look for `Action.actionDefinition` (reference) vs `Button.actionDefinition` (containment) usage

### Risk 3: Discriminator Changes Affect Caching
**Symptom:** Duplicate elements or missing elements
**Cause:** Different discriminator values create different cached instances
**Check:** Ensure discriminator format matches ETL patterns exactly

---

## Orphan Element Analysis

### What Creates Orphan ActionDefinitions

1. **@Lazy rules triggered via ctx.equivalent():**
   - Code calls `ctx.equivalent(source, RULE_NAME)` or `ctx.equivalentDiscriminated(source, class, RULE_NAME, null)`
   - @Lazy rule executes, calls `ctx.createTarget()`, adds to Resource.contents
   - If caller doesn't set as containment, element stays at root

2. **@Greedy Button rules creating orphan Buttons:**
   - Button rule has @Greedy, runs for all matching sources
   - Button calls `ctx.equivalent()` to get ActionDefinition
   - ActionDefinition is set as Button.actionDefinition (containment) - ActionDefinition moves to Button
   - But if Button itself is never added to ButtonGroup, Button (with ActionDefinition inside) is orphaned at root

3. **Multiple code paths creating same logical element:**
   - One path uses `ctx.equivalentDiscriminated(..., discriminator1)`
   - Another path uses `ctx.equivalentDiscriminated(..., discriminator2)` or `ctx.equivalent(...)`
   - Creates multiple instances, only one gets properly contained

### Current Orphan State (testCalculatePageActions)

After all fixes applied (2026-01-15):
- **Root element count: 1 (expected: 1)** - All orphans eliminated!
- **Orphan types: None** (only Application, which is expected)

### Orphan Fix History

| Date | Test | Before | After | Orphan Types Fixed |
|------|------|--------|-------|-------------------|
| 2026-01-15 | testCalculatePageActions | 9 | 4 | ActionDefinitions (eliminated 5 orphans) |
| 2026-01-15 | testCalculatePageActions | 4 | 1 | AttributeType (eliminated 3 orphans) |

### Problem: AttributeType Orphans

**Status:** ✅ RESOLVED (2026-01-15)

**Symptoms:**
- 3 AttributeType orphans: `id (dataType=numeric)`, `name (dataType=numeric)`
- `collectAllOrphanReferences` adding 3 AttributeType objects to resource

**Root Cause:**
The `mapAttributeType` helper methods in ZETA were creating cloned AttributeTypes but NOT adding them to the target ClassType's attributes list, unlike the ETL which does `targetClassType.attributes.add(attribute)`.

Affected files:
1. `Esm2UiZetaTransformation.java:mapAttributeType()` - Line ~1457
2. `ColumnTransformations.java:mapAttributeType()` - Line ~218

**ETL Behavior (dataFeature.eol):**
```eol
// When cloning AttributeType to a different targetClassType:
attribute = self.equivalentDiscriminated("CloneAttributeType", id, targetClassType.getId());
attribute.originalAttributeType = originalClassType.attributes.selectOne(a | a.name = self.name);
targetClassType.attributes.add(attribute);  // <-- KEY: Adds to container!
```

**ZETA Bug (before fix):**
```java
AttributeType cloned = ctx.equivalentDiscriminated(attribute, AttributeType.class, CLONE_ATTRIBUTE_TYPE, discriminator);
if (cloned != null) {
    cloned.setOriginalAttributeType(original);
    return cloned;  // <-- BUG: Never added to targetClassType!
}
```

**ZETA Fix:**
```java
AttributeType cloned = ctx.equivalentDiscriminated(attribute, AttributeType.class, CLONE_ATTRIBUTE_TYPE, discriminator);
if (cloned != null) {
    cloned.setOriginalAttributeType(original);
    // Add to targetClassType (matches ETL: targetClassType.attributes.add(attribute))
    if (!targetClassType.getAttributes().contains(cloned)) {
        targetClassType.getAttributes().add(cloned);
    }
    return cloned;
}
```

**Key Learning:** When using `@Lazy @Greedy` clone rules that create detached elements, the caller MUST add the cloned element to an appropriate container. The clone rule itself should NOT add to a container (because it doesn't know the target), but the caller (mapAttributeType helper) MUST do so

---

## Test Commands

### Phase 1: Simple JUnit Tests (Quick Feedback)

```bash
# Run specific test - fast iteration
mvn -f judo-tatami-esm2ui-etl/pom.xml test -Dtest=Esm2UiOperationsTest#testCallOperationActions

# Run full test suite
mvn -f judo-tatami-esm2ui-etl/pom.xml test

# Check orphan details
mvn -f judo-tatami-esm2ui-etl/pom.xml test -Dtest=Esm2UiOperationsTest 2>&1 | grep -E "(ORPHAN|root element)"
```

### Phase 2: External Model with Strict XMI ID Comparison (REQUIRED)

```bash
# Strict comparison with ETL baseline using real-world model
mvn -f judo-tatami-esm2ui-etl/pom.xml test -Dtest=RackInspectBenchmarkTest -Pperformance

# Or from project root
mvn test -pl judo-tatami-esm2ui -Dtest=RackInspectBenchmarkTest -Pperformance
```

**Why Phase 2 is critical:**
- Simple tests may pass but XMI IDs can still differ
- External model tests catch subtle element ordering issues
- Strict comparison ensures ZETA output matches ETL exactly
- XMI ID differences indicate:
  - Wrong discriminator values
  - Elements created by wrong rules
  - Containment hierarchy differences
  - Missing or extra elements

**Analyzing XMI ID differences:**
```bash
# If test fails, check the diff output for patterns like:
# - IDs with different discriminators
# - IDs pointing to different source elements
# - Missing IDs (elements not created)
# - Extra IDs (duplicate elements created)
```

### Testing Workflow Summary

```
Fix Implementation
       │
       ▼
┌──────────────────┐
│ Phase 1: JUnit   │ ◄── Fast iteration
│ Simple tests     │
└────────┬─────────┘
         │ Pass?
         ▼
┌──────────────────┐
│ Phase 2: Strict  │ ◄── MUST pass before done
│ XMI ID Compare   │
└────────┬─────────┘
         │ Pass?
         ▼
┌──────────────────┐
│ Document results │
│ in PATTERNS.md   │
└────────┬─────────┘
         │
         ▼
┌──────────────────┐
│ WAIT for user    │ ◄── DO NOT commit automatically
│ to decide commit │
└──────────────────┘
```

### Pattern Group Fix Application Workflow

**CRITICAL: When applying fixes across a pattern group, follow this exact workflow:**

```
┌─────────────────────────────────────────────────────────────────┐
│ Step 1: Fix ONE transformation in the pattern group            │
└────────────────────────┬────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│ Step 2: Test with External Model (strict XMI ID compare)       │
│         Command: mvn test -Dtest=RackInspectBenchmarkTest      │
└────────────────────────┬────────────────────────────────────────┘
                         │
              ┌──────────┴──────────┐
              │                     │
           FAIL                   PASS
              │                     │
              ▼                     ▼
┌─────────────────────┐  ┌─────────────────────────────────────────┐
│ Fix issues, repeat  │  │ Step 3: Apply same fix to OTHER         │
│ Step 2              │  │ transformations in the pattern group    │
└─────────────────────┘  └────────────────────────┬────────────────┘
                                                  │
                                                  ▼
                         ┌─────────────────────────────────────────┐
                         │ Step 4: Test External Model again       │
                         │ (full strict XMI ID compare)            │
                         └────────────────────────┬────────────────┘
                                                  │
                         ┌────────────────────────┼────────────────┐
                         │                        │                │
                      ALL PASS               SOME FAIL         ALL FAIL
                         │                        │                │
                         ▼                        ▼                ▼
              ┌──────────────────┐    ┌──────────────────┐   ┌──────────────┐
              │ Document solution│    │ Step 5: Analyze  │   │ Revert, fix  │
              │ for pattern group│    │ failing ones     │   │ original     │
              │ WAIT for user to │    └────────┬─────────┘   └──────────────┘
              │ decide on commit │             │
              └──────────────────┘             │
                                    ┌─────────┴─────────┐
                                    │                   │
                              Same cause          Different behavior
                                    │                   │
                                    ▼                   ▼
                         ┌──────────────────┐  ┌───────────────────────┐
                         │ Fix and repeat   │  │ Step 6: SPLIT pattern │
                         │ Step 4           │  │ group, document why   │
                         └──────────────────┘  └───────────┬───────────┘
                                                           │
                                                           ▼
                                               ┌───────────────────────┐
                                               │ Step 7: Repeat from   │
                                               │ Step 1 for new group  │
                                               └───────────────────────┘
```

**Rules for Pattern Group Fixes:**

| Rule | Description |
|------|-------------|
| **Test before spreading** | NEVER apply fix to all transformations before External Model test passes for one |
| **Use strict comparison** | Simple JUnit tests are NOT sufficient - must use XMI ID comparison |
| **Analyze failures** | When some transformations fail, determine if same or different root cause |
| **Split when different** | Different behavior = different pattern group, don't force same solution |
| **Document splits** | Every split increases understanding of the codebase |
| **Iterate** | Each new pattern group goes through the same rigorous process |

**Failure Analysis Questions:**
When some transformations fail after group-wide fix:
1. Do they fail with the same error type?
2. Do they use the same discriminator pattern?
3. Do they have the same containment structure?
4. Are they called by the same parent rules?

If answers differ → SPLIT the pattern group.

---

## Version History

| Date | Author | Changes |
|------|--------|---------|
| 2026-01-15 | Claude | Initial document with @Greedy removal learnings |
| 2026-01-15 | Claude | Added comprehensive ETL vs ZETA Rule-by-Rule Comparison section covering: OperationFormTransformations, OperationFormTableRowTransformations, OperationFormInputTransformations, OperationFormTableTableOperationCallTransformations, OperationFormTableBulkOperationCallTransformations, OperationFormCallOperationSelectorTransformations. Documented all annotation differences, ZETA-specific helper methods, and marked unclear reasons as TODO items. |
| 2026-01-15 | Claude | **RESOLVED** why @Greedy is added to icon rules in ZETA. Root cause: ETL @lazy rules are auto-registered, while ZETA @Lazy rules need @Greedy to ensure equivalent() can find them. Added "Key Framework Difference" section explaining this fundamental behavioral difference between ETL and ZETA. |
| 2026-01-15 | Claude | **RESOLVED** bulk vs non-bulk @Greedy difference. Root cause: Bulk buttons do NOT set actionDefinition internally (set by caller), so @Greedy is safe. Non-bulk buttons SET actionDefinition internally, so @Greedy would trigger orphan cascade. |
| 2026-01-15 | Claude | **RESOLVED** why @Lazy was removed from OperationFormMappedInputCallOperationSelectorCallOperationActionDefinition. Root cause: Rule execution order dependency - ActionDefinition must exist BEFORE PageDefinition rule calls equivalent(). @Greedy without @Lazy = eager creation. |
| 2026-01-15 | Claude | **RESOLVED** guard additions in CallOperationSelector. Root cause: @Greedy rules auto-run for ALL sources. Guards added to rules that CREATE new elements to prevent orphans. Rules that REFERENCE existing elements don't need guards. All TODO items now resolved. |
