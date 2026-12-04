## Tasks for judo-tatami-pipeline

Part of feature: **adopt-yaml-pipeline**

# Module tasks — judo-tatami-pipeline (feature adopt-yaml-pipeline, branch feature/JNG-6460_AdoptYamlPipeline)

Source: openspec/changes/adopt-yaml-pipeline/ (master design D9/D10) + test-plan.md (fold, 2026-12-04).
Role: carry the judo-tatami-client esm2ui fix into `judo-pipeline-maven-plugin` (pipeline-mode projects run esm2ui inside the plugin). Version bump plus regression check; no pipeline logic change. Runs BEFORE the template within rank 10 (master D10).

## 1. judo-tatami-pipeline (rank 10)

- [ ] 1.1 Pick up the feature build of judo-tatami-client: `./project.py -bm feature/JNG-6460_AdoptYamlPipeline -fv -up` (property `judo-tatami-client-version` in the root `pom.xml`).
- [ ] 1.2 Confirm the plugin's esm2ui comes from that version (`mvn dependency:tree` on `judo-pipeline-maven-plugin`).

## F. Folded test tasks (test-plan.md, automated rows)

- [ ] Add itest test: REG pipeline carries the fix — in judo-pipeline-maven-plugin-test; copy harness glue from
      runtime/judo-tatami-pipeline/judo-pipeline-maven-plugin-test/pom.xml (the `pipeline-zeta-generators.yaml` execution that saves `northwind-ui.model`) and its `src/test/verifier` files (maven-verifier-plugin `<contains>`); Triple: judo-tatami-pipeline built against the feature judo-tatami-client / that Northwind run / the saved `northwind-ui.model` contains the changeShipment call copy on the InternationalOrderInfo output page with `targetPageDefinition` = the changeShipment `OperationUnmappedInputPageDefinition` (positive match; Java regex with escaped parentheses, see test-plan TP-33)
      (test-plan #TP-33)

