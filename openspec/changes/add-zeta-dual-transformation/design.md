# Design: Zeta Dual Transformation Mode

## Overview

This document describes the architectural design for integrating the Judo Zeta framework into judo-tatami, enabling dual-mode transformation and validation execution.

## Architecture

```mermaid
graph TB
    subgraph Input
        ESM[ESM Model]
        ASM[ASM Model]
    end
    
    subgraph "Transformation Engine Selection"
        TM{Transformation Mode}
        TM -->|epsilon| ETL[Epsilon ETL Engine]
        TM -->|zeta| ZETA[Zeta Java Engine]
        TM -->|dual| DUAL[Both Engines]
    end
    
    subgraph "Epsilon Path"
        ETL --> ETL_EXEC[ETL Executor]
        ETL_EXEC --> ETL_OUT[Output Model A]
    end
    
    subgraph "Zeta Path"
        ZETA --> ZETA_EXEC[Zeta Executor]
        ZETA_EXEC --> ZETA_OUT[Output Model B]
    end
    
    subgraph "Dual Mode"
        DUAL --> ETL_EXEC
        DUAL --> ZETA_EXEC
        ETL_OUT --> COMPARE[Model Comparator]
        ZETA_OUT --> COMPARE
        COMPARE --> RESULT[Comparison Result]
    end
    
    ESM --> TM
    ASM --> TM
```

## Module Structure

### New Common Module

A new `judo-tatami-common` module will contain shared code:

```
judo-tatami-common/
├── src/main/java/
│   └── hu/blackbelt/judo/tatami/common/
│       ├── TransformationMode.java       # Enum: EPSILON, ZETA, DUAL
│       ├── ValidationMode.java           # Enum: EPSILON, ZETA, DUAL  
│       ├── ModelComparator.java          # Structural model comparison
│       ├── TransformationResult.java     # Unified result wrapper
│       └── PerformanceMetrics.java       # Timing and metrics
└── pom.xml
```

### Transformation Module Structure

Each transformation module will have parallel implementations:

```
judo-tatami-esm2psm/
├── src/main/
│   ├── epsilon/                          # Existing ETL/EOL files
│   │   ├── transformations/
│   │   └── operations/
│   └── java/
│       └── hu/blackbelt/judo/tatami/esm2psm/
│           ├── Esm2Psm.java              # Existing ETL executor
│           ├── Esm2PsmZeta.java          # NEW: Zeta executor
│           ├── Esm2PsmDual.java          # NEW: Dual mode coordinator
│           ├── Esm2PsmWork.java          # Workflow work (updated)
│           └── zeta/                     # NEW: Zeta transformations
│               ├── Esm2PsmTransformation.java
│               ├── rules/
│               │   ├── NamespaceRules.java
│               │   ├── TypeRules.java
│               │   ├── DataRules.java
│               │   ├── ServiceRules.java
│               │   ├── MeasureRules.java
│               │   ├── DerivedRules.java
│               │   ├── ActorRules.java
│               │   └── ConstraintRules.java
│               └── extensions/
│                   ├── EsmModelExtensions.java
│                   ├── EsmPackageExtensions.java
│                   ├── EsmNamespaceExtensions.java
│                   └── ...
```

## Transformation Mode Configuration

### Workflow Parameter Integration

```java
public class Esm2PsmWork extends AbstractTransformationWork {
    
    private TransformationMode transformationMode = TransformationMode.ZETA; // Default
    
    public Esm2PsmWork(TransformationContext context) {
        super(context);
        // Read mode from context if specified
        this.transformationMode = context.getParameter(
            "transformationMode", 
            TransformationMode.ZETA
        );
    }
    
    @Override
    public void execute() throws Exception {
        switch (transformationMode) {
            case EPSILON:
                executeEpsilon();
                break;
            case ZETA:
                executeZeta();
                break;
            case DUAL:
                executeDual();
                break;
        }
    }
}
```

### Maven Plugin Configuration

