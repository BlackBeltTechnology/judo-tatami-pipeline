# `EpsilonPipelineEtlValidationTest.java`

Proves the ETL add-on aggregate wires EVL validation into `EpsilonPipelineWorkflow`, and that Zeta never touches EVL.

- Wraps the ServiceLoader-found PSM, ASM and Expression-on-ASM EVL engines in counting decorators. Registers them via `EtlEngineRegistry.register` (takes precedence over ServiceLoader).
- `etlPipelineValidatesWithEvlAddOns()` — `EpsilonPipelineWorkflow` on `NorthwindEsmModel.fullDemo()` with `validateModels(true)`. Each of the three engines called exactly once.
- `zetaPipelineValidatesWithoutEvl()` — `ZetaPipelineWorkflow`, same input. No engine called.
- `@AfterEach` unregisters the decorators.
- Needs test-scope dependency on `judo-tatami-workflow-pipeline-etl` (`<type>pom</type>`) in `judo-pipeline-testing/pom.xml`.
- Guards the `AbstractPipelineWorkflow` ordering fix (PSM validation after `esm2psm`).

See change: split-etl-artifacts.
