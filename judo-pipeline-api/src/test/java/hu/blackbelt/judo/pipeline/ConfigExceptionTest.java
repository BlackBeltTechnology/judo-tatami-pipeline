package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ConfigException Tests")
class ConfigExceptionTest {

    @Test
    @DisplayName("Should create ConfigException with message")
    void shouldCreateWithMessage() {
        // When
        ConfigException ex = new ConfigException("Configuration error");

        // Then
        assertThat(ex.getMessage()).isEqualTo("Configuration error");
        assertThat(ex.getCause()).isNull();
    }

    @Test
    @DisplayName("Should create ConfigException with message and cause")
    void shouldCreateWithMessageAndCause() {
        // Given
        Throwable cause = new RuntimeException("Root cause");

        // When
        ConfigException ex = new ConfigException("Config error", cause);

        // Then
        assertThat(ex.getMessage()).isEqualTo("Config error");
        assertThat(ex.getCause()).isEqualTo(cause);
    }

    @Test
    @DisplayName("Should create ConfigException with line number")
    void shouldCreateWithLineNumber() {
        // When
        ConfigException ex = new ConfigException("YAML syntax error", 42);

        // Then
        assertThat(ex.getMessage()).contains("YAML syntax error");
        assertThat(ex.getMessage()).contains("line 42");
        assertThat(ex.getLineNumber()).isEqualTo(42);
    }

    @Test
    @DisplayName("Should create ConfigException with message, line number, and column")
    void shouldCreateWithLineNumberAndColumn() {
        // When
        ConfigException ex = new ConfigException("Syntax error", 10, 5);

        // Then
        assertThat(ex.getMessage()).contains("Syntax error");
        assertThat(ex.getMessage()).contains("line 10");
        assertThat(ex.getMessage()).contains("column 5");
        assertThat(ex.getLineNumber()).isEqualTo(10);
        assertThat(ex.getColumn()).isEqualTo(5);
    }
}
