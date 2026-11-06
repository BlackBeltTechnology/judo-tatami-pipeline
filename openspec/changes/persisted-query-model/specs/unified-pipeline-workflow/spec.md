## MODIFIED Requirements

### Requirement: Pipelines orchestrate all transformation stages

Both pipeline workflows SHALL orchestrate all transformation stages from all consumed projects in dependency order:
- ESM2PSM (or JSL2PSM)
- PSM2ASM, PSM2MEASURE
- ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS
- ASM2QUERY (after the last parallel block)
- RDBMS2LIQUIBASE, SCRIPT2OPERATION
- ESM2UI, JSL2UI (future)

#### Scenario: Full ESM pipeline execution
- **WHEN** pipeline is invoked with an ESM model and all stages enabled
- **THEN** system SHALL execute ESM2PSM, PSM2ASM, PSM2MEASURE, ASM2EXPRESSION, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, ASM2QUERY, RDBMS2LIQUIBASE, SCRIPT2OPERATION in dependency order

#### Scenario: Stages can be individually disabled
- **WHEN** pipeline is invoked with specific stages marked as ignored (e.g., ignoreAsm2Keycloak=true or ignoreAsm2Query=true)
- **THEN** system SHALL skip disabled stages and continue with remaining stages

## ADDED Requirements

### Requirement: Query stage runs after the last parallel block
`AbstractPipelineWorkflow` SHALL create `Asm2QueryWork` directly and run it as its own sequential step after the workflow's last parallel block ("Expression Validation and RDBMS/Script post-processing"), in both execution modes, never concurrently with Epsilon expression validation or any other work over the ASM or expression models. `PipelineParameters` SHALL carry `ignoreAsm2Query`, default `false`.

#### Scenario: Parallel mode
- **GIVEN** `runInParallel=true` and the query stage enabled
- **WHEN** the pipeline runs
- **THEN** the query stage SHALL start after the last parallel block, expression validation included, has ended
- **AND** `<name>-query.model` SHALL be written when the models are saved

#### Scenario: Sequential mode
- **GIVEN** `runInParallel=false` and the query stage enabled
- **WHEN** the pipeline runs
- **THEN** the query stage SHALL run after the expression validation and the RDBMS/script post-processing

#### Scenario: Validation failure stops the build
- **GIVEN** the Epsilon expression validation fails
- **WHEN** the pipeline runs
- **THEN** the query stage SHALL NOT run

#### Scenario: Same behaviour in both engines
- **WHEN** `EpsilonPipelineWorkflow` or `ZetaPipelineWorkflow` runs with the query stage enabled
- **THEN** the stage SHALL be created and ordered by `AbstractPipelineWorkflow` and SHALL NOT be overridden per engine

### Requirement: Query stage needs the expression model of the run
The query stage SHALL build from the `ExpressionModel` that `asm2expression` created in the same run. It SHALL be skipped with a WARN, and write no artifact, when no expression model is in the context, when the expression model was not created in this run (preloaded), or when `psm2asm` is ignored.

#### Scenario: Expression stage not listed
- **GIVEN** a configuration listing `PSM2ASM` and `ASM2QUERY` but not `ASM2EXPRESSION`
- **WHEN** the pipeline runs
- **THEN** the run SHALL succeed
- **AND** the query stage SHALL be skipped with a WARN naming the missing expression model
- **AND** no `*-query.model` SHALL be written

#### Scenario: Preloaded expression model
- **GIVEN** an expression model preloaded into the context, not created by `asm2expression` in this run
- **WHEN** the pipeline runs with the query stage enabled
- **THEN** the query stage SHALL be skipped with a WARN
- **AND** no query artifact SHALL be written

#### Scenario: PSM to ASM stage not listed
- **GIVEN** a configuration listing `ASM2QUERY` but not `PSM2ASM`
- **WHEN** the pipeline runs
- **THEN** the run SHALL succeed
- **AND** the query stage SHALL be skipped and no query artifact SHALL be written

#### Scenario: Query stage not listed
- **GIVEN** a configuration without `ASM2QUERY`
- **WHEN** the pipeline runs and the models are saved
- **THEN** `ignoreAsm2Query` SHALL be `true`
- **AND** no `*-query.model` SHALL be in the output

### Requirement: Single-stage ETL adapter ignores the query stage
`EtlTransformationAdapter.configureEsmStageIgnores` SHALL set `ignoreAsm2Query` to `true` for every target stage other than `ASM2QUERY`, like the other ignore flags, so a single-stage run starts no query stage.

#### Scenario: PSM2ASM single-stage run
- **GIVEN** an `EtlTransformationAdapter` executing the `PSM2ASM` stage
- **WHEN** the adapter runs
- **THEN** `ignoreAsm2Query` SHALL be `true`
- **AND** the transformation context SHALL contain no `QueryModel`

### Requirement: Workflow copy produces and saves the query artifact
`WorkflowHelper`, `AbstractTatamiPipelineWorkflow` and `DefaultWorkflowSave` in `judo-tatami-workflow-pipeline` SHALL follow the `judo-tatami` legacy workflow. `createAsm2QueryWork` runs after the last parallel block; `DefaultWorkflowSetupParameters.ignoreAsm2Query` defaults to `false`; the save writes the query file last and deletes a stale one.

#### Scenario: Written
- **GIVEN** a default workflow run with default settings and the expression model saved
- **WHEN** `DefaultWorkflowSave.saveModels` runs
- **THEN** `<name>-query.model` SHALL be written after the ASM, measure and expression models
- **AND** exactly one file SHALL be written, whatever the number of RDBMS dialects

#### Scenario: Disabled over an existing output directory
- **GIVEN** an output directory holding a query file from an earlier run
- **WHEN** a run with `ignoreAsm2Query=true` writes the ASM model
- **THEN** the pre-existing query file SHALL be deleted

#### Scenario: Skipped
- **WHEN** `psm2asm` is ignored, `ignoreAsm2Expression` is set (WARN logged), or `asm2QueryOutputPredicate` finds a `QueryModel` in the context
- **THEN** the query stage SHALL NOT run
- **AND** a save that does not write the ASM model SHALL leave any existing query file untouched
