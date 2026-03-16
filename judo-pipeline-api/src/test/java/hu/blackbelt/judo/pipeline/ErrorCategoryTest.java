package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ErrorCategory Enum Tests")
class ErrorCategoryTest {

    @Test
    @DisplayName("Should have four values: CONFIG, MODEL, TRANSFORMATION, GENERATOR")
    void shouldHaveFourValues() {
        // When/Then
        assertThat(ErrorCategory.values())
            .hasSize(4);
        assertThat(ErrorCategory.values())
            .containsExactly(ErrorCategory.CONFIG, ErrorCategory.MODEL,
                            ErrorCategory.TRANSFORMATION, ErrorCategory.GENERATOR);
    }

    @Test
    @DisplayName("Should return CONFIG when name() is called on CONFIG enum value")
    void shouldReturnConfigName() {
        // When
        String name = ErrorCategory.CONFIG.name();

        // Then
        assertThat(name).isEqualTo("CONFIG");
    }

    @Test
    @DisplayName("Should return MODEL when name() is called on MODEL enum value")
    void shouldReturnModelName() {
        // When
        String name = ErrorCategory.MODEL.name();

        // Then
        assertThat(name).isEqualTo("MODEL");
    }

    @Test
    @DisplayName("Should return TRANSFORMATION when name() is called on TRANSFORMATION enum value")
    void shouldReturnTransformationName() {
        // When
        String name = ErrorCategory.TRANSFORMATION.name();

        // Then
        assertThat(name).isEqualTo("TRANSFORMATION");
    }

    @Test
    @DisplayName("Should return GENERATOR when name() is called on GENERATOR enum value")
    void shouldReturnGeneratorName() {
        // When
        String name = ErrorCategory.GENERATOR.name();

        // Then
        assertThat(name).isEqualTo("GENERATOR");
    }

    @Test
    @DisplayName("Should return CONFIG when valueOf('CONFIG') is called")
    void shouldReturnConfigFromValueOf() {
        // When
        ErrorCategory category = ErrorCategory.valueOf("CONFIG");

        // Then
        assertThat(category).isSameAs(ErrorCategory.CONFIG);
    }

    @Test
    @DisplayName("Should return MODEL when valueOf('MODEL') is called")
    void shouldReturnModelFromValueOf() {
        // When
        ErrorCategory category = ErrorCategory.valueOf("MODEL");

        // Then
        assertThat(category).isSameAs(ErrorCategory.MODEL);
    }

    @Test
    @DisplayName("Should return TRANSFORMATION when valueOf('TRANSFORMATION') is called")
    void shouldReturnTransformationFromValueOf() {
        // When
        ErrorCategory category = ErrorCategory.valueOf("TRANSFORMATION");

        // Then
        assertThat(category).isSameAs(ErrorCategory.TRANSFORMATION);
    }

