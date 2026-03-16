package hu.blackbelt.judo.pipeline;

/**
 * Exception thrown when configuration loading or validation fails.
 * <p>
 * Provides detailed error information including line number and column for YAML parsing errors.
 */
public class ConfigException extends RuntimeException {

    private final Integer lineNumber;
    private final Integer column;

    /**
     * Constructs a new ConfigException with the specified message.
     *
     * @param message the detail message
     */
    public ConfigException(String message) {
        this(message, null, null, null);
    }

    /**
     * Constructs a new ConfigException with the specified message and cause.
     *
     * @param message the detail message
     * @param cause the cause of the exception
     */
    public ConfigException(String message, Throwable cause) {
        this(message, null, null, cause);
    }

    /**
     * Constructs a new ConfigException with line number information.
     *
     * @param message the detail message
     * @param lineNumber the line number where the error occurred
     */
    public ConfigException(String message, int lineNumber) {
        this(message, lineNumber, null, null);
    }

    /**
     * Constructs a new ConfigException with line number and column information.
     *
     * @param message the detail message
     * @param lineNumber the line number where the error occurred
     * @param column the column where the error occurred
     */
    public ConfigException(String message, int lineNumber, int column) {
        this(message, lineNumber, column, null);
    }

    /**
     * Constructs a new ConfigException with line number, column, and cause.
     *
     * @param message the detail message
     * @param lineNumber the line number where the error occurred
     * @param column the column where the error occurred
     * @param cause the cause of the exception
     */
    public ConfigException(String message, int lineNumber, int column, Throwable cause) {
        super(buildMessage(message, lineNumber, column), cause);
        this.lineNumber = lineNumber;
        this.column = column;
    }

    private ConfigException(String message, Integer lineNumber, Integer column, Throwable cause) {
        super(buildMessage(message, lineNumber, column), cause);
        this.lineNumber = lineNumber;
        this.column = column;
    }

    private static String buildMessage(String message, Integer lineNumber, Integer column) {
        if (lineNumber != null && column != null) {
            return message + " (line " + lineNumber + ", column " + column + ")";
        } else if (lineNumber != null) {
            return message + " (line " + lineNumber + ")";
        }
        return message;
    }

    /**
     * Gets the line number where the error occurred.
     *
     * @return the line number, or null if not available
     */
    public Integer getLineNumber() {
        return lineNumber;
    }

    /**
     * Gets the column where the error occurred.
     *
     * @return the column, or null if not available
     */
    public Integer getColumn() {
        return column;
    }
}
