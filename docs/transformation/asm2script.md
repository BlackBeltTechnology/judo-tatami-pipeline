# ASM to Script Transformation

## Overview

The ASM to Script transformation converts an Abstract Service Model (ASM) into a Script model containing executable script definitions.

**Module:** `judo-tatami-asm2script`

**Status:** Zeta implementation pending

## Source and Target Models

- **Source:** ASM (Abstract Service Model)
  - Contains abstract service definitions
  - Platform-independent representation
- **Target:** Script Model
  - Executable script definitions
  - Used for operation implementation

## Implementation

### ETL Location

```
src/main/epsilon/transformations/
└── asm2script.etl
```

### Zeta Location

```
src/main/java/hu/blackbelt/judo/tatami/asm2script/zeta/
├── Asm2ScriptZeta.java              # Executor (placeholder)
└── rules/                           # Pending implementation
```

## Usage

### Pipeline Configuration

```yaml
# pipeline.yaml
engine: ZETA
stages:
  - name: asm2script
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
- [Script to Operation](script2operation.md)
