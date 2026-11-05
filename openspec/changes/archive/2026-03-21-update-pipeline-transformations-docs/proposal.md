## Why

The `judo-tatami-pipeline/AGENTS.md` only documents the backend ESM/PSM/ASM transformation chain. The UI client pipeline (`esm2ui`, `ui-validation`) and the JSL language front-end pipeline (`jsl2psm`, `jsl2ui`) are entirely absent from the directory structure, pipeline diagram, and module table — giving agents and contributors an incomplete picture of the full transformation landscape.

## What Changes

- Add JSL pipeline entry point to the transformation diagram (`JSL → jsl2psm → PSM`, `JSL → jsl2ui → UI`)
- Add ESM→UI branch to the pipeline diagram (`ESM → esm2ui → UI Model`)
- Add 4 missing transformation modules to the Transformation Modules table:
  - `judo-tatami-esm2ui` (ESM → UI, ETL/Zeta dual engine)
  - `judo-tatami-ui-validation` (UI validation, Java)
  - `judo-tatami-jsl-jsl2psm` (JSL → PSM, ETL/Zeta dual engine)
  - `judo-tatami-jsl-jsl2ui` (JSL → UI, ETL/Zeta dual engine)
- Add missing Directory Structure sections for client and JSL pipelines
- Remove 3 stale entries that no longer exist on disk: `judo-tatami-northwind-esm`, `judo-tatami-northwind-psm`, `judo-tatami-itest`
- Add a repo-mapping note clarifying that transformations span 4 separate repos (judo-tatami, judo-tatami-base, judo-tatami-client, judo-tatami-jsl)
- Update Related Projects to include `judo-tatami-client`

## Capabilities

### New Capabilities

- `pipeline-docs`: Complete and accurate transformation pipeline reference documentation covering all 4 tatami repos (tatami, base, client, jsl), including JSL entry point, UI pipeline, correct module table, and repo mapping

### Modified Capabilities

(none — pure documentation update, no spec-level behavior changes)

## Impact

- `judo-tatami-pipeline/AGENTS.md` only
- No code changes, no API changes, no dependency changes
- Agents reading this file will now have complete context for the full transformation pipeline
