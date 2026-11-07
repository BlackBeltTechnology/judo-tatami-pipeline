# Pipeline Comparison Fix Specifications

Fix specifications for the 4 stages that show differences between ETL and Zeta pipelines (Northwind model, SKELETON mode, 2026-03-16).

## Current Comparison Results

| Stage | Status | Diffs | Root Cause | Fix Spec |
|-------|--------|-------|------------|----------|
| PSM | EQUIVALENT | 0 | — | — |
| ASM | EQUIVALENT | 0 | — | — |
| Measure | EQUIVALENT | 0 | — | — |
| Expression | DIFFERENT | 50 | Element ordering | [02](./02-expression-model-ordering.md) |
| Keycloak | EQUIVALENT | 0 | — | — |
| Script | DIFFERENT | 12 | Zeta not implemented + ordering | [03](./03-script-stage-differences.md) |
| RDBMS-hsqldb | DIFFERENT | 50 | XMI ID naming | [01](./01-psm2asm-xmi-id-alignment.md) |
| Liquibase-hsqldb | DIFFERENT | 50 | Cascading from RDBMS | [04](./04-rdbms-liquibase-cascading.md) |

## Fix Specifications

| # | Spec | Priority | Module | Fixes Stages |
|---|------|----------|--------|-------------|
| 01 | [PSM2ASM XMI ID Alignment](./01-psm2asm-xmi-id-alignment.md) | Medium | `judo-tatami-psm2asm` (judo-tatami-base) | RDBMS + Liquibase |
| 02 | [Expression Model Ordering](./02-expression-model-ordering.md) | Low | `judo-pipeline-testing` / `judo-tatami-asm2expression` | Expression |
| 03 | [Script Stage Differences](./03-script-stage-differences.md) | Low | `judo-tatami-asm2script` (judo-tatami) | Script |
| 04 | [RDBMS/Liquibase Cascading](./04-rdbms-liquibase-cascading.md) | — | None (resolved by 01) | RDBMS + Liquibase |

## Dependency Graph

```
01: PSM2ASM XMI ID Alignment
  └── 04: RDBMS/Liquibase (auto-fixed)

02: Expression Model Ordering (independent)

03: Script Stage Differences (independent)
```

## Recommended Fix Order

1. **Spec 01** — fixes 100 diffs (RDBMS + Liquibase) with one change in `judo-tatami-base`
2. **Spec 02** — fixes 50 diffs (Expression) by improving ModelComparator
3. **Spec 03** — fixes 12 diffs (Script) short-term via comparator; long-term via Zeta implementation

## Expected Result After All Fixes

```
Stage                Result       Diffs
----------------------------------------
PSM                  EQUIVALENT   0
ASM                  EQUIVALENT   0
Measure              EQUIVALENT   0
Expression           EQUIVALENT   0
Keycloak             EQUIVALENT   0
Script               EQUIVALENT   0
RDBMS-hsqldb         EQUIVALENT   0
Liquibase-hsqldb     EQUIVALENT   0
----------------------------------------
Total: 8 | Equivalent: 8 | Different: 0
```
