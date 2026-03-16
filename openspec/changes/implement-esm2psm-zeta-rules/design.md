# Design: Implement ESM2PSM Zeta Transformation Rules

## Architecture Overview

The Zeta transformation framework provides a Java-based alternative to Epsilon ETL. Transformations are defined using annotations and functional interfaces.

```
┌─────────────────────────────────────────────────────────────────────┐
│                      Esm2PsmZeta Executor                           │
├─────────────────────────────────────────────────────────────────────┤
│  TransformationRegistry ────► TransformationExecutor                │
│       │                              │                              │
│       ▼                              ▼                              │
│  Rule Classes:                 TransformationContext:               │
│  - NamespaceRules              - Source/Target ResourceSets         │
│  - TypeRules                   - ElementResolutionCache             │
│  - DataRules                   - ExtensionMethodRegistry            │
│  - ServiceRules                - equivalent() / executeParentRule() │
│  - MeasureRules                                                     │
│  - ActorRules                                                       │
│  - ConstraintRules                                                  │
└─────────────────────────────────────────────────────────────────────┘
```

## Package Structure

```
hu.blackbelt.judo.tatami.esm2psm.zeta/
├── Esm2PsmZeta.java                 # Main executor
├── Esm2PsmTransformationRuleNames.java  # Constants (existing)
├── rules/
│   ├── NamespaceRules.java
│   ├── TypeRules.java
│   ├── DataRules.java
│   ├── ServiceRules.java
│   ├── MeasureRules.java
│   ├── ActorRules.java
│   └── ConstraintRules.java
└── extensions/
    ├── EsmModelExtensions.java
    ├── EsmPackageExtensions.java
    ├── EsmEntityExtensions.java
    └── EsmTransferObjectExtensions.java
```

## Annotation Mapping from ETL to Zeta

### Rule Types

| ETL Modifier | Zeta Annotation | Description |
|--------------|-----------------|-------------|
| `@abstract` | `@Abstract` | Rule only executes via parent call |
| `@lazy` | `@Lazy` | Rule executes on-demand via equivalent() |
| `@greedy` | `@Greedy` | Rule matches subtype instances |
| `@primary` | `@Primary` | Primary rule for equivalent() disambiguation |
| `extends RuleName` | `@Extends("RuleName")` | Inherits from parent rule |

### Rule Definition Pattern

**ETL:**
```etl
@abstract
rule CreateNamedElement
  transform s : ESM!NamedElement
  to t : JUDOPSM!NamedElement {
    t.name = s.name;
    t.documentation = s.documentation;
}
```

**Zeta:**
```java
@TransformRule(name = "CreateNamedElement")
@Transform(type = NamedElement.class)
@Abstract
public TransformFunction<NamedElement, hu.blackbelt.judo.meta.psm.namespace.NamedElement> createNamedElement() {
    return (source, ctx) -> {
        var target = ctx.createTarget(hu.blackbelt.judo.meta.psm.namespace.NamedElement.class);
        target.setName(source.getName());
        target.setDocumentation(source.getDocumentation());
        return target;
    };
}
```

### Extension Method Pattern

**ETL (operation):**
```eol
operation ESM!Model getPSMEquivalent() : JUDOPSM!Model {
    return self.equivalent("CreateModel");
}
```

**Zeta:**
```java
@ExtensionMethod(Model.class)
public class EsmModelExtensions {
    @Cached
    public hu.blackbelt.judo.meta.psm.namespace.Model getPSMEquivalent(
            Model source, TransformationContext ctx) {
        return ctx.equivalent(source, "CreateModel");
    }
}
```

## Rule Execution Flow

```
1. TransformationExecutor.transform()
   │
   ├── Phase 1: Eager Rules
   │   ├── Collect source elements from registered resources
   │   ├── For each element:
   │   │   ├── Find matching rules (type check + guard)
   │   │   ├── Skip @Abstract and @Lazy rules
   │   │   ├── Check ElementResolutionCache for cached result
   │   │   ├── Execute rule.execute(source, context)
   │   │   └── Cache result for equivalent() lookups
   │   └── Multi-source rules execute separately (Cartesian product)
   │
   ├── Phase 2: Lazy Rules (on-demand)
   │   └── Execute when equivalent() is called with rule name
   │
   └── Post-processing
       └── Commit staged elements, clear caches
```

## Key Context Methods

### equivalent(source, ruleName)

Retrieves or creates the target element for a source using the specified rule:
1. Check cache for existing mapping
2. If not cached, execute the rule (including parent rules)
3. Cache and return the result

### executeParentRule(parentRuleName, source)

