# `EsmDefaultWorkflowTest.java`

Drives `EsmDefaultWorkflow` end-to-end from a generated ESM source. Entry point is
ESM, so the psm artifact is produced by the run and asserted here — unlike
`PsmDefaultWorkflowTest`.

## Fixture

- `TARGET_TEST_CLASSES` / `TARGET_CLASSES` — `target/test-classes/esm`.
- `DIALECT_LIST` — mutable `ArrayList` of `hsqldb`, `oracle`.
- `@BeforeEach setUp()` calls `EsmTestModel.createEsmModelAndSave()`, deletes every
  expected output artifact, constructs `EsmDefaultWorkflow` via
  `DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
  .esmModelSourceURI(FILE_LOCATION).dialectList(DIALECT_LIST)`, runs
  `startDefaultWorkflow()` into `workReport`, then
  `DefaultWorkflowSave.saveModels(transformationContext, TARGET_TEST_CLASSES, DIALECT_LIST)`.

Deleting artifacts before the run is load-bearing: the assertions are
`File.exists()` checks and would otherwise pass on stale output from a prior run.

`DIALECT_LIST` and the per-dialect `List<File>` fields accumulate across
instances-per-test; each test gets a fresh instance, so the lists stay in step
with `DIALECT_LIST`.

## Tests

- `testDefaultWorkflow` — asserts `workReport.getStatus()` equals
  `WorkStatus.COMPLETED`, then existence of psm, asm, measure, per-dialect rdbms,
  keycloak, per-dialect liquibase changelogs, and the `psm2asm`, `psm2measure`,
  per-dialect `asm2rdbms` transformation traces.
- `testTrasformationContextLoad` — rebuilds the workflow, then preloads the whole
  context through `WorkflowHelper`: `loadEsmModel`, `loadPsmModel`,
  `loadMeasureModel`, `loadAsmModel`, `loadExpressionModel`, `loadScriptModel`,
  `loadKeycloakModel`, `loadScriptOperation`, per-dialect `loadRdbmsModel` and
  `loadLiquibaseModel`, then re-runs `startDefaultWorkflow()`. Exercises the
  skip-if-already-loaded path.
- `testTrasformationContextPartialLoad` — preloads only esm, psm, and asm; asserts
  `getTransformationContext().getByClass(MeasureModel.class)` is absent before the
  run and present after. Pins that a partially populated context still triggers the
  missing transformations rather than failing.
