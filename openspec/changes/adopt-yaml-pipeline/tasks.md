# Module tasks — judo-tatami-pipeline (feature adopt-yaml-pipeline, branch feature/JNG-6460_AdoptYamlPipeline)

Source: openspec/changes/adopt-yaml-pipeline/ (master design D9/D10) + test-plan.md (fold, 2026-12-04).
Role: carry the judo-tatami-client esm2ui fix into `judo-pipeline-maven-plugin` (pipeline-mode projects run esm2ui inside the plugin). Version bump plus regression check; no pipeline logic change. Runs BEFORE the template within rank 10 (master D10).

## 1. judo-tatami-pipeline (rank 10)

- [ ] 1.1 Pick up the feature build of judo-tatami-client: `./project.py -bm feature/JNG-6460_AdoptYamlPipeline -fv -up` (property `judo-tatami-client-version` in the root `pom.xml`).
- [ ] 1.2 Confirm the plugin's esm2ui comes from that version (`mvn dependency:tree` on `judo-pipeline-maven-plugin`).

- [ ] 1.3 Scope expansion 2 (master D11): set `judo-meta-esm-version` and `judo-meta-expression-asm-version` in the root `pom.xml` (dependencyManagement fixes the `judo-pipeline-maven-plugin` realm) to the feature CI versions given in the agent prompt; confirm with `mvn dependency:tree` on `judo-pipeline-maven-plugin`.
- [ ] 1.4 Master D11 item 3: in `judo-tatami-workflow-pipeline/.../pipeline/AbstractPipelineWorkflow.startPipeline()`, right after `setupWorkParameters()` and before building the phases, when `runInParallel` and an `EsmModel` is present: call `EsmModelCache.getCache(esm.getResourceSet())` once (single-threaded pre-warm), with a one-line comment referencing JNG-6461. Write TP-36 first.

## F. Folded test tasks (test-plan.md, automated rows)

- [ ] Add itest test: REG pipeline carries the fix — in judo-pipeline-maven-plugin-test; copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (the `pipeline-zeta-generators.yaml` execution that saves `northwind-ui.model`) and its `src/test/verifier` files (maven-verifier-plugin `<contains>`); Triple: judo-tatami-pipeline built against the feature judo-tatami-client / that Northwind run / the saved `northwind-ui.model` contains the changeShipment call copy on the InternationalOrderInfo output page with `targetPageDefinition` = the changeShipment `OperationUnmappedInputPageDefinition` (positive match; Java regex with escaped parentheses, see test-plan TP-33)
      (test-plan #TP-33)
- [ ] Add unit test: ST YAML pipeline single adapters — in judo-tatami-workflow-pipeline/src/test/java/hu/blackbelt/judo/tatami/workflow; copy harness glue from
      runtime/judo-tatami-pipeline/judo-tatami-workflow-pipeline/src/test/java/hu/blackbelt/judo/tatami/workflow/EsmDefaultWorkflowTest.java (Northwind, parallel ZetaPipelineWorkflow); Triple: parallel run on Northwind with validation OFF, on the feature meta-esm and meta-expression-asm / run / exactly one measure content adapter after the run (today 4) and exactly one EsmModelCache content adapter on the ESM root (both fail first)
      (test-plan #TP-36)
