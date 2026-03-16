package hu.blackbelt.judo.pipeline;

/**
 * Transformation engine types supported by the pipeline aggregator.
 */
public enum TransformationEngine {
    /**
     * ETL (Epsilon Transformation Language) engine.
     */
    ETL,

    /**
     * ZETA transformation engine.
     * Uses Zeta transformation classes (Esm2PsmZeta, Psm2AsmZetaTransformation, etc.).
     */
    ZETA,

    /**
     * Java WorkClass engine.
     * For stages that have no ETL file and no Zeta class — executed directly as Java code.
     * Initial use case: ASM2EXPRESSION.
     */
    JAVA
}
