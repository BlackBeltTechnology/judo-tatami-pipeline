# AGENTS.md — `helper-src` (test fixtures)

Sources of the two test helper jars; compiled at test time by `HelperJars` (not part of the Maven source roots).

| Path | Purpose |
| --- | --- |
| `a/fixture/a/` | `HelperA` (`@TemplateHelper`, `helperMarker` -> `helper-A:<name>`), `AccessorA` (`@ContextAccessor`, binds `accessorTag=A`). See change: yaml-pipeline-generators. |
| `b/fixture/b/` | `HelperB`, `AccessorB`: same, variant B. See change: yaml-pipeline-generators. |