Executes a parent rule and returns its result:
1. Check if already executed (idempotent)
2. Execute parent rule
3. Cache result
4. Return cached result

### createTarget(targetClass)

Creates a new target element:
1. Instantiate using target package factory
2. If staging enabled, add to staging area
3. Otherwise, add to target resource

## Handling Complex Patterns

### Multiple Rules for Same Source

ETL allows multiple rules for the same source type. In Zeta, each produces a different target:

```java
@TransformRule(name = "Entity2Table")
@Transform(type = EntityType.class)
public TransformFunction<EntityType, Table> entity2Table() { ... }

@TransformRule(name = "Entity2Audit")
@Transform(type = EntityType.class)
public TransformFunction<EntityType, AuditLog> entity2Audit() { ... }
```

### Lazy Rules with Container Navigation

For lazy rules like `CreateExtensionPackage`:

```java
@TransformRule(name = "CreateExtensionPackage")
@Transform(type = Package.class)
@Lazy
public TransformFunction<Package, hu.blackbelt.judo.meta.psm.namespace.Package> createExtensionPackage() {
    return (source, ctx) -> {
        var target = ctx.createTarget(hu.blackbelt.judo.meta.psm.namespace.Package.class);
        target.setId("(esm/" + source.getId() + ")/ExtensionPackage");
        target.setName(source.getName());

        // Navigate to container and get its extension namespace equivalent
        var containerExt = EsmPackageExtensions.getPSMExtensionNamespaceEquivalent(
            (NamespaceElement) source.eContainer(), ctx);
        containerExt.getPackages().add(target);

        return target;
    };
}
```

## Integration with Esm2Psm

Update `Esm2Psm.executeZetaTransformation()`:

```java
private static Esm2PsmTransformationTrace executeZetaTransformation(Esm2PsmParameter parameter) throws Exception {
    // Create Zeta transformation context
    TransformationRegistry registry = new TransformationRegistry();
    registry.register(NamespaceRules.class);
    registry.register(TypeRules.class);
    registry.register(DataRules.class);
    registry.register(ServiceRules.class);
    registry.register(MeasureRules.class);
    registry.register(ActorRules.class);
    registry.register(ConstraintRules.class);

    ExtensionMethodRegistry extensionRegistry = new ExtensionMethodRegistry();
    extensionRegistry.register(EsmModelExtensions.class);
    extensionRegistry.register(EsmPackageExtensions.class);
    // ... register other extensions

    ModelProvider modelProvider = new EsmModelProvider(parameter.esmModel);

    TransformationContext context = new TransformationContext(
        modelProvider,
        parameter.esmModel.getResourceSet(),
        parameter.psmModel.getResourceSet(),
        extensionRegistry
    );
    context.setTransformationRegistry(registry);
    context.setTargetPackage(PsmPackage.eINSTANCE);

    TransformationExecutor executor = TransformationExecutor.builder()
        .registry(registry)
        .context(context)
        .parallel(parameter.parallel)
        .build();

    TransformationResult result = executor.transform();

    // Convert trace to Esm2PsmTransformationTrace format
    return convertToEsm2PsmTrace(result, parameter);
}
```

## Testing Strategy

1. **Unit Tests**: Test individual rules with minimal models
2. **Integration Tests**: Run existing parameterized tests with ZETA mode
3. **Equivalence Tests**: Compare EPSILON vs ZETA output using ModelComparator
4. **Performance Tests**: Benchmark with RealisticModelGenerator

## Migration Checklist

For each ETL file, create corresponding Zeta class:

- [ ] namespace.etl → NamespaceRules.java
- [ ] type.etl → TypeRules.java
- [ ] entityType.etl → DataRules.java (part 1)
- [ ] primitiveTypedElement.etl → DataRules.java (part 2)
- [ ] referenceTypedElement.etl → DataRules.java (part 3)
- [ ] sequence.etl → DataRules.java (part 4)
- [ ] transferObjectType.etl → ServiceRules.java (part 1)
- [ ] transferAttribute.etl → ServiceRules.java (part 2)
- [ ] transferObjectRelation.etl → ServiceRules.java (part 3)
- [ ] operation.etl → ServiceRules.java (part 4)
- [ ] measure.etl → MeasureRules.java
- [ ] expressionType.etl → DerivedRules.java (part 1)
- [ ] primitiveAccessor.etl → DerivedRules.java (part 2)
- [ ] referenceAccessor.etl → DerivedRules.java (part 3)
- [ ] actorType.etl → ActorRules.java
- [ ] invariantConstraint.etl → ConstraintRules.java