```xml
<configuration>
    <transformationMode>zeta</transformationMode>  <!-- epsilon | zeta | dual -->
    <validationMode>zeta</validationMode>
</configuration>
```

## ETL to Zeta Mapping

### Rule Mapping

| ETL Pattern | Zeta Equivalent |
|-------------|-----------------|
| `rule RuleName` | `@TransformRule(name = "RuleName")` |
| `@abstract rule` | `@Abstract @TransformRule` |
| `@lazy rule` | `@Lazy @TransformRule` |
| `@greedy rule` | `@Greedy @TransformRule` |
| `@primary rule` | `@Primary @TransformRule` |
| `extends ParentRule` | `@Extends("ParentRule")` |
| `guard: condition` | `@Guard` method |
| `transform s : Type` | Method parameter + `sourceTypes` |
| `to t : TargetType` | Return type + `targetTypes` |

### Example Transformation

**ETL (namespace.etl):**
```etl
@abstract
rule CreateNamedElement
  transform s : ESM!NamedElement
  to t : JUDOPSM!NamedElement {
    t.name = s.name;
    t.documentation = s.documentation;
}

rule CreateModel
  transform s : ESM!Model
  to t : JUDOPSM!Model
  extends CreateNamedElement {
    t.setId("(esm/" + s.getId() + ")/Model");
    t.version = s.version;
}
```

**Zeta (NamespaceRules.java):**
```java
@hu.blackbelt.judo.zeta.annotation.TransformationContext(
    sourcePackage = EsmPackage.class,
    targetPackage = PsmPackage.class
)
public class NamespaceRules {

    @Abstract
    @TransformRule(name = "CreateNamedElement")
    public NamedElement createNamedElement(
            hu.blackbelt.judo.meta.esm.namespace.NamedElement source,
            TransformationContext ctx) {
        NamedElement target = ctx.createTarget(NamedElement.class);
        target.setName(source.getName());
        target.setDocumentation(source.getDocumentation());
        return target;
    }

    @TransformRule(name = "CreateModel")
    @Extends("CreateNamedElement")
    public Model createModel(
            hu.blackbelt.judo.meta.esm.namespace.Model source,
            TransformationContext ctx) {
        Model target = ctx.executeParentRule("CreateNamedElement", source);
        target.setId("(esm/" + source.getId() + ")/Model");
        target.setVersion(source.getVersion());
        return target;
    }
}
```

### EOL to ExtensionMethod Mapping

**EOL (namespace.eol):**
```eol
@cached
operation ESM!Model getPSMEquivalent(): JUDOPSM!Model {
    return self.equivalent("CreateModel");
}
```

**Zeta (EsmModelExtensions.java):**
```java
@ExtensionMethod(hu.blackbelt.judo.meta.esm.namespace.Model.class)
public class EsmModelExtensions {

    @Cached
    public Model getPSMEquivalent(
            hu.blackbelt.judo.meta.esm.namespace.Model self,
            TransformationContext ctx) {
        return ctx.equivalent(self, Model.class);
    }
}
```

## Validation Mapping

### EVL to Zeta Mapping

| EVL Pattern | Zeta Equivalent |
|-------------|-----------------|
| `constraint` | `@Constraint` |
| `critique` | `@Critique` |
| `context Type` | Class-level `@ValidationContext` |
| `guard: condition` | `@Guard` method |
| `check: expression` | Method returning boolean |
| `message: "..."` | `message` attribute |

### Constraint Name Constants

```java
public final class EsmConstraintNames {
    public static final String ENTITY_NAME_UNIQUE = "EntityNameUnique";
    public static final String ATTRIBUTE_TYPE_VALID = "AttributeTypeValid";
    public static final String RELATION_TARGET_EXISTS = "RelationTargetExists";
    // ... more constants
    
    private EsmConstraintNames() {}
}
```

Usage:
```java
@Constraint(
    name = EsmConstraintNames.ENTITY_NAME_UNIQUE,
    message = "Entity name must be unique within package"
)
public boolean entityNameUnique(EntityType entity, ValidationContext ctx) {
    // validation logic
}
```

