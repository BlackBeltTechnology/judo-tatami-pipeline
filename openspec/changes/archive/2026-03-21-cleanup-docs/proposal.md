## Why

The project documentation is a mix of stale debris copied from `judo-tatami` (the parent repo) and newly generated docs from the `pipeline-aggregator` change. The root `README.md` has the wrong project name ("judo-tatami" instead of "judo-tatami-pipeline"), wrong badge URLs, and references non-existent files. Multiple `.adoc` files duplicate content that now exists as `.md` in `docs/`. The old `judo-tatami-workflow-pipeline-maven-plugin-docs/` directory documents Java 1.8 and the legacy plugin, while the project now requires Java 11+ and has a new unified `judo-pipeline-maven-plugin`. Users arriving at this repo get confused by contradictory information.

## What Changes

- **Delete** `README.adoc` — stale copy from judo-tatami with PlantUML diagrams, duplicated by README.md
- **Delete** `CONTRIBUTING.adoc` — generic template with an open TODO (JNG-3832), replaced by `docs/contributing.md`
- **Delete** `judo-tatami-workflow-pipeline-maven-plugin/README.adoc` — old plugin, superseded
- **Delete** `judo-tatami-workflow-pipeline-maven-plugin-docs/` directory — old AsciiDoc docs for old plugin (pages/index.adoc, _attributes.adoc), superseded by `docs/`
- **Rewrite** `README.md` — correct project name, module structure (8 new + 3 legacy modules), quick start with pipeline.yaml, link to all `docs/` files, correct engine names (ETL/ZETA/JAVA not EPSILON/DUAL), all 12 pipeline stages, build instructions, license
- **Update** `judo-tatami-workflow-pipeline-maven-plugin/README.md` — thin it out, point to main `docs/user-guide.md` and `docs/migration-guide.md`
- **Fix** `docs/transformation/README.md` — update engine naming from EPSILON/ZETA/DUAL to ETL/ZETA/JAVA, update Maven plugin references from old to new
- **Fix** `docs/transformation/esm2psm.md` — update Maven plugin reference to `judo-pipeline-maven-plugin`
- **Fix** `docs/transformation/asm2script.md` — update Maven plugin reference, fix "currently falls back to Epsilon" language
- **Fix** `docs/transformation/script2operation.md` — same as asm2script.md

## Capabilities

### New Capabilities

- `project-readme`: Root README.md accurately describing judo-tatami-pipeline — its purpose, module structure, quick start, and documentation index

### Modified Capabilities


## Impact

- `README.md`, `README.adoc`, `CONTRIBUTING.adoc` — root files
- `judo-tatami-workflow-pipeline-maven-plugin/README.adoc`, `judo-tatami-workflow-pipeline-maven-plugin/README.md` — old plugin module
- `judo-tatami-workflow-pipeline-maven-plugin-docs/` — entire directory deleted
- `docs/transformation/README.md`, `docs/transformation/esm2psm.md`, `docs/transformation/asm2script.md`, `docs/transformation/script2operation.md` — naming/reference fixes
- No code changes, no API changes, no build changes
