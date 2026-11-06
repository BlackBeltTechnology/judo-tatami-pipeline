# Proposal: Pipeline Aggregator

## Why

The Judo transformation landscape has two intertwined problems that must be solved together:

**Structural fragmentation** — Three separate Maven plugins (`judo-tatami-workflow-maven-plugin`, `judo-tatami-client-workflow-maven-plugin`, `judo-tatami-jsl-workflow-maven-plugin`) with duplicated functionality. No unified Java API. No systematic way to switch or compare ETL vs Zeta engines. Code generation engines (ESM, PSM, JSL, UI) are loosely integrated with inconsistent configuration.

**Implementation gap** — The existing `judo-tatami-pipeline` foundation only covers 3 of the 12 transformation stages (ESM2PSM, PSM2ASM, ASM2RDBMS), and `PipelineAggregatorImpl.executeStageInternal()` is a stub returning a placeholder `SUCCESS` without executing any real transformation. The adapters cannot reach stages from judo-tatami-base (PSM2MEASURE, ASM2KEYCLOAK, ASM2SCRIPT, RDBMS2LIQUIBASE, SCRIPT2OPERATION), judo-tatami-client (ESM2UI), or judo-tatami-jsl (JSL2PSM, JSL2UI). Template-driven SDK/UI generation is not wired at all.

This change completes `judo-tatami-pipeline` into a production-ready aggregator that:
1. **Covers all 12 transformation stages** across all 4 tatami repos with real adapters wired
2. **Provides a unified Java API** for programmatic pipeline execution
3. **Provides a unified Maven plugin** replacing the 3 existing plugins
4. **Supports runtime engine switching** (ETL ↔ Zeta ↔ Java) per stage or globally
5. **Integrates template-driven code generation** with discriminator-based selection
6. **Enables ETL vs Zeta comparison** for migration validation
7. **Provides performance benchmarking** to measure transformation improvements

All implementation follows TDD: failing tests written first, then production code.

## What Changes

### Stage Coverage (immediate gap — phases 0–1)

- Expand `PipelineStage` enum from 3 to 12 values: ESM2PSM, JSL2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2UI
- Add `JAVA` value to `TransformationEngine` enum for Java WorkClass-based stages
- Add `JavaTransformationAdapter` for `ASM2EXPRESSION` (no ETL file, no Zeta class — pure Java WorkClass)
- Expand `ZetaTransformationAdapter` to all 11 Zeta-capable stages with corresponding Zeta classes
- Expand `EtlTransformationAdapter` to all 11 ETL-compatible stages with correct workflow routing
- Wire `PipelineAggregatorImpl.executeStageInternal()` to actual adapters (remove TODO stub)
- Add `GeneratorAdapter` interface + `TemplateGeneratorAdapter` for template-driven post-transformation generation

### New Components (all phases)

**Core API Module (`judo-pipeline-api`)**
- `PipelineAggregator` — Main API for pipeline execution (interface already exists, needs wiring)
- `PipelineConfig` — YAML-based configuration loader
- `PipelineStage` — Enum of all 12 transformation stages
- `TransformationEngine` — Enum for engine selection (ETL, ZETA, JAVA)
- `GeneratorAdapter` / `GeneratorResult` / `GeneratorStatus` — Generation result model
- `PipelineResult` — Result object with metrics, stage results, and generator results
- `ExecutionMetrics` — Time, memory, and throughput metrics

**Core Implementation (`judo-tatami-workflow-pipeline`)**
- `JavaTransformationAdapter` — New adapter for Java WorkClass-based stages (ASM2EXPRESSION)
- `ZetaTransformationAdapter` — Expanded to all 11 Zeta stages
- `EtlTransformationAdapter` — Expanded to all 11 ETL stages with complete workflow routing
- `TemplateGeneratorAdapter` — Wraps judo-psm-generator-sdk-core and other template engines
- `YamlConfigLoader` — Loads and validates pipeline.yaml
- `DiscriminatorEvaluator` — Evaluates discriminator expressions for generator selection
- `PipelineAggregatorImpl` — Wired to real adapters (no more stub)

