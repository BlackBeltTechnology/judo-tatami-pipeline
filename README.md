# judo-tatami-pipeline

Unified pipeline aggregator for the JUDO platform. Orchestrates all model-to-model transformations, code generation, and validation through a single Maven plugin and Java API.

## Quick Start

### pipeline.yaml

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
```

### Maven Plugin

```xml
<plugin>
    <groupId>hu.blackbelt.judo.tatami</groupId>
    <artifactId>judo-pipeline-maven-plugin</artifactId>
    <version>${judo-tatami-pipeline-version}</version>
    <executions>
        <execution>
            <id>execute-pipeline</id>
            <phase>compile</phase>
            <goals>
                <goal>execute</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

## Module Structure

### Pipeline Modules (new)

| Module | Description |
|--------|-------------|
| `judo-pipeline-api` | Core interfaces, enums, config and result types |
| `judo-pipeline-core` | Pipeline execution engine, YAML config loader, adapter wiring |
| `judo-pipeline-maven-plugin` | Unified Maven plugin (execute, generate, validate, compare, benchmark) |
| `judo-pipeline-generators` | Generator engine adapters (ESM, PSM, JSL, UI) |
| `judo-pipeline-testing` | ETL vs Zeta comparison framework, test utilities |
| `judo-pipeline-performance` | Benchmarking, synthetic model generation, memory profiling |
| `judo-pipeline-examples` | Example `pipeline.yaml` configurations |
| `judo-pipeline-scripts` | Bash helper scripts for comparison and benchmarking |

### Legacy Modules

| Module | Description |
|--------|-------------|
| `judo-tatami-workflow-pipeline` | Original workflow pipeline implementation |
| `judo-tatami-workflow-pipeline-maven-plugin` | Original Maven plugin (use `judo-pipeline-maven-plugin` instead) |
| `judo-tatami-workflow-pipeline-maven-plugin-test` | Tests for the original plugin |

See [docs/migration-guide.md](docs/migration-guide.md) for migrating from the legacy plugins.

## Pipeline Stages

| Stage | Input | Output |
|-------|-------|--------|
| `esm2psm` | ESM | PSM |
| `jsl2psm` | JSL | PSM (not accepted in the YAML of this workflow) |
| `psm2asm` | PSM | ASM |
| `psm2measure` | PSM | Measure |
| `asm2expression` | ASM | Expression |
| `asm2query` | ASM + Expression | Query (`<name>-query.model`, needs `asm2expression`) |
| `asm2keycloak` | ASM | Keycloak |
| `asm2script` | ASM | Script |
| `asm2rdbms` | ASM | RDBMS |
| `rdbms2liquibase` | RDBMS | Liquibase |
| `script2operation` | Script | Operation |
| `esm2ui` | ESM | UI |
| `jsl2ui` | JSL | UI (not accepted in the YAML of this workflow) |

## Transformation Engines

| Engine | Description |
|--------|-------------|
| `ETL` | Epsilon Transformation Language -- proven, sequential, rule-based |
| `ZETA` | Judo Zeta Java-native engine -- faster, supports parallelism |
| `JAVA` | Pure Java WorkClass-based stages (e.g., ASM2EXPRESSION) |

The engine can be set globally in `pipeline.yaml` or overridden per stage. CLI override: `-Dpipeline.engine=ETL`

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
| [ETL/Zeta Differences](docs/ETL_ZETA_DIFFERENCES.md) | Rule-by-rule comparison of ETL and Zeta implementations |
| [Transformation Docs](docs/transformation/) | Per-stage transformation rule documentation |

## Building

```bash
# Full build (tests excluded by default for speed)
mvn install -DskipTests

# Build with unit tests
mvn install

# Build with comparison tests
mvn test -Dgroups=comparison

# Build with performance tests
mvn install -Pperformance
```

**Prerequisites:** Java 11+, Maven 3.8+

## Context

This project is part of the [judo-community](https://github.com/BlackBeltTechnology/judo-community) aggregator project.

## Contributing

See [docs/contributing.md](docs/contributing.md) for development guidelines, TDD conventions, and PR checklist.

## License

This project is licensed under the [Eclipse Public License - v 2.0](https://www.eclipse.org/legal/epl-2.0/).
