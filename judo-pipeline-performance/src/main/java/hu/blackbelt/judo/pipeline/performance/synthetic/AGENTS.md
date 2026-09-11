# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.synthetic`

Sizing knobs and the XMI writer that fabricate benchmark input models on demand.

| File | Purpose |
|---|---|
| `ModelSizeProfile.java` | Immutable sizing knob: entity count, attributes/entity, relations/entity, inheritance depth. Exports constants `SMALL` (10/5/2/1), `MEDIUM` (100/10/5/2), `LARGE` (500/15/8/3), `XLARGE` (1000/20/10/4), plus `forEntityCount(int)` which derives attrs/rels/depth by entity count, and `getLabel()` returning the report key `e<n>_a<n>_r<n>_d<n>`. Constructor rejects `entityCount <= 0` and any negative dimension with `IllegalArgumentException`. |
| `SyntheticModelGenerator.java` | Writes hand-built ESM and PSM XMI files sized by a `ModelSizeProfile`. Exports `generateEsmModel(String)` → `<name>-esm.model`, `generatePsmModel(String)` → `<name>-psm.model`, `generateAll(String)` → `[esm, psm]`, and `builder()` defaulting `profile = SMALL`, `outputDirectory = target/synthetic-models`. Creates the output directory and overwrites existing files. ESM output spreads entities over `inheritanceDepth` packages and chains `superEntityType` within a package; relations wrap modulo entity count, so every generated model is cyclic. Output is structurally valid XMI only — semantic validators may still reject it. |
