## Context

The pipeline currently has two layers that don't connect:

```
judo-pipeline-api (clean YAML-driven API)
  └── PipelineAggregatorImpl iterates stages via TransformationAdapter
  └── Passes null to GeneratorAdapter.generate() — generators can't access models

judo-tatami-workflow-pipeline (legacy, where real work happens)
  └── AbstractPipelineWorkflow owns TransformationContext
  └── Work classes chain models through the context (ESM→PSM→ASM→...)
  └── Already handles parallelism, dependency ordering, model lifecycle
```

The dependency direction today: `workflow-pipeline → pipeline-api` (workflow implements pipeline-api interfaces). The facade impl cannot live in `pipeline-api` without creating a circular dependency.

`judo-pipeline-core` exists as an empty module that depends on `pipeline-api`. It's the natural home for the facade implementation.

## Goals / Non-Goals

**Goals:**
- Connect the two layers: YAML config drives the workflow, workflow output feeds generators
- Keep `PipelineAggregator` interface in `pipeline-api` as the stable contract
- Place the facade implementation in `judo-pipeline-core` (which can depend on both `pipeline-api` and `workflow-pipeline`)
- Provide a `ConfigTranslator` that mechanically maps `PipelineConfig` → `PipelineParameters`
- Source model (ESM/JSL) provided by caller, not encoded in YAML

**Non-Goals:**
- Per-stage engine mixing (run stage A with ETL, stage B with Zeta) — all stages use one engine per execution
- Moving or refactoring `TransformationContext`, `AbstractPipelineWorkflow`, or Work classes
- Changing the `pipeline.yaml` format
- Implementing generator adapters that actually generate code (that's a separate change)
- Removing `TransformationAdapter` or its implementations — they remain for standalone/testing use

## Decisions

### 1. Facade lives in `judo-pipeline-core`

**Decision:** Move `PipelineAggregatorImpl` from `pipeline-api` to `pipeline-core`. The `pipeline-api` module keeps the `PipelineAggregator` interface and all config/result types. The `pipeline-core` module adds a dependency on `judo-tatami-workflow-pipeline` and provides the concrete facade.

**Rationale:** This respects the existing dependency direction. `pipeline-api` stays dependency-free (no tatami-core, no workflow). `pipeline-core` sits above both and wires them together.

**Alternatives considered:**
- *Put facade in pipeline-api*: creates circular dependency with workflow-pipeline. Rejected.
- *Extract workflow interface*: over-engineering — the workflow classes are stable and internal. Rejected.

```
judo-pipeline-api          (interfaces, config, result types)
       ▲                          ▲
       │                          │
judo-pipeline-core         judo-tatami-workflow-pipeline
(facade impl)       ───▶   (AbstractPipelineWorkflow,
                            ZetaPipelineWorkflow, etc.)
```

### 2. `ConfigTranslator` as a pure function

**Decision:** Create `ConfigTranslator` in `pipeline-core` with a static method `toPipelineParameters(PipelineConfig config)` that returns `PipelineParameters`.

**Rationale:** The mapping is mechanical and stateless — pure function is the simplest form. Easy to test in isolation.

**Mapping rules:**

| PipelineConfig | PipelineParameters |
|---|---|
| `stages[X].enabled == false` | `ignoreX = true` |
| `engine` | Selects workflow class (not a parameter field) |
| `parallel` | `runInParallel` |
| `validation.enabled` | `validateModels` |
| `metrics.enabled` | `enableMetrics` |
| `stages[ASM2RDBMS].dialects[].name` (where enabled) | `dialectList` |
| `properties.stringMaxLength` | `stringMaxLength` |
| `properties.rdbmsTablePrefix` | `rdbmsTablePrefix` |
| *(and so on for all RDBMS/ESM2PSM properties)* | |

### 3. Source model provided via constructor, not config

**Decision:** The facade takes the source model as a constructor parameter. Two factory methods or constructors:

```java
// ESM path
PipelineFacade.withEsm(PipelineConfig config, EsmModel esmModel, List<GeneratorAdapter> generators)

// JSL path  
PipelineFacade.withJsl(PipelineConfig config, JslDslModel jslModel, List<GeneratorAdapter> generators)
```

**Rationale:** Config describes *what to do*. The caller (Maven Mojo, CLI, test) provides *what to do it on*. This matches the current pattern where Mojos load models and pass them to workflows.

**Alternatives considered:**
- *Source URI in pipeline.yaml*: mixes concerns — YAML would need to know about model file locations, which are build-system-specific. Rejected.

### 4. Generator context is `Object` (keep current interface)

**Decision:** Keep `GeneratorAdapter.generate(GeneratorConfig config, Object context)` unchanged. The facade passes `TransformationContext` as the `Object`. Generator implementations cast internally.

**Rationale:** Changing the interface to `TransformationContext` would make `pipeline-api` depend on `tatami-core`. The `Object` parameter is already in the interface. Generator adapters live in `pipeline-generators` which can depend on whatever it needs.

### 5. Workflow result → PipelineResult translation

**Decision:** After `workflow.startPipeline()` returns `WorkReport`, the facade translates it to `PipelineResult`. If the workflow throws `IllegalStateException` (its failure mode), the facade catches it and returns a `FAILED` PipelineResult with the error.

Stage-level `ExecutionResult` details come from `WorkflowMetrics` (execution times per stage). The facade maps metric entries to `ExecutionResult` objects in the `PipelineResult`.

## Risks / Trade-offs

**[Risk] Workflow throws on failure, facade needs to catch** → The facade wraps `startPipeline()` in try-catch and translates `IllegalStateException` to `PipelineStatus.FAILED`. This is straightforward but means the facade can't get partial results (which stages succeeded before the failure). → Mitigation: accept this limitation for now. The workflow's metrics collector does track per-stage times, so we can report what ran.

**[Risk] `judo-pipeline-core` gains heavy transitive dependencies** → Adding `judo-tatami-workflow-pipeline` as a dependency pulls in all transformation libraries (tatami-core, tatami-base, tatami-jsl, all metamodels). → Mitigation: this is acceptable — `pipeline-core` is the "fat" integration module. `pipeline-api` stays lightweight. Maven plugin and tests depend on `pipeline-core`.

**[Risk] Per-stage engine mixing is lost** → The facade delegates to a single workflow class (all-ETL or all-Zeta). Mixed-engine pipelines are not supported. → Mitigation: this is a non-goal. Comparison testing uses separate full runs, not mixed engines. Can revisit if needed.

**[Trade-off] Two implementation classes remain in `pipeline-api`** → `PipelineAggregatorImpl` in `pipeline-api` becomes dead code or a stub. Need to either remove it, deprecate it, or keep it as a simple/test-only implementation. → Decision: remove it from `pipeline-api`. The facade in `pipeline-core` is the only `PipelineAggregator` implementation.
