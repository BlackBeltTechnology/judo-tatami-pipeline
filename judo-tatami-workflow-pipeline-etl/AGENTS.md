# AGENTS.md — `judo-tatami-workflow-pipeline-etl`

`pom`-packaged aggregate (artifactId `judo-tatami-workflow-pipeline-etl`, version `${revision}`). No Java, no resources. Declare with `<type>pom</type>`.
Purpose: one dependency that makes `EpsilonPipelineWorkflow`, `engine: ETL` and DUAL (`TransformationMode`) runnable. Core `judo-tatami-workflow-pipeline` carries no Epsilon engine.

| File | Purpose |
| --- | --- |
| `pom.xml` | Aggregates 11 `-etl` add-ons, versions from parent dependencyManagement. Base (`${judo-tatami-base-version}`): `judo-tatami-psm2asm-etl`, `psm2measure-etl`, `asm2rdbms-etl`, `asm2keycloak-etl`, `rdbms2liquibase-etl`, `psm-validation-etl`, `asm-validation-etl`, `expression-asm-validation-etl`. Core (`${judo-tatami-version}`): `esm2psm-etl`, `esm-validation-etl`. Client (`${judo-tatami-client-version}`): `esm2ui-etl`. Consumers: `judo-pipeline-testing` (test scope), `judo-pipeline-maven-plugin` users with `engine: ETL` (plugin dependency). Without it: `EtlEngineMissingException` naming this artifact. See change: split-etl-artifacts. |
