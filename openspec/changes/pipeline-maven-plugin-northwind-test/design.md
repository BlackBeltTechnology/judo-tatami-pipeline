## Context

The existing `judo-tatami-workflow-pipeline-maven-plugin-test` tests the legacy plugin but isn't in the active module list. Rackinspect's `application/model/pom.xml` shows the real-world pattern: run the workflow plugin, save models, then separate modules run generators. With the new architecture, a single `pipeline:execute` invocation handles both transformations and generators.

## Goals / Non-Goals

**Goals:**
- Create test module with Northwind ESM
- Produce all model artifacts via transformations
- Produce SDK and REST sources via PSM generators (as Work classes, parallel with transformations)
- Produce project skeleton via ESM fullstack template generator
- Verify key output files exist
- Profile-gated (`integration-test`)

**Non-Goals:**
- Compiling generated Java sources (downstream concern)
- UI React generation (requires additional UI template dependencies — add later)
- Comparing ETL vs Zeta output (comparison framework)
- Running the generated project

## Decisions

### 1. Single test module, one pipeline:execute invocation

**Decision:** One Maven module, one `pipeline:execute` goal execution, one `pipeline.yaml`. All stages and generators configured in a single file.

**Rationale:** Proves the new architecture works end-to-end. In rackinspect, this replaces 3+ separate plugin invocations (workflow + PSM generator + ESM generator).

### 2. pipeline.yaml with all stages and generators

**Decision:**

```yaml
engine: ZETA
parallel: true

stages:
  - name: esm2psm
    enabled: true
  - name: psm2asm
    enabled: true
  - name: psm2measure
    enabled: true
  - name: asm2expression
    enabled: true
  - name: asm2script
    enabled: true
  - name: asm2keycloak
    enabled: true
  - name: asm2rdbms
    enabled: true
    dialects:
      - name: hsqldb
        enabled: true
      - name: postgresql
        enabled: true
  - name: rdbms2liquibase
    enabled: true
  - name: script2operation
    enabled: true

generators:
  - name: sdk
    engine: psm
    type: psm-sdk-core
    after: esm2psm
    targetDirectory: ${project.build.directory}/generated-sources/sdk
    uris:
      - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:${judo-psm-generator-sdk-core-version}"
      - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-api:${judo-psm-generator-sdk-core-version}"
    templateParameters:
      generateOptionalTypes: "true"

  - name: rest
    engine: psm
    type: psm-jaxrs
    after: esm2psm
    targetDirectory: ${project.build.directory}/generated-sources/rest
    uris:
      - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-jaxrs-common:${judo-psm-generator-jaxrs-version}"
      - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-jaxrs-api:${judo-psm-generator-jaxrs-version}"

  - name: project-skeleton
    engine: esm
    type: fullstack-project
    targetDirectory: ${project.build.directory}/generated-project
    uris:
      - "mvn:hu.blackbelt.judo.template:judo-esm-fullstack-project-template-common:${judo-esm-fullstack-project-template-version}"
      - "mvn:hu.blackbelt.judo.template:judo-esm-fullstack-project-template-application:${judo-esm-fullstack-project-template-version}"
    templateParameters:
      groupId: hu.blackbelt.judo.tatami.test
      artifactId: northwind-test
      version: "${project.version}"

validation:
  enabled: true

metrics:
  enabled: true
```

### 3. Plugin dependencies include everything

**Decision:** The `judo-pipeline-maven-plugin` execution in pom.xml declares all needed dependencies: Northwind ESM model, all metamodels, all transformation modules, all generator engine + template JARs.

### 4. Verification via maven-verifier-plugin

**Decision:** Use `maven-verifier-plugin` to assert key output files exist. Lightweight — no custom test code.

## Risks / Trade-offs

**[Risk] Northwind model artifact availability** → Must match `judo-meta-esm-version` from parent POM. → Use same version property.

**[Risk] Build time** → Full pipeline + generators ~30-60s. → Profile-gated.

**[Risk] Generator template version alignment** → PSM generator SDK/REST and ESM fullstack template versions must be declared. → Use version properties from parent POM dependency management.
