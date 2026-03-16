package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineError Tests")
class PipelineErrorTest {

    @Test
    @DisplayName("Should create PipelineError with builder")
    void shouldCreateWithBuilder() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Invalid configuration value")
            .location("pipeline.yaml:10")
            .build();

        // Then
        assertThat(error.getCategory()).isEqualTo(ErrorCategory.CONFIG);
        assertThat(error.getMessage()).isEqualTo("Invalid configuration value");
        assertThat(error.getLocation()).isEqualTo("pipeline.yaml:10");
    }

    @Test
    @DisplayName("Should create with CONFIG category")
    void shouldCreateWithConfigCategory() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Unknown engine: INVALID")
            .build();

        // Then
        assertThat(error.getCategory()).isEqualTo(ErrorCategory.CONFIG);
    }

    @Test
    @DisplayName("Should create with MODEL category")
    void shouldCreateWithModelCategory() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.MODEL)
            .message("Model file not found: model.esm")
            .build();

        // Then
        assertThat(error.getCategory()).isEqualTo(ErrorCategory.MODEL);
    }

    @Test
    @DisplayName("Should create with TRANSFORMATION category")
    void shouldCreateWithTransformationCategory() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.TRANSFORMATION)
            .message("ETL transformation failed")
            .location("ESM2PSM")
            .build();

        // Then
        assertThat(error.getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
    }

    @Test
    @DisplayName("Should create with GENERATOR category")
    void shouldCreateWithGeneratorCategory() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.GENERATOR)
            .message("Template not found: unknown-template")
            .location("ESM generator")
            .build();

        // Then
        assertThat(error.getCategory()).isEqualTo(ErrorCategory.GENERATOR);
    }

    @Test
    @DisplayName("Should create with location")
    void shouldCreateWithLocation() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.MODEL)
            .message("Validation failed")
            .location("model.esm:42:5")
            .build();

        // Then
        assertThat(error.getLocation()).isEqualTo("model.esm:42:5");
    }

    @Test
    @DisplayName("Should create without location")
    void shouldCreateWithoutLocation() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("General error")
            .build();

        // Then
        assertThat(error.getLocation()).isNull();
    }

    @Test
    @DisplayName("Should create with long error message")
    void shouldCreateWithLongErrorMessage() {
        // Given
        String longMessage = "This is a long error message that contains " +
                            "detailed information about what went wrong " +
                            "during the pipeline execution.";

        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.TRANSFORMATION)
            .message(longMessage)
            .build();

        // Then
        assertThat(error.getMessage()).isEqualTo(longMessage);
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        PipelineError error1 = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Error message")
            .location("location")
            .build();
        PipelineError error2 = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Error message")
            .location("location")
            .build();

        // When/Then
        assertThat(error1).isEqualTo(error2);
        assertThat(error1.hashCode()).isEqualTo(error2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when categories differ")
    void shouldNotBeEqualWhenCategoriesDiffer() {
        // Given
        PipelineError error1 = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Error")
            .build();
        PipelineError error2 = PipelineError.builder()
            .category(ErrorCategory.MODEL)
            .message("Error")
            .build();

        // When/Then
        assertThat(error1).isNotEqualTo(error2);
    }

    @Test
    @DisplayName("Should not be equal when messages differ")
    void shouldNotBeEqualWhenMessagesDiffer() {
        // Given
        PipelineError error1 = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Error 1")
            .build();
        PipelineError error2 = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Error 2")
            .build();

        // When/Then
        assertThat(error1).isNotEqualTo(error2);
    }

    @Test
    @DisplayName("toString should contain category and message")
    void toStringShouldContainCategoryAndMessage() {
        // When
        PipelineError error = PipelineError.builder()
            .category(ErrorCategory.CONFIG)
            .message("Invalid configuration")
            .location("pipeline.yaml:10")
            .build();

        // Then
        String str = error.toString();
        assertThat(str).contains("CONFIG");
        assertThat(str).contains("Invalid configuration");
        assertThat(str).contains("pipeline.yaml:10");
    }
}
