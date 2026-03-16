# Transformation Documentation

This directory contains documentation for the model transformation rules in judo-tatami-pipeline.

## Overview

The project implements model-to-model transformations using:

1. **ETL** - Epsilon Transformation Language -- proven, sequential, rule-based
2. **ZETA** - Judo Zeta Java-native engine -- faster, supports parallelism (default)
3. **JAVA** - Pure Java WorkClass-based stages (e.g., ASM2EXPRESSION)

## Transformation Modules

| Module | Source | Target | Description |
|--------|--------|--------|-------------|
| [esm2psm](esm2psm.md) | ESM | PSM | Converts Expression/Service Model to Platform-Specific Model |
| [asm2script](asm2script.md) | ASM | Script | Converts Abstract Model to Script model |
| [script2operation](script2operation.md) | Script | Operation | Converts Script model to Operation model |

## Transformation Engines

The engine can be set globally in `pipeline.yaml` or overridden per stage:

```yaml
engine: ZETA
```

CLI override: `-Dpipeline.engine=ETL`

For ETL vs Zeta comparison testing, see the [Comparison Guide](../comparison-guide.md).

## Rule Documentation Format

Each transformation module has its own documentation file with:

1. **Overview** - Purpose and scope of the transformation
2. **Rule Categories** - Groups of related rules
3. **Rule Details** - Individual rule documentation including:
   - Rule name
   - Source element type
   - Target element type
   - Mapping description
   - Guards/conditions

## See Also

- [README.md](../../README.md) - Project overview
- [Architecture](../architecture.md) - Module structure and data flow
- [ETL/Zeta Differences](../ETL_ZETA_DIFFERENCES.md) - Rule-by-rule comparison
