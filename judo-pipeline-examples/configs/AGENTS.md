# AGENTS.md — `judo-pipeline-examples/configs`

Reference `pipeline.yaml` files shipped as a resource artifact (no Java).

| File | Purpose |
| --- | --- |
| `pipeline-benchmark.yaml` | Benchmark config for the `pipeline:benchmark` Maven goal. `engine: ZETA`, `parallel: false` for reproducible runs; stages `esm2psm`, `psm2asm`, `psm2measure`, `asm2rdbms` (hsqldb), no generators. Metrics go to `benchmark-pipeline-metrics.json`. |
| `pipeline-comparison.yaml` | ETL↔Zeta comparison config. Header comment: `engine: ETL` needs `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) as plugin dependency. See change: split-etl-artifacts. |
| `pipeline-full.yaml` | Full pipeline, all stages: every stage the runtime file contract needs (`esm2psm`, `psm2asm`, `psm2measure`, `asm2expression`, `asm2rdbms` with dialects, `rdbms2liquibase`, keycloak / script stages) plus `asm2query` (writes `<name>-query.model`; needs `asm2expression`). Booted by `PersistedQueryBootTest`. See change: persisted-query-model. `generators:` migrated to the D6 schema (`name`, `engine: psm`, `type`, `uris` as `mvn:` coordinates with `${judo-psm-generator-*-version}` placeholders, `targetDirectory`, `templateParameters`): psm-sdk, psm-jaxrs, psm-restassured. See change: yaml-pipeline-generators. |
| `pipeline-minimal.yaml` | Minimal stage set. Header comment: `engine: ETL` needs `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) as plugin dependency. See change: split-etl-artifacts. |
| `pipeline-rest-only.yaml` | REST-only generator set. Generators migrated to the D6 schema (same psm-sdk / psm-jaxrs / psm-restassured entries as `pipeline-full.yaml`). See change: yaml-pipeline-generators. |
| `pipeline-ui-only.yaml` | UI-only stages/generators. Generator migrated to the D6 schema (`engine: ui`, `type: ui-react`, `mvn:` URI with `${judo-ui-react-template-version}`). See change: yaml-pipeline-generators. |

All six files are in the loader's map form (`stages:` is a map keyed by stage name; `YamlConfigLoader` rejects the list form). `jsl2psm` / `jsl2ui` are not supported by this workflow and are not listed. Every file is loaded by `YamlConfigLoaderStagesTest`. See change: persisted-query-model.

The example generators reference version properties (`judo-psm-generator-sdk-core-version`, `judo-psm-generator-jaxrs-version`, `judo-psm-generator-restassured-version`, `judo-ui-react-template-version`) and `project.build.directory`; a test must define them (`YamlConfigLoaderStagesTest.EXAMPLE_PROPERTIES`, `ExampleConfigSupport.properties`). `YamlConfigLoaderTest` TP-30 loads and validates every file. See change: yaml-pipeline-generators.
