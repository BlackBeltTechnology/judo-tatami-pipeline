# Tasks

Module-level task list of judo-tatami-pipeline (rank 10) for the master change `persisted-query-model`
(`openspec/changes/persisted-query-model` in the judo-ng superproject; fold of its tasks 5.1-5.7 and test-plan).

## 1. Zeta stage, workflow copy, comparison

- [x] 1.1 Add `PipelineStage.ASM2QUERY` and the `ConfigTranslator.toPipelineParameters` → `ignoreAsm2Query`
      mapping (absent stage = ignored). `YamlConfigLoader` accepts the stages `ConfigTranslator` maps, plus
      `asm2query`, instead of the hard-coded `esm2psm`/`psm2asm`/`asm2rdbms` set (stage-name validation only;
      unknown names still throw `ConfigException`; `jsl2psm` / `jsl2ui` throw "not supported by this workflow"),
      and reads each stage's settings under its original key (today the lowercased key loses an upper-case
      stage's settings). `PipelineAggregatorImpl`'s "Valid stages" message uses the same set. Rewrite all six
      `judo-pipeline-examples/configs/*.yaml` in the loader's map form; `pipeline-full.yaml` lists every stage the
      runtime file contract needs (`esm2psm`, `psm2asm`, `psm2measure`, `asm2expression`, `asm2rdbms`,
      `rdbms2liquibase`, plus the existing keycloak/script stages) and `asm2query` (U6). Verify: pipeline-api and
      pipeline-config unit tests; a `YamlConfigLoader` test loads every `configs/*.yaml`.
- [x] 1.2 `AbstractPipelineWorkflow` creates `Asm2QueryWork` directly, as its own sequential step after the last
      parallel block ("Expression Validation and RDBMS/Script post-processing"), in both execution modes; `DefaultWorkflowSave` writes or deletes (D6); `PipelineMojo` takes the stage from the YAML
      (no new parameter);
      `EtlTransformationAdapter.configureEsmStageIgnores` sets `ignoreAsm2Query`. Verify: a pipeline test asserts
      the stage runs after the last parallel block and the query file is written; a YAML listing `asm2query`
      without `asm2expression` skips the stage with a WARN; the single-stage adapter tests stay green.
- [x] 1.3 Apply task 4.1 to the `WorkflowHelper` / `AbstractTatamiPipelineWorkflow` copy in
      `judo-tatami-workflow-pipeline`, and add the `default-workflow` mojo parameters. Verify: workflow-pipeline save
      tests.
- [x] 1.4 `PipelineComparator` excludes `*-query.model` from the textual comparison and compares query artifacts
      per key in every mode (`STRICT` included), ignoring aliases, `Target.index` and root order. Verify:
      `PipelineComparatorTest` covers equal (two parallel builds, `STRICT`) and differing models.
- [x] 1.5 Add a pipeline end-to-end test: Northwind with `ASM2EXPRESSION` and `ASM2QUERY` listed writes the query
      file, and
      `QueryModelPersistence` + `QueryIndex` restore them with equality (rank-7 API only). Verify: the test passes.
- [x] 1.6 Documentation: spec deltas `pipeline-api`, `pipeline-config`, `pipeline-maven-plugin`,
      `pipeline-comparison` and `unified-pipeline-workflow`, plus `AGENTS.md` rows. Verify: `openspec validate` in
      the tatami-pipeline store.
- [x] 1.7 Boot test (U6): run the Zeta pipeline on Northwind ESM with `pipeline-full.yaml`, then load the output
      with Guice `JudoModelLoader.loadFromDirectory` with `loadKeycloak=false` (its Keycloak branch reads the wrong
      file, Risks; test-scope dependency on `judo-runtime-core-guice`; add
      `judo-runtime-core` to this module's `project-meta.yml` dependencies, rank stays 10) and restore the query
      file with `QueryModelPersistence`. Verify: the loader succeeds and the restore has 0 unresolved references.

## 2. Tests (test-plan fold)

- [x] 2.1 Add unit test: Zeta YAML lists ASM2EXPRESSION and ASM2QUERY — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: YAML with `PSM2ASM`, `PSM2MEASURE`, `ASM2EXPRESSION`, `ASM2QUERY` / `YamlConfigLoader` + `ConfigTranslator.toPipelineParameters` + pipeline run / `ignoreAsm2Query == false`; the query file is written (test-plan #TP-3)
- [x] 2.2 Add unit test: Zeta YAML omits ASM2QUERY — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: a map-form YAML like `pipeline-full.yaml` but without `asm2query` / load + `toPipelineParameters` + run / `ignoreAsm2Query == true`; no `*-query.model` in the output (test-plan #TP-4)
- [x] 2.3 Add unit test: ASM2QUERY listed without PSM2ASM — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: YAML listing `ASM2QUERY` but not `PSM2ASM` / pipeline run / the run succeeds; stage skipped; no query artifact (test-plan #TP-5)
- [x] 2.4 Add unit test: Zeta ASM2QUERY without ASM2EXPRESSION skipped — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: YAML listing `PSM2ASM`, `ASM2QUERY`, not `ASM2EXPRESSION` / pipeline run / the run succeeds; stage skipped with a WARN; no query file (test-plan #TP-56)
- [x] 2.5 Add unit test: Zeta example config boots (JudoModelLoader) — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: Northwind ESM, `judo-pipeline-examples/configs/pipeline-full.yaml` / Zeta pipeline run, then Guice `JudoModelLoader.loadFromDirectory` (test scope, `loadKeycloak=false`) and `QueryModelPersistence` load / the loader succeeds; `-query.model` present; 0 unresolved references (test-plan #TP-60)
- [x] 2.6 Add unit test: YamlConfigLoader stage names, keys and example configs — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: YAML maps with (a) every stage `ConfigTranslator` maps, (b) `asm2query`, (c) an unknown name, (d) every `judo-pipeline-examples/configs/*.yaml`, (e) `jsl2psm`, (f) upper-case `ASM2RDBMS` with `enabled: false` and dialect `hsqldb` / `YamlConfigLoader` load / (a), (b), (d) load; (c) throws `ConfigException` naming the stage; (e) throws "not supported by this workflow"; (f) keeps `enabled=false` and the dialect (test-plan #TP-61)
- [x] 2.7 Add unit test: ETL single-stage adapter ignores ASM2QUERY — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: `EtlTransformationAdapter` targeting `PSM2ASM` / adapter run / `ignoreAsm2Query == true`; no `QueryModel` in the context (test-plan #TP-50)
- [x] 2.8 Add unit test: parallel mode: stage after last parallel block, equivalent runs — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: Northwind, `runInParallel=true`, two runs / pipeline runs / the query stage starts after the last parallel block (expression validation included) ends (metrics timestamps); `PipelineComparator` reports the two query artifacts EQUIVALENT (test-plan #TP-51)
- [x] 2.9 Add unit test: comparator equivalent vs different — copy harness glue from runtime/judo-tatami-pipeline/judo-pipeline-core/src/test/java/hu/blackbelt/judo/pipeline/core/ConfigTranslatorTest.java (comparator: judo-pipeline-testing/.../PipelineComparatorTest.java; workflow: judo-tatami-workflow-pipeline/.../PsmDefaultWorkflowTest.java); Triple: (a) two parallel builds; (b) one build with a `dataQueries` entry removed / `PipelineComparator` / (a) EQUIVALENT (aliases, `Target.index` and root order ignored); (b) DIFFERENT, naming the missing key (test-plan #TP-52)