    @Test
    @DisplayName("Should return GENERATOR when valueOf('GENERATOR') is called")
    void shouldReturnGeneratorFromValueOf() {
        // When
        ErrorCategory category = ErrorCategory.valueOf("GENERATOR");

        // Then
        assertThat(category).isSameAs(ErrorCategory.GENERATOR);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when valueOf() is called with invalid name")
    void shouldThrowExceptionForInvalidValueOf() {
        // When/Then
        assertThatThrownBy(() -> ErrorCategory.valueOf("INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No enum constant hu.blackbelt.judo.pipeline.ErrorCategory.INVALID");
    }

    @Test
    @DisplayName("Should throw NullPointerException when valueOf() is called with null")
    void shouldThrowExceptionForNullValueOf() {
        // When/Then
        assertThatThrownBy(() -> ErrorCategory.valueOf(null))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @DisplayName("Should be same instance when valueOf() is called multiple times with same name")
    @EnumSource(ErrorCategory.class)
    void shouldBeSameInstanceForMultipleValueOfCalls(ErrorCategory category) {
        // When
        ErrorCategory first = ErrorCategory.valueOf(category.name());
        ErrorCategory second = ErrorCategory.valueOf(category.name());

        // Then
        assertThat(first).isSameAs(second);
    }

    @Test
    @DisplayName("Should have consistent ordering for values()")
    void valuesShouldHaveConsistentOrdering() {
        // Given
        ErrorCategory[] firstCall = ErrorCategory.values();
        ErrorCategory[] secondCall = ErrorCategory.values();

        // When/Then - values() should return same array in same order
        assertThat(firstCall).isEqualTo(secondCall);
    }

    @Test
    @DisplayName("Should support enum comparison with == operator")
    void shouldSupportEnumComparison() {
        // Given
        ErrorCategory config1 = ErrorCategory.CONFIG;
        ErrorCategory config2 = ErrorCategory.CONFIG;
        ErrorCategory model = ErrorCategory.MODEL;

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1).isNotEqualTo(model);
        assertThat(config1 == config2).isTrue();
        assertThat(config1 == model).isFalse();
    }

    @Test
    @DisplayName("toString() should return enum name")
    void toStringShouldReturnEnumName() {
        // When/Then
        assertThat(ErrorCategory.CONFIG.toString()).isEqualTo("CONFIG");
        assertThat(ErrorCategory.MODEL.toString()).isEqualTo("MODEL");
        assertThat(ErrorCategory.TRANSFORMATION.toString()).isEqualTo("TRANSFORMATION");
        assertThat(ErrorCategory.GENERATOR.toString()).isEqualTo("GENERATOR");
    }

    @Test
    @DisplayName("valueOf() should be case-sensitive")
    void valueOfShouldBeCaseSensitive() {
        // When/Then
        assertThatThrownBy(() -> ErrorCategory.valueOf("config"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ErrorCategory.valueOf("Config"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ErrorCategory.valueOf("model"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ordinal() should have consistent ordering")
    void ordinalShouldBeConsistent() {
        // When/Then
        assertThat(ErrorCategory.CONFIG.ordinal()).isEqualTo(0);
        assertThat(ErrorCategory.MODEL.ordinal()).isEqualTo(1);
        assertThat(ErrorCategory.TRANSFORMATION.ordinal()).isEqualTo(2);
        assertThat(ErrorCategory.GENERATOR.ordinal()).isEqualTo(3);
    }

    @Test
    @DisplayName("values() should return array in declaration order")
    void valuesShouldBeInDeclarationOrder() {
        // When/Then
        ErrorCategory[] values = ErrorCategory.values();
        assertThat(values[0]).isSameAs(ErrorCategory.CONFIG);
        assertThat(values[1]).isSameAs(ErrorCategory.MODEL);
        assertThat(values[2]).isSameAs(ErrorCategory.TRANSFORMATION);
        assertThat(values[3]).isSameAs(ErrorCategory.GENERATOR);
    }

    @Test
    @DisplayName("CONFIG category for configuration-related errors")
    void configCategorySemantics() {
        // This test documents CONFIG category semantics
        // Used for errors in pipeline configuration, YAML parsing, invalid parameters
        assertThat(ErrorCategory.CONFIG.name()).isEqualTo("CONFIG");
    }

    @Test
    @DisplayName("MODEL category for model-related errors")
    void modelCategorySemantics() {
        // This test documents MODEL category semantics
        // Used for errors in model loading, validation, metamodel incompatibility
        assertThat(ErrorCategory.MODEL.name()).isEqualTo("MODEL");
    }

    @Test
    @DisplayName("TRANSFORMATION category for transformation-related errors")
    void transformationCategorySemantics() {
        // This test documents TRANSFORMATION category semantics
        // Used for errors during ETL or ZETA transformation execution
        assertThat(ErrorCategory.TRANSFORMATION.name()).isEqualTo("TRANSFORMATION");
    }

    @Test
    @DisplayName("GENERATOR category for generator-related errors")
    void generatorCategorySemantics() {
        // This test documents GENERATOR category semantics
        // Used for errors in code generation, template processing, file writing
        assertThat(ErrorCategory.GENERATOR.name()).isEqualTo("GENERATOR");
    }
}
