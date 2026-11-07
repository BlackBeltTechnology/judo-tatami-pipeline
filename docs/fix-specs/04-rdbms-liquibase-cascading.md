# Fix Spec: RDBMS and Liquibase Cascading Differences

## Problem

The RDBMS-hsqldb and Liquibase-hsqldb stages each show 50 differences. All are **cascading from the PSM2ASM XMI ID naming convention mismatch** described in [01-psm2asm-xmi-id-alignment.md](./01-psm2asm-xmi-id-alignment.md).

### RDBMS Differences (sample)

All differences follow the same pattern — table/field UUID values differ by the `EntityClass` vs `CreateEntityClass` prefix:

```
[3].rdbmsTables[RdbmsTable:northwind.entities.Person].uuid:
  ETL:  (asm/(psm/(esm/_JYn4v-q1EemUZMITjXqp8w)/EntityType)/EntityClass)/Table
  Zeta: (asm/(psm/(esm/_JYn4v-q1EemUZMITjXqp8w)/EntityType)/CreateEntityClass)/Table

[3].rdbmsTables[...].fields[RdbmsIdentifierField:...#_id].uuid:
  ETL:  .../EntityClass)/TableIdField
  Zeta: .../CreateEntityClass)/TableIdField

[3].rdbmsTables[...].fields[RdbmsValueField:...#_type].uuid:
  ETL:  .../EntityClass)/TableTypeField
  Zeta: .../CreateEntityClass)/TableTypeField
```

Affected field types: `_id`, `_type`, `_version`, `_create_username`, `_create_user_id`, `_create_timestamp`, `_update_username`, `_update_user_id`, `_update_timestamp`, plus entity-specific fields.

### Liquibase Differences (sample)

Liquibase differences mirror RDBMS exactly — column `remarks` fields contain RDBMS UUIDs:

```
[0].changeSet[ChangeSet#create-table-T_ENTITIES_PERSON].createTable[...].column[Column:ID].remarks:
  ETL:  .../EntityClass)/TableIdField
  Zeta: .../CreateEntityClass)/TableIdField
```

Also includes `Attribute)/Attribute` vs `Attribute)/CreateAttribute` pattern.

### Impact

- 50 RDBMS differences
- 50 Liquibase differences
- 100 total false positives in comparison reports

## Root Cause

This is **not an RDBMS or Liquibase bug**. Both transformations correctly consume ASM model XMI IDs to generate their UUIDs. The differences originate from PSM2ASM Zeta using rule names as XMI ID suffixes instead of ETL-compatible suffixes.

### Dependency Chain

```
PSM2ASM (Zeta: "CreateEntityClass" vs ETL: "EntityClass")
  → ASM XMI ID differs
    → ASM2RDBMS uses ASM XMI ID to generate RDBMS UUID
      → RDBMS UUID differs
        → RDBMS2Liquibase copies RDBMS UUID to column remarks
          → Liquibase remarks differ
```

## Fix

**No changes needed in RDBMS or Liquibase modules.** Fixing the PSM2ASM XMI ID alignment (spec 01) will automatically resolve all 100 differences.

## Affected Modules

| Module | Repository | Needs Change? |
|--------|-----------|--------------|
| `judo-tatami-psm2asm` | `judo-tatami-base` | **Yes** (see spec 01) |
| `judo-tatami-asm2rdbms` | `judo-tatami-base` | No |
| `judo-tatami-rdbms2liquibase` | `judo-tatami` | No |

## Verification

After applying the PSM2ASM fix from spec 01:

```bash
./mvnw test -pl judo-pipeline-testing \
    -Dtest=FullPipelineComparisonTest \
    -Djudo.test.comparison.mode=SKELETON
```

## Expected Result After Fix

| Stage | Before | After |
|-------|--------|-------|
| RDBMS-hsqldb | 50 diffs | 0 diffs |
| Liquibase-hsqldb | 50 diffs | 0 diffs |

## Dependency

This spec depends entirely on [01-psm2asm-xmi-id-alignment.md](./01-psm2asm-xmi-id-alignment.md). No independent work is needed.
