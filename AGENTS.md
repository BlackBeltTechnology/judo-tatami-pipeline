
# JUDO Tatami - Project Documentation

## Project Overview

**Repository:** BlackBeltTechnology/judo-tatami
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven 3.9.4+ with OSGi bundles

This project contains the model transformation pipeline for the JUDO platform. It transforms source models (ESM - Enterprise Service Model, PSM - Platform Specific Model) into target models (ASM, RDBMS, Script, Liquibase, Keycloak, Measure) using both Epsilon ETL (Epsilon Transformation Language) and high-performance Zeta transformations.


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
judo-tatami/
├── judo-tatami-core/                        # Core transformation framework
├── judo-tatami-common/                      # Common utilities and helpers
│
├── ESM Transformation Pipeline
│   ├── judo-tatami-esm2psm/                 # ESM to PSM transformation
│   ├── judo-tatami-esm-validation/          # ESM model validation
│   └── judo-tatami-expression-esm-validation/ # Expression on ESM validation
│
├── PSM Transformation Pipeline
│   ├── judo-tatami-psm2asm/                 # PSM to ASM transformation
│   ├── judo-tatami-psm2measure/             # PSM to Measure transformation
│   ├── judo-tatami-psm-validation/          # PSM model validation
│   └── judo-tatami-expression-psm-validation/ # Expression on PSM validation
│
├── ASM Transformation Pipeline
│   ├── judo-tatami-asm2rdbms/               # ASM to RDBMS transformation
│   ├── judo-tatami-asm2expression/          # ASM to Expression transformation
│   ├── judo-tatami-asm2keycloak/            # ASM to Keycloak transformation
│   ├── judo-tatami-asm2script/              # ASM to Script transformation
│   ├── judo-tatami-asm2sdk/                 # ASM to SDK generation
│   ├── judo-tatami-asm-validation/          # ASM model validation
│   └── judo-tatami-expression-asm-validation/ # Expression on ASM validation
│
├── RDBMS & Script Pipeline
│   ├── judo-tatami-rdbms2liquibase/         # RDBMS to Liquibase transformation
│   └── judo-tatami-script2operation/        # Script to Operation transformation
│
├── Workflow & Maven Integration
│   ├── judo-tatami-workflow/                # Workflow orchestration framework
│   ├── judo-tatami-workflow-osgi/           # Workflow OSGi support
│   ├── judo-tatami-workflow-maven-plugin/   # Maven plugin for workflows
│   ├── judo-tatami-workflow-maven-plugin-docs/ # Plugin documentation
│   └── judo-tatami-workflow-maven-plugin-test/  # Plugin tests
│
├── Karaf Runtime & Features
│   ├── judo-tatami-karaf-features/          # Karaf feature definitions
│   └── judo-tatami-karaf-kar/               # Karaf KAR archives
│
└── openspec/                                # OpenSpec change management
```

> **Multi-repo note:** Transformations span 4 separate git repositories:
> | Repo | Contains |
> |------|----------|
> | `judo-tatami` | Core framework, ESM pipeline, Script pipeline, Karaf |
> | `judo-tatami-base` | PSM/ASM pipeline (main backend platform) |
> | `judo-tatami-client` | UI/client pipeline (ESM→UI) |
> | `judo-tatami-jsl` | JSL language front-end (JSL→PSM, JSL→UI) |

### UI/Client Pipeline (`judo-tatami-client`)

```
judo-tatami-client/
├── judo-tatami-esm2ui/                       # ESM to UI transformation (ETL + Zeta dual)
├── judo-tatami-ui-validation/                # UI model validation
└── judo-tatami-client-workflow/              # Workflow orchestration for client pipeline
```

### JSL Pipeline (`judo-tatami-jsl`)

```
judo-tatami-jsl/
├── judo-tatami-jsl-jsl2psm/                  # JSL to PSM transformation (ETL + Zeta dual)
├── judo-tatami-jsl-jsl2ui/                   # JSL to UI transformation (ETL + Zeta dual)
└── judo-tatami-jsl-workflow/                 # Workflow orchestration (full JSL→PSM→ASM→UI pipeline)
```

## Transformation Pipeline

```
JSL (Judo Specification Language)
  ├→ (judo-tatami-jsl-jsl2psm) → PSM (Platform Specific Model)
  └→ (judo-tatami-jsl-jsl2ui) ──┐
                                 ▼
