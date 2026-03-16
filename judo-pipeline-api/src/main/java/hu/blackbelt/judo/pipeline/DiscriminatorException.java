package hu.blackbelt.judo.pipeline;

/**
 * Exception thrown when discriminator expression evaluation fails.
 * <p>
 * This exception is thrown for:
 * <ul>
 *   <li>Invalid SpEL expression syntax</li>
 *   <li>Missing context variables</li>
 *   <li>Type conversion errors during evaluation</li>
 *   <li>Null pointer access during evaluation</li>
 * </ul>
 */
public class DiscriminatorException extends RuntimeException {

    private final String expression;
    private final Integer position;

    /**
     * Creates a new DiscriminatorException with a message.
     *
     * @param message the error message
     */
    public DiscriminatorException(String message) {
        super(message);
        this.expression = null;
        this.position = null;
    }

    /**
     * Creates a new DiscriminatorException with a message and expression.
     *
     * @param message the error message
     * @param expression the expression that caused the error
     */
    public DiscriminatorException(String message, String expression) {
        super(message + (expression != null ? ": " + expression : ""));
        this.expression = expression;
        this.position = null;
    }

    /**
     * Creates a new DiscriminatorException with a message, expression, and cause.
     *
     * @param message the error message
     * @param expression the expression that caused the error
     * @param cause the underlying cause
     */
    public DiscriminatorException(String message, String expression, Throwable cause) {
        super(message + (expression != null ? ": " + expression : ""), cause);
        this.expression = expression;
        this.position = null;
    }

    /**
     * Creates a new DiscriminatorException with a message, expression, position, and cause.
     *
     * @param message the error message
     * @param expression the expression that caused the error
     * @param position the position in the expression where the error occurred
     * @param cause the underlying cause
     */
    public DiscriminatorException(String message, String expression, Integer position, Throwable cause) {
        super(message + (expression != null ? " at position " + position + ": " + expression : ""),
              cause);
        this.expression = expression;
        this.position = position;
    }

    /**
     * Gets the expression that caused the error.
     *
     * @return the expression, or null if not available
     */
    public String getExpression() {
        return expression;
    }

    /**
     * Gets the position in the expression where the error occurred.
     *
     * @return the position, or null if not available
     */
    public Integer getPosition() {
        return position;
    }
}
