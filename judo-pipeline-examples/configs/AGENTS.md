# AGENTS.md — `judo-pipeline-examples/configs`

Reference `pipeline.yaml` files shipped as a resource artifact (no Java).

| File | Purpose |
| --- | --- |
| `pipeline-benchmark.yaml` | Benchmark-oriented config. |
| `pipeline-comparison.yaml` | ETL↔Zeta comparison config. Header comment: `engine: ETL` needs `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) as plugin dependency. See change: split-etl-artifacts. |
| `pipeline-full.yaml` | Full pipeline, all stages: every stage the runtime file contract needs (`esm2psm`, `psm2asm`, `psm2measure`, `asm2expression`, `asm2rdbms` with dialects, `rdbms2liquibase`, keycloak / script stages) plus `asm2query` (writes `<name>-query.model`; needs `asm2expression`). Booted by `PersistedQueryBootTest`. See change: persisted-query-model. |
| `pipeline-minimal.yaml` | Minimal stage set. Header comment: `engine: ETL` needs `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) as plugin dependency. See change: split-etl-artifacts. |
| `pipeline-rest-only.yaml` | REST-only generator set. |
| `pipeline-ui-only.yaml` | UI-only stages/generators. |

All six files are in the loader's map form (`stages:` is a map keyed by stage name; `YamlConfigLoader` rejects the list form). `jsl2psm` / `jsl2ui` are not supported by this workflow and are not listed. Every file is loaded by `YamlConfigLoaderStagesTest`. See change: persisted-query-model.
