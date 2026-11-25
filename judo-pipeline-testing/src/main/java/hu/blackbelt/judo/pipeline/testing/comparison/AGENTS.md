# `hu.blackbelt.judo.pipeline.testing.comparison` — dual-engine equivalence harness

Production-side (not test-scoped) harness that runs a pipeline config twice —
once on `TransformationEngine.ETL`, once on `ZETA` — diffs the two output trees,
and reports the verdict. The value types here are the report vocabulary the
comparison tests and the JSON/summary reports are written against.

| File | Purpose |
|---|---|
| `ComparisonResult.java` | Immutable ETL-vs-Zeta verdict. Exports `ComparisonStatus{EQUIVALENT,DIFFERENT,SKIPPED}`, `getSpeedupRatio()` (ETL ms / Zeta ms, `0` when Zeta ms is `0`), builder terminals `equivalent()`, `different(List)`, `skipped(String)` that build immediately. `build()` with no status infers `DIFFERENT` from a non-empty difference list; `mode` defaults to `STRUCTURAL`; `differences` copied, unmodifiable. |
| `ExternalModelDiscovery.java` | Locates `*.model` files to feed comparison runs; fault-tolerant, never throws on a bad directory → see `ExternalModelDiscovery.AGENTS.md`. |
| `ModelDifference.java` | One diff entry. Exports `DifferenceKind{MISSING_IN_ZETA,EXTRA_IN_ZETA,ATTRIBUTE_VALUE_DIFFERENT,REFERENCE_DIFFERENT}` and builder terminals `missingInZeta(path)`, `extraInZeta(path)`, `attributeDiff(path,attr,etl,zeta)`. `build()` throws `NullPointerException` when `kind` is unset. `toString()` is the report line (`ATTRIBUTE_DIFF: path.attr (ETL=…, ZETA=…)`). |
| `PipelineComparator.java` | Runs the pipeline once per engine into temp dirs and diffs the outputs under the selected `ComparisonMode`; also owns the summary table and JSON report writers → see `PipelineComparator.AGENTS.md`. `*-query.model` is excluded from the textual comparison and compared per key (`QueryModelComparison`) in every mode; public `compareOutputs` / `compareOutputDirectories`. See change: persisted-query-model. Config copies keep `modelVersion`. See change: yaml-pipeline-output-parity. |
| `QueryModelComparison.java` | Per-key comparison of two saved `<name>-query.model` artifacts (port of the `judo-tatami` test helper `QueryIndexComparison`). Exports `compareFiles(Path, Path, String)` → `ModelDifference`s (key in one artifact only, differing key text, differing ordering / static / expression sets, unresolved references), `canonicalLookups`, `canonicalSets`, `canonical`. Loads each artifact against its sibling asm + expression files; ignores aliases, `Target.index`, counters and root / unordered-feature order. See change: persisted-query-model. |
