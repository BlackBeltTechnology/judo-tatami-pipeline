# ETL vs Zeta Comparison Guide

This guide explains how to use the Pipeline Aggregator's comparison framework to validate
that the Zeta engine produces equivalent output to the established ETL engine.

## Why Compare?

The Zeta engine is a Java-native reimplementation of the ETL transformations.
As development progresses, running comparisons ensures:

- No semantic regressions are introduced in Zeta rules.
- Zeta-specific optimizations do not silently alter model structure.
- New ETL rules have corresponding Zeta counterparts before being considered complete.

---

## Running Comparisons

### Maven Goal

```bash
# Default mode (STRUCTURAL)
mvn pipeline:compare

# Strict mode — order and values must match exactly
mvn pipeline:compare -Dpipeline.comparisonMode=STRICT

# Lenient mode — only structure must match
mvn pipeline:compare -Dpipeline.comparisonMode=LENIENT

# Point to a custom model directory
mvn pipeline:compare -Dpipeline.basedir=src/test/resources/models
```

### Bash Script

```bash
scripts/run-comparison.sh
scripts/run-comparison.sh --mode STRICT
scripts/run-comparison.sh --basedir /opt/models
scripts/run-comparison.sh --module judo-tatami-esm2psm
scripts/run-comparison.sh --json         # JSON output to stdout
scripts/run-comparison.sh --perf-only    # skip comparison, run only benchmarks
```

---

## Comparison Modes

| Mode | Description | Use Case |
|------|-------------|----------|
| `STRICT` | Element order, attribute values, and structure must all match | Final validation before release |
| `STRUCTURAL` | Structure and attribute values must match; element ordering ignored | Day-to-day development |
| `LENIENT` | Only structural equivalence required; attribute values may differ | Early Zeta development |

Start with `LENIENT` to verify gross structural coverage, then graduate to `STRUCTURAL`
as more rules are implemented, and finally use `STRICT` for release readiness.

---

## Adding Test Models

Place model files in `src/test/resources/models/`:

```
src/test/resources/models/
  my-order-esm.model
  my-invoice-esm.model
  my-product-psm.model
```

Files are auto-discovered by `ExternalModelDiscovery`. Supported extensions:
`.model`, `.xmi`, `.jsl`, `.psm`, `.asm`, `.esm`.

Model type is inferred from the filename:
- `*-esm.model` or `*.esm` → ESM
- `*-psm.model` or `*.psm` → PSM
- `*-asm.model` or `*.asm` → ASM
- `*.jsl` → JSL

### Properties File Configuration

To customize discovery, create `src/test/resources/models/external-model-tests.properties`:

```properties
# Add a model from an external path
model.my-order.path=/opt/shared-models/my-order-esm.model
model.my-order.type=ESM

# Override the inferred type for a discovered model
model.legacy-model.type=PSM

# Exclude a model from comparison testing
model.broken-model.skip=true
```

---

## Understanding Results

### Comparison Result Types

| Result | Meaning |
|--------|---------|
| PASS | ETL and Zeta produced structurally equivalent models |
| FAIL (missing) | Element present in ETL output but absent from Zeta |
| FAIL (extra) | Element present in Zeta output but absent from ETL |
| FAIL (value diff) | Attribute value differs between ETL and Zeta |
| FAIL (ref diff) | Reference target differs between ETL and Zeta |
| SKIPPED | Comparison skipped (incompatible model or file error) |

### Summary Table

After running comparisons, a table is printed:

```
╔══════════════════════╦════════╦═════════╦══════════╗
║ Model                ║ Status ║ Missing ║ Extra    ║
╠══════════════════════╬════════╬═════════╬══════════╣
║ my-order             ║ PASS   ║       0 ║        0 ║
║ my-invoice           ║ FAIL   ║       3 ║        1 ║
╚══════════════════════╩════════╩═════════╩══════════╝
```

---

## Stage-Level Comparison

The comparison framework supports comparing individual pipeline stages:

```java
// Compare only esm2psm
ComparisonResult result = comparator.compareEsm2Psm("my-model", config);

// Compare only psm2asm
ComparisonResult result = comparator.comparePsm2Asm("my-model", config);

// Compare a custom list of stages
List<ComparisonResult> results = comparator.compareStages(
    "my-model", config, List.of("esm2psm", "psm2asm", "psm2measure"));
```

This is useful when iterating on a specific transformation stage — narrow the comparison
scope to get fast feedback without running the full pipeline.

---

## JUnit Integration

### Dynamic Test Factory

The comparison tests are registered as JUnit 5 `@TestFactory` methods, producing one
`DynamicTest` per discovered model:

```java
@Tag("comparison")
class ExternalModelDiscoveryComparisonTest {

    @TestFactory
    Stream<DynamicTest> compareAllDiscoveredModels() {
        // One test per model in src/test/resources/models/
    }
}
```

Run comparison tests only:

```bash
mvn test -Dgroups=comparison
```

### Skipped vs Failed

- **SKIPPED** — model file cannot be read, or the metamodel is incompatible with the
  current engine version. Shown as a JUnit `Assumption` skip, not a failure.
- **FAILED** — ETL and Zeta produced different models. Shown as a JUnit assertion failure
  with a diff summary.

This distinction is important: a skipped comparison test does not block CI; a failed one does.

---

## Coverage Tracking

To track overall ETL→Zeta parity over time, see
[ETL_ZETA_DIFFERENCES.md](ETL_ZETA_DIFFERENCES.md) which documents the rule-by-rule
coverage status per transformation category.

### Current Coverage Summary

| Transformation | ETL Rules | Zeta Coverage |
|----------------|-----------|---------------|
| ESM2PSM        | ~160      | ~25%          |
| PSM2ASM        | TBD       | TBD           |
| PSM2MEASURE    | TBD       | TBD           |
| ASM2RDBMS      | TBD       | TBD           |

Coverage increases as Zeta rules are implemented and comparison tests pass in STRICT mode.