**Maven Plugin Module (`judo-pipeline-maven-plugin`)**
- Unified Maven plugin with goals: `execute`, `generate`, `validate`, `compare`, `benchmark`
- Consolidates 3 existing workflow plugins (kept for backward compatibility)
- Aggregates parameters from pipeline.yaml + CLI

**Generator Wrappers Module (`judo-pipeline-generators`)**
- `EsmGeneratorAdapter` — Wraps ESM generator engine
- `PsmGeneratorAdapter` — Wraps PSM generator engine (judo-psm-generator-sdk-core, jaxrs, report, restassured)
- `JslGeneratorAdapter` — Wraps JSL generator engine
- `UiGeneratorAdapter` — Wraps UI generator engine (react, typescript-rest, e2e)
- `TemplateLoader` — Loads template descriptors from template projects
- Discriminator-based generator selection (actor type, model properties)

**Comparison & Testing Module (`judo-pipeline-testing`)**
- `PipelineComparator` — Compares ETL vs Zeta outputs (STRICT, STRUCTURAL, LENIENT modes)
- `ExternalModelDiscoveryComparisonTest` — Auto-discovers models for comparison testing
- `ComparisonMode` — STRICT, STRUCTURAL, LENIENT comparison modes
- `run-comparison.sh` — Opt-in comparison script

**Performance Module (`judo-pipeline-performance`)**
- `SyntheticModelGenerator` — Generates models of varying sizes for benchmarking
- `PipelinePerformanceBenchmark` — ETL vs Zeta benchmarks with metrics
- `MemoryProfiler` — Memory usage tracking
- `run-benchmark.sh` — Opt-in benchmark script
- HTML report generation

### Configuration

**pipeline.yaml** — Main configuration file
```yaml
pipeline:
  engine: ZETA                    # or ETL; switchable at runtime per pipeline or per stage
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
      engine: JAVA                # stage-level engine override
    - name: asm2keycloak
      enabled: true
    - name: asm2script
      enabled: true
    - name: asm2rdbms
      enabled: true
      dialects: [postgresql, hsqldb]
    - name: rdbms2liquibase
      enabled: true
    - name: script2operation
      enabled: true
    - name: esl2ui
      enabled: false
    - name: jsl2psm
      enabled: false
    - name: jsl2ui
      enabled: false
  generators:
    - name: sdk
      engine: psm
      template: judo-psm-generator-sdk-core
      discriminator: actorType.name == 'RestActorType'
    - name: ui_react
      engine: ui
      template: judo-ui-react-template
      discriminator: actorType.name == 'BrowserActorType'
```

### Modified Components

- **`PipelineStage`** — 3 → 12 values (additive, no break)
- **`TransformationEngine`** — adds `JAVA` value (additive)
- **`EtlTransformationAdapter`** — SUPPORTED_STAGES expanded, configureStageIgnores and createWorkflow updated for all 11 ETL stages
- **`ZetaTransformationAdapter`** — SUPPORTED_STAGES expanded, switch-case updated with execute*() methods for all 11 Zeta stages
- **`PipelineAggregatorImpl`** — executeStageInternal() wired to real adapters; execute() runs generators after transforms
- **`PipelineResult`** — adds `generatorResults` field
- **Existing workflow classes** (`AbstractTatamiPipelineWorkflow`, `DefaultWorkflow`) — wrapped, not replaced
- **Existing generator engines** (`EsmGenerator`, `PsmGenerator`, etc.) — wrapped via adapters
- **3 existing Maven plugins** — remain for backward compatibility; unified plugin is the new default

## Capabilities

### New Capabilities

- `pipeline-stages` — Full 12-stage enum definition covering all transformations from all 4 tatami repos
- `java-transformation-adapter` — New adapter type for Java WorkClass-based stages; initial use case: ASM2EXPRESSION
- `zeta-adapter-complete` — ZetaTransformationAdapter covering all 11 Zeta-capable stages
- `etl-adapter-complete` — EtlTransformationAdapter covering all 11 ETL-compatible stages with correct workflow routing
- `pipeline-aggregator-wiring` — PipelineAggregatorImpl selects correct adapter per stage and engine; no more stub
- `generator-adapter` — GeneratorAdapter interface + TemplateGeneratorAdapter for SDK/UI post-transformation generation
- `pipeline-config` — YAML-based pipeline configuration with stage enable/disable, per-stage engine overrides, dialect lists, generator discriminators
- `pipeline-maven-plugin` — Unified Maven plugin (execute, generate, validate, compare, benchmark goals)
- `pipeline-generators` — Full generator adapter suite for ESM, PSM, JSL, UI engines with discriminator selection
- `pipeline-comparison` — ETL vs Zeta output comparison with STRICT/STRUCTURAL/LENIENT modes and external model discovery
- `pipeline-performance` — Performance benchmarking with synthetic models, memory profiling, HTML reports

