# Script to Operation Transformation

## Overview

The Script to Operation transformation converts Script model definitions into bound operation implementations.

**Module:** `judo-tatami-script2operation`

**Status:** Zeta implementation pending

## Source and Target Models

- **Source:** Script Model
  - Executable script definitions
  - Abstract operation implementations
- **Target:** Operation Model
  - Bound operation implementations
  - Ready for runtime execution

## Implementation

### ETL Location

```
src/main/epsilon/transformations/
└── script2operation.etl
```

### Zeta Location

```
src/main/java/hu/blackbelt/judo/tatami/script2operation/zeta/
├── Script2OperationZeta.java        # Executor (placeholder)
└── rules/                           # Pending implementation
```

## Usage

### Pipeline Configuration

```yaml
# pipeline.yaml
engine: ZETA
stages:
  - name: script2operation
    enabled: true
```

### Maven Plugin

```xml
<plugin>
    <groupId>hu.blackbelt.judo.tatami</groupId>
    <artifactId>judo-pipeline-maven-plugin</artifactId>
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

## Transformation Engines

- **ETL** - Epsilon Transformation Language
- **ZETA** - Judo Zeta Java-native engine (Zeta implementation pending for this stage)

## See Also

- [Transformation Overview](README.md)
- [ESM to PSM](esm2psm.md)
- [ASM to Script](asm2script.md)
