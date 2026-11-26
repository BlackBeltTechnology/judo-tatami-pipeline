Implementation tasks are tracked in the superproject change `openspec/changes/yaml-pipeline-generators/tasks.md`
(module group 1, judo-tatami-pipeline). Status of this store's deltas:

## 1. Specs

- [x] 1.1 MODIFIED / REMOVED deltas for `pipeline-config`, `pipeline-maven-plugin`, `pipeline-generators`
- [x] 1.2 ADDED specs `pipeline-generator-execution`, `pipeline-generator-config`, `pipeline-generate-goal`
- [x] 1.3 Main specs `pipeline-config`, `pipeline-maven-plugin`, `pipeline-generators`: `## ADDED Requirements` → `## Purpose` + `## Requirements` so the deltas can be archived
- [x] 1.4 Remaining tasks of `pipeline-generator-context-wiring` and `pipeline-maven-plugin-northwind-test` marked done or superseded

## 2. Verify

- [x] 2.1 `openspec validate yaml-pipeline-generators --strict`
