# Design: Pipeline Aggregator

## Context

### Current State

The Judo transformation ecosystem is fragmented across multiple modules:

**Fragmented Maven Plugins:**
- `judo-tatami-workflow-maven-plugin` - Core Tatami workflows
- `judo-tatami-client-workflow-maven-plugin` - Client-specific workflows
- `judo-tatami-jsl-workflow-maven-plugin` - JSL-specific workflows

Each plugin has duplicated configuration parameters and similar goals but no shared API.

**Transformation Workflows:**
- `AbstractTatamiPipelineWorkflow` - Base workflow class with sequential/parallel execution
- `DefaultWorkflow`, `EsmDefaultWorkflow`, `PsmDefaultWorkflow` - Specific workflow implementations
- Work-based execution model (`Esm2PsmWork`, `Psm2AsmWork`, etc.)

**Generator Engines:**
- `EsmGenerator` - ESM-based code generation
- `PsmGenerator` - PSM-based code generation
- `JslGenerator` - JSL-based code generation
- `UiGenerator` - UI-based code generation

Each generator has similar patterns but different parameter objects and execution models.

**Validation Frameworks:**
- EVL (Epsilon Validation Language) - Legacy validation
- Zeta - New annotation-based validation (@Constraint, @Critique, @Satisfies)

**Templates:**
- 9 template projects with different descriptor formats (YAML-based but inconsistent)
- Discriminator-based selection via SpEL expressions

### Constraints

**Must Support:**
- Both ETL and ZETA transformation engines (switchable)
- All existing generator engines (ESM, PSM, JSL, UI)
- All 9 template projects
- Discriminator-based generator selection
- OSGi bundle compatibility
- Maven 3.9.4+ build system
- Java 21 runtime

