# `hu.blackbelt.judo.tatami.workflow.maven.plugin` — mojos driving the default workflow from Maven

| File | Purpose |
|---|---|
| `DefaultWorkflowMojo.java` | `@Mojo("default-workflow")` — pre-loads already-built model artifacts from `mvn:` coordinates or files into a `TransformationContext`, then runs `DefaultWorkflow` over the gaps → see `DefaultWorkflowMojo.AGENTS.md`. |
| `DialectParam.java` | Plain bean holding one dialect entry of `DefaultWorkflowMojo`'s `dialects` map. Exports `getRdbms`/`setRdbms`, `getLiquibase`/`setLiquibase`, `getAsm2rdbmsTrace`/`setAsm2rdbmsTrace`, all `String` urls. No Lombok, no validation — Maven injects by field name, so renaming a setter renames the `<dialects>` XML element. `rdbms` is only loaded when `asm2rdbmsTrace` is also set. |
| `EsmDefaultWorkflowMojo.java` | `@Mojo("esm-default-workflow")` — runs `EsmDefaultWorkflow` from `esmModelFile` or a reflectively invoked `esmGeneratorClassName`/`esmGeneratorMethodName` pair, under a rebuilt thread context classloader → see `EsmDefaultWorkflowMojo.AGENTS.md`. |
| `PsmDefaultWorkflowMojo.java` | `@Mojo("psm-default-workflow")` — same shape one stage later, driving `PsmDefaultWorkflow`; no `ignoreEsm2Psm`, narrower context classpath → see `PsmDefaultWorkflowMojo.AGENTS.md`. |
