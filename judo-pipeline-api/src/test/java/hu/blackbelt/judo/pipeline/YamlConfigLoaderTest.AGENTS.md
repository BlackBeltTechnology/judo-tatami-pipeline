# `YamlConfigLoaderTest.java`

572-line JUnit 5 spec for `YamlConfigLoader` — the only component that turns a
`pipeline.yaml` into a `PipelineConfig`. Inputs are inline YAML strings fed via
`ByteArrayInputStream` plus real files written into a JUnit `@TempDir`. Groups
are `@Nested`:

- **Load valid configuration** — minimal config, `engine: ETL`, `engine: ZETA`,
  and `parallel` both `false` and `true`.
- **Load stage configuration** — a full `stages:` list, a stage-level `engine`
  override, and a stage carrying `dialects:` (the `ASM2RDBMS` fan-out).
- **Load generator configuration** — `generators:` with a discriminator, without
  a discriminator, and with a free-form custom `config:` map.
- **Load validation and metrics configuration** — nested `validation:` and
  `metrics:` blocks parsed into `ValidationConfig` / `MetricsConfig`.
- **Error handling** — `ConfigException` on malformed YAML syntax, on an unknown
  engine name, and on an invalid stage name. The loader never returns a
  partially populated config for these.
- **Default values** — `parallel` defaults to `true`, engine defaults to `ZETA`,
  and a completely empty document still yields a usable `PipelineConfig`.
- **Load from file** — loading by `Path`, and `ConfigException` when the file
  does not exist.
- **Property expansion** — `${property.name}` resolves from the caller-supplied
  properties map first, then falls back to system properties; multiple
  placeholders expand within one value; nested `${${outer.property}}` resolves
  inside-out; an undefined property raises `ConfigException` rather than
  silently leaving the literal; a value with no `${` is returned untouched.

Contract a caller can violate: property expansion is fail-fast — supplying a
YAML with a placeholder but omitting it from the properties map aborts the load.
