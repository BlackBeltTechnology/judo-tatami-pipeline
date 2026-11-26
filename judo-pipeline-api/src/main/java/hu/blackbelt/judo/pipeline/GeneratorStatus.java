package hu.blackbelt.judo.pipeline;

/**
 * Status of a generator execution.
 */
public enum GeneratorStatus {
    SUCCESS,
    FAILED,
    /** The generator did not run: it is disabled, or its phase was never reached because a transformation failed. */
    SKIPPED
}
