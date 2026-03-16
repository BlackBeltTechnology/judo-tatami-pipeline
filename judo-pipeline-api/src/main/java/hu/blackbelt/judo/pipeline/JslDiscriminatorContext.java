package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Discriminator context for JSL (Judo Scripting Language) generator evaluation.
 * <p>
 * Provides the following variables for SpEL discriminator expressions:
 * <ul>
 *   <li><code>#element</code> - The JSL element being evaluated (e.g., operation, query)</li>
 *   <li><code>#model</code> - The JSL model being processed</li>
 * </ul>
 * <p>
 * Example usage:
 * <pre>{@code
 * JslDiscriminatorContext context = new JslDiscriminatorContext(element, model);
 * boolean matches = DiscriminatorEvaluator.evaluate("#element.name.startsWith('Create')", context);
 * }</pre>
 *
 * @see DiscriminatorEvaluator
 */
public class JslDiscriminatorContext implements DiscriminatorContext {

    private final Map<String, Object> variables;

    /**
     * Creates a new JSL discriminator context.
     *
     * @param element the JSL element being evaluated (can be null)
     * @param model the JSL model being processed (can be null)
     */
    public JslDiscriminatorContext(Object element, Object model) {
        Map<String, Object> vars = new HashMap<>();
        vars.put("element", element);
        vars.put("model", model);
        this.variables = Collections.unmodifiableMap(vars);
    }

    @Override
    public Map<String, Object> getVariables() {
        return variables;
    }

    /**
     * Gets the element from the context.
     *
     * @return the element, or null if not set
     */
    public Object getElement() {
        return variables.get("element");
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
