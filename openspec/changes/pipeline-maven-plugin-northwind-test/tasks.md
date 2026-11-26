## 1. Module Setup

- [x] 1.1 ~~Create `judo-pipeline-maven-plugin-test/pom.xml`~~ — exists: created by yaml-pipeline-adoption-blockers (D3, transformations-only: Zeta execution, `etl-engine` profile). This change extends it with the generator part
- [x] 1.2 ~~Gate the generator executions behind an `integration-test` profile in the existing module (the module itself is in the default `modules` profile, its transformations-only run is fast)~~ — superseded by yaml-pipeline-generators (JNG-6452): the generator executions run in the DEFAULT build of `judo-pipeline-maven-plugin-test` (D8): an `integration-test` profile would never run in CI
- [x] 1.3 Configure `maven-dependency-plugin` to unpack Northwind ESM model to `target/classes/esm/` — done by yaml-pipeline-adoption-blockers (D3)

## 2. Pipeline Plugin Configuration

- [x] 2.1 Create `pipeline.yaml` — all ESM-path stages enabled, RDBMS dialects hsqldb+postgresql, generators for SDK, REST, and fullstack template with engine/after/uris/templateParameters — done by yaml-pipeline-generators (JNG-6452): `src/test/pipeline/pipeline-zeta-generators.yaml`: all ESM-path stages, SDK, JAX-RS, React (+ override dir) and an ESM test template; the fullstack project template is replaced by the in-module ESM template (rank 11 otherwise)
- [x] 2.2 Configure `judo-pipeline-maven-plugin:execute` in pom.xml — `esm` pointing to unpacked Northwind model, `destination` for model save, `config` pointing to pipeline.yaml — done by yaml-pipeline-generators (JNG-6452): `execute-northwind-zeta-generators` execution (esm, destination, config)
- [x] 2.3 ~~Add all required plugin dependencies — Northwind ESM, all metamodel JARs, all transformation JARs, generator engine JARs, template JARs~~ — superseded by yaml-pipeline-generators (JNG-6452): template artifacts are not plugin dependencies: they are resolved with their transitive dependencies from `uris` (D4); the plugin realm guard rejects template jars as plugin dependencies

## 3. Generator Template Dependencies

- [x] 3.1 ~~Add PSM SDK generator template JARs as plugin dependencies (`judo-psm-generator-sdk-core-common`, `judo-psm-generator-sdk-core-api`)~~ — superseded by yaml-pipeline-generators (JNG-6452): SDK template jars come from `mvn:` `uris` (versions are root-pom properties), not from plugin dependencies
- [x] 3.2 ~~Add PSM REST generator template JARs (`judo-psm-generator-jaxrs-common`, `judo-psm-generator-jaxrs-api`)~~ — superseded by yaml-pipeline-generators (JNG-6452): JAX-RS template jars (common, api and impl) come from `mvn:` `uris`, not from plugin dependencies
- [x] 3.3 ~~Add ESM fullstack project template JARs (`judo-esm-fullstack-project-template-common`, `judo-esm-fullstack-project-template-application`)~~ — superseded by yaml-pipeline-generators (JNG-6452): `judo-esm-fullstack-project-template` (rank 10) would make the pipeline rank 11 (D8); covered by an in-module ESM test template and the manual rackinspect / product run
- [x] 3.4 Add version properties to parent POM dependency management if not already present — done by yaml-pipeline-generators (JNG-6452): root-pom properties `judo-psm-generator-sdk-core-version`, `judo-psm-generator-jaxrs-version`, `judo-ui-react-template-version`, `judo-ui-typescript-rest-template-version`, `judo-generator-commons-version`

## 4. Verification

- [x] 4.1 `maven-verifier-plugin` checks that model files exist — done by yaml-pipeline-adoption-blockers (`src/test/verifier/verification-zeta.xml`); the generator checks 4.2-4.4 extend it
- [x] 4.2 Add verification for `target/generated-sources/sdk/` directory — done by yaml-pipeline-generators (JNG-6452): `verification-zeta-generators.xml`: SDK files under `target/generated-sources/sdk`
- [x] 4.3 Add verification for `target/generated-sources/rest/` directory — done by yaml-pipeline-generators (JNG-6452): `verification-zeta-generators.xml`: JAX-RS files under `target/generated-sources/jaxrs`
- [x] 4.4 ~~Add verification for `target/generated-project/` directory~~ — superseded by yaml-pipeline-generators (JNG-6452): no fullstack project is generated (see 3.3); the ESM test-template output under `target/generated-sources/esm` is verified instead
- [x] 4.5 ~~Run `mvn compile -Pintegration-test` and verify build succeeds end-to-end~~ — superseded by yaml-pipeline-generators (JNG-6452): no profile: the default `mvn verify` / `./project.py` build of `judo-pipeline-maven-plugin-test` runs the generators and the verifiers (D8)

## 5. Documentation

- [x] 5.1 Update AGENTS.md with integration test run instructions — done by yaml-pipeline-generators (JNG-6452): `judo-pipeline-maven-plugin-test/AGENTS.md` describes the executions and verifiers
- [x] 5.2 Add comments in pipeline.yaml explaining generator phase scheduling — done by yaml-pipeline-generators (JNG-6452): header comments of `pipeline-zeta-generators.yaml` explain the phase scheduling