ESM (Enterprise Service Model)  UI Model
  ├→ (judo-tatami-esm2psm)       └── ui-validation (judo-tatami-ui-validation)
  │    ↓
  │   PSM (Platform Specific Model)
  │    ↓ (judo-tatami-psm2asm)
  │   ASM (Abstract Semantic Model)
  │    ├→ (judo-tatami-asm2rdbms) → RDBMS Schema
  │    │   └→ (judo-tatami-rdbms2liquibase) → Liquibase Changelog
  │    ├→ (judo-tatami-asm2expression) → Expression Model
  │    ├→ (judo-tatami-asm2keycloak) → Keycloak Config
  │    ├→ (judo-tatami-asm2script) → Script Model
  │    │   └→ (judo-tatami-script2operation) → Operation Implementation
  │    └→ (judo-tatami-asm2sdk) → SDK Generation
  │   PSM
  │    └→ (judo-tatami-psm2measure) → Measure Model
  │
  └→ (judo-tatami-esm2ui) → UI Model
                              └── ui-validation (judo-tatami-ui-validation)

Workflow Orchestration
  judo-tatami-workflow → coordinates transformation chains
  judo-tatami-workflow-maven-plugin → Maven integration
  judo-tatami-jsl-workflow → coordinates full JSL pipeline (PSM+ASM+UI)
  judo-tatami-client-workflow → coordinates UI/client pipeline
```

## Transformation Modules

| Module | Source | Target | Technology | Description |
|--------|--------|--------|------------|-------------|
| **Core Framework** |
| judo-tatami-core | - | - | Java | Core transformation framework and infrastructure |
| judo-tatami-common | - | - | Java | Common utilities, helpers, and shared code |
| judo-tatami-workflow | - | - | Java | Workflow orchestration framework |
| **ESM Pipeline** |
| judo-tatami-esm2psm | ESM | PSM | ETL/Zeta | Transform Enterprise Service Model to Platform Specific Model |
| judo-tatami-esm-validation | ESM | - | Java | ESM model validation |
| **PSM Pipeline** |
| judo-tatami-psm2asm | PSM | ASM | ETL/Zeta | Main transformation from platform model to abstract semantic model |
| judo-tatami-psm2measure | PSM | Measure | ETL | Extract measurement units and definitions |
| judo-tatami-psm-validation | PSM | - | Java | PSM model validation |
| **ASM Pipeline** |
| judo-tatami-asm2rdbms | ASM | RDBMS | ETL/Zeta | Generate relational database schema |
| judo-tatami-asm2expression | ASM | Expression | Java | Build expression model (Java-based) |
| judo-tatami-asm2keycloak | ASM | Keycloak | ETL | Generate Keycloak authentication config |
| judo-tatami-asm2script | ASM | Script | ETL/Zeta | Generate script model for operations |
| judo-tatami-asm2sdk | ASM | SDK | Java | Generate SDK artifacts |
| judo-tatami-asm-validation | ASM | - | Java | ASM model validation |
| **RDBMS & Script Pipeline** |
| judo-tatami-rdbms2liquibase | RDBMS | Liquibase | ETL/Zeta | Generate database migration scripts |
| judo-tatami-script2operation | Script | Operation | Java | Transform script to executable operations |
| **Expression Validation** |
| judo-tatami-expression-esm-validation | Expression+ESM | - | Java | Expression validation on ESM |
| judo-tatami-expression-psm-validation | Expression+PSM | - | Java | Expression validation on PSM |
| judo-tatami-expression-asm-validation | Expression+ASM | - | Java | Expression validation on ASM |
| **UI/Client Pipeline** (`judo-tatami-client`) |
| judo-tatami-esm2ui | ESM | UI | ETL/Zeta | Generate UI model from Enterprise Service Model |
| judo-tatami-ui-validation | UI | - | Java | UI model validation |
| **JSL Pipeline** (`judo-tatami-jsl`) |
| judo-tatami-jsl-jsl2psm | JSL | PSM | ETL/Zeta | Transform JSL source model to Platform Specific Model |
| judo-tatami-jsl-jsl2ui | JSL | UI | ETL/Zeta | Transform JSL source model to UI model |

## ETL File Locations

Each transformation module follows this structure:
```
judo-tatami-<source>2<target>/
├── src/main/epsilon/
│   └── transformations/
│       ├── <source>To<Target>.etl   # Main transformation file
│       ├── modules/                  # Domain-specific transformations
│       │   ├── <domain1>.etl
│       │   └── <domain2>.etl
│       └── utils/                    # Utility functions
│           └── <utility>.eol
└── src/test/java/
    └── hu/blackbelt/judo/tatami/<source>2<target>/
        ├── <Source>2<Target>Test.java
        └── <Source>2<Target>WorkTest.java
