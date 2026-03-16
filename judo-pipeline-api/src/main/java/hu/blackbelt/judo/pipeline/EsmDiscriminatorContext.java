package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Discriminator context for ESM (Entity Security Model) generator evaluation.
 * <p>
 * Provides the following variables for SpEL discriminator expressions:
 * <ul>
 *   <li><code>#actorType</code> - The actor type being evaluated (e.g., RestActorType, GraphqlActorType)</li>
 *   <li><code>#model</code> - The ESM model being processed</li>
 * </ul>
 * <p>
 * Example usage:
 * <pre>{@code
 * EsmDiscriminatorContext context = new EsmDiscriminatorContext(actorType, model);
 * boolean matches = DiscriminatorEvaluator.evaluate("#actorType.name == 'RestActorType'", context);
 * }</pre>
 *
 * @see DiscriminatorEvaluator
 */
public class EsmDiscriminatorContext implements DiscriminatorContext {

    private final Map<String, Object> variables;

    /**
     * Creates a new ESM discriminator context.
     *
     * @param actorType the actor type being evaluated (can be null)
     * @param model the ESM model being processed (can be null)
     */
    public EsmDiscriminatorContext(Object actorType, Object model) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("actorType", actorType);
        vars.put("model", model);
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
}
