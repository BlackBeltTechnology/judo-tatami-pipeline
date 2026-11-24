## 1. Module Setup

- [x] 1.1 ~~Create `judo-pipeline-maven-plugin-test/pom.xml`~~ — exists: created by yaml-pipeline-adoption-blockers (D3, transformations-only: Zeta execution, `etl-engine` profile). This change extends it with the generator part
- [ ] 1.2 Gate the generator executions behind an `integration-test` profile in the existing module (the module itself is in the default `modules` profile, its transformations-only run is fast)
- [x] 1.3 Configure `maven-dependency-plugin` to unpack Northwind ESM model to `target/classes/esm/` — done by yaml-pipeline-adoption-blockers (D3)

## 2. Pipeline Plugin Configuration

- [ ] 2.1 Create `pipeline.yaml` — all ESM-path stages enabled, RDBMS dialects hsqldb+postgresql, generators for SDK, REST, and fullstack template with engine/after/uris/templateParameters
- [ ] 2.2 Configure `judo-pipeline-maven-plugin:execute` in pom.xml — `esm` pointing to unpacked Northwind model, `destination` for model save, `config` pointing to pipeline.yaml
- [ ] 2.3 Add all required plugin dependencies — Northwind ESM, all metamodel JARs, all transformation JARs, generator engine JARs, template JARs

## 3. Generator Template Dependencies

- [ ] 3.1 Add PSM SDK generator template JARs as plugin dependencies (`judo-psm-generator-sdk-core-common`, `judo-psm-generator-sdk-core-api`)
- [ ] 3.2 Add PSM REST generator template JARs (`judo-psm-generator-jaxrs-common`, `judo-psm-generator-jaxrs-api`)
- [ ] 3.3 Add ESM fullstack project template JARs (`judo-esm-fullstack-project-template-common`, `judo-esm-fullstack-project-template-application`)
- [ ] 3.4 Add version properties to parent POM dependency management if not already present

## 4. Verification

- [x] 4.1 `maven-verifier-plugin` checks that model files exist — done by yaml-pipeline-adoption-blockers (`src/test/verifier/verification-zeta.xml`); the generator checks 4.2-4.4 extend it
- [ ] 4.2 Add verification for `target/generated-sources/sdk/` directory
- [ ] 4.3 Add verification for `target/generated-sources/rest/` directory
- [ ] 4.4 Add verification for `target/generated-project/` directory
- [ ] 4.5 Run `mvn compile -Pintegration-test` and verify build succeeds end-to-end

## 5. Documentation

- [ ] 5.1 Update AGENTS.md with integration test run instructions
- [ ] 5.2 Add comments in pipeline.yaml explaining generator phase scheduling
