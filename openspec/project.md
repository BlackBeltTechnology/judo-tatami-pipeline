# Judo Tatami - Project Overview

## Description

Judo Tatami is an Eclipse Epsilon runtime transformation framework for the JUDO platform. It provides model-to-model transformations using ETL (Epsilon Transformation Language) and validations using EVL (Epsilon Validation Language).

## Repository

- **Location**: BlackBeltTechnology/judo-tatami
- **License**: Eclipse Public License 2.0 (EPL-2.0)
- **Java Version**: 21
- **Build System**: Maven with OSGi Bundle Plugin

## Technology Stack

### Core Technologies
- **Eclipse Modeling Framework (EMF)** - Model foundation
- **Ecore** - Model definition language
- **Epsilon Runtime** 2.8.0 - ETL/EVL/EOL transformation and validation support
- **Judo Tatami Core** - Core transformation framework
- **Judo Zeta** - Java-based transformation and validation framework (new)

### Runtime
- **OSGi Bundle** - Packaged as OSGi bundles
- **SLF4J** 2.0.16 - Logging facade

### Build & Quality
- **Maven** 3.9.4+
- **JaCoCo** 0.8.12 - Code coverage
- **SonarQube** 3.9.1 - Code quality
- **Lombok** 1.18.34 - Annotation processing

## Modules

| Module | Purpose |
|--------|---------|
| `judo-tatami-esm2psm` | ESM to PSM transformation |
| `judo-tatami-asm2script` | ASM to Script transformation |
| `judo-tatami-script2operation` | Script to Operation transformation |
| `judo-tatami-esm-validation` | ESM model validation |
| `judo-tatami-expression-esm-validation` | Expression ESM validation |
| `judo-tatami-workflow` | Workflow orchestration |
| `judo-tatami-workflow-osgi` | OSGi workflow support |
| `judo-tatami-workflow-maven-plugin` | Maven plugin for workflows |
| `judo-tatami-workflow-maven-plugin-docs` | Plugin documentation |
| `judo-tatami-workflow-maven-plugin-test` | Plugin tests |
| `judo-tatami-karaf-features` | Karaf features |

## Key Transformation Patterns

### ETL Transformation Structure
- Main transformation file imports module-specific transformations
- EOL files provide extension operations for model elements
- Transformations use `@cached`, `@lazy`, `@abstract` annotations
- `equivalent()` function links source to target elements

### Validation Structure
- EVL files define constraints and critiques
- Constraints produce errors, critiques produce warnings
- Validations run before transformations

## Related Projects

- `judo-zeta` - Java-based transformation framework (at /Users/robson/Project/judo-ng/runtime/judo-zeta)
- `judo-tatami-core` - Core transformation framework
- `judo-tatami-base` - Base transformations (asm2rdbms, psm2asm, etc.)
- `judo-meta-*` - Metamodel definitions (at /Users/robson/Project/judo-ng/models)

## Build Commands

```bash
# Standard build
mvn clean install

# Skip tests
mvn clean install -DskipTests
```

## Git Workflow

- **Main Branch**: `develop`
- **Versioning**: SNAPSHOT-based development
