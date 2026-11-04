# `SyntheticModelGenerator.java`

Writes hand-built ESM and PSM XMI files sized by a `ModelSizeProfile`. Exports `generateEsmModel(String)` → `<name>-esm.model`, `generatePsmModel(String)` → `<name>-psm.model`, `generateAll(String)` → `[esm, psm]`, and `builder()` defaulting `profile = SMALL`, `outputDirectory = target/synthetic-models`.
Creates the output directory and overwrites existing files.
ESM output spreads entities over `inheritanceDepth` packages and chains `superEntityType` within a package; relations wrap modulo entity count — every generated model is cyclic.
Output is structurally valid XMI only — semantic validators may still reject it.