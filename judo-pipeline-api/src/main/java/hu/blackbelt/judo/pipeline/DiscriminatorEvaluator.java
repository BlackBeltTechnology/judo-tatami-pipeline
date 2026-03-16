package hu.blackbelt.judo.pipeline;

import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evaluator for discriminator expressions using Spring Expression Language (SpEL).
 * <p>
 * This class provides methods to evaluate SpEL expressions against a discriminator
 * context, which provides the variables referenced in the expression.
 * <p>
 * Example usage:
 * <pre>{@code
 * DiscriminatorContext context = new EsmDiscriminatorContext(actorType, model);
 * boolean matches = DiscriminatorEvaluator.evaluate("#actorType.name == 'RestActorType'", context);
 * }</pre>
 * <p>
 * The evaluator caches parsed expressions for better performance on repeated evaluations.
 *
 * @see DiscriminatorContext
 */
public class DiscriminatorEvaluator {

    private static final ExpressionParser PARSER = new SpelExpressionParser();
    private static final Map<String, Expression> EXPRESSION_CACHE = new ConcurrentHashMap<>();

    private DiscriminatorEvaluator() {
        // Utility class - no instantiation
    }

    /**
     * Evaluates a discriminator expression and returns the boolean result.
     * <p>
     * The expression must evaluate to a boolean value. If the expression evaluates
     * to a non-boolean value, it will be converted to boolean using standard
     * SpEL type conversion.
     *
     * @param expression the SpEL expression to evaluate
     * @param context the discriminator context providing variables
     * @return the boolean result of the expression evaluation
     * @throws IllegalArgumentException if expression or context is null
     * @throws DiscriminatorException if expression evaluation fails
     */
    public static boolean evaluate(String expression, DiscriminatorContext context) {
        if (expression == null) {
            throw new IllegalArgumentException("Expression cannot be null");
        }
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }

        Object result = evaluateExpression(expression, context);

        if (result instanceof Boolean) {
            return (Boolean) result;
        }

        // Convert non-boolean results
        if (result == null) {
            return false;
        }

        return Boolean.TRUE.equals(result);
    }

    /**
     * Evaluates a discriminator expression and returns the raw result.
     * <p>
     * This method is useful for expressions that return non-boolean values,
     * such as ternary expressions or string operations.
     *
     * @param expression the SpEL expression to evaluate
     * @param context the discriminator context providing variables
     * @return the result of the expression evaluation
     * @throws IllegalArgumentException if expression or context is null
     * @throws DiscriminatorException if expression evaluation fails
     */
    public static Object evaluateExpression(String expression, DiscriminatorContext context) {
        if (expression == null) {
            throw new IllegalArgumentException("Expression cannot be null");
        }
        if (context == null) {
            throw new IllegalArgumentException("Context cannot be null");
        }

        try {
            Expression exp = getOrParseExpression(expression);
            EvaluationContext evalContext = createEvaluationContext(context);
            return exp.getValue(evalContext);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new DiscriminatorException(
                "Failed to evaluate expression",
                expression,
                e
            );
        }
    }

    /**
     * Validates that an expression can be parsed without errors.
     * <p>
     * This method is useful for validating expressions before using them
     * in performance-critical code paths.
     *
     * @param expression the SpEL expression to validate
     * @return true if the expression is valid, false otherwise
     */
    public static boolean isValidExpression(String expression) {
        if (expression == null || expression.trim().isEmpty()) {
            return false;
        }

        try {
            PARSER.parseExpression(expression);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Clears the expression cache.
     * <p>
     * This method should be called if memory usage becomes a concern
     * due to a large number of unique expressions being cached.
     */
    public static void clearCache() {
        EXPRESSION_CACHE.clear();
    }

    /**
     * Gets the current cache size.
     *
     * @return the number of cached expressions
     */
    public static int getCacheSize() {
        return EXPRESSION_CACHE.size();
    }

    private static Expression getOrParseExpression(String expression) {
        return EXPRESSION_CACHE.computeIfAbsent(expression, PARSER::parseExpression);
    }

    private static EvaluationContext createEvaluationContext(DiscriminatorContext context) {
        StandardEvaluationContext evalContext = new StandardEvaluationContext();

        // Set all variables from the context
        for (Map.Entry<String, Object> entry : context.getVariables().entrySet()) {
            evalContext.setVariable(entry.getKey(), entry.getValue());
        }

        return evalContext;
    }
}
