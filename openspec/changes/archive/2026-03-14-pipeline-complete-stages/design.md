## Context

The pipeline currently has 3 transformation stages (ESM2PSM, PSM2ASM, ASM2RDBMS) but the full JUDO workflow requires 12 stages across 4 repos:
- **judo-tatami**: ESM2PSM, PSM2ASM, ASM2EXPRESSION, ASM2RDBMS
- **judo-tatami-base**: PSM2MEASURE, ASM2KEYCLOAK, ASM2SCRIPT, SCRIPT2OPERATION, RDBMS2LIQUIBASE
- **judo-tatami-client**: ESM2UI
- **judo-tatami-jsl**: JSL2PSM, JSL2UI

The `PipelineAggregatorImpl.executeStageInternal()` is a stub that returns `PipelineStatus.SUCCESS` without calling any real transformation. The adapters (`EtlTransformationAdapter`, `ZetaTransformationAdapter`) have `SUPPORTED_STAGES = Set.of(ESM2PSM, PSM2ASM, ASM2RDBMS)` hardcoded.

ASM2EXPRESSION is unusual: it has no ETL transformation file and no dedicated Zeta class — it runs as a Java WorkClass directly in the DefaultWorkflow. This requires a third adapter type.

All implementation follows TDD: failing tests first, then production code.

## Goals / Non-Goals

**Goals:**
- Expand `PipelineStage` enum to 12 values covering all 4 tatami repos
- Introduce `JavaTransformationAdapter` for ASM2EXPRESSION (Option B)
- Expand `ZetaTransformationAdapter` to support all 9 Zeta-capable stages
- Expand `EtlTransformationAdapter` to support all ETL-compatible stages
- Wire `PipelineAggregatorImpl.executeStageInternal()` to actual adapters via adapter selection
- Add `GeneratorAdapter` interface + `TemplateGeneratorAdapter` for template-driven SDK/UI generation
- TDD throughout: write failing tests, then make them pass

**Non-Goals:**
- Changing `PipelineAggregator` interface (additive changes only)
- Build system changes beyond adding necessary dependencies
- Creating new workflow classes (use existing DefaultWorkflow, EsmDefaultWorkflow, PsmDefaultWorkflow, JslDefaultWorkflow)
- OSGi declarative services wiring (handled separately)

## Decisions

### Decision 1: Three adapter types (not two)

**Options considered:**
- A: Two adapters (ETL + Zeta), with ETL handling ASM2EXPRESSION as a special case
- B: Three adapters (ETL + Zeta + Java), with Java adapter for ASM2EXPRESSION
- C: One universal adapter with strategy pattern

**Choice: Option B (three adapters)**
- ASM2EXPRESSION does not have an ETL file, so pretending it's ETL is misleading
- Java adapter is a cleaner extension point — future stages that bypass ETL/Zeta fit naturally
- Avoids polluting EtlTransformationAdapter with non-ETL logic
- Matches the user's explicit intent ("Option B")

### Decision 2: Adapter selection in PipelineAggregatorImpl

**How the aggregator chooses which adapter to use:**
- `PipelineAggregatorImpl` holds a list of registered `TransformationAdapter` instances
- For each stage, it calls `adapter.supports(stage)` to find the right adapter for the current engine
- Engine selection: `StageConfig.getEngine()` overrides the pipeline-level `engine` setting
- If no adapter matches, throw `UnsupportedOperationException`

```
executeStageInternal(stageConfig):
  engine = stageConfig.engine ?? pipelineEngine
  adapter = adapters.find(a -> a.getEngine() == engine && a.supports(stage))
  return adapter.execute(stage, stageConfig)
```

### Decision 3: EtlTransformationAdapter — ignore flags for all stages

The ETL workflow is orchestrated via `DefaultWorkflowSetupParameters` ignore flags. To run a single stage in isolation, all other stages must be ignored. The builder must be extended to support all 12 ignore flags:

| Stage | Ignore Flag |
|-------|-------------|
| ESM2PSM | `ignoreEsm2Psm(true)` |
| PSM2ASM | `ignorePsm2Asm(true)` |
| PSM2MEASURE | `ignorePsm2Measure(true)` |
| ASM2EXPRESSION | `ignoreAsm2Expression(true)` |
| ASM2KEYCLOAK | `ignoreAsm2Keycloak(true)` |
| ASM2SCRIPT | `ignoreAsm2Script(true)` |
| ASM2RDBMS | `ignoreAsm2Rdbms(true)` |
| RDBMS2LIQUIBASE | `ignoreRdbms2Liquibase(true)` |
| SCRIPT2OPERATION | `ignoreScript2Operation(true)` |
| ESM2UI | `ignoreEsm2Ui(true)` |
| JSL2PSM | `ignoreJsl2Psm(true)` |
| JSL2UI | `ignoreJsl2Ui(true)` |

