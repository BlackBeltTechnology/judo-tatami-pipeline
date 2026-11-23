# `hu.blackbelt.judo.pipeline.testing` — comparison & integration tests

The dual-engine equivalence suite: runs the same ESM input through the Epsilon
and Zeta pipelines and compares each derived model, plus integration coverage of
the aggregator and the JSON report formats these tests emit.

| File | Purpose |
|---|---|
| `ContextInjectionParityTest.java` | TP-19/31 on Northwind: `EpsilonPipelineWorkflow(params, esm, ctx)` fills the context, its saved core files equal the Zeta workflow's; forked legacy `EsmDefaultWorkflow` and YAML `ZetaPipelineWorkflow` save the same core files and `PipelineComparator` STRUCTURAL reports no difference (ESM version fixed; expression-model generated `_<uuid>` references normalised in the copies). See change: yaml-pipeline-adoption-blockers. |
| `EpsilonPipelineEtlValidationTest.java` | Counting-decorator proof (`EtlEngineRegistry.register`) that `EpsilonPipelineWorkflow` with `validateModels(true)` calls the PSM/ASM/Expression-on-ASM EVL engines exactly once; `ZetaPipelineWorkflow` calls none → see `EpsilonPipelineEtlValidationTest.java.AGENTS.md`. See change: split-etl-artifacts. |
| `EpsilonPipelineEtlValidationTest.java` | Counting-decorator proof (`EtlEngineRegistry.register`) that `EpsilonPipelineWorkflow` with `validateModels(true)` calls the PSM/ASM/Expression-on-ASM EVL engines exactly once; `ZetaPipelineWorkflow` calls none → see `EpsilonPipelineEtlValidationTest.java.AGENTS.md`. See change: split-etl-artifacts. |
| `FullPipelineComparisonTest.java` | Runs `EpsilonPipelineWorkflow` and `ZetaPipelineWorkflow` over the same ESM model and diffs every output → see `FullPipelineComparisonTest.AGENTS.md`. |
| `PipelineComparatorTest.java` | Spec for `PipelineComparator` with no transformation engine on the test classpath, so every comparison lands on the SKIPPED path → see `PipelineComparatorTest.AGENTS.md`. |
| `PipelineIntegrationTest.java` | `@Tag("integration")` suite over the assembled pipeline. Full `ETL` and full `ZETA` runs must end `SUCCESS` or `PARTIAL` (never `FAILED`), and an empty `PipelineConfig` must not fail. Also asserts Maven plugin goals are declared, `ServiceLoader` finds registered `GeneratorAdapter`s, and the comparison framework skips a non-existent model directory and defaults to `STRUCTURAL` mode. |
| `QueryModelComparisonTest.java` | TP-51/52: two parallel Zeta builds of Northwind; query stage starts after the last parallel block (start/end recorded by a `ZetaPipelineWorkflow` subclass wrapping the works); `PipelineComparator` reports the query artifacts equivalent in every mode incl. `STRICT` (aliases, `Target.index`, root order ignored), DIFFERENT naming the missing `dataQuery` key, file in one tree only = missing/extra. See change: persisted-query-model. |
| `ScriptOutputValidationTest.java` | Freezes the JSON report formats. `writeJsonResults` must emit a syntactically valid object (brace-delimited, valid array for `results`), carry the required top-level fields including a `mode` equal to the `ComparisonMode` enum name, create missing parent directories, and stay valid for an empty result list. Benchmark JSON fields are pinned, `failed` flags errors. |