```

## Technology Stack

### Core Technologies
- **Epsilon Runtime** 2.8.0 - ETL/EOL model transformation engine
- **Eclipse Modeling Framework (EMF)** - Metamodel foundation
- **Apache Felix** 5.1.8 - OSGi bundle plugin

### Testing
- **JUnit 5** - Test framework
- **Hamcrest** - Assertion library
- **Mockito** - Mocking framework

### Build & Quality
- **Maven 3.9.4+** with wrapper
- **JaCoCo** 0.8.12 - Code coverage
- **Lombok** 1.18.34 - Annotation processing

## Key Dependencies

```xml
<epsilon-runtime-version>2.8.0.20250820_074004_d018a661_develop</epsilon-runtime-version>
<judo-tatami-core-version>1.1.4.20250819_223206_e27883c8_develop</judo-tatami-core-version>
<judo-meta-psm-version>1.3.0.20250919_125549_76114348_develop</judo-meta-psm-version>
<judo-meta-asm-version>1.1.4.20250820_074844_0c801b69_develop</judo-meta-asm-version>
<judo-meta-rdbms-version>1.0.2.20250820_074908_e92e146c_develop</judo-meta-rdbms-version>
<judo-meta-liquibase-version>1.0.2.20250820_074950_9d7b02ff_develop</judo-meta-liquibase-version>
```

## Build Commands

```bash
# Standard build
mvn clean install
# or with wrapper
./mvnw clean install

# Run tests only
mvn clean test

# Skip tests
mvn clean install -DskipTests

# Build with specific profile
mvn clean install -Pmodules
```

## Test Files

### PSM2ASM Tests (11 files)
- `Psm2AsmTest.java` - Main transformation test
- `Psm2AsmWorkTest.java` - Work class test
- `Psm2AsmDataTest.java` - Data transformation test
- `Psm2AsmTypeTest.java` - Type transformation test
- `Psm2AsmDerivedTest.java` - Derived attribute test
- `Psm2AsmNamespaceTest.java` - Namespace test
- `Psm2AsmInheritanceTest.java` - Inheritance test
- `Psm2AsmAccessPointTest.java` - Access point test
- `Psm2AsmServiceTest.java` - Service test
- `OperationTest.java` - Operation test
- `AccessPointTest.java` - Actor/access point test

### Other Module Tests
- `Psm2MeasureTest.java`, `Psm2MeasureWorkTest.java`
- `Asm2RdbmsRelationMappingTest.java` and related tests
- `Rdbms2LiquibaseTest.java`, `Rdbms2LiquibaseContentTest.java`
- `Asm2KeycloakTest.java`, `Asm2KeycloakWorkTest.java`
- `Asm2ExpressionTest.java`, `Asm2ExpressionWorkTest.java`

## Code Patterns

### Transformation Execution

```java
// Execute PSM to ASM transformation
Psm2AsmTransformationTrace trace = executePsm2AsmTransformation(
    psm2AsmParameter()
        .psmModel(psmModel)
        .asmModel(asmModel)
);

// Access transformation trace
Map<EObject, List<EObject>> resolvedTrace = trace.getTransformationTrace();
```

### Work Class Pattern

```java
public class Psm2AsmWork {
    private final PsmModel psmModel;
    private final AsmModel asmModel;
    
    public void execute() {
        // Execute transformation
    }
}
```

## Related Projects

- **judo-zeta** - High-performance Zeta validation and transformation framework
- **judo-ng/models** - All metamodel definitions:
  - **judo-meta-esm** - Enterprise Service Model metamodel
  - **judo-meta-psm** - Platform Specific Model metamodel
  - **judo-meta-asm** - Abstract Semantic Model metamodel
  - **judo-meta-rdbms** - RDBMS metamodel
  - **judo-meta-script** - Script metamodel
  - **judo-meta-liquibase** - Liquibase metamodel
  - **judo-meta-keycloak** - Keycloak metamodel
  - **judo-meta-measure** - Measure metamodel
  - **judo-meta-expression** - Expression metamodel (and ESM/PSM/ASM variants)
- **judo-tatami-client** - UI/client transformation pipeline (ESM→UI, JSL→UI)
- **judo-tatami-jsl** - JSL language front-end pipeline (JSL→PSM, JSL→UI)
- **judo-community** - Parent aggregator project

## OpenSpec Usage

This project uses OpenSpec for change management. See `openspec/AGENTS.md` for:
- Creating proposals
- Change workflow
- Spec format conventions

## ETL-Zeta Model Comparison

The project includes infrastructure for comparing ETL and Zeta transformation outputs. This is useful for validating that both transformation engines produce equivalent models.

### ModelComparator

Each transformation module includes a `ModelComparator` utility class that provides:
- **Order-independent comparison** - Collections matched by identifier, not position
- **Typed difference reporting** - `MissingElement`, `ExtraElement`, `ValueMismatch`, `TypeMismatch`
- **Comparison modes**:
  - `STRICT` - All attributes and references must match exactly
  - `STRUCTURAL` - Element structure must match, annotation differences tolerated (default)
  - `LENIENT` - Major structural elements must match, minor differences allowed

### Configuration via System Properties

```bash
# Enable/disable comparison (default: true)
-Djudo.test.comparison.enabled=true

# Comparison mode (default: STRUCTURAL)
-Djudo.test.comparison.mode=STRICT|STRUCTURAL|LENIENT

