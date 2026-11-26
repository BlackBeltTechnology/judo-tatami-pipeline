## 1. Dependencies

- [x] 1.1 ~~Add `judo-psm-generator-engine`, `judo-esm-generator-engine`, `judo-ui-generator-engine`, `judo-generator-commons` dependencies to `judo-tatami-workflow-pipeline` pom.xml~~ — superseded by yaml-pipeline-generators (JNG-6452): the engine dependencies live in the new plain-jar module `judo-tatami-workflow-pipeline-generator` (D1); the OSGi bundle `judo-tatami-workflow-pipeline` keeps its dependencies and imports (the engines import Epsilon and export the wrong packages)
- [x] 1.2 ~~Verify `judo-tatami-workflow-pipeline` compiles with new dependencies~~ — superseded by yaml-pipeline-generators (JNG-6452): the bundle gets no new dependencies; the new module compiles and is Epsilon-free (enforcer, TP-24)

## 2. GeneratorWork Class

- [x] 2.1 Write `GeneratorWorkTest` — PSM engine dispatches to `PsmGenerator` with in-memory `PsmModel` from `TransformationContext` — done by yaml-pipeline-generators (JNG-6452): `GeneratorEnginesTest` (psm engine on the in-memory PSM model)
- [x] 2.2 Write `GeneratorWorkTest` — ESM engine dispatches to `EsmGenerator` with in-memory `EsmModel` — done by yaml-pipeline-generators (JNG-6452): `GeneratorEnginesTest` (esm engine on the in-memory ESM model)
- [x] 2.3 ~~Write `GeneratorWorkTest` — unknown engine throws `IllegalArgumentException`~~ — superseded by yaml-pipeline-generators (JNG-6452): an unknown engine is rejected by `ConfigValidator` before any stage (D6); `GeneratorEngines` reports a FAILED result instead of throwing (D1b)
- [x] 2.4 Write `GeneratorWorkTest` — missing model in context throws descriptive exception — done by yaml-pipeline-generators (JNG-6452): `GeneratorWorkFailureTest` TP-12 (missing model → FAILED result naming generator and model, no exception: D1b)
- [x] 2.5 Write `GeneratorWorkTest` — template parameters passed as extra context variables — done by yaml-pipeline-generators (JNG-6452): `GeneratorVariablesTest` (templateParameters and the other variable sources, precedence)
- [x] 2.6 Implement `GeneratorWork extends AbstractTransformationWork` — engine dispatch, URI resolution, model extraction from context, template parameter passing — done by yaml-pipeline-generators (JNG-6452): `GeneratorWork` in `judo-tatami-workflow-pipeline-generator` (engine dispatch, URI resolution, model from the context, parameters)
- [x] 2.7 Implement PSM generator execution path — build `ModelGeneratorContext` from URIs, call `PsmGenerator.generateToDirectory()` — done by yaml-pipeline-generators (JNG-6452): `GeneratorEngines` psm path (`ModelGenerator.createGeneratorContext` over the resolved URIs, `PsmGenerator.generateToDirectory`)
- [x] 2.8 Implement ESM generator execution path — call `EsmGenerator.generateToDirectory()` — done by yaml-pipeline-generators (JNG-6452): `GeneratorEngines` esm path (`EsmGenerator.generateToDirectory`)
- [x] 2.9 Implement UI generator execution path — call `UiGenerator.generateToDirectory()` — done by yaml-pipeline-generators (JNG-6452): `GeneratorEngines` ui path (`UiGenerator.generateToDirectory`, per-application filter)

## 3. Pipeline Failure Handling

- [x] 3.1 ~~Change `AbstractPipelineWorkflow.startPipeline()` — return `WorkReport` with `FAILED` status instead of throwing `IllegalStateException` (the facade already handles both: a thrown exception and a returned FAILED report end as FAILED with the context kept, see change: yaml-pipeline-adoption-blockers D4/D9)~~ — superseded by yaml-pipeline-generators (JNG-6452): D1b: a generator never fails its phase (it reports COMPLETED and records into `GeneratorResults`), so the workflow keeps running; a failed transformation keeps the existing thrown `IllegalStateException`, which the facade turns into FAILED with the context kept (yaml-pipeline-adoption-blockers D4/D9; `PipelineFacadeTest` TP-20/21)
- [x] 3.2 Update `PipelineFacade.execute()` — check `WorkReport.getStatus()`, build `PipelineResult` with `FAILED` status, expose `TransformationContext` for saving

## 4. Enable Zeta Traces

- [ ] 4.1 Set `createTrace(true)` on `esm2PsmWorkParameter` in `ZetaPipelineWorkflow.setupWorkParameters()` — all other Zeta transformations already create traces unconditionally — NOT done, outside yaml-pipeline-generators (JNG-6452): Zeta traces are not a generator concern; the saved `<model>-esm2psm.model` trace is a 0-byte file in the Northwind run — open follow-up
- [ ] 4.2 Verify `DefaultWorkflowSave.saveModels()` saves all trace files when traces are present in context — NOT done, outside yaml-pipeline-generators (JNG-6452): depends on 4.1 — open follow-up

## 5. Fix PSM Validation Phase

