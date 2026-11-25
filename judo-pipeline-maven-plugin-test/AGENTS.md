# AGENTS.md — `judo-pipeline-maven-plugin-test`

Reactor itest (packaging `jar`, install/deploy skipped, not published). Proves at Maven level what the
unit tests cannot: that `judo-pipeline:execute` writes the model files into `destination`.
Listed in the `modules` profile of the parent `pom.xml` right after `judo-pipeline-maven-plugin`; the reactor
builds the plugin (and the ETL aggregate) first. Transformations only, no generators.

| File | Purpose |
| --- | --- |
| `pom.xml` | Unpacks the Northwind ESM (`maven-dependency-plugin`, `generate-resources`) to `target/classes/esm`; `judo-pipeline-maven-plugin:execute` `execute-northwind-zeta` (integration-test, not compile: parent `javadoc:aggregate-jar` forks compile over the reactor before the plugin is built) → `target/generated-resources/model-zeta`; `maven-verifier-plugin` `verify-model-files-zeta` (verify). Profile `etl-engine` (off by default) adds `execute-northwind-etl` with plugin dependency `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`, `${project.version}`, the migration-guide snippet) → `model-etl`, verified by `verify-model-files-etl`. See change: yaml-pipeline-adoption-blockers. Extra execution `execute-northwind-zeta-model-version` (`<modelVersion>1.2.3</modelVersion>`, same yaml, destination `model-zeta-version`) and verifier `verify-model-version-zeta` (TP-9). See change: yaml-pipeline-output-parity. |
| `src/test/pipeline/pipeline-zeta.yaml` | `engine: ZETA`, `validation.enabled: true`, stages esm2psm, psm2asm, psm2measure, asm2expression, asm2rdbms (dialects `hsqldb`, `postgresql`), rdbms2liquibase; no generators. |
| `src/test/pipeline/pipeline-etl.yaml` | Same stages with `engine: ETL`. |
| `src/test/verifier/verification-zeta.xml` | TP-26: `northwind-` `-esm.model`, `-psm.model`, `-asm.model`, `-rdbms_<dialect>.model`, `-liquibase_<dialect>.changelog.xml` (both dialects) exist in `model-zeta`. The default-execution hsqldb changelog `<contains>` `full and \d+\.\d+\.\d+\.\d{8}_\d{6}_SNAPSHOT` (project version normalized; `<contains>` is a regex). See change: yaml-pipeline-output-parity. |
| `src/test/verifier/verification-etl.xml` | TP-30: the same files in `model-etl` (profile `etl-engine`). |
| `src/test/verifier/verification-zeta-version.xml` | TP-9: `model-zeta-version` `northwind-rdbms_hsqldb.model` contains `version="1\.2\.3"`, `northwind-liquibase_hsqldb.changelog.xml` contains `context="full and 1\.2\.3"` (regex: dots escaped). See change: yaml-pipeline-output-parity. |

## Known blocker — ETL execution (TP-30)

`mvn -Petl-engine verify` fails in `execute-northwind-etl` at esm2psm: `Method 'normalizeCompoundImplId' not
found for: Native (hu.blackbelt.judo.tatami.esm2psm.zeta.extensions.TransformationHelper)`.
`judo-tatami-esm2psm-etl` `id.eol:7` calls a static method through `Native("…")`; Epsilon 2.8
`EolNativeType.getJavaClass()` loads the class with `ClassLoader.getSystemClassLoader()`, which cannot see
a Maven plugin's class realm (the same run passes on a plain classpath, e.g. `ContextInjectionParityTest`
TP-19). Needs a fix upstream (judo-tatami `esm2psm-etl`, or the Epsilon runtime); enable the profile in the
default build once it is fixed. The partial models of the failed run are still saved (`model-etl`).
