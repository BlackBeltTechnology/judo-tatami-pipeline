# `ConfigTranslatorTest.java`

440-line spec for `ConfigTranslator` — the single point where a declarative
`PipelineConfig` becomes the `PipelineParameters` the workflow engine consumes.
Every assertion is about that mapping; nothing executes.

- **Stage ignore flag mapping** (`StageIgnoreFlags`). All stages enabled → every
  `ignore*` flag false. A stage with `enabled=false` → its flag true. **A stage
  simply absent from `stages:` is also treated as ignored**, and an empty stages
  list ignores everything. Omission and explicit disable are equivalent — a
  caller who assumes an unlisted stage still runs is wrong.
- **Dialect list extraction** (`DialectExtraction`). Multiple enabled
  `DialectConfig` entries are extracted in declaration order. Three separate
  paths fall back to the default `hsqldb` dialect: `ASM2RDBMS` present with no
  dialects, `ASM2RDBMS` present but disabled, and no `ASM2RDBMS` stage at all.
  The dialect list is never empty.
- **Execution settings mapping** (`ExecutionSettings`). `parallel` true/false and
  the `validation` block map onto the corresponding parameters; omitted
  `validation`/`metrics` blocks fall back to documented defaults.
- **Properties mapping** (`PropertiesMapping`). The free-form properties map is
  converted into typed `PipelineParameters` fields — RDBMS properties, string
  max length — with all-defaults when no properties are given. ESM2PSM
  generation flags map through when set to `false` and **default to `true`**
  when unspecified.
- **Generator config translation** (`GeneratorTranslation`). `GeneratorConfig`
  entries become a `GeneratorWorkConfig` list; no generators yields an empty
  list (not null); a minimal generator entry is filled from defaults.