**Cannot Break:**
- Existing Maven plugins (must remain for backward compatibility)
- Existing workflow classes (wrap, don't replace)
- Existing generator engines (wrap via adapters)

### Stakeholders

- **External tool developers** - Need Java API to embed transformations
- **Build engineers** - Need unified Maven plugin for CI/CD
- **Migration teams** - Need ETL vs Zeta comparison tools
- **Performance engineers** - Need benchmarking capabilities
- **Template developers** - Need consistent configuration approach

## Goals / Non-Goals

**Goals:**
1. Unified Java API for pipeline execution with engine switching (ETL/ZETA)
2. Unified Maven plugin consolidating 3 existing plugins
3. YAML-based configuration for pipelines, generators, and discriminators
4. Generator adapters wrapping existing engines with discriminator support
5. ETL vs Zeta comparison framework with external model discovery
6. Performance benchmarking with synthetic and real-world models

**Non-Goals:**
1. Replacing existing workflow classes (wrap via adapters only)
2. Replacing existing generator engines (wrap via adapters only)
3. Removing existing Maven plugins (keep for backward compatibility)
4. New transformation algorithms (use existing ETL/Zeta only)
5. New template formats (use existing YAML descriptors)
6. Real-time pipeline monitoring (focus on batch execution)

## Decisions

### Decision 1: Adapter Pattern for Engine Integration

**Choice:** Use adapter pattern to wrap existing workflows and generators

**Rationale:**
- Preserves existing functionality without breaking changes
- Allows gradual migration (some modules use adapters, others use native)
- Clear separation between aggregator API and implementation
- Easier to test (can mock adapters)

**Alternatives Considered:**
- **Direct embedding** - Would tightly couple aggregator to implementations, harder to swap engines
- **Rewrite everything** - Too high risk, breaks existing code

**Trade-off:** Slight performance overhead from adapter layer vs. flexibility

### Decision 2: YAML Configuration with SpEL Expressions

**Choice:** Use YAML for pipeline config with Spring Expression Language (SpEL) for discriminators

**Rationale:**
- YAML is human-readable and already used by templates
- SpEL is already used in existing templates (consistent with ecosystem)
- Allows complex discriminator logic without new DSL
- Easy to validate and parse

**Alternatives Considered:**
- **JSON** - Less human-readable, no comments
- **Custom DSL** - More learning curve, harder to maintain
- **Java-based config** - Less flexible, requires recompilation

**Trade-off:** SpEL runtime evaluation overhead vs. flexibility

### Decision 3: Builder Pattern for Core API

**Choice:** Use builder pattern for PipelineAggregator construction

**Rationale:**
- Handles complex configuration with many optional parameters
- Immutable objects once built (thread-safe)
- Fluent API matches modern Java conventions
- Easy to add new parameters without breaking existing code

**Example:**
```java
PipelineAggregator aggregator = PipelineAggregator.builder()
    .sourceModel(esmModel)
    .engine(TransformationEngine.ZETA)
    .config(configYaml)
    .parallel(true)
    .build();
```

### Decision 4: Discriminator Context Model

**Choice:** Unified discriminator context supporting all model types (ESM, PSM, JSL, UI)

**Rationale:**
- Single evaluation mechanism for all generators
- Consistent developer experience
- Easier to test and debug

**Context Variables by Source Model:**

| Model Type | Discriminator Type | Context Variables |
|------------|-------------------|-------------------|
| ESM | `ActorType` | `#actorType`, `#model` |
| PSM | `ActorType` | `#actorType`, `#model` |
| JSL | Custom | `#element`, `#model` |
| UI | `ActorType` or custom | `#actorType`, `#application` |

**Implementation:**
```java
interface DiscriminatorContext {
    Object getDiscriminator();           // The element being evaluated
    Object getSourceModel();             // The source model
    Map<String, Object> getVariables();  // Additional context
}

class EsmDiscriminatorContext implements DiscriminatorContext {
    private final ActorType actorType;
    private final EsmModel esmModel;
    // ...
}
```

### Decision 5: Comparison Test Architecture

**Choice:** JUnit 5 with `@TestFactory` for dynamic test generation

**Rationale:**
- Auto-discovery of models from basedir (no hardcoding)
- One test per model with clear pass/fail
- Final summary test prints results and writes JSON
- Compatible with existing `run-comparison.sh` pattern

**Test Structure:**
```java
@TestFactory
Collection<DynamicTest> compareEtlVsZeta() {
    return discoveredModels.stream()
        .map(model -> DynamicTest.dynamicTest(
            model.getName(),
            () -> compareModel(model)
        ))
        .collect(Collectors.toList());
}

@Test
void printSummaryAndWriteJson() {
    // Runs after all model tests
    // Prints table and writes target/comparison-results.json
}
```

### Decision 6: Performance Benchmark Architecture

**Choice:** Synthetic model generator + external model benchmarks

**Rationale:**
- **Synthetic models** - Control size, complexity, and characteristics
- **External models** - Real-world validation
- **Both** - Comprehensive coverage

**Synthetic Model Parameters:**
```java
SyntheticModelGenerator.builder()
    .entityCount(100)
    .attributeCount(10)
    .relationCount(50)
    .depth(3)
    .inheritanceDepth(2)
    .build();
```

**Metrics Collected:**
- Execution time (ms)
- Memory usage (MB)
- CPU usage (%)
- Throughput (elements/sec)

### Decision 7: Maven Plugin Goal Structure

**Choice:** Five goals mapping to core API capabilities

| Goal | Description | Maps To |
|------|-------------|---------|
| `pipeline:execute` | Execute pipeline | `PipelineAggregator.execute()` |
| `pipeline:generate` | Run code generators | `GeneratorAdapters.generate()` |
| `pipeline:validate` | Run validation | `ValidationAdapters.validate()` |
| `pipeline:compare` | Compare ETL vs Zeta | `PipelineComparator.compare()` |
| `pipeline:benchmark` | Run performance tests | `PerformanceBenchmark.run()` |

**Parameter Aggregation:**
1. `pom.xml` plugin configuration (defaults)
2. `pipeline.yaml` (structure and stages)
3. CLI parameters (overrides)

**Priority:** CLI > YAML > POM defaults

## Architecture Diagrams

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          PIPELINE AGGREGATOR                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                        JAVA API                                     │   │
│  │                                                                      │   │
│  │  PipelineAggregator (Builder Pattern)                                │   │
│  │  ├── PipelineConfig (YAML-based)                                     │   │
│  │  ├── TransformationEngine (ETL, ZETA)                                │   │
│  │  ├── PipelineStage (Enum)                                            │   │
│  │  └── PipelineResult                                                  │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                      │                                      │
│                         ┌────────────┼────────────┐                         │
│                         │            │            │                         │
│  ┌──────────────────────▼──┐  ┌─────▼──────┐  ┌──▼────────────────┐       │
│  │   Transformation Adapters│  │Generator  │  │  Comparison &     │       │
│  │                         │  │ Adapters  │  │  Performance      │       │
│  │  ┌─────────────────────┐│  │           │  │                    │       │
│  │  │EtlTransformation    ││  │Esm        │  │ PipelineComparator │       │
│  │  │Adapter             ││  │Generator  │  │ SyntheticModelGen  │       │
│  │  │- wraps Work classes││  │Adapter    │  │ MemoryProfiler     │       │
│  │  └─────────────────────┘│  │Psm        │  │                    │       │
│  │                        │  │Generator  │  │ run-comparison.sh   │       │
│  │  ┌─────────────────────┐│  │Adapter    │  │ run-benchmark.sh   │       │
│  │  │ZetaTransformation  ││  │           │  │                    │       │
│  │  │Adapter             ││  │Jsl        │  │                    │       │
│  │  │- wraps Zeta        ││  │Generator  │  │                    │       │
│  │  └─────────────────────┘│  │Adapter    │  │                    │       │
│  │                        │  │           │  │                    │       │
│  │  ┌─────────────────────┐│  │Ui         │  │                    │       │
│  │  │Discriminator       ││  │Generator  │  │                    │       │
│  │  │Evaluator           ││  │Adapter    │  │                    │       │
│  │  └─────────────────────┘│  │           │  │                    │       │
│  └─────────────────────────┘  └───────────┘  └────────────────────┘       │
│                                      │                                      │
└──────────────────────────────────────┼──────────────────────────────────────┘
                                       │
                    ┌──────────────────┼──────────────────┐
                    │                  │                  │
        ┌───────────▼───────┐  ┌──────▼──────┐  ┌───────▼────────┐
        │  Existing Modules│  │  Generator  │  │  Templates     │
        │                  │  │  Engines    │  │                │
        │ judo-tatami      │  │ EsmGenerator│  │ fullstack      │
        │ judo-tatami-base │  │ PsmGenerator│  │ react          │
        │ judo-tatami-     │  │ JslGenerator│  │ jaxrs          │
        │   client         │  │ UiGenerator │  │ sdk            │
        │ judo-tatami-jsl  │  │             │  │ ...            │
        │ judo-zeta        │  │             │  │                │
        └──────────────────┘  └─────────────┘  └────────────────┘
```

### Configuration Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    CONFIGURATION LOADING & MERGING                           │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  1. POM Defaults (lowest priority)                                          │
│     ┌─────────────────────────────────────────────────────────────────┐    │
│     │ <plugin>                                                         │    │
│     │   <configuration>                                               │    │
│     │     <engine>ZETA</engine>                                        │    │
│     │     <parallel>true</parallel>                                    │    │
│     │   </configuration>                                               │    │
│     │ </plugin>                                                        │    │
│     └─────────────────────────────────────────────────────────────────┘    │
│                                    │                                        │
│                                    ▼                                        │
│  2. YAML Config (pipeline.yaml)                                           │
│     ┌─────────────────────────────────────────────────────────────────┐    │
│     │ pipeline:                                                        │    │
│     │   engine: ${pipeline.engine}   # Can use POM properties          │    │
│     │   parallel: true                                                  │    │
│     │   stages: [...]                                                   │    │
│     │   generators: [...]                                               │    │
│     └─────────────────────────────────────────────────────────────────┘    │
│                                    │                                        │
│                                    ▼                                        │
│  3. CLI Parameters (highest priority)                                     │
│     ┌─────────────────────────────────────────────────────────────────┐    │
│     │ mvn pipeline:execute -Dengine=ETL -Dparallel=false               │    │
│     └─────────────────────────────────────────────────────────────────┘    │
│                                    │                                        │
│                                    ▼                                        │
│  4. Merged Configuration                                                   │
│     ┌─────────────────────────────────────────────────────────────────┐    │
│     │ PipelineConfig {                                                 │    │
│     │   engine: ETL          # From CLI (overrides all)               │    │
│     │   parallel: false      # From CLI (overrides all)               │    │
│     │   stages: [...]        # From YAML                               │    │
│     │   generators: [...]    # From YAML                               │    │
│     │ }                                                                │    │
│     └─────────────────────────────────────────────────────────────────┘    │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Discriminator Evaluation Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                   DISCRIMINATOR EVALUATION                                  │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  For each generator configuration:                                          │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                                                                     │   │
│  │  generator:                                                         │   │
│  │    name: sdk                                                        │   │
│  │    engine: psm                                                      │   │
│  │    discriminator: actorType.name == 'RestActorType'                 │   │
│  │                                                                     │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  DiscriminatorEvaluator.evaluate(expression, context)             │   │
│  │                                                                     │   │
│  │  1. Parse expression (SpEL)                                         │   │
│  │  2. Create evaluation context:                                      │   │
│  │     - #actorType = current ActorType                                │   │
│  │     - #model = source model                                         │   │
│  │     - Additional variables from config                              │   │
│  │  3. Evaluate expression                                             │   │
│  │  4. Return boolean                                                  │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  If discriminator evaluates to true:                                │   │
│  │    - Include ActorType in generation                               │   │
│  │  If discriminator evaluates to false:                               │   │
│  │    - Exclude ActorType from generation                              │   │
│  │  If no discriminator:                                                │   │
│  │    - Include all ActorTypes                                          │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Comparison Test Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                      ETL VS ZETA COMPARISON                                 │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  run-comparison.sh                                                          │
│        │                                                                    │
│        ▼                                                                    │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  ExternalModelDiscoveryComparisonTest                               │   │
│  │                                                                     │   │
│  │  For each discovered model:                                         │   │
│  │    ┌───────────────────────────────────────────────────────────┐    │   │
│  │    │ 1. Load source model                                       │    │   │
│  │    │ 2. Run ETL transformation → outputETL                       │    │   │
│  │    │ 3. Run ZETA transformation → outputZETA                     │    │   │
│  │    │ 4. Compare outputs using ModelComparator                   │    │   │
│  │    │ 5. Record metrics (time, memory, result)                   │    │   │
│  │    └───────────────────────────────────────────────────────────┘    │   │
│  │                                                                     │   │
│  │  Final summary test:                                                │   │
│  │    ┌───────────────────────────────────────────────────────────┐    │   │
│  │    │ - Print formatted table to console                         │    │   │
│  │    │ - Write target/comparison-results.json                      │    │   │
│  │    └───────────────────────────────────────────────────────────┘    │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
│  Output formats:                                                            │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  Console Table (human-readable):                                     │   │
│  │  ┌──────────────┬──────────┬──────────┬──────────┬────────────┐    │   │
│  │  │ Model        │ ETL (ms) │ ZETA(ms) │ Result    │ Diffs      │    │   │
│  │  ├──────────────┼──────────┼──────────┼──────────┼────────────┤    │   │
│  │  │ northwind    │ 1234     │ 856      │ EQUIVALENT│ 0          │    │   │
│  │  │ large-model  │ 5678     │ 2345     │ DIFFERENT │ 12         │    │   │
│  │  └──────────────┴──────────┴──────────┴──────────┴────────────┘    │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  JSON (machine-readable):                                             │   │
│  │  {                                                                   │   │
│  │    "timestamp": "2026-03-11T22:00:00Z",                              │   │
│  │    "comparisonMode": "STRICT",                                        │   │
│  │    "models": [                                                        │   │
│  │      {                                                                 │   │
│  │        "name": "northwind",                                           │   │
│  │        "etlTimeMs": 1234,                                              │   │
│  │        "zetaTimeMs": 856,                                              │   │
│  │        "result": "EQUIVALENT",                                         │   │
│  │        "differences": []                                              │   │
│  │      }                                                                │   │
│  │    ]                                                                  │   │
│  │  }                                                                   │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Performance Benchmark Flow

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                      PERFORMANCE BENCHMARKING                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  run-benchmark.sh                                                           │
│        │                                                                    │
│        ├─────────────────┬──────────────────────────────────┐              │
│        ▼                 ▼                                  ▼              │
│  ┌──────────┐    ┌──────────────┐              ┌──────────────────┐       │
│  │Synthetic │    │  External    │              │  Combined Report │       │
│  │Models    │    │  Models      │              │                  │       │
│  └────┬─────┘    └──────┬───────┘              └──────────────────┘       │
│       │                 │                                                  │
│       ▼                 ▼                                                  │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  For each model size / external model:                              │   │
│  │                                                                     │   │
│  │  For each iteration (warmup + measurement):                         │   │
│  │    ┌─────────────────────────────────────────────────────────────┐  │   │
│  │    │ 1. Generate or load model                                    │  │   │
│  │    │ 2. Start profiler (time, memory, CPU)                        │  │   │
│  │    │ 3. Run ETL transformation                                     │  │   │
│  │    │ 4. Stop profiler → record ETL metrics                        │  │   │
│  │    │ 5. Start profiler                                             │  │   │
│  │    │ 6. Run ZETA transformation                                    │  │   │
│  │    │ 7. Stop profiler → record ZETA metrics                       │  │   │   │
│  │    │ 8. Calculate speedup, memory reduction                       │  │   │   │
│  │    └─────────────────────────────────────────────────────────────┘  │   │
│  │                                                                     │   │
│  │  Aggregate metrics and generate reports:                           │   │
│  │    - JSON (machine-readable)                                        │   │
│  │    - HTML with charts (human-readable)                             │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

## Module Structure

```
judo-pipeline-aggregator/
├── judo-pipeline-api/                    # Phase 1
│   └── src/main/java/.../pipeline/
│       ├── PipelineAggregator.java
│       ├── PipelineConfig.java
│       ├── PipelineStage.java
│       ├── TransformationEngine.java
│       ├── PipelineResult.java
│       └── ExecutionMetrics.java
│
├── judo-pipeline-core/                   # Phase 1
│   ├── engine/
│   │   ├── etl/EtlTransformationAdapter.java
│   │   ├── etl/EtlWorkflowExecutor.java
│   │   ├── zeta/ZetaTransformationAdapter.java
│   │   └── zeta/ZetaWorkflowExecutor.java
│   ├── config/
│   │   ├── YamlConfigLoader.java
│   │   ├── ConfigValidator.java
│   │   └── DiscriminatorEvaluator.java
│   └── validation/
│       ├── ZetaValidationAdapter.java
│       └── EvlValidationAdapter.java
│
├── judo-pipeline-maven-plugin/           # Phase 2
│   ├── PipelineMojo.java (execute goal)
│   ├── GenerateMojo.java (generate goal)
│   ├── ValidateMojo.java (validate goal)
│   ├── CompareMojo.java (compare goal)
│   └── BenchmarkMojo.java (benchmark goal)
│
├── judo-pipeline-generators/             # Phase 2
│   ├── GeneratorEngineAdapter.java (interface)
│   ├── EsmGeneratorAdapter.java
│   ├── PsmGeneratorAdapter.java
│   ├── JslGeneratorAdapter.java
│   ├── UiGeneratorAdapter.java
│   ├── TemplateLoader.java
│   └── discriminators/
│       ├── DiscriminatorContext.java
│       └── SpelExpressionEvaluator.java
│
├── judo-pipeline-testing/                # Phase 3
│   ├── comparison/
│   │   ├── PipelineComparator.java
│   │   ├── ComparisonResult.java
│   │   ├── ComparisonMode.java
│   │   └── ModelComparatorAdapter.java
│   ├── test/
│   │   └── comparison/
│   │       ├── ExternalModelDiscoveryComparisonTest.java
│   │       ├── Esm2PsmComparisonTest.java
│   │       ├── Psm2AsmComparisonTest.java
│   │       └── ComparisonTestUtils.java
│   └── scripts/
│       └── run-comparison.sh
│
├── judo-pipeline-performance/            # Phase 4
│   ├── synthetic/
│   │   ├── SyntheticModelGenerator.java
│   │   ├── ModelSizeProfile.java
│   │   └── EntityBuilder.java
│   ├── benchmark/
│   │   ├── PipelinePerformanceBenchmark.java
│   │   ├── MemoryProfiler.java
│   │   └── PerformanceMetricsCollector.java
│   └── scripts/
│       └── run-benchmark.sh
│
├── judo-pipeline-examples/               # All phases
│   └── configs/
│       ├── pipeline-minimal.yaml
│       ├── pipeline-full.yaml
│       └── pipeline-comparison.yaml
│
└── pom.xml
```

## Pipeline Configuration Schema

```yaml
# pipeline.yaml schema
pipeline:
  # Engine selection: ETL or ZETA
  engine: ZETA

  # Enable parallel execution where supported
  parallel: true

  # Transformation stages
  stages:
    - name: esm2psm
      enabled: true
      engine: ${pipeline.engine}  # Inherit or override
      parallel: ${pipeline.parallel}

    - name: psm2asm
      enabled: true
      engine: ${pipeline.engine}
      parallel: ${pipeline.parallel}

    - name: asm2expression
      enabled: false

    - name: asm2rdbms
      enabled: true
      dialects:
        - name: postgresql
          enabled: true
        - name: mysql
          enabled: false

    - name: rdbms2liquibase
      enabled: true

    - name: asm2script
      enabled: true

    - name: script2operation
      enabled: true

  # Code generation
  generators:
    # ESM-based generators
    - name: fullstack
      engine: esm
      template: judo-esm-fullstack-project-template
      discriminator: actorType.name == 'FullstackActorType'
      config:
        targetDirectory: ${project.basedir}/generated/fullstack

    # PSM-based generators
    - name: sdk
      engine: psm
      template: judo-psm-generator-sdk-core
      discriminator: actorType.name == 'RestActorType'
      config:
        targetDirectory: ${project.basedir}/generated/sdk

    - name: jaxrs
      engine: psm
      template: judo-psm-generator-jaxrs
      discriminator: actorType.name == 'RestActorType'
      config:
        targetDirectory: ${project.basedir}/generated/jaxrs

    # UI generators
    - name: ui_react
      engine: ui
      template: judo-ui-react-template
      discriminator: actorType.name == 'BrowserActorType'
      config:
        targetDirectory: ${project.basedir}/generated/ui

  # Validation
  validation:
    enabled: true
    framework: zeta  # or evl

  # Metrics
  metrics:
    enabled: true
    output: ${project.build.directory}/pipeline-metrics.json
```

## Error Handling Strategy

### Error Categories

1. **Configuration Errors** - Invalid YAML, missing required fields
   - **Action:** Fail fast with clear error message pointing to the issue
   - **Example:** "Invalid pipeline.yaml: Missing required field 'pipeline.stages' at line 15"

2. **Model Loading Errors** - Invalid model files, metamodel incompatibilities
   - **Action:** Skip model with warning, continue processing others
   - **Example:** "Skipping model 'northwind': Metamodel version mismatch"

3. **Transformation Errors** - Runtime errors during transformation
   - **Action:** Abort current transformation, report error, continue with next stage/model
   - **Example:** "ESM2PSM transformation failed for 'northwind': NullPointerException at..."

4. **Generator Errors** - Template not found, discriminator evaluation failure
   - **Action:** Skip generator, log warning, continue with other generators
   - **Example:** "Skipping generator 'sdk': Template 'judo-psm-generator-sdk-core' not found"

### Error Reporting

```java
public class PipelineResult {
    private final PipelineStatus status;  // SUCCESS, PARTIAL, FAILED
    private final List<ExecutionResult> stageResults;
    private final List<PipelineError> errors;
    private final ExecutionMetrics metrics;
}

public class PipelineError {
    private final ErrorCategory category;  // CONFIG, MODEL, TRANSFORMATION, GENERATOR
    private final String message;
    private final Throwable cause;
    private final String location;  // File name, line number, etc.
    private final boolean fatal;    // If true, abort pipeline
}
```

## Risks / Trade-offs

### Risk 1: SpEL Injection in Discriminators

**Risk:** Malicious YAML could inject code via discriminator expressions

**Mitigation:**
- Validate SpEL expressions against whitelist
- Run SpEL evaluation in sandboxed context
- Provide safe alternative (simple equality checks)

### Risk 2: Memory Usage with Large Models

**Risk:** Loading multiple large models simultaneously could exhaust memory

**Mitigation:**
- Implement model streaming for discovery tests
- Add configurable memory limits
- Provide GC hints between transformations
- Document recommended JVM settings

### Risk 3: Generator Adapter Compatibility

**Risk:** Changes to generator engines could break adapters

**Mitigation:**
- Version adapters separately from generators
- Implement compatibility checks at startup
- Provide fallback to direct generator invocation
- Test against multiple generator versions

### Risk 4: Comparison False Negatives

**Risk:** ModelComparator reports differences when outputs are semantically equivalent

**Mitigation:**
- Support multiple comparison modes (STRICT, STRUCTURAL, LENIENT)
- Allow customization of comparison rules
- Document known differences (e.g., XMI IDs, ordering)
- Provide "approve difference" workflow

### Risk 5: Performance Test Non-Determinism

**Risk:** Benchmark results vary due to system load, GC, etc.

**Mitigation:**
- Run multiple iterations with warmup
- Use median values instead of average
- Document test environment requirements
- Provide "stable mode" with controlled GC

### Trade-off 1: Adapter Overhead

**Trade-off:** Adapter pattern adds ~1-2% overhead vs. direct calls

**Decision:** Accept overhead for flexibility and testability

### Trade-off 2: YAML vs. Java Config

**Trade-off:** YAML is more flexible but less type-safe than Java config

**Decision:** Use YAML for user-facing config, Java for internal defaults

### Trade-off 3: Comprehensive Testing

**Trade-off:** TDD with comprehensive tests takes 2-3x longer to implement

**Decision:** Essential for quality - aggregator will be used by external tools

## Migration Plan

### Phase 1: Core API (Week 1-2)
1. Create `judo-pipeline-api` module with core interfaces
2. Implement `YamlConfigLoader` with validation
3. Create `EtlTransformationAdapter` wrapping existing workflows
4. Create `ZetaTransformationAdapter` wrapping Zeta transformations
5. Write comprehensive tests (TDD approach)

### Phase 2: Maven Plugin (Week 3-4)
1. Create `judo-pipeline-maven-plugin` module
2. Implement 5 Mojos (execute, generate, validate, compare, benchmark)
3. Implement parameter aggregation (POM + YAML + CLI)
4. Write comprehensive tests (TDD approach)

### Phase 3: Generator Wrappers (Week 5-6)
1. Create `judo-pipeline-generators` module
2. Implement adapters for ESM, PSM, JSL, UI generators
3. Implement discriminator evaluation with SpEL
4. Implement template loader for 9 template projects
5. Write comprehensive tests (TDD approach)

### Phase 4: Comparison & Testing (Week 7-8)
1. Create `judo-pipeline-testing` module
2. Implement `PipelineComparator` with ETL vs ZETA comparison
3. Implement external model discovery tests
4. Create `run-comparison.sh` script
5. Write comprehensive tests (TDD approach)

### Phase 5: Performance & Benchmarks (Week 9-10)
1. Create `judo-pipeline-performance` module
2. Implement `SyntheticModelGenerator`
3. Implement performance benchmark suite
4. Create `run-benchmark.sh` script
5. Implement HTML report generation
6. Write comprehensive tests (TDD approach)

### Rollback Strategy

- Each phase is independently deployable
- Previous Maven plugins remain functional
- Can disable aggregator via Maven profile
- No changes to existing modules (only wrappers)

## Open Questions

1. **Should we support mixed-mode pipelines?** (e.g., ETL for ESM2PSM, ZETA for PSM2ASM)
   - **Decision:** Defer to Phase 2 implementation (can be added later)

2. **Should discriminator expressions support custom functions?**
   - **Decision:** Start with SpEL built-in functions, evaluate custom function needs

3. **Should we support remote model loading?** (e.g., from HTTP, Git)
   - **Decision:** Defer - start with local file system only

4. **Should comparison tests run in CI by default?**
   - **Decision:** No - opt-in only via `run-comparison.sh` script

5. **Should we support incremental code generation?** (only changed files)
   - **Decision:** Defer - existing generators handle checksums

6. **Performance baseline for synthetic models?**
   - **Decision:** Define during Phase 4 based on real model profiling
