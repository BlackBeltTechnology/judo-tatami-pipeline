
# JUDO Tatami Pipeline - Project Documentation

## Project Overview

**Repository:** BlackBeltTechnology/judo-tatami-pipeline
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven 3.9.4+ with wrapper
**Version:** 1.1.0-SNAPSHOT

Unified pipeline aggregator for the JUDO platform. Orchestrates all model-to-model transformations, code generation, and validation through a single Maven plugin and Java API. Supports both Epsilon ETL and high-performance Zeta transformation engines.


## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

## Directory Structure

```
judo-tatami-pipeline/
├── judo-pipeline-api/                       # Core interfaces, enums, config and result types
├── judo-pipeline-core/                      # Pipeline execution engine, YAML config loader, adapter wiring
├── judo-pipeline-maven-plugin/              # Unified Maven plugin (execute, generate, validate, compare, benchmark)
├── judo-pipeline-generators/                # Generator engine adapters (ESM, PSM, JSL, UI)
├── judo-pipeline-testing/                   # ETL vs Zeta comparison framework, test utilities
├── judo-pipeline-performance/               # Benchmarking, synthetic model generation, memory profiling
├── judo-pipeline-examples/                  # Example pipeline.yaml configurations
├── judo-pipeline-scripts/                   # Bash helper scripts for comparison and benchmarking
│
├── Legacy Modules
│   ├── judo-tatami-workflow-pipeline/                    # Original workflow pipeline implementation
│   ├── judo-tatami-workflow-pipeline-maven-plugin/       # Original Maven plugin (use judo-pipeline-maven-plugin instead)
│   └── judo-tatami-workflow-pipeline-maven-plugin-test/  # Tests for the original plugin
│
├── docs/                                    # Architecture, guides, API reference
├── openspec/                                # OpenSpec change management
└── run-comparison.sh                        # Comparison helper script
```

> **Multi-repo note:** The actual transformation implementations live in separate repositories. This pipeline aggregator orchestrates them:
> | Repo | Contains |
> |------|----------|
> | `judo-tatami-pipeline` | **This repo** — Pipeline orchestration, API, Maven plugin, testing, benchmarking |
> | `judo-tatami` | Core framework, ESM pipeline, Script pipeline |
> | `judo-tatami-base` | PSM/ASM pipeline (main backend platform) |
> | `judo-tatami-client` | UI/client pipeline (ESM→UI) |
> | `judo-tatami-jsl` | JSL language front-end (JSL→PSM, JSL→UI) |

## Module Details

### `judo-pipeline-api`

Defines the stable public API. All other modules depend on this.

Key types:
- `TransformationEngine` — `ETL` | `ZETA`
- `PipelineStage` — `ESM2PSM` | `PSM2ASM` | `ASM2RDBMS` | ... | `JSL2UI`
- `PipelineStatus` — `SUCCESS` | `PARTIAL` | `FAILED`
- `ComparisonMode` — `STRICT` | `STRUCTURAL` | `LENIENT`
- `ErrorCategory` — `CONFIG` | `MODEL` | `TRANSFORMATION` | `GENERATOR`
- `PipelineConfig`, `StageConfig`, `GeneratorConfig`, `DialectConfig` — configuration model
- `PipelineResult`, `ExecutionResult`, `ExecutionMetrics` — result types
- `GeneratorAdapter` — SPI interface for code generators
- `DiscriminatorContext` variants — `EsmDiscriminatorContext`, `PsmDiscriminatorContext`, `JslDiscriminatorContext`, `UiDiscriminatorContext`
- `PipelineAggregator`, `PipelineAggregatorImpl` — pipeline execution interface and default implementation
- `YamlConfigLoader`, `ConfigValidator`, `DiscriminatorEvaluator` — config processing

### `judo-pipeline-core`

Pipeline execution engine (currently empty — classes live in `judo-pipeline-api`).

### `judo-pipeline-maven-plugin`

Maven Mojo classes:
- `PipelineMojo` — goal: `pipeline:execute`
- `GenerateMojo` — goal: `pipeline:generate`
- `ValidateMojo` — goal: `pipeline:validate`
- `CompareMojo` — goal: `pipeline:compare`
- `BenchmarkMojo` — goal: `pipeline:benchmark`
- `AggregateMojo` — goal: `pipeline:aggregate`

### `judo-pipeline-generators`

Generator engine adapters:
- `GeneratorEngineAdapter` — base adapter
- `EsmGeneratorAdapter`, `PsmGeneratorAdapter`, `JslGeneratorAdapter`, `UiGeneratorAdapter`
- `TemplateLoader` — template discovery

### `judo-pipeline-testing`

Comparison framework for validating ETL↔Zeta equivalence:
- `PipelineComparator` — compares ETL and Zeta outputs
- `ComparisonResult`, `ModelDifference` — comparison results
- `ExternalModelDiscovery` — scans directories for model files

