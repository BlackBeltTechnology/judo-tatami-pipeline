## Context

`judo-tatami-pipeline/AGENTS.md` is the primary reference document for agents and contributors working across the JUDO transformation pipeline. It currently only covers the backend chain (ESM→PSM→ASM→RDBMS/Script/Keycloak/Expression). Two major pipelines are undocumented: the UI client pipeline (`judo-tatami-client`) and the JSL language front-end (`judo-tatami-jsl`). Additionally, three module entries reference directories that no longer exist on disk.

## Goals / Non-Goals

**Goals:**
- Make AGENTS.md accurate and complete for all 4 tatami repos
- Add all missing modules to the pipeline diagram, directory structure, and module table
- Remove stale entries pointing to non-existent directories
- Clarify the multi-repo nature of the pipeline

**Non-Goals:**
- Copying deep Zeta compliance notes or ETL conversion patterns from sub-module AGENTS.md files (those remain in their respective repos)
- Documenting internal implementation details of the added modules
- Changing any code

## Decisions

**Decision: Single `AGENTS.md` file, no splitting**
- This file is the aggregated cross-repo view. Keeping it as one file makes it easy for agents to load full pipeline context in a single read.
- Alternatives considered: separate section files per repo — rejected as it would require agents to know which file to read.

**Decision: Add repo-mapping note, don't restructure directory tree by repo**
- The directory structure section lists modules logically by pipeline stage, not by which git repo they live in. This is more useful for understanding transformation flow.
- A brief note at the top of each new section clarifies the source repo.

**Decision: Remove stale northwind/itest entries without replacement**
- `judo-tatami-northwind-esm`, `judo-tatami-northwind-psm`, and `judo-tatami-itest` are listed in the directory structure but don't exist on disk in `judo-tatami/`. Removing them prevents confusion. If they still exist elsewhere or were renamed, they can be re-added when confirmed.

## Risks / Trade-offs

- [Risk: Missing context about ui2client] The `judo-tatami-ui2client` module is referenced in `judo-tatami-client/AGENTS.md` but doesn't exist on disk. → Mitigation: Do not add it; only document modules that actually exist.
- [Risk: AGENTS.md grows too large] Each new section adds content. → Acceptable: the document is already comprehensive; these additions are proportional.

## Open Questions

(none — scope is fully bounded to observable filesystem state)
