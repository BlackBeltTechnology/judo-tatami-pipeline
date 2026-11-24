## Why

Zeta (Java) ESM2PSM transformation produces XMI IDs that differ from ETL (Epsilon) output. While structural comparison passes perfectly (identical element trees, attributes, references), XMI ID comparison reveals 52 mismatches in Northwind and ~100+ XMI ID collisions during Zeta execution. Since downstream transformations (PSM2ASM, PSM2Measure, etc.) and incremental model updates rely on stable XMI IDs, these discrepancies must be fixed before Zeta can fully replace ETL.

## What Changes

- Fix XMI ID collision in Zeta: multiple rules transforming the same source element produce identical IDs (e.g., `(esm/_xxx)/EntityType`) because the suffix uses target type name instead of rule name. ETL uses rule name in `.equivalent()` calls to disambiguate.
- Fix missing XMI IDs for operation-related elements: Zeta doesn't generate IDs for 52 elements that ETL does — specifically OperationBody (2), Parameter (9), and Cardinality (9) elements, plus 32 composite/UUID-style operation parameter IDs.
- Three sub-patterns of missing IDs:
  - Simple operation parameter IDs: `(esm/_xxx)/Parameter`, `(esm/_xxx)/CardinalityForParameter`
  - Composite IDs with transfer object context: `((esm/_xxx)/OperationBody)_((esm/_yyy)/MappedTransferObjectType)`
  - UUID-style fault parameter IDs: `_LpyocRzQEfGmsOYvwjhBfA` (ETL generates these, Zeta doesn't)

## Capabilities

### New Capabilities
- `zeta-xmi-id-parity`: Ensure Zeta transformation generates XMI IDs identical to ETL for all PSM element types, including operation bodies, parameters, cardinalities, and composite/discriminated IDs.

### Modified Capabilities
(none — no existing specs)

## Impact

- **Zeta rule files**: `OperationRules.java`, `ServiceRules.java`, `TypeRules.java` — XMI ID generation logic
- **TransformationHelper**: `setElementId()`, `setDiscriminatedElementId()` — ID suffix format
- **Esm2PsmTransformationRuleNames**: suffix constants may need to use rule names instead of type names
- **TransformationContext** (judo-zeta): collision detection shows ~100 collisions per model; fixing suffixes should eliminate these
- **Test infrastructure**: `Esm2PsmEtlZetaComparisonTest.compareXmiIds` currently fails with 52 differences — must pass after fix
- **Downstream**: PSM2ASM, PSM2Measure, incremental updates all depend on stable XMI IDs