### `judo-pipeline-performance`

Benchmarking and profiling:
- `PipelinePerformanceBenchmark` — orchestrates benchmark runs
- `BenchmarkResult` — single benchmark run result
- `PerformanceMetricsCollector` — collects time and memory samples
- `SyntheticModelGenerator`, `ModelSizeProfile` — synthetic model generation
- `HtmlReportGenerator` — HTML benchmark reports

### `judo-tatami-workflow-pipeline` (Legacy)

Original workflow implementation with ETL/Zeta/Java transformation adapters:
- `DefaultWorkflow`, `EsmDefaultWorkflow`, `PsmDefaultWorkflow`
- `EtlTransformationAdapter`, `ZetaTransformationAdapter`, `JavaTransformationAdapter`
- `EpsilonPipelineWorkflow`, `ZetaPipelineWorkflow`, `AbstractPipelineWorkflow`
- `WorkflowMetrics`, `DefaultWorkflowMetricsCollector`

## Pipeline Stages

| Stage | Input | Output | Engines |
|-------|-------|--------|---------|
| `esm2psm` | ESM | PSM | ETL, Zeta |
| `jsl2psm` | JSL | PSM | ETL, Zeta |
| `psm2asm` | PSM | ASM | ETL, Zeta |
| `psm2measure` | PSM | Measure | ETL |
| `asm2expression` | ASM | Expression | Java |
| `asm2keycloak` | ASM | Keycloak | ETL |
| `asm2script` | ASM | Script | ETL, Zeta |
| `asm2rdbms` | ASM | RDBMS | ETL, Zeta |
| `rdbms2liquibase` | RDBMS | Liquibase | ETL, Zeta |
| `script2operation` | Script | Operation | Java |
| `esm2ui` | ESM | UI | ETL, Zeta |
| `jsl2ui` | JSL | UI | ETL, Zeta |

## Transformation Engines

| Engine | Description |
|--------|-------------|
| `ETL` | Epsilon Transformation Language — proven, sequential, rule-based |
| `ZETA` | Judo Zeta Java-native engine — faster (30-45x), supports parallelism |
| `JAVA` | Pure Java WorkClass-based stages (e.g., asm2expression, script2operation) |

The engine can be set globally in `pipeline.yaml` or overridden per stage. CLI override: `-Dpipeline.engine=ETL`

## Pipeline Configuration (`pipeline.yaml`)

```yaml
engine: ZETA
parallel: true

stages:
  - name: esm2psm
    enabled: true
  - name: psm2asm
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

generators:
  - template: judo-psm-generator-sdk-core
    engine: sdk
    targetDirectory: ${project.build.directory}/generated-sources/sdk

validation:
  enabled: true
  failOnError: true

metrics:
  enabled: true
  outputFile: ${project.build.directory}/pipeline-metrics.json
```

### Configuration Priority Chain

```
CLI -D params        (highest)
     ↓
pipeline.yaml
     ↓
pom.xml <configuration>
     ↓
Built-in defaults    (lowest)
```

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

## Technology Stack

### Core Technologies
- **Epsilon Runtime** — ETL/EOL model transformation engine
- **Judo Zeta** — High-performance Java-native transformation engine
- **Eclipse Modeling Framework (EMF)** — Metamodel foundation

### Testing
- **JUnit 5** — Test framework
- **Hamcrest** — Assertion library
- **Mockito** — Mocking framework

### Build & Quality
- **Maven 3.9.4+** with wrapper
- **Lombok** — Annotation processing

## Key Dependencies

```xml
<epsilon-runtime-version>2.8.0.20251022_112123_14c440b1_develop</epsilon-runtime-version>
<judo-tatami-core-version>1.1.4-SNAPSHOT</judo-tatami-core-version>
<judo-tatami-base-version>1.1.6-SNAPSHOT</judo-tatami-base-version>
<judo-tatami-jsl-version>1.1.4-SNAPSHOT</judo-tatami-jsl-version>
<judo-tatami-client-version>1.1.0-SNAPSHOT</judo-tatami-client-version>
<judo-zeta-version>1.0.0-SNAPSHOT</judo-zeta-version>
<judo-meta-psm-version>1.3.0-SNAPSHOT</judo-meta-psm-version>
<judo-meta-asm-version>1.1.4-SNAPSHOT</judo-meta-asm-version>
<judo-meta-esm-version>1.2.0-SNAPSHOT</judo-meta-esm-version>
<judo-meta-rdbms-version>1.0.2-SNAPSHOT</judo-meta-rdbms-version>
<judo-meta-liquibase-version>1.0.2-SNAPSHOT</judo-meta-liquibase-version>
<judo-meta-ui-version>1.1.0-SNAPSHOT</judo-meta-ui-version>
<judo-meta-script-version>1.0.2-SNAPSHOT</judo-meta-script-version>
<judo-meta-expression-version>1.0.5-SNAPSHOT</judo-meta-expression-version>
<judo-meta-keycloak-version>1.0.1-SNAPSHOT</judo-meta-keycloak-version>
<judo-meta-measure-version>1.0.2-SNAPSHOT</judo-meta-measure-version>
```

