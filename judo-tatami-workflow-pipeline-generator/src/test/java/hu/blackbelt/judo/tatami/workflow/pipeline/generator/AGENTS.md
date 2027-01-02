# AGENTS.md — `judo-tatami-workflow-pipeline-generator/src/test/java/hu/blackbelt/judo/tatami/workflow/pipeline/generator`

Unit tests of the generator support on an Epsilon-free test class path (Northwind ESM only loaded, not Epsilon-validated).

| File | Purpose |
| --- | --- |
| `EpsilonFreeClassPathTest.java` | No Epsilon/ETL class on the test class path; commons logger present (TP-24). See change: yaml-pipeline-generators. |
| `GeneratorContinuationTest.java` | Real workflow + `DefaultGeneratorWorkFactory`: failing generators do not stop transformations, models saved (TP-21); unreached phases leave no result (TP-22). Facade-side assertions wait for task 1.42. See change: yaml-pipeline-generators. Also through `PipelineFacade` (test dep `judo-pipeline-core`): TP-21 result FAILED, two FAILED `GeneratorResult`s + `GENERATOR` errors, all transformation models saved; TP-22 phase-2 SUCCESS, phase-4 + disabled SKIPPED, FAILED from validation (`TRANSFORMATION`); no generators → SUCCESS, empty results. YAML `name: off` parses as boolean — use other names. |
| `GeneratorEnginesTest.java` | psm/esm/ui engines on in-memory Northwind, `applications` filter, layered uris (TP-5..8). See change: yaml-pipeline-generators. PSM actor names keep the `URIConverter`. See change: JNG-6462. |
| `GeneratorHelpersTest.java` | Helper jar in `classpath:`, accessor, TCCL restore (TP-14); class loader isolation in one parallel phase (TP-15). See change: yaml-pipeline-generators. |
| `GeneratorReportTest.java` | `GeneratorReport` lines: describe (explicit/default after, phase, disabled, invalid after), result lines, failedNames. See change: yaml-pipeline-generators. |
| `GeneratorRunnerTest.java` | `GeneratorRunner` D7 errors/warnings (TP-28). See change: yaml-pipeline-generators. |
| `GeneratorTestSupport.java` | Fixture paths, config builder, `run` helper (asserts COMPLETED, returns recorded result), file readers. See change: yaml-pipeline-generators. |
| `GeneratorVariablesTest.java` | Variable precedence decision table, key normalisation (TP-9). See change: yaml-pipeline-generators. |
| `GeneratorWorkFailureTest.java` | Missing parameter file, unknown actor/application, missing model, template error, missing/unresolvable uri (TP-10..13). See change: yaml-pipeline-generators. |
| `HelperJars.java` | Compiles `src/test/helper-src/<variant>` and jars it into `target/test-helper-jars/helper-<variant>.jar` at test time. See change: yaml-pipeline-generators. |
| `NorthwindModels.java` | Northwind ESM (loaded, not validated) + PSM/UI from esm2psm/esm2ui, shared per JVM; `context()` fresh context. See change: yaml-pipeline-generators. |
| `PluginRealmGuardTest.java` | Realm guard with/without `@ContextAccessor` jar (TP-16). See change: yaml-pipeline-generators. |
| `TemplateUriResolverTest.java` | Uri forms table (TP-17), 8-thread extract-once (TP-18), retry after failure. See change: yaml-pipeline-generators. |
