package hu.blackbelt.judo.pipeline;

import java.util.Map;

/**
 * Interface providing context variables for discriminator expression evaluation.
 * <p>
 * Implementations of this interface provide the variables that can be referenced
 * in SpEL discriminator expressions using the #variable syntax.
 * <p>
 * Example usage:
 * <pre>{@code
 * DiscriminatorContext context = new EsmDiscriminatorContext(actorType, model);
 * boolean matches = DiscriminatorEvaluator.evaluate("#actorType.name == 'RestActorType'", context);
 * }</pre>
 *
 * @see DiscriminatorEvaluator
 */
public interface DiscriminatorContext {

    /**
     * Gets all context variables as a map.
     * <p>
     * The returned map contains variable names as keys and their values.
     * Variable names can be referenced in SpEL expressions using the # prefix.
     *
     * @return a map of variable names to values, never null
     */
    Map<String, Object> getVariables();

    /**
     * Gets a specific context variable by name.
     *
     * @param name the variable name (without the # prefix)
     * @return the variable value, or null if not found
     */
    default Object getVariable(String name) {
        return getVariables().get(name);
    }

    /**
     * Checks if a variable exists in the context.
     *
     * @param name the variable name (without the # prefix)
     * @return true if the variable exists, false otherwise
     */
    default boolean hasVariable(String name) {
        return getVariables().containsKey(name);
    }
}
