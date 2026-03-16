# Debugging Guide

Common issues and how to diagnose and fix them.

---

## Build Failures

### "Pipeline execution failed" with no details

The pipeline caught an exception but didn't log a cause.

**Debug steps:**

1. Add `-X` to get full Maven debug output:
   ```bash
   mvn pipeline:execute -X 2>&1 | grep -A 20 "Pipeline"
   ```

2. Set `failOnError=false` to see all errors before the build fails:
   ```bash
   mvn pipeline:execute -Dpipeline.failOnError=false
   ```

3. Check `target/pipeline-result.json` for the `errors` array — each error has
   `category`, `message`, and `location` fields.

---

### "Cannot load pipeline.yaml"

The YAML file is not found or has a parse error.

**Debug steps:**

1. Verify the file exists: `ls pipeline.yaml`
2. Validate the YAML syntax: `python3 -c "import yaml; yaml.safe_load(open('pipeline.yaml'))"`
3. Specify an explicit path: `-Dpipeline.config=/absolute/path/to/pipeline.yaml`

Common YAML mistakes:
- Tabs instead of spaces for indentation (YAML requires spaces).
- Missing quotes around SpEL expressions (e.g., `discriminator` values with `${}` need quoting).

---

### "Stage X not found / disabled"

A stage is present in the config but not executing.

**Debug steps:**

1. Check the stage has `enabled: true` (or is not listed, which defaults to enabled).
2. Check no `-Dpipeline.stage` override is set to a different stage.
3. Check the stage name is spelled correctly (case-insensitive, but `esm2psm` not `ESM2PSM`).
4. Check pipeline.skip: `mvn pipeline:execute -Dpipeline.skip=false`

---

## Transformation Errors

### "ETL rule not found" / NullPointerException in ETL stage

The ETL engine couldn't find a matching rule for a model element.

**Debug steps:**

1. Validate the source model: `mvn pipeline:validate`
2. Check if the element type is supported in the current ETL version.
3. Run with a simpler model first to narrow down which element triggers the error.

---

### "ZetaTransformationAdapter: no rules matched"

The Zeta engine has no rule that handles the input model element.

**Debug steps:**

1. Check `ETL_ZETA_DIFFERENCES.md` — the category may have 0% Zeta coverage.
2. Run the comparison to understand what is missing:
   ```bash
   mvn pipeline:compare -Dpipeline.comparisonMode=LENIENT
   ```
3. If the coverage is intentionally partial, switch to `engine: ETL` for this stage.

---

## Comparison Failures

### Comparison test shows differences I don't expect

Run with increasing strictness to narrow down:

```bash
# Step 1: Lenient — only structure
mvn pipeline:compare -Dpipeline.comparisonMode=LENIENT

# Step 2: Structural — structure + values
mvn pipeline:compare -Dpipeline.comparisonMode=STRUCTURAL

# Step 3: Strict — order matters too
mvn pipeline:compare -Dpipeline.comparisonMode=STRICT
```

If LENIENT fails: Zeta is missing elements entirely — check coverage.
If STRUCTURAL fails but LENIENT passes: attribute values differ — check Zeta rule logic.
If STRICT fails but STRUCTURAL passes: element ordering differs — typically benign.

### Models are not being discovered

```
INFO: No model files found in src/test/resources/models — assuming tests should be skipped
```

**Debug steps:**

1. Check the directory exists and contains `.model`, `.xmi`, `.jsl`, `.psm`, `.asm`, or `.esm` files.
2. Check file permissions: `ls -la src/test/resources/models/`
3. Override the path: `-Dpipeline.comparison.basedir=/path/to/models`
4. Add models via `external-model-tests.properties` (see comparison guide).

---

## Performance Issues

### Transformation is slower than expected

1. Check `parallel: false` — enable `parallel: true` for ZETA.
2. Check heap size: `MAVEN_OPTS="-Xmx4g" mvn pipeline:execute`
3. Run a benchmark to get baseline metrics:
   ```bash
   mvn pipeline:benchmark -Dpipeline.benchmarkMode=synthetic
   ```
4. Enable memory profiling to check for GC pressure:
   ```bash
   mvn pipeline:benchmark -Dpipeline.memoryProfiling=true
   ```

### OutOfMemoryError on large models

1. Increase heap: `MAVEN_OPTS="-Xmx8g -XX:+UseG1GC" mvn pipeline:execute`
2. Disable parallel execution to reduce peak memory: `parallel: false`
3. Process large models in separate Maven modules to avoid loading all models at once.

---

## Generator Issues

### Generator does not run

**Debug steps:**

1. Check all prior stages completed successfully (`status: SUCCESS` in `pipeline-result.json`).
   Generators are skipped when any stage fails.
2. Check `enabled: true` on the generator config.
3. Check the `discriminator` expression — if it evaluates to `false`, the generator is skipped.
   Test expressions: `-Dpipeline.discriminator=true` to force-enable.

### "No GeneratorAdapter found for template 'my-template'"

The adapter is not on the classpath or not registered via ServiceLoader.

**Debug steps:**

1. Check the JAR containing the adapter is in the plugin's classpath dependencies.
2. Check `META-INF/services/hu.blackbelt.judo.pipeline.adapter.GeneratorAdapter` exists in the JAR.
3. Verify `adapter.supports("my-template")` returns `true`.

---

## Aggregate Mojo Issues

### Aggregate JSON is missing modules

The `aggregate` goal reads `target/pipeline-result.json` from each reactor module.
If a module did not run `pipeline:execute`, it has no result file.

**Debug steps:**

1. Ensure `pipeline:execute` ran before `pipeline:aggregate` (bind execute to `compile`,
   aggregate to `verify`).
2. Check `pipeline.skip` is not set to `true` in modules that should have run.
3. Check each module's `target/pipeline-result.json` exists.

---

## Getting More Help

- Open an issue at the project repository with the `target/pipeline-result.json`
  content attached.
- Include the `pipeline.yaml` and the Maven build log (`mvn pipeline:execute -X`).
- For EMF/Ecore model issues, include the model file (or a reduced reproduction case).