## Model Comparison

### Structural Comparison Algorithm

```java
public class ModelComparator {
    
    public ComparisonResult compare(Resource expected, Resource actual) {
        ComparisonResult result = new ComparisonResult();
        
        // 1. Compare root elements
        compareElements(
            expected.getContents(), 
            actual.getContents(), 
            result
        );
        
        return result;
    }
    
    private void compareElements(
            List<EObject> expected, 
            List<EObject> actual,
            ComparisonResult result) {
        // Match by ID or structural equivalence
        // Compare attributes and references
        // Record differences
    }
}
```

### Comparison Criteria

1. **Element Count**: Same number of elements per type
2. **Element IDs**: Matching XMI IDs
3. **Attribute Values**: Equal primitive attribute values
4. **Reference Targets**: Same referenced elements (by ID)
5. **Containment Structure**: Same parent-child relationships

## Performance Testing

### Benchmark Architecture

```java
@PerformanceTest
public class Esm2PsmPerformanceTest {

    private static final int ELEMENT_COUNT = 10_000;

    @Test
    public void compareTransformationPerformance() {
        EsmModel largeModel = generateLargeModel(ELEMENT_COUNT);

        // Epsilon timing
        long epsilonStart = System.nanoTime();
        PsmModel epsilonResult = executeEpsilon(largeModel);
        long epsilonTime = System.nanoTime() - epsilonStart;

        // Zeta timing
        long zetaStart = System.nanoTime();
        PsmModel zetaResult = executeZeta(largeModel);
        long zetaTime = System.nanoTime() - zetaStart;

        // Report
        log.info("Epsilon: {} ms", epsilonTime / 1_000_000);
        log.info("Zeta: {} ms", zetaTime / 1_000_000);
        log.info("Speedup: {}x", (double) epsilonTime / zetaTime);

        // Verify equivalence
        assertModelsEqual(epsilonResult, zetaResult);
    }
}
```

### Realistic Model Generator (RackInspect-like)

Based on analysis of the RackInspect production model, test models should have similar characteristics:

**RackInspect Model Statistics:**
- Total model size: ~27 MB across all model files
- ESM model: 1.3 MB, 10,722 lines
- PSM model: 4.0 MB, 32,090 lines
- Total typed elements: 4,169+

**Element Distribution:**
| Element Type | Count | Description |
|--------------|-------|-------------|
| EntityType | 72 | Core business entities |
| Attributes (DataMembers) | 1,063 | Entity attributes |
| Relationships | 398 | One-way relations |
| TransferObjectType | 134-170 | Transfer objects (mapped/unmapped) |
| BoundOperations | 953 | Service operations |
| UnboundOperations | 288 | Standalone operations |
| EnumerationTypes | 17-187 | Enumerations |
| Packages | 18 | Namespace structure |

```java
/**
 * Generates realistic test models matching RackInspect production characteristics.
 * DO NOT reference RackInspect directly - generate programmatically.
 */
public class RealisticModelGenerator {

    // RackInspect-derived constants
    private static final int ENTITY_COUNT = 72;
    private static final int ATTRIBUTES_PER_ENTITY = 15; // ~1,063 total
    private static final int RELATIONS_PER_ENTITY = 5;   // ~360 total
    private static final int TRANSFER_OBJECTS = 150;
    private static final int BOUND_OPERATIONS = 950;
    private static final int UNBOUND_OPERATIONS = 290;
    private static final int ENUMERATIONS = 17;
    private static final int PACKAGES = 18;

    public EsmModel generate() {
        EsmModel model = EsmModel.buildEsmModel()
            .name("performance-test")
            .build();

        // 1. Create package structure
        List<Package> packages = createPackages(model, PACKAGES);

        // 2. Create enumeration types
        List<EnumerationType> enums = createEnumerations(packages, ENUMERATIONS);

        // 3. Create entity types with attributes
        List<EntityType> entities = createEntities(packages, ENTITY_COUNT);
        entities.forEach(e -> createAttributes(e, ATTRIBUTES_PER_ENTITY));

        // 4. Create relationships between entities
        createRelationships(entities, RELATIONS_PER_ENTITY);

        // 5. Create transfer objects with bindings
        List<TransferObjectType> transferObjects =
            createTransferObjects(packages, entities, TRANSFER_OBJECTS);

        // 6. Create operations
        createBoundOperations(transferObjects, BOUND_OPERATIONS);
        createUnboundOperations(packages, UNBOUND_OPERATIONS);

        return model;
    }

    /**
     * Scales the model to target element count while maintaining proportions.
     */
    public EsmModel generateScaled(int targetElementCount) {
        double scale = (double) targetElementCount / 4000; // base model ~4000 elements
        return generateWithScale(scale);
    }
}
```

