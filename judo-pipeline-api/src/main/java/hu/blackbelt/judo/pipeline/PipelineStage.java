package hu.blackbelt.judo.pipeline;

/**
 * Pipeline transformation stages in the JUDO transformation workflow.
 * <p>
 * Stages span 4 source repos and cover the full model-to-code pipeline:
 * <ul>
 *   <li><b>judo-tatami</b>: ESM2PSM, PSM2ASM, ASM2EXPRESSION, ASM2RDBMS</li>
 *   <li><b>judo-tatami-base</b>: PSM2MEASURE, ASM2KEYCLOAK, ASM2SCRIPT, RDBMS2LIQUIBASE, SCRIPT2OPERATION</li>
 *   <li><b>judo-tatami-client</b>: ESM2UI</li>
 *   <li><b>judo-tatami-jsl</b>: JSL2PSM, JSL2UI</li>
 * </ul>
 * <p>
 * Dependency order (ESM path): ESM2PSM → PSM2ASM + PSM2MEASURE → ASM2EXPRESSION + ASM2KEYCLOAK +
 * ASM2SCRIPT + ASM2RDBMS → RDBMS2LIQUIBASE + SCRIPT2OPERATION.
 * JSL path: JSL2PSM replaces ESM2PSM; JSL2UI produces UI model from JSL directly.
 */
public enum PipelineStage {

    /**
     * ESM to PSM transformation stage.
     * Transforms Enterprise System Model to Platform Specific Model.
     * Source: judo-tatami. Entry point for ESM-based pipelines.
     */
    ESM2PSM,

    /**
     * JSL to PSM transformation stage.
     * Transforms JSL (Judo Specification Language) Model to Platform Specific Model.
     * Source: judo-tatami-jsl. Entry point for JSL-based pipelines (alternative to ESM2PSM).
     */
    JSL2PSM,

    /**
     * PSM to ASM transformation stage.
     * Transforms Platform Specific Model to Abstract Syntax Model.
     * Source: judo-tatami. Depends on ESM2PSM or JSL2PSM.
     */
    PSM2ASM,

    /**
     * PSM to Measure transformation stage.
     * Transforms Platform Specific Model to Measure Model.
     * Source: judo-tatami-base. Can run in parallel with PSM2ASM.
     */
    PSM2MEASURE,

    /**
     * ASM to Expression transformation stage.
     * Transforms Abstract Syntax Model to Expression Model.
     * Source: judo-tatami. No ETL file; no Zeta class — executed via Java WorkClass directly.
     * Depends on PSM2ASM.
     */
    ASM2EXPRESSION,

    /**
     * ASM to Query transformation stage.
     * Builds the Query Model from the ASM and the Expression Model created in the same run; the pipeline saves it
     * as {@code <name>-query.model} next to the ASM and expression files.
     * Source: judo-tatami-base. Depends on PSM2ASM and ASM2EXPRESSION; skipped with a warning without the latter.
     */
    ASM2QUERY,
    /**
     * ASM to Keycloak transformation stage.
     * Transforms Abstract Syntax Model to Keycloak configuration model.
     * Source: judo-tatami-base. Depends on PSM2ASM.
     */
    ASM2KEYCLOAK,

    /**
     * ASM to Script transformation stage.
     * Transforms Abstract Syntax Model to Script Model.
     * Source: judo-tatami-base. Depends on PSM2ASM.
     */
    ASM2SCRIPT,

    /**
     * ASM to RDBMS transformation stage.
     * Transforms Abstract Syntax Model to Relational Database Schema.
     * Source: judo-tatami. Supports multiple dialects (hsqldb, postgresql, oracle, etc.).
     * Depends on PSM2ASM.
     */
    ASM2RDBMS,

    /**
     * RDBMS to Liquibase transformation stage.
     * Transforms RDBMS Model to Liquibase changelog XML.
     * Source: judo-tatami-base. Depends on ASM2RDBMS.
     */
    RDBMS2LIQUIBASE,

    /**
     * Script to Operation transformation stage.
     * Compiles Script Model into executable Operation JAR.
     * Source: judo-tatami-base. Depends on ASM2SCRIPT.
     */
    SCRIPT2OPERATION,

    /**
     * ESM to UI transformation stage.
     * Transforms Enterprise System Model to UI Model.
     * Source: judo-tatami-client. Can run in parallel with the main pipeline.
     */
    ESM2UI,

    /**
     * JSL to UI transformation stage.
     * Transforms JSL Model to UI Model.
     * Source: judo-tatami-jsl. Entry point for JSL-based UI generation.
     */
    JSL2UI
}
