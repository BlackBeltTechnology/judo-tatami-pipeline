# AGENTS.md — `judo-pipeline-examples/configs`

Reference `pipeline.yaml` files shipped as a resource artifact (no Java).

| File | Purpose |
| --- | --- |
| `pipeline-benchmark.yaml` | Benchmark-oriented config. |
| `pipeline-comparison.yaml` | ETL↔Zeta comparison config. Header comment: `engine: ETL` needs `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) as plugin dependency. See change: split-etl-artifacts. |
| `pipeline-full.yaml` | Full pipeline, all stages. |
| `pipeline-minimal.yaml` | Minimal stage set. Header comment: `engine: ETL` needs `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) as plugin dependency. See change: split-etl-artifacts. |
| `pipeline-rest-only.yaml` | REST-only generator set. |
| `pipeline-ui-only.yaml` | UI-only stages/generators. |
