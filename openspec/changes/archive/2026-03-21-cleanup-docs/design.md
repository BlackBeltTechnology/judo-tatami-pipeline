## Context

The `judo-tatami-pipeline` repo was originally scaffolded by copying boilerplate from `judo-tatami` (README.adoc, CONTRIBUTING.adoc, old plugin docs). Over time, the `pipeline-aggregator` change created a comprehensive `docs/` directory with user guide, API reference, architecture docs, etc. The old files were never cleaned up. The result is two parallel sets of documentation that contradict each other.

Current module structure on disk:

```
judo-tatami-pipeline/
├── judo-pipeline-api/                          # NEW — core interfaces
├── judo-pipeline-core/                         # NEW — execution engine
├── judo-pipeline-maven-plugin/                 # NEW — unified Maven plugin
├── judo-pipeline-generators/                   # NEW — generator adapters
├── judo-pipeline-testing/                      # NEW — comparison framework
├── judo-pipeline-performance/                  # NEW — benchmarking
├── judo-pipeline-examples/                     # NEW — example configs
├── judo-pipeline-scripts/                      # NEW — bash helpers
├── judo-tatami-workflow-pipeline/              # LEGACY — original workflow
├── judo-tatami-workflow-pipeline-maven-plugin/  # LEGACY — original Maven plugin
├── judo-tatami-workflow-pipeline-maven-plugin-test/ # LEGACY — plugin tests
├── judo-tatami-workflow-pipeline-maven-plugin-docs/ # LEGACY — AsciiDoc (DELETE)
└── docs/                                       # NEW — authoritative docs
```

## Goals / Non-Goals

**Goals:**
- Single source of truth: `README.md` + `docs/` directory
- README.md accurately describes what this project is and links to detailed docs
- Remove all stale `.adoc` files that duplicate or contradict `.md` docs
- Fix engine naming in `docs/transformation/` (EPSILON → ETL, DUAL not used)
- Fix plugin references in `docs/transformation/` (old plugin → new plugin)

**Non-Goals:**
- Rewriting the content of `docs/user-guide.md`, `docs/architecture.md`, etc. (already done by pipeline-aggregator)
- Changing any source code or build configuration
- Updating AGENTS.md (separate concern)
- Touching `.github/CIFLOW.adoc` (generic CI docs shared across repos)

## Decisions

**1. Delete `.adoc` files rather than converting them**

The `.md` equivalents already exist and are more comprehensive. Converting would produce duplicates. The `.adoc` files were generic templates copied at repo creation, not actively maintained.

**2. Keep `docs/transformation/` but fix references**

These files contain real technical content (ESM2PSM rule tables, implementation details) that is valuable. Only the Maven plugin references and engine naming need updating.

**3. Keep `judo-tatami-workflow-pipeline-maven-plugin/README.md` as a thin pointer**

The legacy module still exists in the build. Its README should say "this is the legacy plugin" and point users to the new `judo-pipeline-maven-plugin` via `docs/migration-guide.md`.

**4. README.md structure**

```
# judo-tatami-pipeline
## Introduction (what this is)
## Quick Start (pipeline.yaml + mvn config)
## Module Structure (table)
## Pipeline Stages (12 stages table)
## Transformation Engines (ETL/ZETA/JAVA)
## Documentation (links to docs/)
## Building
## License
```

## Risks / Trade-offs

- **[Risk] Old plugin docs still referenced externally** → The old plugin docs directory is linked from `pages/index.adoc` which may be consumed by an Antora docs site. Mitigation: the old plugin modules remain in the build; only the standalone docs directory is deleted. If Antora needs it, it can be restored from git history.
- **[Risk] Breaking git blame on README.md** → Full rewrite loses blame history. Acceptable for a README — content accuracy matters more than blame.
