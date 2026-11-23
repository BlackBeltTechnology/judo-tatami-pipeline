# AGENTS.md — `judo-pipeline-maven-plugin-test`

Reactor itest (packaging `jar`, install/deploy skipped, not published). Proves at Maven level what the
unit tests cannot: that `judo-pipeline:execute` writes the model files into `destination`.
Listed in the `modules` profile of the parent `pom.xml` right after `judo-pipeline-maven-plugin`; the reactor
builds the plugin (and the ETL aggregate) first. Transformations only, no generators.

| File | Purpose |
| --- | --- |
| `pom.xml` | Unpacks the Northwind ESM (`maven-dependency-plugin`, `generate-resources`) to `target/classes/esm`; `judo-pipeline-maven-plugin:execute` `execute-northwind-zeta` (integration-test, not compile: parent `javadoc:aggregate-jar` forks compile over the reactor before the plugin is built) → `target/generated-resources/model-zeta`; `maven-verifier-plugin` `verify-model-files-zeta` (verify). Profile `etl-engine` (off by default) adds `execute-northwind-etl` with plugin dependency `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`, `${project.version}`, the migration-guide snippet) → `model-etl`, verified by `verify-model-files-etl`. See change: yaml-pipeline-adoption-blockers. |
| `src/test/pipeline/pipeline-zeta.yaml` | `engine: ZETA`, `validation.enabled: true`, stages esm2psm, psm2asm, psm2measure, asm2expression, asm2rdbms (dialects `hsqldb`, `postgresql`), rdbms2liquibase; no generators. |
| `src/test/pipeline/pipeline-etl.yaml` | Same stages with `engine: ETL`. |
| `src/test/verifier/verification-zeta.xml` | TP-26: `northwind-` `-esm.model`, `-psm.model`, `-asm.model`, `-rdbms_<dialect>.model`, `-liquibase_<dialect>.changelog.xml` (both dialects) exist in `model-zeta`. |
| `src/test/verifier/verification-etl.xml` | TP-30: the same files in `model-etl` (profile `etl-engine`). |

## Known blocker — ETL execution (TP-30)

`mvn -Petl-engine verify` fails in `execute-northwind-etl` at esm2psm: `Method 'normalizeCompoundImplId' not
found for: Native (hu.blackbelt.judo.tatami.esm2psm.zeta.extensions.TransformationHelper)`.
`judo-tatami-esm2psm-etl` `id.eol:7` calls a static method through `Native("…")`; Epsilon 2.8
`EolNativeType.getJavaClass()` loads the class with `ClassLoader.getSystemClassLoader()`, which cannot see
a Maven plugin's class realm (the same run passes on a plain classpath, e.g. `ContextInjectionParityTest`
TP-19). Needs a fix upstream (judo-tatami `esm2psm-etl`, or the Epsilon runtime); enable the profile in the
default build once it is fixed. The partial models of the failed run are still saved (`model-etl`).
