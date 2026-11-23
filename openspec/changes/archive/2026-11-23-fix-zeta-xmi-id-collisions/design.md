## Context

The Zeta ESM2PSM transformation is a Java replacement for the legacy ETL (Epsilon) transformation. Structural comparison shows identical output trees, but XMI ID comparison reveals two categories of problems:

1. **XMI ID collisions** (~100 per model): When the same ESM source element is transformed by multiple Zeta rules that produce the same PSM target type, the generated ID `(esm/<source-id>)/<TargetTypeName>` collides. ETL avoids this by using the **rule name** as the suffix in `.equivalent()` calls, not the target type name.

2. **Missing operation XMI IDs** (52 in Northwind): Zeta's OperationRules doesn't generate all the same operation-related elements (OperationBody, Parameter, Cardinality) that ETL does. Three sub-patterns:
   - Simple parameter IDs: `(esm/_xxx)/Parameter` — ETL's `CreateParameter` rule creates these
   - Composite IDs: `((esm/_xxx)/OperationBody)_((esm/_yyy)/MappedTransferObjectType)` — ETL composes these when operations reference transfer objects
   - UUID-style fault parameter IDs: ETL generates UUIDs for fault parameters in `CreateBoundTransferOperationInDefaultTransferObjectType`

### Current ID Generation in Zeta

`TransformationHelper.setElementId(target, source, suffix, ctx)` generates:
```
(esm/<source-xmi-id>)/<suffix>
```
Where `suffix` comes from `Esm2PsmTransformationRuleNames` constants like `"EntityType"`, `"Attribute"`, etc.

### Current ID Generation in ETL

ETL rules use `t.setId("(esm/" + s.getId() + ")/<RuleName>")` where `<RuleName>` is unique per rule, e.g.:
- `CreateEntityType` → `"(esm/_xxx)/EntityType"`
- `CreateDefaultMappedTransferObjectTypeForEntity` → `"(esm/_xxx)/DefaultMappedTransferObjectTypeForEntity"`

Both produce `MappedTransferObjectType` but with distinct IDs because the suffix is the rule name.

## Goals / Non-Goals

**Goals:**
- Zeta produces XMI IDs identical to ETL for all PSM element types
- `Esm2PsmEtlZetaComparisonTest.compareXmiIds` passes with 0 differences
- XMI ID collision count drops to 0 during Zeta execution
- No structural regression — existing structural comparison tests continue to pass

**Non-Goals:**
- Changing ETL transformation behavior (ETL is the reference implementation)
- Fixing XMI IDs for downstream transformations (PSM2ASM, etc.) — those are separate changes
- Performance optimization of the Zeta transformation
- Addressing the parallel mode race conditions (separate issue)

## Decisions

### Decision 1: Use ETL rule names as XMI ID suffixes in Zeta

**Chosen**: Change `Esm2PsmTransformationRuleNames` suffix constants to match ETL rule names exactly.

For example:
- `SUFFIX_ENTITY_TYPE` changes from `"EntityType"` to `"EntityType"` (same — no collision for this one)
- `SUFFIX_DEFAULT_MAPPED_TO_FOR_ENTITY` must be `"DefaultMappedTransferObjectTypeForEntity"` (currently produces `"EntityType"` collision)

**Rationale**: This is the minimal change that eliminates collisions. The suffix already serves as a rule discriminator; we just need to use the right values.

**Alternative considered**: Prefix with rule class name (e.g., `TypeRules.EntityType`). Rejected because it doesn't match ETL output.

### Decision 2: Add missing operation element creation in Zeta OperationRules

**Chosen**: Add the missing parameter/cardinality/operationBody creation logic to match ETL's `CreateBoundTransferOperationInDefaultTransferObjectType` rule and related rules.

Key missing elements in Zeta:
1. `CreateParameter` standalone rule — creates `(esm/_xxx)/Parameter` and `(esm/_xxx)/CardinalityForParameter`
2. Fault parameters in `CreateBoundTransferOperationInDefaultTransferObjectType` — ETL creates separate fault parameters with IDs like `(esm/_xxx)/BoundTransferOperationInDefaultTransferObjectType/Fault/<name>`
3. Composite operation body IDs that reference MappedTransferObjectType context

**Rationale**: These elements exist in ETL output and downstream transformations may depend on them.

### Decision 3: Fix suffix constants first, then fix missing elements

**Chosen**: Two-phase approach:
1. Phase 1: Fix all suffix constants to match ETL rule names → eliminates collisions
2. Phase 2: Add missing operation elements → eliminates the 52 XMI ID differences

**Rationale**: Phase 1 is mechanical (rename constants) and immediately testable. Phase 2 requires understanding ETL operation logic.

## Risks / Trade-offs

- **[Risk] Suffix rename may break existing references** → Mitigation: Run full comparison test suite after each suffix change. Since structural comparison already passes, the IDs are only used for cross-model references, not within-model structure.

- **[Risk] Missing operation elements may have side effects beyond IDs** → Mitigation: Compare element counts between ETL and Zeta before and after changes. The structural comparison shows identical element counts, so missing *IDs* doesn't mean missing *elements* — the elements exist but with wrong/no IDs.

- **[Risk] ETL fault parameter UUID generation may be non-deterministic** → Mitigation: Investigate whether ETL UUIDs are derived from source element properties (likely they are, given test reproducibility).
