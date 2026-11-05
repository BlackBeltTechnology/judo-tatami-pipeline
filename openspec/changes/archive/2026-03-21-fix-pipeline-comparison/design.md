## Context

The judo-tatami-pipeline project contains a workflow pipeline (`judo-tatami-workflow-pipeline`) that currently duplicates the orchestration logic from `judo-tatami/judo-tatami-workflow`. Three separate workflow implementations exist across repos:

- **judo-tatami**: ESM→PSM→ASM→RDBMS/Liquibase/Script/Keycloak/Expression
- **judo-tatami-jsl**: JSL→PSM/UI→ASM→RDBMS/Liquibase/Keycloak/Expression
- **judo-tatami-client**: ESM→UI

Each has its own `AbstractTatamiPipelineWorkflow`, `WorkflowHelper`, and `DefaultWorkflowSetupParameters`. The pipeline project should unify these by reusing the workflow engine from `judo-tatami-core` and the individual Work step classes from consumed projects.

Work classes have two patterns for Zeta support:
- **Pattern A (mode param)**: Single class accepts `TransformationMode`/`ValidationMode` - e.g., `Esm2PsmWork`, `EsmValidationWork`
- **Pattern B (separate classes)**: Distinct classes per engine - e.g., `PsmValidationWork` (EVL) vs `PsmValidationZetaWork` (Zeta)

## Goals / Non-Goals

**Goals:**
- Rename root `artifactId` to `judo-tatami-pipeline-parent`
- Build two separate pipeline workflows: `EpsilonPipelineWorkflow` (ETL+EVL) and `ZetaPipelineWorkflow` (Zeta transformations + Zeta validation)
- Separate pipelines cleanly so Epsilon can be removed later without touching Zeta code
- Create a full-pipeline comparison test (Northwind + external models)
- Rewrite `run-comparison.sh` to build SNAPSHOT deps and run full comparison
- Gracefully handle missing Zeta validation implementations

**Non-Goals:**
- Changing the Work classes themselves in consumed projects
- Adding new transformation stages
- UI generation comparison (Esm2Ui, Jsl2Ui) - these can be added later
- JSL source pipeline - focus on ESM-based pipeline first
- Performance benchmarking (existing infrastructure handles this)

## Decisions

### 1. Two Separate Pipeline Workflows (Not One Unified)

**Decision**: Build two distinct workflow classes instead of one with a mode parameter:
- `EpsilonPipelineWorkflow` - hardcoded to use ETL transformations and EVL validations
- `ZetaPipelineWorkflow` - hardcoded to use Zeta transformations and Zeta validations

Both share a common `AbstractPipelineWorkflow` base class for model loading, stage ordering, and parameter handling. Each overrides a factory method to create the appropriate Work instances.

```
AbstractPipelineWorkflow (shared: model loading, stage ordering, parameters)
  ├── EpsilonPipelineWorkflow (ETL Work classes, EVL validation)
  └── ZetaPipelineWorkflow (Zeta Work classes, Zeta validation)
```

**Why**: Clean separation means removing Epsilon later is just deleting `EpsilonPipelineWorkflow` and its imports. No mode switches, no if/else branching, no dead code paths. Each pipeline is self-contained and obvious.

**Alternative considered**: Single `UnifiedPipelineWorkflow` with `TransformationMode` parameter. Rejected because mode-switching code becomes dead weight when Epsilon is removed, and the two patterns for Work classes (mode param vs separate classes) make a single factory messy.

### 2. Abstract Base + Concrete Pipelines

**Decision**: `AbstractPipelineWorkflow` contains:
- Pipeline parameters (ignore flags, dialects, validation toggle, parallel mode)
- Model loading helpers (loadEsmModel, loadPsmModel)
- Stage ordering (SequentialFlow/ParallelFlow composition)
- Abstract factory methods for Work creation

Concrete pipelines implement factory methods:
```java
// In EpsilonPipelineWorkflow:
protected Work createPsmValidation() { return new PsmValidationWork(ctx); }
protected Work createEsm2Psm() { return new Esm2PsmWork(ctx, esm2PsmParam().transformationMode(ETL).build()); }

// In ZetaPipelineWorkflow:
protected Work createPsmValidation() { return new PsmValidationZetaWork(ctx); }
protected Work createEsm2Psm() { return new Esm2PsmWork(ctx, esm2PsmParam().transformationMode(ZETA).build()); }
```

**Why**: DRY for the orchestration logic. Only the Work instantiation differs between pipelines.

### 3. Comparison Test Structure

**Decision**: A single `FullPipelineComparisonTest` in `judo-pipeline-testing` that:
1. Loads source model (Northwind or external)
2. Runs `EpsilonPipelineWorkflow` → collects output models
3. Runs `ZetaPipelineWorkflow` → collects output models
4. Compares output models per stage using `ModelComparator` from `judo-tatami-test-utils`

**Why**: End-to-end comparison catches issues that stage-level tests miss. Uses existing `ModelComparator` infrastructure.

### 4. SNAPSHOT Build Strategy

**Decision**: `run-comparison.sh` builds SNAPSHOT modules before running tests. Only modules with `-SNAPSHOT` versions need building. Develop-versioned modules are assumed available from the Maven repo.

Build order (respecting dependency graph):
```
judo-zeta → judo-meta-esm, judo-meta-psm, judo-meta-ui
→ judo-tatami → judo-tatami-base → judo-tatami-client
→ judo-tatami-pipeline (this project)
```

**Why**: Ensures locally-modified SNAPSHOT code (with Zeta support) is used. Feature-branch versioned modules (judo-tatami-core) are already in the repo.

### 5. Validation Error Handling in ZetaPipelineWorkflow

**Decision**: When Zeta validation is not implemented (e.g., `EsmValidationZeta` throws `UnsupportedOperationException`), catch the exception, log a warning, and continue the pipeline. Report missing validation in the comparison summary.

**Why**: Allows the pipeline to proceed with stages that ARE implemented. The comparison report clearly shows which validations were skipped.

### 6. Dialect Handling

**Decision**: Default to `hsqldb` dialect for comparison tests. Support configurable dialect list via system property.

**Why**: HSQLDB is the standard test dialect. Multi-dialect comparison can be enabled when needed.

## Risks / Trade-offs

- **[Risk] SNAPSHOT dependency build may fail** → Mitigation: `run-comparison.sh` exits early with clear error message showing which module failed
- **[Risk] Work class API changes in consumed projects** → Mitigation: Pipeline project depends on specific SNAPSHOT versions; test will fail at compile time
- **[Risk] ESM Zeta validation is a stub** → Mitigation: Graceful fallback with warning in comparison report
- **[Trade-off] Building all SNAPSHOTs adds time to comparison** → Acceptable for correctness; can be skipped with `--skip-build` flag
- **[Trade-off] UI stages excluded initially** → Reduces scope; can be added incrementally
- **[Trade-off] Some code duplication between EpsilonPipeline and ZetaPipeline** → Minimized by shared abstract base class. Acceptable because Epsilon will be removed.
