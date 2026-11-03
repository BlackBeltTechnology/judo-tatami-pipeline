# `FullPipelineComparisonTest.java`

588-line dual-engine equivalence harness. Runs `EpsilonPipelineWorkflow` and
`ZetaPipelineWorkflow` from the *same* ESM input and compares every derived
model — PSM, ASM, Measure, RDBMS, Liquibase, Keycloak, Script, Expression, and
the `Script2OperationWork` output — via `ModelComparator.compare`.

**Entry points**

- `northwindFullPipelineComparison()` — the built-in case, using
  `NorthwindEsmModel.fullDemo()`. Writes `target/comparison-results.json` and
  prints a summary table.
- `externalModels()` — a `@TestFactory` emitting one `DynamicTest` per model
  found by `ExternalModelDiscovery`, each writing
  `target/comparison-<model>.json`.

**Model discovery** searches two well-known relative paths
(`../../../../rackinspect/model`, `../../judo-tatami-tests/models`) resolved
against the project root, plus any comma-separated directories from
`ExternalModelDiscovery.BASEDIR_PROPERTY`. Missing directories are logged and
skipped, and no external models at all yields an empty `Stream` — the suite is
green on a machine that has none.

**This suite reports; it does not gate.** A stage whose two engines disagree
produces `Status.DIFFERENT` and a `log.warn`, not a failed assertion. A dynamic
test that throws is converted into a JUnit *assumption* failure
(`Assumptions.assumeTrue(false, …)`) so one bad external model cannot take the
suite down. Anyone treating a green run as proof of Epsilon/Zeta equivalence is
misreading it — the JSON report is the actual output.

**Knobs and internals**

- `judo.test.comparison.mode` selects the `ModelComparator.ComparisonMode`;
  an unparseable value logs a warning and falls back to `SKELETON`.
- `DEFAULT_DIALECT` is `hsqldb`.
- Inner `StageResult` + `enum Status { EQUIVALENT, DIFFERENT, SKIPPED }` carry
  per-stage outcome and both engines' elapsed millis (`WorkflowMetrics`).
- The synthetic row `__PIPELINE_TOTAL__` holds whole-pipeline timings and is
  filtered out of every per-stage aggregation — new aggregation code must filter
  it too or the totals double-count.
- `printSummaryTable` and `writeJsonResults` are private; the JSON shape they
  emit is pinned by `ScriptOutputValidationTest`.

**Classpath:** the Epsilon side needs the `judo-tatami-workflow-pipeline-etl` aggregate (test-scope, `<type>pom</type>` in `judo-pipeline-testing/pom.xml`); core carries no Epsilon engine. See change: split-etl-artifacts.
