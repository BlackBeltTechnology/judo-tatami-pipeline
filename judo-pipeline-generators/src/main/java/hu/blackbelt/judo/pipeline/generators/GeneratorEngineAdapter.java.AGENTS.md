# `GeneratorEngineAdapter.java`

Typed extension of the `GeneratorAdapter` SPI — `GeneratorEngineAdapter<T>`, `T` = discriminator element type.
Adds defaults `resolveTargetDir(config, discriminator, baseDir)` (sub-directory named after discriminator element), `failResult(String)`, `successResult(List<String>)`.
`generate` receives pipeline's resolved models `Map` as `context` — implementations extract their own model key.