### Performance Test with RackInspect-like Model

```java
@Tag("performance")
public class RealisticPerformanceTest {

    @Test
    public void compareWithRealisticModel() {
        // Generate model with RackInspect characteristics
        EsmModel model = new RealisticModelGenerator().generate();

        // Warmup runs
        for (int i = 0; i < 3; i++) {
            executeEpsilon(model.deepCopy());
            executeZeta(model.deepCopy());
        }

        // Benchmark runs
        List<Long> epsilonTimes = new ArrayList<>();
        List<Long> zetaTimes = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            epsilonTimes.add(measureEpsilon(model.deepCopy()));
            zetaTimes.add(measureZeta(model.deepCopy()));
        }

        // Report averages
        double avgEpsilon = epsilonTimes.stream().mapToLong(Long::longValue).average().orElse(0);
        double avgZeta = zetaTimes.stream().mapToLong(Long::longValue).average().orElse(0);

        log.info("Epsilon avg: {} ms", avgEpsilon / 1_000_000);
        log.info("Zeta avg: {} ms", avgZeta / 1_000_000);
        log.info("Speedup: {}x", avgEpsilon / avgZeta);
    }
}
```

## Testing Strategy

### Parameterized Test Structure

```java
@ParameterizedTest
@EnumSource(TransformationMode.class)
public void testNamespaceTransformation(TransformationMode mode) {
    // Setup
    EsmModel esmModel = createTestModel();
    
    // Execute with specified mode
    PsmModel result = transform(esmModel, mode);
    
    // Assert
    assertThat(result.getContents()).isNotEmpty();
    // ... more assertions
}
```

### Dual Mode Test Base Class

```java
public abstract class DualModeTransformationTest {
    
    @Test
    public void testEquivalence() {
        EsmModel input = createInput();
        
        PsmModel epsilonResult = transformWithEpsilon(input);
        PsmModel zetaResult = transformWithZeta(input);
        
        ComparisonResult comparison = comparator.compare(
            epsilonResult.getResource(),
            zetaResult.getResource()
        );
        
        assertThat(comparison.getDifferences()).isEmpty();
    }
}
```

## Migration Path

### Phase 1: Infrastructure
1. Add judo-zeta dependency
2. Create common module
3. Add mode configuration support

### Phase 2: Transformations
1. Migrate esm2psm (largest, most complex)
2. Migrate asm2script
3. Migrate script2operation

### Phase 3: Validations
1. Migrate esm-validation
2. Migrate expression-esm-validation

### Phase 4: Testing & Documentation
1. Add parameterized tests
2. Add performance tests
3. Convert documentation
4. Update READMEs

## Trade-offs

### Chosen Approach: Parallel Implementations

**Pros:**
- Clear separation of concerns
- Easy to compare and debug
- Can remove Epsilon later
- No risk to existing functionality

**Cons:**
- Code duplication
- Maintenance of two implementations
- Larger codebase

### Alternative: Wrapper Approach (Rejected)

Would wrap Epsilon execution in Zeta interfaces. Rejected because it doesn't provide performance benefits and adds complexity.

### Alternative: Full Replacement (Rejected)

Would remove Epsilon entirely. Rejected because it's too risky and doesn't allow validation of the new implementation.
