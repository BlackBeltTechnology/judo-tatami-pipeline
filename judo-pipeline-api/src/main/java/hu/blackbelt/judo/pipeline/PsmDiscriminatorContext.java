package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Discriminator context for PSM (Platform Specific Model) generator evaluation.
 * <p>
 * Provides the following variables for SpEL discriminator expressions:
 * <ul>
 *   <li><code>#actorType</code> - The actor type being evaluated</li>
 *   <li><code>#model</code> - The PSM model being processed</li>
 *   <li><code>#entityType</code> - The entity type being generated</li>
 * </ul>
 * <p>
 * Example usage:
 * <pre>{@code
 * PsmDiscriminatorContext context = new PsmDiscriminatorContext(actorType, model, entityType);
 * boolean matches = DiscriminatorEvaluator.evaluate("#entityType.name == 'User'", context);
 * }</pre>
 *
 * @see DiscriminatorEvaluator
 */
public class PsmDiscriminatorContext implements DiscriminatorContext {

    private final Map<String, Object> variables;

    /**
     * Creates a new PSM discriminator context.
     *
     * @param actorType the actor type being evaluated (can be null)
     * @param model the PSM model being processed (can be null)
     * @param entityType the entity type being generated (can be null)
     */
    public PsmDiscriminatorContext(Object actorType, Object model, Object entityType) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("actorType", actorType);
        vars.put("model", model);
        vars.put("entityType", entityType);
        this.variables = Collections.unmodifiableMap(vars);
    }

    @Override
    public Map<String, Object> getVariables() {
        return variables;
    }

    /**
     * Gets the actor type from the context.
     *
     * @return the actor type, or null if not set
     */
    public Object getActorType() {
        return variables.get("actorType");
    }

    /**
     * Gets the model from the context.
     *
     * @return the model, or null if not set
     */
    public Object getModel() {
        return variables.get("model");
    }

    /**
     * Gets the entity type from the context.
     *
     * @return the entity type, or null if not set
     */
    public Object getEntityType() {
        return variables.get("entityType");
    }
}