# Maximum differences to report (default: 50)
-Djudo.test.comparison.maxDifferences=100

# Output file for diff report (optional)
-Djudo.test.comparison.reportFile=target/comparison-report.txt
```

### Usage in Tests

```java
// Assert models are equivalent (uses configured mode)
ModelComparator.assertEquivalent(expectedModel, actualModel);

// Compare with specific mode
ModelComparator.assertEquivalent(expectedModel, actualModel, ComparisonMode.STRICT);

// Get detailed comparison result
ComparisonResult result = ModelComparator.compare(model1, model2);
if (!result.isEquivalent()) {
    System.out.println(result.getSummary());
    System.out.println(result.getDetailedReport());
}

// Filter differences by type
List<MissingElement> missing = result.getDifferencesOfType(MissingElement.class);
```

### Running Comparison Tests

```bash
# Run with default STRUCTURAL mode
mvn test -Dtest=Psm2AsmDualTransformationTest

# Run with STRICT mode
mvn test -Dtest=Psm2AsmDualTransformationTest -Djudo.test.comparison.mode=STRICT

# Disable comparison (skip comparison tests)
mvn test -Djudo.test.comparison.enabled=false
```

## Zeta Transformation Implementation

The project includes a high-performance Zeta-based transformation engine alongside the original ETL engine. Zeta transformations are implemented in Java and provide significant performance improvements (30-45x faster than ETL).

### Architecture

Each transformation module that supports Zeta has this structure:
```
judo-tatami-<source>2<target>/
├── src/main/java/hu/blackbelt/judo/tatami/<source>2<target>/
│   ├── <Source>2<Target>Work.java           # Main work class (supports both engines)
│   └── zeta/
│       ├── <Source>2<Target>ZetaTransformation.java  # Main Zeta transformation
│       ├── <Source>2<Target>RuleNames.java           # Rule name constants
│       ├── <Source>2<Target>Helper.java              # Helper utilities
│       └── rules/                                     # Rule implementations
│           ├── NamespaceRules.java
│           ├── DataRules.java
│           ├── TransferObjectRules.java
│           ├── OperationRules.java
│           ├── DerivedRules.java
│           └── StaticRules.java
```

### Rule Implementation Pattern

Zeta rules use annotations to define transformations:

```java
@TransformRule(name = "CreateMappedTransferObject", description = "Transform MappedTransferObjectType to EClass")
@Transform(type = MappedTransferObjectType.class)
@To(type = EClass.class)
@Greedy
public TransformFunction<MappedTransferObjectType, EClass> createMappedTransferObject() {
    return (s, ctx) -> {
        // Guard condition - return null to skip
        if (!guardCondition(s)) {
            return null;
        }
        
        // Create target element
        EClass t = ctx.createTarget(EClass.class);
        setId(t, "(psm/" + getId(s) + ")/MappedTransferObject");
        t.setName(s.getName());
        
        // Add to container
        EPackage pkg = ctx.equivalent(s.eContainer(), EPackage.class);
        pkg.getEClassifiers().add(t);
        
        // Add annotations inline (consolidate related rules)
        EAnnotation annotation = createAnnotation(
                "(psm/" + getId(s) + ")/TypeAnnotation",
                getAnnotationUri("transferObjectType"));
        addAnnotationDetail(annotation, "value", "true");
        t.getEAnnotations().add(annotation);
        
        return t;
    };
}
```

### Key Patterns

1. **Guards**: Return `null` from the transform function to skip elements that don't match the guard condition
2. **Inline consolidation**: Combine multiple related ETL rules into a single Zeta rule for efficiency
3. **ID convention**: Use `(psm/{sourceId})/{RuleName}` pattern for traceability
4. **Helper methods**: Use static imports from `*Helper.java` for common operations
5. **@Extends with @Primary rules**: Never use `@Extends` to reference another `@Primary` rule - this causes duplicate element creation because the parent rule executes without guard checking. Instead, extend an `@Abstract` rule and inline the parent's logic. See `docs/zeta-extends-primary-rules.md` for full details.

### Common Issues and Solutions

#### Missing Classifiers (e.g., "46 classifiers missing")

**Symptom**: Zeta output has fewer classifiers than ETL output.

**Diagnosis**: 
1. Run comparison test to identify which classifiers are missing
2. Check package names - often missing in generated packages like `_generated_navigations`
3. Compare ETL rules in `static.etl`, `transferObject.etl`, etc.

**Solution**: Ensure all source types from ETL are covered in Zeta:
- `StaticData` → covered by `StaticRules.java`
- `StaticNavigation` → must also be covered (often overlooked!)
- Check for `@Greedy` rules that transform base types

**Example**: The `_generated_navigations` package contains `StaticNavigation` elements that need the following rules:
- `CreateUnmappedTransferObjectForStaticNavigation`
- `CreateStaticNavigationQueryAnnotation`
- `CreateStaticQueryNavigation`
- `CreateNavigationReferenceBindingForStaticNavigation`
- `CreateTransferObjectRelationParameterizedAnnotationForStaticNavigation`

#### Missing Annotations

**Symptom**: Model comparison shows missing annotations like `unmappedDefaultOnly`, `eExceptions`.

**Common causes**:
1. Guard condition too restrictive
2. Missing rule for specific annotation type
3. Expression/parameter type lookup returning null

**Diagnosis**: Check the ETL rule guards and ensure Zeta implementation matches exactly.

#### Missing eExceptions on Operations

**Symptom**: Bound operations have empty `eExceptions` list in Zeta output.

**Cause**: The faults-to-exceptions loop from ETL's `CreateOperation` abstract rule was not ported.

**Solution**: Add fault handling in operation creation rules:
```java
// Add faults as exceptions (from CreateOperation abstract rule in ETL)
for (var fault : s.getFaults()) {
    if (fault.getType() != null) {
        EClass faultType = ctx.equivalent(fault.getType(), EClass.class);
        if (faultType != null) {
            t.getEExceptions().add(faultType);
        }
    }
}
```

#### Duplicate Elements in Collections

**Symptom**: Validation errors like "Named element X is not unique in its container" or elements added twice to collections (e.g., units in a measure).

**Cause**: Using `@Extends` to reference a `@Primary` rule instead of an `@Abstract` rule. The Zeta framework invokes the parent rule automatically without checking its guard, causing both rules to execute and add elements.

**Solution**:
1. Change `@Extends(PRIMARY_RULE)` to `@Extends(ABSTRACT_RULE)` (e.g., `CREATE_NAMED_ELEMENT` or `CREATE_NAMESPACE_ELEMENT`)
2. Inline the parent rule's logic in the child rule
3. Use helper methods to avoid code duplication

See `docs/zeta-extends-primary-rules.md` for detailed examples and patterns.

#### Annotations with Complex Guard Conditions

**Symptom**: Annotations like `unmappedDefaultOnly` missing for attributes/references.

**Cause**: ETL guard conditions navigate through entity's `defaultRepresentation` to check for bindings with `defaultValue`.

**Solution**: For annotations that depend on related transfer objects:
```java
@TransformRule(name = "AddUnmappedDefaultOnlyAttributeAnnotation")
@Transform(type = Attribute.class)
@To(type = EAnnotation.class)
@Greedy
public TransformFunction<Attribute, EAnnotation> addUnmappedDefaultOnlyAttributeAnnotation() {
    return (s, ctx) -> {
        // Guard: container must be EntityType with defaultRepresentation
        if (!(s.eContainer() instanceof EntityType entity) ||
            entity.getDefaultRepresentation() == null) {
            return null;
        }

        // Guard: must have binding with defaultValue in defaultRepresentation
        boolean hasBindingWithDefault = entity.getDefaultRepresentation().getAttributes().stream()
                .anyMatch(a -> a.getBinding() == s && a.getDefaultValue() != null);
        if (!hasBindingWithDefault) {
            return null;
        }

        // Create annotation...
    };
}
```

**Key insight**: When porting ETL guards that use `exists()` or similar collection operations, translate to Java streams with `anyMatch()`, `filter()`, or `findFirst()`.

#### ⚠️ IMPORTANT: `@Cached` Extension Methods and `ctx.call()` Limitations

**Problem**: When `executeParentRule(ruleName, newSource)` is called from within a `@Cached` `@ExtensionMethod`, XMI ID generation may use the **caller rule's source context** instead of `newSource`.

**Symptom**: Duplicate XMI IDs in the output model, causing element count mismatches.

**Potential Solutions** (with caveats):

1. **Use `ctx.call()` instead of direct static method calls** - This ensures proper context propagation, but has limitations:
   - **Recursion Issue**: `@Cached` with `ctx.call()` uses `ConcurrentHashMap.computeIfAbsent`, which throws `IllegalStateException: Recursive update` if called recursively
   - **Type Lookup**: Zeta looks up extension methods by **exact runtime type**, not through inheritance hierarchy. An `@ExtensionMethod(TransferObjectType.class)` won't match `EntityTypeImpl` at runtime

2. **Remove `@Cached` annotation** - Avoids the recursion issue but loses caching benefits

3. **Create separate extension classes for each type** - Works around the type lookup issue but requires duplicate code

**Recommendation**: Until the Zeta framework resolves these issues, use direct static method calls for extension methods that:
- Are called during rule execution (potential recursion)
- Deal with type hierarchies (EntityType extends TransferObjectType)

**Example of the recursion issue**:
```
CreateEntityType → executeParentRule("CreateDefaultMappedTransferObjectType", source)
  → CreateDefaultMappedTransferObjectType → ctx.call(source, "getPSMEquivalent", ctx)
    → @Cached getPSMEquivalent → ctx.equivalent(source, EntityType.class)
      → CreateEntityType (RECURSION - same source!)
        → ConcurrentHashMap.computeIfAbsent throws "Recursive update"
