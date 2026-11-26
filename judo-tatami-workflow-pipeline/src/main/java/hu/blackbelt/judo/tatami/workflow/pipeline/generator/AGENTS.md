# AGENTS.md — `judo-tatami-workflow-pipeline/src/main/java/hu/blackbelt/judo/tatami/workflow/pipeline/generator`

Engine-free generator hook of the OSGi bundle: no generator engine, Handlebars, ClassGraph or Epsilon import (`BundleImportsTest`). The generic `GeneratorWork` lives in the plain-jar module `judo-tatami-workflow-pipeline-generator` (same package name).

| File | Purpose |
| --- | --- |
| `GeneratorResults.java` | Thread-safe collector of one `GeneratorResult` per generator name (synchronized `LinkedHashMap`). `record`, `get`, `getAll` (snapshot), `size`. Created in the `TransformationContext` by `AbstractPipelineWorkflow` when enabled generators exist; generator Works record into it; `PipelineFacade` reads it after the run; a configured generator without entry is `SKIPPED`. See change: yaml-pipeline-generators. |
| `GeneratorWorkFactory.java` | Hook interface `Work create(GeneratorWorkConfig, TransformationContext, MetricsCollector)`. Found via `ServiceLoader` (registered in the generator module) or `AbstractPipelineWorkflow.withGeneratorWorkFactory`. The Work must report COMPLETED to the flow even when its generator fails (D1b) and record its outcome in `GeneratorResults`; work name unique per run. See change: yaml-pipeline-generators. |
