# `hu.blackbelt.judo.pipeline.performance.synthetic` — synthetic model tests

Tests the synthetic-model fixtures the benchmark suite runs against: the size
profile value object and the generator that materialises ESM/PSM XMI files from
it.

| File | Purpose |
|---|---|
| `ModelSizeProfileTest.java` | Pins `ModelSizeProfile` constants `SMALL`/`MEDIUM`/`LARGE`/`XLARGE` to 10/100/500/1000 entities with attribute counts rising across them. Constructor rejects zero/negative `entityCount` and negative `attributesPerEntity`/`relationsPerEntity`/`inheritanceDepth`; zero attributes is legal. `forEntityCount(n)` clamps attributes to `[3, 20]` and picks depth 1 or 2 by size. |
| `SyntheticModelGeneratorTest.java` | Spec for `SyntheticModelGenerator` writing into a JUnit `@TempDir`. `generateEsmModel()` names the file from the model name, writes non-empty XML, creates a missing output directory, and a larger `ModelSizeProfile` yields strictly more content. `generatePsmModel()` likewise; `generateAll()` returns both paths and both files exist. |