```

### Performance Testing

Performance tests use the RackInspect real-world model:

```bash
# Run performance tests
mvn test -pl judo-tatami-psm2asm -Dtest=RackInspectPerformanceTest -Pperformance

# Run all performance tests
mvn test -Pperformance -Dgroups=performance
```

Expected results:
- **Psm2Asm**: ~30-45x faster than ETL
- **Rdbms2Liquibase**: ~40-50x faster than ETL

### Adding New Zeta Rules

1. Add rule name constant to `*RuleNames.java`
2. Implement rule in appropriate `*Rules.java` class
3. Register the rules class in transformation initialization
4. Run comparison tests to verify equivalence

## ETL to Zeta Conversion Patterns

This section documents the patterns for converting Epsilon ETL transformation rules to Zeta Java transformation rules.

### Rule Declaration

**ETL:**
```etl
rule CreateStringType
    transform s: ESM!StringType
    to t: JUDOPSM!StringType
    extends CreateNamespaceElement {
      t.setId("(esm/" + s.getId() + ")/StringType");
      t.maxLength = s.maxLength;
      t.regExp = s.regExp;
      log.debug("Created StringType: " + t.name);
}
```

**Zeta:**
```java
@TransformRule(
    name = CREATE_STRING_TYPE,
    description = "Transform ESM StringType to PSM StringType"
)
@Primary
@Extends(CREATE_NAMESPACE_ELEMENT)
@Transform(type = StringType.class)
@Guard(method = "isStringType")
public TransformFunction<StringType, hu.blackbelt.judo.meta.psm.type.StringType> createStringType() {
    return (source, ctx) -> {
        hu.blackbelt.judo.meta.psm.type.StringType target =
                createForNamespaceElement(source, ctx, hu.blackbelt.judo.meta.psm.type.StringType.class);

        target.setMaxLength(source.getMaxLength());
        target.setRegExp(source.getRegExp());

        setElementId(target, source, SUFFIX_STRING_TYPE);

        LOG.debug("Created StringType: {}", target.getName());

        return target;
    };
}
```

### Annotation Mappings

| ETL Annotation | Zeta Annotation | Description |
|----------------|-----------------|-------------|
| `@abstract` | `@Abstract` | Abstract rule (not directly executed) |
| `@lazy` | `@Lazy` | Lazy rule (executed on-demand via equivalent) |
| `@primary` | `@Primary` | Primary transformation rule |
| `@greedy` | `@Greedy` | Greedy rule (transforms all matching elements) |
| `extends RuleName` | `@Extends("RuleName")` | Inherit from parent rule |
| `guard: condition` | `@Guard(method = "guardMethod")` | Guard condition |
| N/A | `@Transform(type = X.class)` | Source type specification |
| N/A | `@To(type = Y.class)` | Target type specification (optional) |

### Guard Conditions

**ETL (inline guard):**
```etl
rule CreateMeasure
    transform s: ESM!Measure
    to t: JUDOPSM!Measure
    extends CreateNamespaceElement {
        guard: s.terms.isEmpty()
        // ...
}
```

**Zeta (method reference):**
```java
@TransformRule(name = "CreateMeasure", description = "Transform ESM Measure to PSM Measure")
@Guard(method = "isNonDerivedMeasure")
public TransformFunction<Measure, hu.blackbelt.judo.meta.psm.measure.Measure> createMeasure() {
    return (source, ctx) -> { /* ... */ };
}

