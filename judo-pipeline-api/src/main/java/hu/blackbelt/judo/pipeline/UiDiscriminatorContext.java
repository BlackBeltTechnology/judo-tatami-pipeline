package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Discriminator context for UI generator evaluation.
 * <p>
 * Provides the following variables for SpEL discriminator expressions:
 * <ul>
 *   <li><code>#actorType</code> - The actor type for the UI (e.g., RestActorType)</li>
 *   <li><code>#application</code> - The application being generated</li>
 *   <li><code>#model</code> - The UI model being processed</li>
 * </ul>
 * <p>
 * Example usage:
 * <pre>{@code
 * UiDiscriminatorContext context = new UiDiscriminatorContext(actorType, application, model);
 * boolean matches = DiscriminatorEvaluator.evaluate("#application.name == 'AdminApp'", context);
 * }</pre>
 *
 * @see DiscriminatorEvaluator
 */
public class UiDiscriminatorContext implements DiscriminatorContext {

    private final Map<String, Object> variables;

    /**
     * Creates a new UI discriminator context.
     *
     * @param actorType the actor type for the UI (can be null)
     * @param application the application being generated (can be null)
     * @param model the UI model being processed (can be null)
     */
    public UiDiscriminatorContext(Object actorType, Object application, Object model) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("actorType", actorType);
        vars.put("application", application);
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
     * Gets the application from the context.
     *
     * @return the application, or null if not set
     */
    public Object getApplication() {
        return variables.get("application");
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
