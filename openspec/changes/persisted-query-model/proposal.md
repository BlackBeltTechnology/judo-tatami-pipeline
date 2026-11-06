## Why

The runtime boots from a persisted query model instead of rebuilding it from JQL (master change
`openspec/changes/persisted-query-model` in the judo-ng superproject). `judo-tatami-pipeline` is the Zeta build path
and carries the `default-workflow` workflow copy, so it has to produce `<name>-query.model` next to the ASM model,
let `pipeline.yaml` switch the stage, and compare the artifact between runs. This module is rank 10 and consumes
the rank-7 `judo-tatami-asm2query` API.

## What Changes

- Add `PipelineStage.ASM2QUERY` and map it in `ConfigTranslator` to `ignoreAsm2Query` (absent or disabled stage =
  ignored).
- `YamlConfigLoader` (`judo-pipeline-api`) accepts exactly the stages `ConfigTranslator` maps plus `asm2query`,
  instead of the hard-coded `esm2psm`/`psm2asm`/`asm2rdbms` set (stage-name validation only; unknown names still
  throw `ConfigException` naming the stage; `jsl2psm` / `jsl2ui` throw "not supported by this workflow"), so
  `asm2query` can be configured from YAML (U6). It reads each stage's settings under its original key, so an
  upper-case key keeps `enabled` and `dialects`. `PipelineAggregatorImpl`'s "Valid stages" message lists the same
  set.
- All six `judo-pipeline-examples/configs/*.yaml` move to the loader's map form and each loads.
  `pipeline-full.yaml` lists every stage the runtime file contract needs (`esm2psm`, `psm2asm`, `psm2measure`,
  `asm2expression`, `asm2rdbms`, `rdbms2liquibase`, plus the keycloak/script stages) and `asm2query`, so its output
  is bootable.
- `AbstractPipelineWorkflow` creates `Asm2QueryWork` directly and runs it as its own sequential step after the last
  parallel block ("Expression Validation and RDBMS/Script post-processing"), in both execution modes, never
  concurrently with Epsilon expression validation. It needs the `ExpressionModel` created in the same run: without
  one, or over a preloaded one, the stage is skipped with a WARN. It is also skipped when `psm2asm` is ignored.
- `PipelineParameters` and `DefaultWorkflowSetupParameters` gain `ignoreAsm2Query`. `PipelineMojo` gets NO new
  parameter: it takes the stage from the YAML and hands the derived flag to the workflow and to
  `DefaultWorkflowSave`; `EtlTransformationAdapter.configureEsmStageIgnores`
  sets it for every non-target stage.
- `WorkflowHelper` / `AbstractTatamiPipelineWorkflow` / `DefaultWorkflowSave` in `judo-tatami-workflow-pipeline`
  get the legacy-workflow behaviour of the `judo-tatami` change: `createAsm2QueryWork`, `ignoreAsm2Query` (default
  `false`), query file written last and only if the expression model was saved, stale query file deleted.
- Only the three `default-workflow` mojos (`DefaultWorkflowMojo`, `EsmDefaultWorkflowMojo`,
  `PsmDefaultWorkflowMojo`) get an `ignoreAsm2Query` parameter (default `false`).
- `PipelineComparator` excludes `*-query.model` from the textual comparison and compares it per key in every mode
  (`STRICT` included), ignoring aliases, `Target.index` and root order.
- Boot test: the Zeta pipeline runs on Northwind ESM with `pipeline-full.yaml`; the output is loaded with the Guice
  `JudoModelLoader.loadFromDirectory` (`loadKeycloak=false`: its Keycloak branch reads the Liquibase file, an
  existing bug out of scope) and the query file is restored with `QueryModelPersistence` (0 unresolved
  references).
- Pipeline end-to-end test: Northwind with `ASM2EXPRESSION` and `ASM2QUERY` listed writes the query file, which
  `QueryModelPersistence` and `QueryIndex` restore with equality.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `pipeline-api`: `PipelineStage.ASM2QUERY`.
- `pipeline-config`: `ConfigTranslator` mapping to `ignoreAsm2Query`, `YamlConfigLoader` stage names (mapped stages plus
  `asm2query`, JSL stages rejected, original-key settings), bootable example configs.
- `pipeline-maven-plugin`: `PipelineMojo` stage control and save (no new parameter), `ignoreAsm2Query` on the three
  `default-workflow` mojos.
- `pipeline-comparison`: per-key comparison of the query artifact in every mode, excluded from the textual one.
- `unified-pipeline-workflow`: stage list, placement after the last parallel block, skip rules (no expression model of the run, preloaded), `EtlTransformationAdapter`
  ignores, workflow copy and save.

## Impact

- Files / packages:
  - `judo-pipeline-api`: `PipelineStage`, `YamlConfigLoader` (accepted stage names, original-key settings), `PipelineAggregatorImpl` ("Valid stages" message).
  - `judo-pipeline-core`: `ConfigTranslator`.
  - `judo-pipeline-examples`: all six `configs/*.yaml` (map form; `pipeline-full.yaml` bootable).
  - `judo-pipeline-maven-plugin`: `PipelineMojo`.
  - `judo-pipeline-testing`: `PipelineComparator`.
  - `judo-tatami-workflow-pipeline`: `AbstractPipelineWorkflow`, `PipelineParameters`, `WorkflowHelper`,
    `AbstractTatamiPipelineWorkflow`, `DefaultWorkflowSetupParameters`, `DefaultWorkflowSave`,
    `EtlTransformationAdapter`.
  - `judo-tatami-workflow-pipeline-maven-plugin`: the three `default-workflow` mojos.
  - Per-directory `AGENTS.md` rows of the changed files.
- Dependencies: new dependency on `judo-tatami-asm2query` (rank 7, `judo-tatami-base`); new test-scope dependency on
  `judo-runtime-core-guice` for the boot test, so `project-meta.yml` gains `judo-runtime-core` in this module's
  `dependencies` (rank stays 10).
- Rank: 10. Needs ranks 4 (`judo-meta-query`), 7 (`judo-tatami-asm2query`) and 9 (`judo-tatami` workflow behaviour
  that the copy mirrors) built first.
- Compatibility: `ASM2QUERY` is additive; `YamlConfigLoader` now accepts every stage `ConfigTranslator` maps (previously
  three), so stages that never ran from a YAML config may surface latent failures. A Zeta `pipeline.yaml` that does not list it writes no query artifact, as
  for any unlisted stage; the `default-workflow` mojos default to writing it.
- Rollback: leave `asm2query` out of `pipeline.yaml`, set `ignoreAsm2Query=true` on the `default-workflow` mojos, or
  delete the `<name>-query.model` file; the runtime then builds the query model at boot.