// Guard method
public boolean isNonDerivedMeasure(EObject eObject, TransformationContext ctx) {
    if (!(eObject instanceof Measure)) {
        return false;
    }
    Measure measure = (Measure) eObject;
    return measure.getTerms().isEmpty();
}
```

### Context Attributes

**ETL:**
```etl
guard: generateActors and s.principal.isDefined()
```

**Zeta:**
```java
public boolean isUnmappedActorType(EObject eObject, TransformationContext ctx) {
    Boolean generateActors = ctx.getAttribute("generateActors");
    if (generateActors != null && !generateActors) {
        return false;
    }
    ActorType actor = (ActorType) eObject;
    return actor.getPrincipal() != null && !isMapped(actor.getPrincipal());
}
```

### Element ID Setting

**ETL:**
```etl
t.setId("(esm/" + s.getId() + ")/StringType");
```

**Zeta:**
```java
// Using helper method
setElementId(target, source, SUFFIX_STRING_TYPE);

// Helper method in TransformationHelper.java:
public static void setElementId(EObject target, EObject source, String suffix) {
    String id = "(esm/" + getEsmId(source) + ")/" + suffix;
    setXmiId(target, id);
}
```

### Equivalent/Resolution Lookup

**ETL:**
```etl
// Named rule equivalent
s.equivalent("CreateModel")

