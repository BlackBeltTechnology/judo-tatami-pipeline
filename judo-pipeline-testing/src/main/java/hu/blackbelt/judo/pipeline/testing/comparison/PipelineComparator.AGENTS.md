# `PipelineComparator.java`

Executes one `PipelineConfig` twice — `TransformationEngine.ETL` first as the
baseline, then `ZETA` as the candidate — into two `Files.createTempDirectory`
trees, and diffs them. Constructed with a `ComparisonMode`, optionally with a
`memoryProfiling` flag.

- **`compare(modelName, config)`** never throws for a pipeline problem. A thrown
  execution error or a `PipelineStatus.FAILED` on either engine returns a
  `SKIPPED` `ComparisonResult` carrying a non-null skip reason; timings measured
  so far are kept. Only when both engines finish is the output diff run, and the
  result is `EQUIVALENT` or `DIFFERENT`.
- **Engine override.** `executeWithEngine` rebuilds the config through
  `PipelineConfig.builder()` copying stages, generators, validation, metrics,
  properties and the parallel flag, replacing only `engine`, then runs a fresh
  `PipelineAggregator`. The caller's `engine` value is therefore ignored.
- **`compareAll(Map<String,PipelineConfig>)`** — one result per entry, in map
  iteration order; list is unmodifiable.
- **`compareEsm2Psm()` / `comparePsm2Asm()` / `compareStages(List<String>)`** —
  filter the base config's stage list to the named stage(s) (match is
  case-insensitive on `PipelineStage.name()`) and append `" [stage]"` to the
  model name so merged reports stay distinguishable. A stage name matching no
  configured stage yields an empty stage list, not an error.
- **Diff semantics per mode.** `STRICT` = byte-for-byte. `STRUCTURAL` /
  `LENIENT` route `.model` and `.xmi` files to `compareEmfModels`, which strips
  `xmi:id="…"` and collapses whitespace before comparing — XMI identity
  differences are invisible by design. Non-model files compare byte-wise, except
  `LENIENT`, which collapses whitespace first. EMF Compare is NOT used (marked
  TODO); the structural comparison is normalized-string only.
- **Tree-level diffs.** A file present only under ETL yields `MISSING_IN_ZETA`,
  only under Zeta yields `EXTRA_IN_ZETA`; both keyed by the relativized path.
  IO errors during directory comparison are logged and swallowed, so an IO
  failure reads as "no differences" — a silent false EQUIVALENT.
- **`printSummaryTable(List)`** — static, writes a fixed-width table to
  `System.out` with a per-status total line; speedup renders `N/A` when Zeta ms
  is `0`.
- **`writeJsonResults(List, File, ComparisonMode)`** — static, hand-built JSON
  (no Jackson). Emits `timestamp`, `mode`, `results[]` with `model`, `status`,
  `etlMs`, `zetaMs`, `speedup`, `differences[]`, and `skipReason` only when
  present; attribute fields appear only when `attributeName` is non-null.
  Creates the parent directory via `outputFile.getParentFile().mkdirs()`, so the
  file must have a parent — a bare relative filename NPEs.
- **`compareOutputs(String, Path, Path)`** and **`compareOutputDirectories(Path, Path)`**
  — public: diff two already written output trees (no pipeline is run); the
  first tree is the baseline ("ETL") side. Files are matched by relative path;
  missing / extra files are reported.
- **Query artifact (`*-query.model`)** — never compared as text, in any mode
  (`STRICT` included): aliases, `Target.index` and root order follow the build
  order, so two equal builds differ textually. It is compared per key by
  `QueryModelComparison.compareFiles` (loaded against the `-asm.model` and
  `-expression.model` next to it). See change: persisted-query-model.
