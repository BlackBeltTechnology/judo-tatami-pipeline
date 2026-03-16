# Contributor Guide

Thank you for contributing to judo-tatami-pipeline. This guide covers the development
workflow, coding standards, and TDD guidelines.

---

## Prerequisites

- Java 11+
- Maven 3.8+
- Git

For Eclipse-based development: see `AGENTS.md` for Eclipse/EMF setup.

---

## Building

```bash
# Full build (tests excluded by default for speed)
mvn install -DskipTests

# Build with unit tests
mvn install

# Build with performance tests
mvn install -Pperformance

# Build with comparison tests
mvn test -Dgroups=comparison
```

---

## Module Dependencies

```
judo-pipeline-api
    └── judo-pipeline-core
            ├── judo-pipeline-maven-plugin
            ├── judo-pipeline-generators
            ├── judo-pipeline-testing     (test scope)
            └── judo-pipeline-performance (test scope)
```

Always add new API-level types to `judo-pipeline-api`, not directly to `core` or `maven-plugin`.

---

## Test-Driven Development Guidelines

This project follows strict TDD. All new behaviour must be covered by tests **before**
or **at the same time** as the implementation.

### Test Organisation

| Test Type | Tag | Module | When to Write |
|-----------|-----|--------|---------------|
| Unit tests | (none) | source module | Before implementing the class |
| Integration tests | `@Tag("integration")` | `judo-pipeline-testing` | After unit tests pass |
| Comparison tests | `@Tag("comparison")` | `judo-pipeline-testing` | When adding a new transformation stage |
| Performance tests | `@Tag("performance")` | `judo-pipeline-performance` | When performance characteristics matter |

### Unit Test Conventions

- One test class per production class.
- Use `@Nested` to group tests by method.
- Use `@DisplayName` to describe intent, not implementation.
- Use `Assumptions.assumeTrue(condition, reason)` (not `assertThat`) for tests that
  should be *skipped* when prerequisites are not met (e.g., no model files present).
- Use `assertThat(x).isInstanceOf(IllegalArgumentException.class)` — not `assertTrue`.
- Do not use `@Disabled` — prefer `Assumptions` for conditional skips.

### Example Test Structure

```java
@DisplayName("MyComponent Tests")
class MyComponentTest {

    @Nested
    @DisplayName("someMethod()")
    class SomeMethodTests {

        @Test
        @DisplayName("Should return expected value for valid input")
        void shouldReturnExpectedValue() {
            // Given
            MyComponent component = new MyComponent();

            // When
            String result = component.someMethod("input");

            // Then
            assertThat(result).isEqualTo("expected");
        }

        @Test
        @DisplayName("Should throw when input is null")
        void shouldThrowWhenNull() {
            MyComponent component = new MyComponent();
            assertThatThrownBy(() -> component.someMethod(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("null");
        }
    }
}
```

### Comparison Test Conventions

Comparison tests use `@TestFactory` + `ExternalModelDiscovery` to produce one
`DynamicTest` per discovered model. This means:

- Tests appear individually in CI reports — easier to pinpoint failures.
- Adding a new test model file automatically creates a new test without code changes.
- Tests skip gracefully when no models are present (not failures in CI).

When writing a new comparison `@TestFactory`, always produce at least one "no models —
skipped" test when the model list is empty.

---

## Coding Standards

### Java

- Java 11 language level.
- Immutable value objects via builder pattern (see `PipelineConfig`, `BenchmarkResult`).
- No nulls in public API — use `Optional<T>` or empty collections.
- Log with `slf4j` at `DEBUG` for internal steps, `INFO` for milestones, `WARN` for
  skipped/degraded conditions.
- No third-party JSON libraries in the Maven plugin — use hand-rolled serialization to
  keep the plugin footprint small.

### YAML/Config

- All boolean defaults are `false` (opt-in behaviour).
- All list defaults are empty (not null).
- Use `enabled: true/false` rather than `disabled: true/false`.

---

## Adding a New Pipeline Stage

1. Add the stage name to `PipelineStage` enum in `judo-pipeline-api`.
2. Add adapter logic to `EtlTransformationAdapter` and `ZetaTransformationAdapter` in `core`.
3. Add unit tests for both adapter variants.
4. Add an `@TestFactory` comparison test in `StageComparisonTest`.
5. Update `pipeline-full.yaml` example to include the new stage.
6. Update `pipeline-yaml-reference.md` stage name table.
7. Update the ETL_ZETA_DIFFERENCES.md coverage table.

---

## Adding a New Generator Adapter

1. Implement `GeneratorAdapter` in `judo-pipeline-generators`.
2. Register it in `META-INF/services/hu.blackbelt.judo.pipeline.adapter.GeneratorAdapter`.
3. Add unit tests with `supports()` and `generate()` coverage.
4. Add the template name to the `pipeline-yaml-reference.md` built-in templates table.

---

## Pull Request Checklist

- [ ] All unit tests pass: `mvn test`
- [ ] New code has corresponding tests
- [ ] No new `@Disabled` tests without a linked issue
- [ ] `pipeline-yaml-reference.md` updated if new config fields added
- [ ] `AGENTS.md` updated if module structure changed
- [ ] No breaking changes to `judo-pipeline-api` without a version bump