// Default equivalent
s.getPSMEquivalent()

// Type-specific equivalent
s.eContainer.getPSMEquivalent().packages.add(t);
```

**Zeta:**
```java
// Named rule lookup
ctx.executeParentRule("CreateModel", source);

// Type-specific equivalent via context
ctx.equivalent(source, TargetType.class);

// Extension method pattern
EsmModelExtensions.getPSMEquivalent(source, ctx);
EsmPackageExtensions.getPSMEquivalent((Package) container, ctx);
```

### Creating New Elements

**ETL:**
```etl
var security = new JUDOPSM!TransferObjectRelation();
security.setId("(esm/" + s.getId() + ")/MetadataType/Security");
security.name = "security";
```

**Zeta:**
```java
// For elements that need to be added to resource root
TransferObjectRelation security = ctx.createTarget(TransferObjectRelation.class);
ctx.addToResource(security);  // If root element

// For contained elements (added to parent containment)
TransferObjectRelation security = ctx.create(TransferObjectRelation.class);
setElementId(security, source, "MetadataType/Security");
security.setName("security");
```

### Container Navigation

**ETL:**
```etl
s.eContainer.getPSMEquivalent().packages.add(t);
```

**Zeta:**
```java
EObject container = source.eContainer();
if (container instanceof Model) {
    hu.blackbelt.judo.meta.psm.namespace.Model parentModel =
            EsmModelExtensions.getPSMEquivalent((Model) container, ctx);
    TransformationHelper.addPackageToModel(parentModel, target);
} else if (container instanceof Package) {
    hu.blackbelt.judo.meta.psm.namespace.Package parentPackage =
            EsmPackageExtensions.getPSMEquivalent((Package) container, ctx);
    TransformationHelper.addPackageToPackage(parentPackage, target);
}
```

### Collection Operations

**ETL (collect):**
```etl
t.mimeTypes = s.mimeTypes.collect(m | m.type + "/" + m.subType);
```

**Zeta:**
```java
for (MimeType mimeType : source.getMimeTypes()) {
    target.getMimeTypes().add(mimeType.getType() + "/" + mimeType.getSubType());
}
```

**ETL (exists/select):**
```etl
s.attributes.exists(a | a.binding == attribute and a.defaultValue.isDefined())
```

**Zeta:**
```java
source.getAttributes().stream()
    .anyMatch(a -> a.getBinding() == attribute && a.getDefaultValue() != null);
```

### Enum/Switch Conversion

**ETL:**
```etl
switch (s.baseUnit) {
    case ESM!DurationType#millisecond: t.baseUnit = JUDOPSM!DurationType#millisecond;
    case ESM!DurationType#second: t.baseUnit = JUDOPSM!DurationType#second;
    // ...
}
```

**Zeta (inline):**
```java
switch (source.getBaseUnit()) {
    case MILLISECOND:
        target.setBaseUnit(hu.blackbelt.judo.meta.psm.type.DurationType.MILLISECOND);
        break;
    case SECOND:
        target.setBaseUnit(hu.blackbelt.judo.meta.psm.type.DurationType.SECOND);
        break;
    // ...
}
```

**Zeta (helper method - preferred):**
```java
target.setBaseUnit(EsmTypeExtensions.convertDurationType(source.getBaseUnit()));

// In EsmTypeExtensions.java:
public static hu.blackbelt.judo.meta.psm.type.DurationType convertDurationType(
        hu.blackbelt.judo.meta.esm.type.DurationType esmType) {
    if (esmType == null) return null;
    return hu.blackbelt.judo.meta.psm.type.DurationType.valueOf(esmType.name());
}
```

### Type Checks

**ETL:**
```etl
s.isKindOf(ESM!EntityType)    // instanceof (includes subtypes)
s.isTypeOf(ESM!EntityType)    // exact type match
```

**Zeta:**
```java
source instanceof EntityType                    // isKindOf equivalent
source.getClass().equals(EntityType.class)      // isTypeOf equivalent
```

### Null Checks

**ETL:**
```etl
s.isDefined()      // not null
s.isUndefined()    // null
```

**Zeta:**
```java
source != null     // isDefined
source == null     // isUndefined
```

### Lazy Rule Invocation

**ETL:**
```etl
s.equivalent("CreateGeneratedNavigationRootPackage")
```

**Zeta:**
```java
// Option 1: Execute parent rule
ctx.executeParentRule("CreateGeneratedNavigationRootPackage", source);

// Option 2: Extension method that handles lazy lookup
EsmModelExtensions.getPSMGeneratedNavigationNamespaceEquivalent(esmModel, ctx);

