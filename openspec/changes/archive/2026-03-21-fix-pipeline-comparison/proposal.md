## Why

The `run-comparison.sh` script currently only tests ESM2PSM comparison and doesn't execute the full transformation pipeline. The existing workflow in `judo-tatami-workflow-pipeline` duplicates workflow logic from `judo-tatami-core` but doesn't cover all pipeline stages across all repos (judo-tatami, judo-tatami-base, judo-tatami-client, judo-tatami-jsl). We need a unified pipeline that can run the complete transformation chain with both ETL and Zeta engines, compare all output models, and use Zeta validation in the Zeta pipeline. Additionally, the root `artifactId` is `judo-tatami-parent` which collides with the existing judo-tatami project.

## What Changes

- Rename root pom.xml `artifactId` from `judo-tatami-parent` to `judo-tatami-pipeline-parent`
- Build **two separate pipeline workflows** in `judo-tatami-workflow-pipeline`:
  - **EpsilonPipelineWorkflow**: Uses ETL transformations and EVL validations exclusively. This pipeline will be removed in the future when Epsilon is fully replaced.
  - **ZetaPipelineWorkflow**: Uses Zeta transformations and Zeta validations exclusively. This is the forward-looking pipeline.
- Both pipelines reuse the workflow engine from `judo-tatami-core` and Work step classes from consumed projects (judo-tatami, judo-tatami-base, judo-tatami-client, judo-tatami-jsl)
- Handle two validation patterns: single-class-with-mode (EsmValidationWork) and separate-class-per-mode (PsmValidationWork / PsmValidationZetaWork)
- Use Zeta validation in Zeta pipeline; gracefully report when a metamodel lacks Zeta validation
- Rewrite `run-comparison.sh` to: build SNAPSHOT dependencies, run both pipelines, compare all output models
- Add full pipeline comparison test using Northwind model + external model support

## Capabilities

### New Capabilities
- `unified-pipeline-workflow`: Two separate pipeline workflows (EpsilonPipelineWorkflow and ZetaPipelineWorkflow) covering all stages from all repos (ESM, JSL, PSM, ASM, RDBMS, Liquibase, Script, Keycloak, Expression, UI, Measure). Separated so Epsilon can be cleanly removed later.
- `full-pipeline-comparison`: Comparison test infrastructure that runs both ETL and Zeta pipelines end-to-end and compares all output models per stage
- `comparison-script`: Updated `run-comparison.sh` that builds SNAPSHOT deps, executes full pipeline comparison, and reports per-stage results

### Modified Capabilities
<!-- No existing specs to modify -->

## Impact

- **Root pom.xml**: `artifactId` rename (no downstream impact - this is the aggregator)
- **judo-tatami-workflow-pipeline**: Major refactor - replace duplicated workflow with new unified pipeline using reused Work classes
- **judo-pipeline-testing**: New comparison test class for full pipeline
- **run-comparison.sh**: Complete rewrite
- **Dependencies**: No new external dependencies; all Work classes already published from consumed projects
- **SNAPSHOT builds**: Script will build judo-zeta, judo-meta-esm, judo-meta-psm, judo-meta-ui, judo-tatami, judo-tatami-base, judo-tatami-client, judo-tatami-jsl before running comparison
