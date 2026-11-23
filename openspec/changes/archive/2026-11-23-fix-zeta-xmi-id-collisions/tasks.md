## 1. Audit ETL Rule Names vs Zeta Suffix Constants

- [ ] 1.1 Create a mapping of all ETL rule `setId()` suffixes to their corresponding Zeta `Esm2PsmTransformationRuleNames` constants
- [ ] 1.2 Identify all suffix constants that differ between ETL rule names and Zeta constants (the collision-causing ones)

## 2. Fix XMI ID Suffix Constants (Phase 1 — Eliminate Collisions)

- [ ] 2.1 Update `Esm2PsmTransformationRuleNames.java` suffix constants to match ETL rule names exactly
- [ ] 2.2 Update all `TransformationHelper.setElementId()` calls in Zeta rules that use the renamed constants
- [ ] 2.3 Run `Esm2PsmEtlZetaComparisonTest` (structural mode) to verify no structural regression
- [ ] 2.4 Verify zero "XMI ID COLLISION DETECTED" errors in test output

## 3. Fix Missing Operation XMI IDs (Phase 2 — Eliminate 52 Differences)

- [ ] 3.1 Add missing `CreateParameter` standalone equivalent in Zeta OperationRules — generating `(esm/<id>)/Parameter` and `(esm/<id>)/CardinalityForParameter` IDs
- [ ] 3.2 Fix fault parameter ID generation in `CreateBoundTransferOperationInDefaultTransferObjectType` — use `(esm/<op-id>)/BoundTransferOperationInDefaultTransferObjectType/Fault/<name>` pattern
- [ ] 3.3 Fix composite OperationBody IDs that reference MappedTransferObjectType context — match ETL's `((esm/<id>)/OperationBody)_((esm/<id>)/MappedTransferObjectType)` pattern
- [ ] 3.4 Fix UUID-style fault parameter IDs — investigate how ETL generates these and replicate in Zeta

## 4. Validation

- [ ] 4.1 Run `Esm2PsmEtlZetaComparisonTest.compareXmiIds` — must pass with 0 differences
- [ ] 4.2 Run `Esm2PsmEtlZetaComparisonTest` full suite (all 6 tests) — all must pass
- [ ] 4.3 Run `Esm2PsmEtlZetaQuickCompareTest` on Northwind + external models — all must pass
- [ ] 4.4 Run full `judo-tatami-esm2psm` test suite — no regressions