// Extension method implementation:
public static Package getPSMGeneratedNavigationNamespaceEquivalent(Model source, TransformationContext ctx) {
    return ctx.equivalentByRule(source, CREATE_GENERATED_NAVIGATION_ROOT_PACKAGE, Package.class);
}
```

### Thread-Safe Collection Operations

When running in parallel mode, EMF ELists are not thread-safe. Use synchronized helpers:

```java
// In TransformationHelper.java:
public static void addToPackage(Package pkg, NamespaceElement element) {
    if (pkg != null && element != null) {
        synchronized (pkg.getElements()) {
            pkg.getElements().add(element);
        }
    }
}

public static void addPackageToModel(Model model, Package pkg) {
    if (model != null && pkg != null) {
        synchronized (model.getPackages()) {
            model.getPackages().add(pkg);
        }
    }
}
```

### Helper Classes Structure

Each transformation module typically has these extension/helper classes:

```
zeta/extensions/
├── TransformationHelper.java          # ID handling, thread-safe adds, createAndRegister
├── Esm<Type>Extensions.java           # Type-specific equivalent lookups
│   ├── EsmModelExtensions.java
│   ├── EsmPackageExtensions.java
│   ├── EsmEntityTypeExtensions.java
│   ├── EsmTransferObjectTypeExtensions.java
│   └── EsmTypeExtensions.java
└── EsmNamespaceElementExtensions.java # Parent namespace resolution
```

### Rule Name Constants

Define rule names as constants for type safety:

```java
public final class Esm2PsmTransformationRuleNames {
    // Namespace rules
    public static final String CREATE_NAMED_ELEMENT = "CreateNamedElement";
    public static final String CREATE_NAMESPACE_ELEMENT = "CreateNamespaceElement";
    public static final String CREATE_MODEL = "CreateModel";
    public static final String CREATE_PACKAGE = "CreatePackage";

    // Suffixes for ID generation
    public static final String SUFFIX_MODEL = "Model";
    public static final String SUFFIX_PACKAGE = "Package";
    public static final String SUFFIX_STRING_TYPE = "StringType";
    // ...
}
```

### Complete Conversion Example

**ETL (actorType.etl):**
```etl
rule CreateActorType
    transform s: ESM!ActorType
    to t: JUDOPSM!ActorType
    extends CreateAbstractActorType {
        guard: generateActors and s.principal.isDefined() and not s.principal.isMapped()

        t.setId("(esm/" + s.getId() + ")/ActorType");

        log.debug("Created ActorType: " + t.name);
}
```

**Zeta (ActorRules.java):**
```java
@TransformRule(
    name = "CreateActorType",
    description = "Transform ESM ActorType to PSM ActorType"
)
@Primary
@Extends(CREATE_NAMESPACE_ELEMENT)
@Transform(type = ActorType.class)
@Guard(method = "isUnmappedActorType")
public TransformFunction<ActorType, hu.blackbelt.judo.meta.psm.accesspoint.ActorType> createActorType() {
    return (source, ctx) -> {
        hu.blackbelt.judo.meta.psm.accesspoint.ActorType target =
                createForNamespaceElement(source, ctx, hu.blackbelt.judo.meta.psm.accesspoint.ActorType.class);

        // Set transfer object type reference
        if (source.getPrincipal() != null) {
            target.setTransferObjectType(
                    EsmTransferObjectTypeExtensions.getPSMTransferObjectTypeEquivalent(source.getPrincipal(), ctx));
            // Set back-reference
            EsmTransferObjectTypeExtensions.getPSMTransferObjectTypeEquivalent(source.getPrincipal(), ctx)
                    .setActorType(target);
        }

        // Set realm if not anonymous
        if (!isEffectiveAnonymous(source)) {
            target.setRealm(source.getRealm());
        }

        LOG.debug("Created ActorType: {}", target.getName());

        return target;
    };
}

public boolean isUnmappedActorType(EObject eObject, TransformationContext ctx) {
    if (!(eObject instanceof ActorType)) {
        return false;
    }
    Boolean generateActors = ctx.getAttribute("generateActors");
    if (generateActors != null && !generateActors) {
        return false;
    }
    ActorType actor = (ActorType) eObject;
    return actor.getPrincipal() != null && !isMapped(actor.getPrincipal());
}
```

## Important Notes

1. **ETL files are the source of truth** for transformation logic
2. **Tests use the Northwind demo model** from judo-meta-psm
3. **OSGi compatibility** is maintained through Felix bundle plugin
4. **Transformation traces** allow mapping between source and target elements
5. **Validation modules** use Java WorkClass pattern (not EVL)
6. **Model comparison** uses `ModelComparator` with configurable modes and detailed reporting
7. **Zeta rules must cover all source types** - check both main types and subtypes (e.g., StaticData AND StaticNavigation)
