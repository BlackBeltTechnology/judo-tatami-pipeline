## 1. Dependencies

- [ ] 1.1 Add `judo-psm-generator-engine`, `judo-esm-generator-engine`, `judo-ui-generator-engine`, `judo-generator-commons` dependencies to `judo-tatami-workflow-pipeline` pom.xml
- [ ] 1.2 Verify `judo-tatami-workflow-pipeline` compiles with new dependencies

## 2. GeneratorWork Class

- [ ] 2.1 Write `GeneratorWorkTest` — PSM engine dispatches to `PsmGenerator` with in-memory `PsmModel` from `TransformationContext`
- [ ] 2.2 Write `GeneratorWorkTest` — ESM engine dispatches to `EsmGenerator` with in-memory `EsmModel`
- [ ] 2.3 Write `GeneratorWorkTest` — unknown engine throws `IllegalArgumentException`
- [ ] 2.4 Write `GeneratorWorkTest` — missing model in context throws descriptive exception
- [ ] 2.5 Write `GeneratorWorkTest` — template parameters passed as extra context variables
- [ ] 2.6 Implement `GeneratorWork extends AbstractTransformationWork` — engine dispatch, URI resolution, model extraction from context, template parameter passing
- [ ] 2.7 Implement PSM generator execution path — build `ModelGeneratorContext` from URIs, call `PsmGenerator.generateToDirectory()`
- [ ] 2.8 Implement ESM generator execution path — call `EsmGenerator.generateToDirectory()`
- [ ] 2.9 Implement UI generator execution path — call `UiGenerator.generateToDirectory()`

## 3. Pipeline Failure Handling

- [ ] 3.1 Change `AbstractPipelineWorkflow.startPipeline()` — return `WorkReport` with `FAILED` status instead of throwing `IllegalStateException` (the facade already handles both: a thrown exception and a returned FAILED report end as FAILED with the context kept, see change: yaml-pipeline-adoption-blockers D4/D9)
- [x] 3.2 Update `PipelineFacade.execute()` — check `WorkReport.getStatus()`, build `PipelineResult` with `FAILED` status, expose `TransformationContext` for saving

## 4. Enable Zeta Traces

- [ ] 4.1 Set `createTrace(true)` on `esm2PsmWorkParameter` in `ZetaPipelineWorkflow.setupWorkParameters()` — all other Zeta transformations already create traces unconditionally
- [ ] 4.2 Verify `DefaultWorkflowSave.saveModels()` saves all trace files when traces are present in context

## 5. Fix PSM Validation Phase

- [x] 5.1 Move PSM validation from Phase 1 to Phase 3 (after esm2psm) in `AbstractPipelineWorkflow.startPipeline()` parallel layout
- [x] 5.2 Update sequential layout to match: ESM validation → esm2psm/esm2ui → PSM validation → psm2asm/psm2measure → ...
- [x] 5.3 Write test verifying PSM validation runs after esm2psm (ordering test) — done by TP-24 (`PipelineWorkflowFactoriesTest`, yaml-pipeline-adoption-blockers)

## 6. Generator Phase Scheduling

- [ ] 6.1 Add `createGeneratorWorks()` factory method to `AbstractPipelineWorkflow` — reads `PipelineParameters.generators`, creates `GeneratorWork` instances with metrics collector
- [ ] 6.2 Implement phase assignment logic — group generators by `after` value, map to phase number
- [ ] 6.3 Update `startPipeline()` parallel layout — inject generator Work into appropriate parallel phases based on `after` field
- [ ] 6.4 Update `startPipeline()` sequential layout — inject generators in correct dependency order
- [ ] 6.5 Write test — generator with `after: "esm2psm"` is in same phase as psm2asm
- [ ] 6.6 Write test — generator with disabled dependency stage is skipped
- [ ] 6.7 Write test — multiple generators in same phase run in parallel

## 7. YAML Schema Update

- [ ] 7.1 Update `GeneratorConfig` in `judo-pipeline-api` — add `engine` (String), `after` (String) fields alongside existing `template`, `targetDirectory`, `config`
- [ ] 7.2 Add `uris` (List<String>) and `templateParameters` (Map<String, String>) as top-level fields on `GeneratorConfig` (or keep in `config` map — decide)
- [ ] 7.3 Update `YamlConfigLoader` to parse new generator fields
- [ ] 7.4 Write `YamlConfigLoaderTest` — verify generator entries with engine, after, uris, templateParameters are parsed
- [ ] 7.5 Update `ConfigTranslator` — map `GeneratorConfig` (with new fields) to `GeneratorWorkConfig` on `PipelineParameters`

## 8. URI Resolver in TransformationContext

- [ ] 8.1 Define a URI resolver function type — `Function<String, URI>` for resolving `mvn:` URIs to local file URIs
- [ ] 8.2 `PipelineMojo` registers the resolver function in `TransformationContext` before workflow starts (uses `MavenArtifactResolver` from Change 1) — by wrapping `PipelineWorkflowFactories.forEngine(…)` in a `WorkflowFactory` that puts the resolver into the `context` it receives in `create(params, context)` and then delegates (no facade API change; proven by TP-18, yaml-pipeline-adoption-blockers D9)
- [ ] 8.3 `GeneratorWork` reads the resolver from context for `mvn:` URI resolution