### Modified Capabilities

- `pipeline-stage-enum` — Enum changes from 3 values to 12; existing tests updated to reflect the full set

## Impact

**judo-pipeline-api:** `PipelineStage.java`, `TransformationEngine.java`, `PipelineAggregatorImpl.java`, new `JavaTransformationAdapter.java`, new `GeneratorAdapter.java`, new `GeneratorResult.java`, new `GeneratorStatus.java`, `PipelineResult.java` (adds generatorResults)

**judo-tatami-workflow-pipeline:** `EtlTransformationAdapter.java`, `ZetaTransformationAdapter.java`, new `TemplateGeneratorAdapter.java`, new `YamlConfigLoader.java`, new `DiscriminatorEvaluator.java`

**New modules:** `judo-pipeline-maven-plugin`, `judo-pipeline-generators`, `judo-pipeline-testing`, `judo-pipeline-performance`

**Tests:** `PipelineStageTest.java` (hardcodes 3 → 12), `PipelineAggregatorTest.java` (empty stubs → real assertions), new `ZetaAdapterTest.java`, `EtlAdapterTest.java`, `JavaAdapterTest.java`, `GeneratorAdapterTest.java`

**Dependencies (workflow module):** judo-tatami-base, judo-tatami-client, judo-tatami-jsl must be on classpath for Zeta classes. judo-psm-generator-sdk-core and other template engines for generation.

**Integrated modules:**
- `judo-tatami`, `judo-tatami-base`, `judo-tatami-client`, `judo-tatami-jsl` — transformation workflows
- `judo-zeta/validation-core`, `judo-zeta/transformation-core` — Zeta framework
- `judo-meta-esm/generator-engine`, `judo-meta-psm/generator-engine`, `judo-meta-jsl/generator-engine`, `judo-meta-ui/generator-engine` — generator engines
- Template projects: `judo-psm-generator-sdk-core`, `judo-psm-generator-jaxrs`, `judo-psm-generator-report`, `judo-psm-generator-restassured`, `judo-ui-react-template`, `judo-ui-typescript-rest-template`, `judo-ui-e2e-template`, `judo-esm-fullstack-project-template`, `judo-jsl-fullstack-karaf-project-template`

**Backward compatibility:** PipelineAggregator interface unchanged. PipelineStage additions are additive. Existing 3 Maven plugins remain functional. YAML config is optional (defaults available).

## Implementation Approach

All implementation follows TDD:
1. Write comprehensive failing tests first (positive, edge, negative cases)
2. Verify tests fail for the right reason
3. Implement minimal code to make tests pass
4. Refactor while tests stay green

**Phase 0 (TDD red phase):** Write all failing tests for stages, adapters, aggregator wiring, and generator adapter
**Phase 1 (stage gap):** Expand PipelineStage enum → JavaTransformationAdapter → ZetaAdapter complete → EtlAdapter complete → PipelineAggregatorImpl wired → GeneratorAdapter
**Phase 2 (config & plugin):** YAML config loader, DiscriminatorEvaluator, Maven plugin mojos (execute, generate, validate)
**Phase 3 (generators):** Full generator adapter suite (ESM, PSM, JSL, UI) with discriminator selection
**Phase 4 (comparison):** ETL vs Zeta comparison module (STRICT/STRUCTURAL/LENIENT, external model discovery)
**Phase 5 (performance):** Benchmarking module (synthetic models, memory profiling, HTML reports)

**Testing strategy:**
- Unit tests for each component with positive, edge, and negative coverage
- Integration tests for pipeline execution with real models
- Comparison tests validating ETL vs Zeta equivalence
- Performance tests with synthetic models of varying sizes
