# AGENTS.md — `judo-pipeline-maven-plugin-test`

Reactor itest (packaging `jar`, install/deploy skipped, not published). Proves at Maven level what the
unit tests cannot: that `judo-pipeline:execute` writes the model files into `destination`.
Listed in the `modules` profile of the parent `pom.xml` right after `judo-pipeline-maven-plugin`; the reactor
builds the plugin (and the ETL aggregate) first. Two executions run transformations only; the generators execution
(`execute-northwind-zeta-generators` + `generate-northwind-zeta-sdk`, default build, no profile) generates SDK, JAX-RS,
React and ESM test-template sources from Northwind. See change: yaml-pipeline-generators.

| File | Purpose |
| --- | --- |
| `pom.xml` | Unpacks the Northwind ESM (`maven-dependency-plugin`, `generate-resources`) to `target/classes/esm`; `judo-pipeline-maven-plugin:execute` `execute-northwind-zeta` (integration-test, not compile: parent `javadoc:aggregate-jar` forks compile over the reactor before the plugin is built) → `target/generated-resources/model-zeta`; `maven-verifier-plugin` `verify-model-files-zeta` (verify). Profile `etl-engine` (off by default) adds `execute-northwind-etl` with plugin dependency `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`, `${project.version}`, the migration-guide snippet) → `model-etl`, verified by `verify-model-files-etl`. See change: yaml-pipeline-adoption-blockers. Extra execution `execute-northwind-zeta-model-version` (`<modelVersion>1.2.3</modelVersion>`, same yaml, destination `model-zeta-version`) and verifier `verify-model-version-zeta` (TP-9). See change: yaml-pipeline-output-parity. Plus (yaml-pipeline-generators): `maven-resources-plugin` `filter-generators-pipeline` (generate-resources) copies the two generators YAMLs filtered to `target/pipeline`; `judo-pipeline:execute` `execute-northwind-zeta-generators` (integration-test) → `model-zeta-generators` + `target/generated-sources/{sdk,jaxrs,ui-react,esm}`; `judo-pipeline:generate` `generate-northwind-zeta-sdk` (post-integration-test) → `sdk-generate`; verifiers `verify-generators-zeta` and `verify-generate-zeta`. No classpath: entry was needed; jaxrs-api needs jaxrs-impl in `uris` (rackinspect lists it too). See change: yaml-pipeline-generators. |
| `src/test/pipeline/pipeline-zeta.yaml` | `engine: ZETA`, `validation.enabled: true`, stages esm2psm, psm2asm, psm2measure, asm2expression, asm2rdbms (dialects `hsqldb`, `postgresql`), rdbms2liquibase; no generators. |
| `src/test/pipeline/pipeline-etl.yaml` | Same stages with `engine: ETL`. |
| `src/test/verifier/verification-zeta.xml` | TP-26: `northwind-` `-esm.model`, `-psm.model`, `-asm.model`, `-rdbms_<dialect>.model`, `-liquibase_<dialect>.changelog.xml` (both dialects) exist in `model-zeta`. The default-execution hsqldb changelog `<contains>` `full and \d+\.\d+\.\d+\.\d{8}_\d{6}_SNAPSHOT` (project version normalized; `<contains>` is a regex). See change: yaml-pipeline-output-parity. |
| `src/test/verifier/verification-etl.xml` | TP-30: the same files in `model-etl` (profile `etl-engine`). |
| `src/test/verifier/verification-zeta-version.xml` | TP-9: `model-zeta-version` `northwind-rdbms_hsqldb.model` contains `version="1\.2\.3"`, `northwind-liquibase_hsqldb.changelog.xml` contains `context="full and 1\.2\.3"` (regex: dots escaped). See change: yaml-pipeline-output-parity. |
| `src/test/pipeline/pipeline-zeta-generators.yaml` | TP-26 input: ZETA, `parallel: true`, esm2ui on, hsqldb only; generators `psm-sdk` (sdk-core common + api), `psm-jaxrs` (common + api + impl, `contextAccessor` `StoredVariableHelper`), `ui-react` (`mvn:judo-ui-react` + `src/test/ui-react-override`, `applications: [Admin]`), `esm-e2e` (`src/test/esm-template`); `${…-version}` placeholders filled by resource filtering (the plugin expands YAML `${…}` from model properties only, not `-D`); header comments document the phase scheduling. Template parameters copied from rackinspect sdk / rest / frontend-react poms. See change: yaml-pipeline-generators. |
| `src/test/pipeline/pipeline-zeta-generate.yaml` | TP-27 input: only `psm-sdk` (same templates and parameters) with its own `targetDirectory` `target/generated-sources/sdk-generate`, run by `generate-northwind-zeta-sdk` (`pipeline.generator=psm-sdk`) on the models saved by TP-26. Filtered like the other generators YAML. See change: yaml-pipeline-generators. |
| `src/test/esm-template/` | Test template of the `esm-e2e` generator: `esm-e2e.yaml` descriptor, `esm/model.hbs` (`ESM-E2E-MODEL=<model>`), `esm/actor.hbs` (`ESM-E2E-ACTOR=<actor>`, one file per actor type). See change: yaml-pipeline-generators. |
| `src/test/ui-react-override/actor/README.md.hbs` | Overrides one real template of `judo-ui-react` (`actor/README.md.hbs`) with the marker `PIPELINE-E2E-OVERRIDE-MARKER`; proves later `uris` win. See change: yaml-pipeline-generators. |
| `src/test/verifier/verification-zeta-generators.xml` | TP-26: models in `model-zeta-generators`, SDK `OrderDao.java` + `Order.java`, JAX-RS `OrderInfo` / `OrderInfoImpl`, React `App.tsx`, `package.json` (`pipeline-e2e/admin-frontend` = templateParameters reached), `README.md` override marker, `esm/model.txt`, `esm/Admin/actor.txt`. See change: yaml-pipeline-generators. TP-33 (adopt-yaml-pipeline): `northwind-ui.model` `<contains>` regex (escaped parens) = changeShipment `OperationFormCallAction` on `_bkO1JzSTEeuqJdxygIlDEw` output page targets `InternalUser/(esm/_sRFjSvKfEeqHK7TZJcAcOA)/OperationUnmappedInputPageDefinition` (JNG-6004 self-target fix from feature judo-tatami-client; fails on develop client). See change: adopt-yaml-pipeline. |
| `src/test/verifier/verification-zeta-generate.xml` | TP-27: the same SDK spot files in `sdk-generate`, identical `package …entities.order;` marker. See change: yaml-pipeline-generators. |

## Known blocker — ETL execution (TP-30)

`mvn -Petl-engine verify` fails in `execute-northwind-etl` at esm2psm: `Method 'normalizeCompoundImplId' not
found for: Native (hu.blackbelt.judo.tatami.esm2psm.zeta.extensions.TransformationHelper)`.
`judo-tatami-esm2psm-etl` `id.eol:7` calls a static method through `Native("…")`; Epsilon 2.8
`EolNativeType.getJavaClass()` loads the class with `ClassLoader.getSystemClassLoader()`, which cannot see
a Maven plugin's class realm (the same run passes on a plain classpath, e.g. `ContextInjectionParityTest`
TP-19). Needs a fix upstream (judo-tatami `esm2psm-etl`, or the Epsilon runtime); enable the profile in the
default build once it is fixed. The partial models of the failed run are still saved (`model-etl`).
