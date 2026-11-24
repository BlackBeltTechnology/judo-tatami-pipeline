## Why

We need an integration test that proves the new `judo-pipeline-maven-plugin` can produce a complete project from an ESM model — the same output that rackinspect and other real projects produce using the legacy `judo-tatami-workflow-maven-plugin`. Without this test, we have no confidence that the pipeline + generators-as-Work-classes architecture works end-to-end.

The test exercises: ESM model in → all transformation stages → all model artifacts saved → PSM/ESM generators produce SDK, REST, and project skeleton — all in one `pipeline:execute` invocation with generators running in parallel with transformations.

## What Changes

- **Extend the `judo-pipeline-maven-plugin-test` module** — it already exists with the transformations-only subset (Northwind ESM unpacked, `judo-pipeline:execute` with `engine: ZETA`, `maven-verifier-plugin` checks the model files; created by change yaml-pipeline-adoption-blockers, D3). This change narrows to the generator part: generators (SDK, REST, fullstack project template) run in the same `execute` invocation, gated behind the `integration-test` profile.
- **`pipeline.yaml`** — all ESM-path stages enabled, PSM generators (SDK, REST) and ESM fullstack project template generator defined dynamically with `engine`, `after`, `uris`, `templateParameters`.
- **Run via `judo-pipeline-maven-plugin:execute`** — new plugin goal, not legacy.
- **Verify output** — model files exist, generated source directories exist.
- **Gated behind `integration-test` profile** — doesn't slow default builds.

## Capabilities

### New Capabilities
- `northwind-integration-test`: Maven module exercising full pipeline (transformations + generators as Work classes) with Northwind ESM, producing model artifacts and generated project sources

## Impact

- New module added to parent POM under `integration-test` profile.
- Build time: full pipeline + generators, ~30-60s. Profile-gated.
- Validates the complete vertical slice: YAML config → PipelineMojo → PipelineFacade → Workflow (transformations + GeneratorWork) → model save.

## Expected Output

```
target/
├── generated-resources/model/
│   ├── northwind-psm.model
│   ├── northwind-asm.model
│   ├── northwind-rdbms_hsqldb.model
│   ├── northwind-rdbms_postgresql.model
│   ├── northwind-liquibase_hsqldb.changelog.xml
│   ├── northwind-liquibase_postgresql.changelog.xml
│   ├── northwind-measure.model
│   ├── northwind-expression.model
│   ├── northwind-script.model
│   ├── northwind-keycloak.model
│   ├── northwind-script2operation.jar
│   └── ...
│
├── generated-sources/sdk/               ← PSM SDK generator output
├── generated-sources/rest/              ← PSM REST generator output
└── generated-project/                   ← ESM fullstack template output
    ├── pom.xml
    ├── sdk/
    ├── rest/
    ├── internal/
    ├── app/
    └── ...
```

## Dependencies

- Requires **pipeline-mojo-facade-wiring** (PipelineMojo functional with ESM input + save).
- Requires **pipeline-generator-context-wiring** (GeneratorWork classes + phase scheduling).