- [x] 5.1 Move PSM validation from Phase 1 to Phase 3 (after esm2psm) in `AbstractPipelineWorkflow.startPipeline()` parallel layout
- [x] 5.2 Update sequential layout to match: ESM validation → esm2psm/esm2ui → PSM validation → psm2asm/psm2measure → ...
- [x] 5.3 Write test verifying PSM validation runs after esm2psm (ordering test) — done by TP-24 (`PipelineWorkflowFactoriesTest`, yaml-pipeline-adoption-blockers)

## 6. Generator Phase Scheduling

- [x] 6.1 Add `createGeneratorWorks()` factory method to `AbstractPipelineWorkflow` — reads `PipelineParameters.generators`, creates `GeneratorWork` instances with metrics collector — done by yaml-pipeline-generators (JNG-6452): `AbstractPipelineWorkflow.createGeneratorWorks()` / `findGeneratorWorkFactory()` (factory from `ServiceLoader`, D1)
- [x] 6.2 Implement phase assignment logic — group generators by `after` value, map to phase number — done by yaml-pipeline-generators (JNG-6452): `GeneratorPlacement` (minimum phase per engine, D3)
- [x] 6.3 Update `startPipeline()` parallel layout — inject generator Work into appropriate parallel phases based on `after` field — done by yaml-pipeline-generators (JNG-6452): parallel layout in `startPipeline()` (`GeneratorSchedulingTest` TP-19)
- [x] 6.4 Update `startPipeline()` sequential layout — inject generators in correct dependency order — done by yaml-pipeline-generators (JNG-6452): sequential layout slot table in `startPipeline()` (`GeneratorSchedulingTest` TP-20)
- [x] 6.5 Write test — generator with `after: "esm2psm"` is in same phase as psm2asm — done by yaml-pipeline-generators (JNG-6452): `GeneratorSchedulingTest.parallelPlacement`: the default psm generator (`after: esm2psm`) runs next to psm2asm (phase 4)
- [x] 6.6 ~~Write test — generator with disabled dependency stage is skipped~~ — superseded by yaml-pipeline-generators (JNG-6452): D3/D5: a disabled `after` stage does not skip the generator — it keeps its slot and fails with "model not available" when the model is absent (TP-12, `GeneratorSchedulingTest.sequentialPlacement`); `enabled: false` is the only way to skip
- [x] 6.7 Write test — multiple generators in same phase run in parallel — done by yaml-pipeline-generators (JNG-6452): `GeneratorHelpersTest` TP-15 (two generators in one parallel phase)

## 7. YAML Schema Update

- [x] 7.1 Update `GeneratorConfig` in `judo-pipeline-api` — add `engine` (String), `after` (String) fields alongside existing `template`, `targetDirectory`, `config` — done by yaml-pipeline-generators (JNG-6452): `GeneratorConfig` gained `engine`, `type`, `after`, `uris`, `classpath`, `actors`, `applications`, … (D6)
- [x] 7.2 Add `uris` (List<String>) and `templateParameters` (Map<String, String>) as top-level fields on `GeneratorConfig` (or keep in `config` map — decide) — done by yaml-pipeline-generators (JNG-6452): decided: top-level fields, the `config:` map stays a fallback (D6)
- [x] 7.3 Update `YamlConfigLoader` to parse new generator fields — done by yaml-pipeline-generators (JNG-6452): `YamlConfigLoader` reads the new keys (`ConfigTranslatorTest` TP-1 / TP-2 load + translate, `GeneratorConfigTest`)
- [x] 7.4 Write `YamlConfigLoaderTest` — verify generator entries with engine, after, uris, templateParameters are parsed — done by yaml-pipeline-generators (JNG-6452): `ConfigTranslatorTest` TP-1 (every key of a rackinspect `ui-react` entry survives load + translate), TP-2 (`config:` fallback, top-level wins)
- [x] 7.5 Update `ConfigTranslator` — map `GeneratorConfig` (with new fields) to `GeneratorWorkConfig` on `PipelineParameters` — done by yaml-pipeline-generators (JNG-6452): `ConfigTranslator` fills `GeneratorWorkConfig` (default names `-2`, `-3`)

## 8. URI Resolver in TransformationContext

- [x] 8.1 ~~Define a URI resolver function type — `Function<String, URI>` for resolving `mvn:` URIs to local file URIs~~ — superseded by yaml-pipeline-generators (JNG-6452): no `Function<String, URI>`: `GeneratorEnvironment` holds a `Function<String, File>` artifact resolver (+ a transitive dependency resolver) and `TemplateUriResolver` extracts `mvn:` archives once per run (D4)
- [x] 8.2 `PipelineMojo` registers the resolver function in `TransformationContext` before workflow starts (uses `MavenArtifactResolver` from Change 1) — by wrapping `PipelineWorkflowFactories.forEngine(…)` in a `WorkflowFactory` that puts the resolver into the `context` it receives in `create(params, context)` and then delegates (no facade API change; proven by TP-18, yaml-pipeline-adoption-blockers D9) — done by yaml-pipeline-generators (JNG-6452): `PipelineMojo` wraps the `WorkflowFactory` and puts the `GeneratorEnvironment` (base directory, properties, `MavenArtifactResolver`-backed resolvers, plugin realm) into the context
- [x] 8.3 `GeneratorWork` reads the resolver from context for `mvn:` URI resolution — done by yaml-pipeline-generators (JNG-6452): `GeneratorWork` reads the `GeneratorEnvironment` from the context (defaults without one: `user.dir`, `mvn:` fails clearly)