## Build Commands

```bash
# Full build (tests excluded by default for speed)
mvn install -DskipTests

# Build with unit tests
mvn install

# Build with comparison tests
mvn test -Dgroups=comparison

# Build with performance tests
mvn install -Pperformance

# Run tests only
mvn clean test

# Using wrapper
./mvnw clean install
```

## Test Files

### Pipeline API Tests
- `PipelineConfigTest.java` — Config model tests
- `PipelineStatusTest.java` — Status enum tests
- `PipelineErrorTest.java` — Error model tests
- `ExecutionResultTest.java`, `ExecutionMetricsTest.java` — Result/metrics tests
- `DialectConfigTest.java`, `StageConfigTest.java` — Stage configuration tests
- `GeneratorConfigTest.java`, `GeneratedFileTest.java` — Generator config tests
- `ValidationConfigTest.java`, `MetricsConfigTest.java` — Validation/metrics config tests
- `YamlConfigLoaderTest.java` — YAML config parsing tests
- `ConfigValidatorTest.java`, `ConfigExceptionTest.java` — Config validation tests
- `DiscriminatorEvaluatorTest.java` — Discriminator expression tests
- `TransformationEngineTest.java`, `ComparisonModeTest.java` — Enum tests
- `ErrorCategoryTest.java`, `PipelineStageTest.java` — Enum tests
- `PipelineAggregatorTest.java`, `PipelineAggregatorImplTest.java` — Core aggregator tests
- `PipelineResultTest.java` — Result model tests
- `ConfigurationInheritanceTest.java` — Config inheritance tests
- Discriminator context tests: `EsmDiscriminatorContextTest.java`, `PsmDiscriminatorContextTest.java`, `JslDiscriminatorContextTest.java`, `UiDiscriminatorContextTest.java`

### Pipeline Generator Tests
- `GeneratorEngineAdapterTest.java`, `GeneratorAdapterTest.java`, `GeneratorResultTest.java`
- `EsmGeneratorAdapterTest.java`, `PsmGeneratorAdapterTest.java`, `JslGeneratorAdapterTest.java`
- `TemplateLoaderTest.java`

### Pipeline Testing (Comparison)
- `PipelineComparatorTest.java` — Comparator unit tests
- `FullPipelineComparisonTest.java` — Full pipeline ETL vs Zeta comparison
- `ScriptOutputValidationTest.java` — JSON output format validation

### Pipeline Performance
- `PipelinePerformanceBenchmarkTest.java` — Benchmark orchestration tests
- `PerformanceMetricsCollectorTest.java` — Metrics collection tests
- `SyntheticModelGeneratorTest.java`, `ModelSizeProfileTest.java` — Synthetic model tests

### Workflow Pipeline Tests
- `EsmDefaultWorkflowTest.java`, `PsmDefaultWorkflowTest.java` — Workflow tests
- `EtlAdapterTest.java`, `ZetaAdapterTest.java`, `JavaAdapterTest.java` — Adapter tests
- `PipelineIntegrationTest.java` — Integration test

## ETL-Zeta Model Comparison

The `judo-pipeline-testing` module provides infrastructure for comparing ETL and Zeta transformation outputs.

### PipelineComparator

- **Order-independent comparison** — Collections matched by identifier, not position
- **Typed difference reporting** — `ModelDifference` with detailed context
- **Comparison modes**:
  - `STRICT` — All attributes and references must match exactly
  - `STRUCTURAL` — Element structure must match, annotation differences tolerated (default)
  - `LENIENT` — Major structural elements must match, minor differences allowed

### Running Comparison Tests

```bash
# Run comparison tests
mvn test -Dgroups=comparison

# Full pipeline comparison
mvn test -pl judo-pipeline-testing -Dtest=FullPipelineComparisonTest

# Using helper script
./run-comparison.sh
```

## Extension Points

### Custom Generator Adapters

Register via Java `ServiceLoader`:

1. Implement `hu.blackbelt.judo.pipeline.GeneratorAdapter`
2. Create `META-INF/services/hu.blackbelt.judo.pipeline.GeneratorAdapter`
3. List your implementation class name in that file
4. Add the JAR to the plugin's classpath

## Threading Model

When `parallel: true` (ZETA engine only):

- Stages with no inter-dependencies run concurrently in a `ForkJoinPool`
- Stages that consume the output of an earlier stage wait for that stage to complete
- Generator execution is always sequential and runs after all stages complete
- `PerformanceMetricsCollector` is thread-safe; each stage writes to its own `ExecutionResult`

