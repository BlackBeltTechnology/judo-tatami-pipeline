## Context

The current pipeline has 6 sequential phases with parallelism within each phase. Generators run after all phases complete, sequentially. Generator adapters use reflection to call generator engines because they can't compile-time depend on them.

Generator engines (`PsmGenerator.execute()`, `EsmGenerator.execute()`) already accept in-memory model objects (`PsmModel`, `EsmModel`). They don't need file paths. The `TransformationContext` is a `ConcurrentMap` — thread-safe for parallel reads.

The workflow engine (`WorkFlowEngine`) already supports `ParallelFlow` and `SequentialFlow` composition. Adding generator Work instances to existing parallel phases is straightforward.

PSM validation is currently in Phase 1 (alongside ESM validation), but the PSM model only exists after `esm2psm` in Phase 2 — this is a scheduling bug.

## Goals / Non-Goals

**Goals:**
- Create a generic `GeneratorWork` class that dispatches to PSM/ESM/UI generator engines
- Schedule generators into the right parallel phase based on `after` dependency
- Read models from `TransformationContext` — zero file I/O for model access
- Make generators fully configurable from `pipeline.yaml` (engine, type, URIs, parameters)
- Fix PSM validation to run after `esm2psm`

**Non-Goals:**
- Changing generator engine APIs (`PsmGenerator`, `EsmGenerator`, etc.)
- Supporting custom generator engine types beyond PSM, ESM, UI
- Removing the `judo-pipeline-generators` module (can be deprecated separately)
- Template checksum validation or gitignore synchronization (Mojo-level concerns)

## Decisions

### 1. One generic GeneratorWork class, not per-engine subclasses

**Decision:** A single `GeneratorWork extends AbstractTransformationWork` class that switches on the `engine` field to call the appropriate generator engine.

```java
public class GeneratorWork extends AbstractTransformationWork {
    private final GeneratorWorkConfig config;

    public void execute() throws Exception {
        switch (config.getEngine()) {
            case "psm" -> executePsmGenerator();
            case "esm" -> executeEsmGenerator();
            case "ui"  -> executeUiGenerator();
            default -> throw new IllegalArgumentException("Unknown engine: " + config.getEngine());
        }
    }
}
```

**Rationale:** The generator pattern is identical across engines — resolve URIs → create `ModelGeneratorContext` → call `XxxGenerator.generateToDirectory()`. A single class with engine dispatch is simpler than 3 subclasses with 95% identical code.

### 2. `after` field determines phase placement

**Decision:** Each generator config has an `after` field naming the stage it depends on. The workflow scheduler places the generator Work into the first parallel phase after that stage completes.

| `after` value | Phase placement | Why |
|---|---|---|
| (empty/null) | Phase 2 (alongside esm2psm) | Default: ESM model available from start |
| `esm2psm` | Phase 4 (alongside psm2asm) | PSM model ready |
| `psm2asm` | Phase 6 (alongside asm2* stages) | ASM model ready |
| `esm2ui` | Phase 7 (post-processing) | UI model ready |
| `asm2rdbms` | Phase 7 (post-processing) | RDBMS model ready |

**Rationale:** Explicit dependency declaration. The user controls when generators run. No magic inference needed.

### 3. Direct compile-time dependency on generator engines

**Decision:** `judo-tatami-workflow-pipeline` gains compile-time dependencies on `judo-psm-generator-engine`, `judo-esm-generator-engine`, `judo-ui-generator-engine`, and `judo-generator-commons`. `GeneratorWork` calls generator APIs directly — no reflection.

**Rationale:** The workflow pipeline already depends on all transformation modules. Adding generator engines is consistent. Eliminates all reflection complexity.

**Alternatives considered:**
- *Keep reflection*: Fragile, hard to debug, no compile-time safety. Rejected.
- *Generator engines as optional dependencies*: Adds ClassNotFound risk at runtime. Not worth the complexity.

### 4. Template URIs resolved by GeneratorWork

**Decision:** `GeneratorWork` resolves template URIs from the `uris` list in `GeneratorWorkConfig`. For `mvn:` URIs, it uses a URI resolver function passed via `TransformationContext` (set by the Mojo before workflow execution). For file URIs, direct `File` resolution.

**Rationale:** URI resolution needs Maven Aether (Mojo-level concern). The Mojo registers a resolver function in the context. The Work class calls it. Clean separation.

### 5. Corrected phase layout

**Decision:** Refactor `AbstractPipelineWorkflow.startPipeline()`:

```
Phase 1: ESM Validation + ESM generators (after: null)
Phase 2: esm2psm + esm2ui
Phase 3: PSM Validation                          ← FIXED: was in Phase 1
Phase 4: psm2asm + psm2measure + PSM generators (after: esm2psm)
Phase 5: ASM Validation
Phase 6: asm2expression + asm2keycloak + asm2script + asm2rdbms + ASM generators (after: psm2asm)
Phase 7: exprValidation + script2operation + rdbms2liquibase + UI generators (after: esm2ui)
```

### 6. pipeline.yaml generator schema

**Decision:**

```yaml
generators:
  - name: sdk-generation           # optional, for logging/metrics
    engine: psm                    # psm | esm | ui
    type: psm-sdk-core             # descriptor name in template JAR
    after: esm2psm                 # stage dependency (when to start)
    targetDirectory: ${project.build.directory}/generated-sources/sdk
    uris:
      - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:${version}"
      - "mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-api:${version}"
    templateParameters:
      apiPrefix: com.example.api
      generateOptionalTypes: "true"
```

## Risks / Trade-offs

**[Risk] Generator engine dependency weight** → Adding generator engines pulls in Handlebars, SpringEL, etc. → Acceptable: these are already on the classpath via the Maven plugin's dependencies. The workflow pipeline JAR gets bigger, but it's only used by the plugin.

**[Risk] `mvn:` URI resolution inside Work classes** → Work classes don't have access to Maven Aether. → Mitigation: Mojo registers a `Function<String, URI>` resolver in `TransformationContext` before starting the workflow. `GeneratorWork` reads it from context.

**[Trade-off] Generator failures don't stop unrelated stages** → A generator Work failure in a parallel phase fails that phase, which stops the sequential pipeline. → This is the correct behavior — generator output is part of the build. If SDK generation fails, the build should fail.
