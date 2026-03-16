# Pipeline Aggregator — Architecture Overview

## Module Structure

```
judo-tatami-pipeline/
├── judo-pipeline-api/           # Core interfaces, enums, result types
├── judo-pipeline-core/          # Pipeline execution engine
├── judo-pipeline-maven-plugin/  # Maven Mojo classes
├── judo-pipeline-generators/    # Generator engine adapters
├── judo-pipeline-testing/       # Comparison framework, test utilities
├── judo-pipeline-performance/   # Benchmark and synthetic model generation
├── judo-pipeline-examples/      # Example pipeline.yaml configs
└── judo-pipeline-scripts/       # Bash helper scripts
```

---

## Package Overview

### `judo-pipeline-api`

Defines the stable public API. All other modules depend on this; no module should bypass it.

```
hu.blackbelt.judo.pipeline
  TransformationEngine     — ETL | ZETA
  PipelineStage            — ESM2PSM | PSM2ASM | ... | JSL2UI
  PipelineStatus           — SUCCESS | PARTIAL | FAILED
  ComparisonMode           — STRICT | STRUCTURAL | LENIENT
  ErrorCategory            — CONFIG | MODEL | TRANSFORMATION | GENERATOR
  PipelineResult           — full pipeline run result
  ExecutionResult          — single stage result
  ExecutionMetrics         — timing and memory
  PipelineError            — error with category, message, location
  GeneratorResult          — generator output
  GeneratedFile            — single generated file

hu.blackbelt.judo.pipeline.config
  PipelineConfig           — top-level config model
  StageConfig              — per-stage config
  GeneratorConfig          — per-generator config
  DialectConfig            — per-dialect config (asm2rdbms)
  ValidationConfig         — validation settings
  MetricsConfig            — metrics output settings

hu.blackbelt.judo.pipeline.adapter
  GeneratorAdapter         — SPI interface for code generators
  GeneratorStatus          — SUCCESS | FAILED
```

### `judo-pipeline-core`

Implements the pipeline execution loop. Depends on `judo-pipeline-api`.

```
hu.blackbelt.judo.pipeline.core
  PipelineAggregator           — interface
  PipelineAggregatorImpl       — default implementation
  PipelineAggregatorBuilder    — fluent builder
  YamlConfigLoader             — parses pipeline.yaml
  ConfigValidator              — validates PipelineConfig
  DiscriminatorEvaluator       — evaluates SpEL discriminator expressions

hu.blackbelt.judo.pipeline.core.adapter
  EtlTransformationAdapter     — wraps ETL stage execution
  ZetaTransformationAdapter    — wraps Zeta stage execution
  TemplateGeneratorAdapter     — wraps template-based code generation
```

### `judo-pipeline-maven-plugin`

Exposes pipeline execution as Maven goals. Depends on `judo-pipeline-core`.

```
hu.blackbelt.judo.pipeline.maven
  PipelineMojo         — goal: pipeline:execute
  GenerateMojo         — goal: pipeline:generate
  ValidateMojo         — goal: pipeline:validate
  CompareMojo          — goal: pipeline:compare
  BenchmarkMojo        — goal: pipeline:benchmark
  AggregateMojo        — goal: pipeline:aggregate (aggregator=true)
  HelpMojo             — goal: pipeline:help
```

### `judo-pipeline-testing`

Comparison framework for validating ETL↔Zeta equivalence. Test-scoped.

```
hu.blackbelt.judo.pipeline.testing.comparison
  PipelineComparator           — compares ETL and Zeta outputs
  ComparisonResult             — comparison outcome
  ExternalModelDiscovery       — scans directories for model files
  ExternalModelDiscovery.DiscoveredModel  — single discovered model

hu.blackbelt.judo.pipeline.testing.comparison (tests)
  ExternalModelDiscoveryComparisonTest   — @TestFactory, one test per model
  StageComparisonTest                    — stage-level comparison tests
  PipelineIntegrationTest                — integration test skeleton
  ScriptOutputValidationTest             — JSON output format validation
```

### `judo-pipeline-performance`

Benchmarking and profiling. Test-scoped.

```
hu.blackbelt.judo.pipeline.performance.synthetic
  SyntheticModelGenerator      — generates synthetic ESM/PSM model files
  ModelSizeProfile             — entity count + attrs + relations + depth

hu.blackbelt.judo.pipeline.performance
  PipelinePerformanceBenchmark — orchestrates benchmark runs
  BenchmarkResult              — single benchmark run result
  PerformanceMetricsCollector  — collects time and memory samples
  MemoryProfiler               — peak memory measurement
```

---

## Data Flow

```
┌──────────────┐
│  pipeline.   │
│   yaml       │
└──────┬───────┘
       │ YamlConfigLoader
       ▼
┌──────────────┐    ┌────────────────────────┐
│ PipelineConfig├───► ConfigValidator         │
└──────┬───────┘    └────────────────────────┘
       │ PipelineAggregatorImpl.execute()
       ▼
┌──────────────────────────────────────────┐
│  Stage Loop (ordered by PipelineStage)   │
│                                          │
│  for each enabled StageConfig:           │
│    EtlTransformationAdapter  OR          │
│    ZetaTransformationAdapter             │
│    → ExecutionResult                     │
└─────────────────────┬────────────────────┘
                      │ (if all stages SUCCESS)
                      ▼
┌──────────────────────────────────────────┐
│  Generator Loop                          │
│                                          │
│  for each enabled GeneratorConfig:       │
│    DiscriminatorEvaluator.evaluate()     │
│    GeneratorAdapter (via ServiceLoader)  │
│    → GeneratorResult                     │
└─────────────────────┬────────────────────┘
                      │
                      ▼
               PipelineResult
               (status, stages, generators, metrics, errors)
```

---

## Configuration Priority Chain

```
CLI -D params
     │  (highest)
     ▼
pipeline.yaml
     │
     ▼
pom.xml <configuration>
     │
     ▼
Built-in defaults  (lowest)
```

---

## Extension Points

### Custom Generator Adapters

Register via Java `ServiceLoader`:

1. Implement `hu.blackbelt.judo.pipeline.adapter.GeneratorAdapter`.
2. Create `META-INF/services/hu.blackbelt.judo.pipeline.adapter.GeneratorAdapter`.
3. List your implementation class name in that file.
4. Add the JAR to the plugin's classpath.

### Custom Transformation Stages

Not directly supported via SPI today, but the `EtlTransformationAdapter` and
`ZetaTransformationAdapter` are designed to be subclassed or replaced in custom
`PipelineAggregatorImpl` configurations.

---

## Threading Model

When `parallel: true` (ZETA engine only):

- Stages with no inter-dependencies run concurrently in a `ForkJoinPool`.
- Stages that consume the output of an earlier stage wait for that stage to complete.
- Generator execution is always sequential and runs after all stages complete.
- `PerformanceMetricsCollector` is thread-safe; each stage writes to its own `ExecutionResult`.
