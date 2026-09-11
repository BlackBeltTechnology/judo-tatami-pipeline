# `PipelineComparatorTest.java`

270-line spec for `PipelineComparator`. No transformation engine is on the test
classpath, so ETL execution always fails and every comparison lands on the
**SKIPPED** path — that is the point: the test pins the degraded-mode contract
and the shape of the returned `ComparisonResult`s, not real diff semantics.

- **Construction.** Both constructors work: `ComparisonMode` alone, and mode
  plus a `memoryProfiling` flag. `LENIENT` is accepted like the rest.
- **`compare()`.** Returns a `SKIPPED` result instead of throwing when ETL
  execution fails. The result carries the model name, the `ComparisonMode` it
  was constructed with, and a **non-null skip reason** — callers can always
  render why a comparison did not happen.
- **`compareAll(Map)`.** One result per entry, empty list for an empty map, and
  the returned list is unmodifiable.
- **`compareEsm2Psm()` / `comparePsm2Asm()`.** Never return null, and append the
  stage suffix to the model name in the result so entries stay distinguishable
  once several stages are merged into one report.
- **`compareStages(List)`.** One result per requested `PipelineStage`, empty
  list when no stages are given, every stage name visible in the result model
  names, and the list is unmodifiable.
- **`printSummaryTable()`.** Static; must not throw on an empty list.
