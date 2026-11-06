# `hu.blackbelt.judo.tatami.workflow` (judo-pipeline-testing tests) — single-stage adapter tests needing the ETL add-ons

Split package of `judo-tatami-workflow-pipeline`: reaches its package-private hooks; lives here because the
`-etl` aggregate is test-scope in this module only.

| File | Purpose |
|---|---|
| `EtlSingleStageQueryTest.java` | TP-50: `EtlTransformationAdapter` targeting `PSM2ASM` on the Northwind PSM sets `ignoreAsm2Query` and leaves no `QueryModel` in the context; the adapter does not support `ASM2QUERY`. See change: persisted-query-model. |
