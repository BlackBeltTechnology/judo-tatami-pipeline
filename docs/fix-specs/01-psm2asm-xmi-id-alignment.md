# Fix Spec: PSM2ASM Zeta XMI ID Alignment

## Problem

The Zeta PSM2ASM transformation generates XMI IDs that differ from the ETL baseline, causing cascading differences in downstream RDBMS and Liquibase models.

### Observed Differences

| ETL XMI ID Pattern | Zeta XMI ID Pattern |
|---------------------|----------------------|
| `(psm/{id})/EntityClass` | `(psm/{id})/CreateEntityClass` |
| `(psm/{id})/Attribute` | `(psm/{id})/CreateAttribute` |

These propagate to:
- **RDBMS**: Table/field UUIDs use ASM element XMI IDs as prefix (50+ diffs)
- **Liquibase**: Column `remarks` fields contain RDBMS UUIDs (50+ diffs)

### Impact

- 50 RDBMS differences (all XMI ID based)
- 50 Liquibase differences (cascading from RDBMS)
- Comparison reports show false positives even in SKELETON mode for downstream stages

## Root Cause

ETL rules explicitly set IDs:

```etl
rule CreateEntityClass
    transform s : JUDOPSM!EntityType
    to t : ASM!EClass {
        t.setId("(psm/" + s.getId() + ")/EntityClass");
        ...
}
```

Zeta rules do **not** set explicit XMI IDs. The Zeta framework auto-generates IDs using the rule name (`CreateEntityClass`) as the suffix. Since the rule is named `CREATE_ENTITY_CLASS = "CreateEntityClass"`, the auto-generated ID becomes `(psm/{id})/CreateEntityClass`.

The Zeta `Psm2AsmHelper` has no `setXmiId` calls — there are 104 `ctx.createTarget()` calls across 8 rule files, none of which set explicit XMI IDs.

## Affected Module

**Repository:** `judo-tatami-base`
**Module:** `judo-tatami-psm2asm`
**Package:** `hu.blackbelt.judo.tatami.psm2asm.zeta`

### Key Files

| File | Role |
|------|------|
| `zeta/Psm2AsmRuleNames.java` | Rule name constants (used as ID suffixes) |
| `zeta/Psm2AsmHelper.java` | Helper with `getId()` but no `setXmiId` |
| `zeta/rules/DataRules.java` | EntityClass, Attribute rules |
| `zeta/rules/TransferObjectRules.java` | TransferObject rules (29 `createTarget` calls) |
| `zeta/rules/OperationRules.java` | Operation rules (42 `createTarget` calls) |
| ETL: `epsilon/transformations/asm/modules/data.etl` | Reference ETL IDs |

## Fix Options

### Option A: Add ID suffix mapping (Recommended)

Create a mapping from Zeta rule names to ETL-compatible ID suffixes in `Psm2AsmHelper`:

```java
private static final Map<String, String> RULE_TO_ETL_SUFFIX = Map.of(
    "CreateEntityClass", "EntityClass",
    "CreateAttribute", "Attribute",
    "CreateAssociationEndRelation", "AssociationEndRelation",
    "CreateContainmentRelation", "ContainmentRelation"
    // ... all rules that produce elements with downstream ID dependencies
);
```

Then set XMI IDs explicitly after `ctx.createTarget()`:

```java
EClass t = ctx.createTarget(EClass.class);
setXmiId(t, "(psm/" + getId(s) + ")/" + etlSuffix(CREATE_ENTITY_CLASS));
```

**Pros:** Minimal change, keeps rule names descriptive
**Cons:** Requires maintaining a mapping table

### Option B: Rename rule constants to match ETL

Change `Psm2AsmRuleNames` constants to match ETL names:

```java
// Before:
public static final String CREATE_ENTITY_CLASS = "CreateEntityClass";
// After:
public static final String CREATE_ENTITY_CLASS = "EntityClass";
```

**Pros:** No mapping needed, auto-generated IDs match ETL
**Cons:** Rule names lose the `Create` verb convention; may affect trace logging

### Option C: Configure Zeta framework ID generation

If the Zeta framework supports custom ID generators, configure it to strip the `Create` prefix.

**Pros:** Single configuration change
**Cons:** Requires framework support; may not be available

## Recommended Approach

**Option A** — add explicit `setXmiId` calls for rules whose IDs propagate downstream. This is safest because:
1. It doesn't rename rules (preserving trace/logging clarity)
2. It only touches rules that actually need ID alignment
3. It follows the ETL pattern of explicit ID setting

## Scope

### Rules That Need ID Alignment

Derive from ETL `data.etl` — all rules with `t.setId(...)` calls:

| Zeta Rule | ETL ID Suffix | File |
|-----------|--------------|------|
| `CreateEntityClass` | `EntityClass` | `DataRules.java` |
| `CreateAttribute` | `Attribute` | `DataRules.java` |
| `CreateAssociationEndRelation` | `AssociationEndRelation` | `DataRules.java` |
| `CreateContainmentRelation` | `ContainmentRelation` | `DataRules.java` |

Also check `transferObject.etl`, `operation.etl`, `namespace.etl`, `type.etl`, `static.etl`, `derived.etl`, `actor.etl` for explicit `setId()` calls and ensure Zeta counterparts match.

## Verification

```bash
# Run comparison in SKELETON mode — should now show 0 diffs for RDBMS and Liquibase
./mvnw test -pl judo-pipeline-testing \
    -Dtest=FullPipelineComparisonTest \
    -Djudo.test.comparison.mode=SKELETON

# Run comparison in STRICT mode — RDBMS/Liquibase diffs should drop to 0
./mvnw test -pl judo-pipeline-testing \
    -Dtest=FullPipelineComparisonTest \
    -Djudo.test.comparison.mode=STRICT
```

## Expected Result After Fix

| Stage | Before | After |
|-------|--------|-------|
| RDBMS-hsqldb | 50 diffs | 0 diffs |
| Liquibase-hsqldb | 50 diffs | 0 diffs |