## Documentation

| Document | Description |
|----------|-------------|
| [User Guide](docs/user-guide.md) | Getting started, Maven plugin goals, CLI overrides |
| [API Reference](docs/api-reference.md) | Java API, enums, config classes, SPI interfaces |
| [Pipeline YAML Reference](docs/pipeline-yaml-reference.md) | Complete `pipeline.yaml` schema |
| [Architecture](docs/architecture.md) | Module structure, data flow, threading model |
| [Comparison Guide](docs/comparison-guide.md) | ETL vs Zeta output comparison |
| [Benchmark Guide](docs/benchmark-guide.md) | Performance benchmarking with synthetic models |
| [Migration Guide](docs/migration-guide.md) | Migrating from legacy tatami plugins |
| [Contributing](docs/contributing.md) | TDD guidelines, coding standards, PR checklist |
| [Debugging Guide](docs/debugging-guide.md) | Common issues and how to fix them |
| [Transformation Docs](docs/transformation/) | Per-stage transformation rule documentation |
| [Fix Specs](docs/fix-specs/) | ETL-Zeta difference fix specifications |

## Example Configurations

Located in `judo-pipeline-examples/configs/`:
- `pipeline-full.yaml` — All stages, generators, validation, and metrics enabled
- `pipeline-minimal.yaml` — Minimal pipeline configuration
- `pipeline-comparison.yaml` — ETL vs Zeta comparison setup
- `pipeline-benchmark.yaml` — Performance benchmarking setup
- `pipeline-rest-only.yaml` — REST API generation only
- `pipeline-ui-only.yaml` — UI generation only

## Related Projects

- **judo-zeta** — High-performance Zeta validation and transformation framework
- **judo-tatami-core** — Core transformation framework and infrastructure
- **judo-tatami-base** — PSM/ASM pipeline (psm2asm, asm2rdbms, rdbms2liquibase, etc.)
- **judo-tatami-client** — UI/client pipeline (esm2ui, ui-validation)
- **judo-tatami-jsl** — JSL language front-end (jsl2psm, jsl2ui)
- **judo-ng/models** — All metamodel definitions:
  - **judo-meta-esm** — Enterprise Service Model metamodel
  - **judo-meta-psm** — Platform Specific Model metamodel
  - **judo-meta-asm** — Abstract Semantic Model metamodel
  - **judo-meta-rdbms** — RDBMS metamodel
  - **judo-meta-script** — Script metamodel
  - **judo-meta-liquibase** — Liquibase metamodel
  - **judo-meta-keycloak** — Keycloak metamodel
  - **judo-meta-measure** — Measure metamodel
  - **judo-meta-expression** — Expression metamodel (and ESM/PSM/ASM variants)
  - **judo-meta-ui** — UI metamodel
- **judo-community** — Parent aggregator project

## OpenSpec Usage

This project uses OpenSpec for change management. See `openspec/AGENTS.md` for:
- Creating proposals
- Change workflow
- Spec format conventions

## Zeta Transformation Implementation

The actual Zeta transformation rules live in the separate transformation repositories (judo-tatami-base, judo-tatami-client, judo-tatami-jsl). This pipeline project orchestrates their execution. For Zeta rule implementation details, see:
- `TRANSFORMATION_PATTERNS.md` — Comprehensive ETL-to-Zeta conversion patterns
- `docs/transformation/` — Per-stage transformation documentation
- `docs/fix-specs/` — Known ETL-Zeta difference fixes

### Key Zeta Patterns (Summary)

1. **Guards**: Return `null` from the transform function to skip elements that don't match
2. **Inline consolidation**: Combine multiple related ETL rules into a single Zeta rule
3. **ID convention**: Use `(psm/{sourceId})/{RuleName}` pattern for traceability
4. **@Extends with @Primary rules**: Never use `@Extends` to reference another `@Primary` rule — extend `@Abstract` rules instead
5. **Thread-safe collections**: Use synchronized helpers when running in parallel mode

### Performance

Expected Zeta speedup over ETL:
- **Psm2Asm**: ~30-45x faster
- **Rdbms2Liquibase**: ~40-50x faster

## Important Notes

1. **This is a pipeline aggregator** — transformation logic lives in separate repos (judo-tatami-base, etc.)
2. **pipeline.yaml** is the primary configuration mechanism for the new pipeline
3. **Legacy workflow modules** (`judo-tatami-workflow-pipeline*`) are maintained for backward compatibility
4. **ETL files remain the source of truth** for transformation logic in the transformation repos
5. **Model comparison** uses `PipelineComparator` with configurable modes (`STRICT`, `STRUCTURAL`, `LENIENT`)
6. **Zeta rules must cover all source types** — check both main types and subtypes
