# AGENTS.md — `judo-pipeline-testing/src/main/scripts`

Shell driver for the ETL-vs-Zeta full-pipeline comparison run, including the
cross-repo SNAPSHOT prerequisites that comparison needs on the local repository.

| File | Purpose |
|---|---|
| `run-comparison.sh` | Builds the seven upstream SNAPSHOT repos, then runs `FullPipelineComparisonTest` and renders the per-stage summary from `comparison-results.json` → see `run-comparison.sh.AGENTS.md`. |
