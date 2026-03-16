package hu.blackbelt.judo.pipeline;

/**
 * Categories of errors that can occur during pipeline execution.
 * <p>
 * Used to classify and group errors for better error reporting and handling:
 * <ul>
 *   <li>{@link #CONFIG} - Configuration-related errors</li>
 *   <li>{@link #MODEL} - Model-related errors</li>
 *   <li>{@link #TRANSFORMATION} - Transformation execution errors</li>
 *   <li>{@link #GENERATOR} - Code generation errors</li>
 * </ul>
 */
public enum ErrorCategory {
    /**
     * Configuration-related errors.
     * <p>
     * Includes errors in:
     * <ul>
     *   <li>YAML configuration file parsing</li>
     *   <li>Invalid configuration parameters</li>
     *   <li>Missing required configuration values</li>
     *   <li>Invalid discriminator expressions</li>
     *   <li>Template not found errors</li>
     * </ul>
     */
    CONFIG,

    /**
     * Model-related errors.
     * <p>
     * Includes errors in:
     * <ul>
     *   <li>Model file loading (I/O errors)</li>
     *   <li>Model validation failures</li>
     *   <li>Metamodel version incompatibility</li>
     *   <li>Invalid model structure</li>
     *   <li>Missing model resources</li>
     * </ul>
     */
    MODEL,

    /**
     * Transformation execution errors.
     * <p>
     * Includes errors in:
     * <ul>
     *   <li>ETL transformation execution</li>
     *   <li>ZETA transformation execution</li>
     *   <li>Transformation rule failures</li>
     *   <li>Trace collection errors</li>
     *   <li>Transformation timeout</li>
     * </ul>
     */
    TRANSFORMATION,

    /**
     * Code generation errors.
     * <p>
     * Includes errors in:
     * <ul>
     *   <li>Template processing</li>
     *   <li>Discriminator evaluation failures</li>
     *   <li>File write errors</li>
     *   <li>Template syntax errors</li>
     *   <li>Generator parameter validation</li>
     * </ul>
     */
    GENERATOR
}