Workflow class routing:
- ESM source: `EsmDefaultWorkflow`
- PSM source: `PsmDefaultWorkflow`
- JSL source: `JslDefaultWorkflow`
- ASM source (RDBMS, keycloak, script, liquibase, expression): `DefaultWorkflow`

### Decision 4: ZetaTransformationAdapter — method per stage

Each stage gets its own `execute<Stage>()` private method. The switch-case in `execute()` dispatches. This matches the existing 3-stage pattern and keeps each stage's logic isolated.

Zeta classes per stage:
| Stage | Zeta Class | Module |
|-------|-----------|--------|
| ESM2PSM | `Esm2PsmZeta` | judo-tatami |
| PSM2ASM | `Psm2AsmZetaTransformation` | judo-tatami |
| PSM2MEASURE | `Psm2MeasureZetaTransformation` | judo-tatami-base |
| ASM2KEYCLOAK | `Asm2KeycloakZetaTransformation` | judo-tatami-base |
| ASM2SCRIPT | `Asm2ScriptZeta` | judo-tatami-base |
| ASM2RDBMS | `Asm2RdbmsZetaTransformation` | judo-tatami |
| RDBMS2LIQUIBASE | `Rdbms2LiquibaseZetaTransformation` | judo-tatami-base |
| SCRIPT2OPERATION | `Script2OperationZeta` | judo-tatami-base |
| ESM2UI | `Esm2UiZetaTransformation` | judo-tatami-client |
| JSL2PSM | `Jsl2PsmZetaTransformation` | judo-tatami-jsl |
| JSL2UI | `Jsl2UiZetaTransformation` | judo-tatami-jsl |

Note: ASM2EXPRESSION has no Zeta class → handled only by JavaTransformationAdapter.

### Decision 5: GeneratorAdapter interface

Template-driven SDK/UI generation runs after transformations complete. A `GeneratorAdapter` interface wraps template execution:

```java
interface GeneratorAdapter {
    GeneratorResult generate(GeneratorConfig config, TransformationContext context);
    boolean supports(String template);
}
```

`TemplateGeneratorAdapter` implementation: delegates to `judo-psm-generator-sdk-core` and other template repos via their Maven plugin API or direct Java API. `PipelineAggregator.execute()` runs all configured generators after all stages complete.

### Decision 6: TDD test structure

Tests written before production code. Failing tests are committed as Layer 0, then made to pass in Layers 1-4:

- **Layer 0**: Update `PipelineStageTest` to assert 12 stages, add skeleton `ZetaAdapterTest`, `EtlAdapterTest`, `JavaAdapterTest`, `PipelineAggregatorImplTest`, `GeneratorAdapterTest`
- **Layer 1**: Expand `PipelineStage` enum → `PipelineStageTest` passes
- **Layer 2**: Implement adapters → adapter tests pass
- **Layer 3**: Wire `PipelineAggregatorImpl` → aggregator tests pass
- **Layer 4**: Implement `GeneratorAdapter` → generator tests pass

## Risks / Trade-offs

- **Classpath deps**: ZetaTransformationAdapter for ESM2UI needs `judo-tatami-client` on the classpath of `judo-tatami-workflow-pipeline`. May require pom.xml update. → Check existing pom.xml before assuming missing.
- **Model context threading**: Current Zeta adapter constructors take models directly. For multi-stage pipelines, the aggregator must pass through models across stages. The `TransformationContext` (from judo-tatami-core) is the right holder — but hooking that in without changing the adapter interface is deferred. For now, adapters hold models directly via constructor injection.
- **EtlTransformationAdapter ignore flags**: Some flags (`ignoreEsm2Ui`, `ignoreJsl2Psm`, `ignoreJsl2Ui`) may not exist in `DefaultWorkflowSetupParameters` yet. → Check the actual builder API before adding them.
- **ASM2EXPRESSION Java WorkClass**: The exact class name and execution API needs to be verified from judo-tatami source. → Read the actual transformation before implementing JavaTransformationAdapter.

## Open Questions

1. Does `DefaultWorkflowSetupParameters` already have `ignoreEsm2Ui`, `ignoreJsl2Psm`, `ignoreJsl2Ui` builder methods? If not, ETL adapter for those stages can't use the standard ignore pattern.
2. What is the Java WorkClass for ASM2EXPRESSION? Is it in judo-tatami or judo-tatami-base?
3. Are `Psm2MeasureZetaTransformation`, `Asm2KeycloakZetaTransformation`, `Asm2ScriptZeta`, `Script2OperationZeta`, `Rdbms2LiquibaseZetaTransformation` accessible from `judo-tatami-workflow-pipeline`'s pom.xml?
