package hu.blackbelt.judo.pipeline;

/**
 * Comparison modes for model comparison operations.
 * <p>
 * Defines how strictly two models should be compared:
 * <ul>
 *   <li>{@link #STRICT} - Exact match required including XMI IDs and ordering</li>
 *   <li>{@link #STRUCTURAL} - Same structure required, XMI IDs ignored</li>
 *   <li>{@link #LENIENT} - Only significant structural differences matter, XMI IDs and ordering ignored</li>
 * </ul>
 */
public enum ComparisonMode {
    /**
     * Strict comparison mode.
     * <p>
     * Requires exact match between models including:
     * <ul>
     *   <li>All elements must be present in both models</li>
     *   <li>XMI IDs must match exactly</li>
     *   <li>Element ordering must match</li>
     *   <li>All attribute values must be identical</li>
     * </ul>
     */
    STRICT,

    /**
     * Structural comparison mode.
     * <p>
     * Requires same structure between models but ignores:
     * <ul>
     *   <li>XMI ID differences</li>
     * </ul>
     * <p>
     * Still requires:
     * <ul>
     *   <li>All elements to be present in both models</li>
     *   <li>Element ordering to match</li>
     *   <li>All attribute values to be identical</li>
     * </ul>
     */
    STRUCTURAL,

    /**
     * Lenient comparison mode.
     * <p>
     * Only significant structural differences matter.
     * <p>
     * Ignores:
     * <ul>
     *   <li>XMI ID differences</li>
     *   <li>Element ordering differences</li>
     * </ul>
     * <p>
     * Reports only:
     * <ul>
     *   <li>Missing or extra elements</li>
     *   <li>Different attribute values</li>
     *   <li>Different references</li>
     * </ul>
     */
    LENIENT
}
