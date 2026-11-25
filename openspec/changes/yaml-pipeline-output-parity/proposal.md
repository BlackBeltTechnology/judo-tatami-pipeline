# Change: yaml-pipeline-output-parity (judo-tatami-pipeline slice)

Jira: JNG-6450 (UI model not saved) + JNG-6451 (`$MODEL_VERSION_PLACEHOLDER$` never replaced). Module-level slice of
the superproject change `openspec/changes/yaml-pipeline-output-parity/` (authority for design D1-D5 and the test plan).

## Why
The YAML pipeline (`judo-pipeline:execute`) output differs from the legacy server + client plugins in two ways:
the UI model files `<name>-ui.model` / `<name>-ui.json` are not saved, and the version placeholder stays in the ESM,
ASM, RDBMS models and the Liquibase changelogs.

## What Changes
- `DefaultWorkflowSave.saveModels` saves the UI model through `DefaultClientWorkflowSave.saveUiModel(false, ctx, dest)`
  (judo-tatami-client) in its own try/catch; a failure is logged as WARN with the file and the exception.
  New dependency `judo-tatami-workflow-pipeline` -> `judo-tatami-client-workflow` (no ETL/Epsilon artifact).
- New `ModelVersions` (`normalize`, `resolve`); `WorkflowHelper.normalizeVersion` delegates to it.
- `PipelineParameters` / `PipelineConfig` / `YamlConfigLoader` / `ConfigTranslator` carry an optional raw `modelVersion`.
- `AbstractPipelineWorkflow.loadEsmModel` replaces the placeholder on the ESM root (once per run, ESM only).
- `PipelineMojo`: no `defaultValue` on `modelVersion`; order parameter > YAML > `project.version`; logs
  `ESM model version: <root version>` after the run.
- Docs: `pipeline-yaml-reference.md`, `user-guide.md`, `migration-guide.md`.

## Impact
- Specs: `mojo-model-save` (ADDED: UI model save, failed UI save reported), `pipeline-model-version` (new).
- Compatibility: additive. Saved `-esm.model` now carries the concrete version (as the legacy output).
  `-DmodelVersion` (legacy server plugin) is NOT read by `judo-pipeline:execute`; use `-Dpipeline.modelVersion`.
- Rollback: revert the commit; no data or schema migration.
