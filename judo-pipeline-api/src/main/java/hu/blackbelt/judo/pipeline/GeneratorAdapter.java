package hu.blackbelt.judo.pipeline;

/**
 * Adapter interface for code generator implementations.
 * <p>
 * Implementations wrap template-based code generators behind a uniform interface.
 * Used by the pipeline to generate source code from transformed models.
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public interface GeneratorAdapter {

    /**
     * Returns true if this adapter supports the given template name.
     *
     * @param template the template name (e.g., "psm-sdk-core", "ui-react")
     * @return true if this adapter can generate from the given template
     */
    boolean supports(String template);

    /**
     * Generates code from the given configuration and transformation context.
     *
     * @param config  the generator configuration
     * @param context the transformation context (models, etc.)
     * @return the generation result
     */
    GeneratorResult generate(GeneratorConfig config, Object context);
}
