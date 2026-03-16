package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ComparisonMode Enum Tests")
class ComparisonModeTest {

    @Test
    @DisplayName("Should have three values: STRICT, STRUCTURAL, LENIENT")
    void shouldHaveThreeValues() {
        // When/Then
        assertThat(ComparisonMode.values())
            .hasSize(3);
        assertThat(ComparisonMode.values())
            .containsExactly(ComparisonMode.STRICT, ComparisonMode.STRUCTURAL, ComparisonMode.LENIENT);
    }

    @Test
    @DisplayName("Should return STRICT when name() is called on STRICT enum value")
    void shouldReturnStrictName() {
        // When
        String name = ComparisonMode.STRICT.name();

        // Then
        assertThat(name).isEqualTo("STRICT");
    }

    @Test
    @DisplayName("Should return STRUCTURAL when name() is called on STRUCTURAL enum value")
    void shouldReturnStructuralName() {
        // When
        String name = ComparisonMode.STRUCTURAL.name();

        // Then
        assertThat(name).isEqualTo("STRUCTURAL");
    }

    @Test
    @DisplayName("Should return LENIENT when name() is called on LENIENT enum value")
    void shouldReturnLenientName() {
        // When
        String name = ComparisonMode.LENIENT.name();

        // Then
        assertThat(name).isEqualTo("LENIENT");
    }

    @Test
    @DisplayName("Should return STRICT when valueOf('STRICT') is called")
    void shouldReturnStrictFromValueOf() {
        // When
        ComparisonMode mode = ComparisonMode.valueOf("STRICT");

        // Then
        assertThat(mode).isSameAs(ComparisonMode.STRICT);
    }

    @Test
    @DisplayName("Should return STRUCTURAL when valueOf('STRUCTURAL') is called")
    void shouldReturnStructuralFromValueOf() {
        // When
        ComparisonMode mode = ComparisonMode.valueOf("STRUCTURAL");

        // Then
        assertThat(mode).isSameAs(ComparisonMode.STRUCTURAL);
    }

    @Test
    @DisplayName("Should return LENIENT when valueOf('LENIENT') is called")
    void shouldReturnLenientFromValueOf() {
        // When
        ComparisonMode mode = ComparisonMode.valueOf("LENIENT");

        // Then
        assertThat(mode).isSameAs(ComparisonMode.LENIENT);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when valueOf() is called with invalid name")
    void shouldThrowExceptionForInvalidValueOf() {
        // When/Then
        assertThatThrownBy(() -> ComparisonMode.valueOf("INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No enum constant hu.blackbelt.judo.pipeline.ComparisonMode.INVALID");
    }

    @Test
    @DisplayName("Should throw NullPointerException when valueOf() is called with null")
    void shouldThrowExceptionForNullValueOf() {
        // When/Then
        assertThatThrownBy(() -> ComparisonMode.valueOf(null))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @DisplayName("Should be same instance when valueOf() is called multiple times with same name")
    @EnumSource(ComparisonMode.class)
    void shouldBeSameInstanceForMultipleValueOfCalls(ComparisonMode mode) {
        // When
        ComparisonMode first = ComparisonMode.valueOf(mode.name());
        ComparisonMode second = ComparisonMode.valueOf(mode.name());

        // Then
        assertThat(first).isSameAs(second);
    }

    @Test
    @DisplayName("Should have consistent ordering for values()")
    void valuesShouldHaveConsistentOrdering() {
        // Given
        ComparisonMode[] firstCall = ComparisonMode.values();
        ComparisonMode[] secondCall = ComparisonMode.values();

        // When/Then - values() should return same array in same order
        assertThat(firstCall).isEqualTo(secondCall);
    }

    @Test
    @DisplayName("Should support enum comparison with == operator")
    void shouldSupportEnumComparison() {
        // Given
        ComparisonMode strict1 = ComparisonMode.STRICT;
        ComparisonMode strict2 = ComparisonMode.STRICT;
        ComparisonMode lenient = ComparisonMode.LENIENT;

        // When/Then
        assertThat(strict1).isEqualTo(strict2);
        assertThat(strict1).isNotEqualTo(lenient);
        assertThat(strict1 == strict2).isTrue();
        assertThat(strict1 == lenient).isFalse();
    }

    @Test
    @DisplayName("toString() should return enum name")
    void toStringShouldReturnEnumName() {
        // When/Then
        assertThat(ComparisonMode.STRICT.toString()).isEqualTo("STRICT");
        assertThat(ComparisonMode.STRUCTURAL.toString()).isEqualTo("STRUCTURAL");
        assertThat(ComparisonMode.LENIENT.toString()).isEqualTo("LENIENT");
    }

    @Test
    @DisplayName("valueOf() should be case-sensitive")
    void valueOfShouldBeCaseSensitive() {
        // When/Then
        assertThatThrownBy(() -> ComparisonMode.valueOf("strict"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ComparisonMode.valueOf("Strict"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ComparisonMode.valueOf("structural"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ordinal() should have consistent ordering")
    void ordinalShouldBeConsistent() {
        // When/Then
        assertThat(ComparisonMode.STRICT.ordinal()).isEqualTo(0);
        assertThat(ComparisonMode.STRUCTURAL.ordinal()).isEqualTo(1);
        assertThat(ComparisonMode.LENIENT.ordinal()).isEqualTo(2);
    }

    @Test
    @DisplayName("values() should return array in declaration order")
    void valuesShouldBeInDeclarationOrder() {
        // When/Then
        ComparisonMode[] values = ComparisonMode.values();
        assertThat(values[0]).isSameAs(ComparisonMode.STRICT);
        assertThat(values[1]).isSameAs(ComparisonMode.STRUCTURAL);
        assertThat(values[2]).isSameAs(ComparisonMode.LENIENT);
    }

    @Test
    @DisplayName("STRICT mode requires exact match including XMI IDs and ordering")
    void strictModeSemantics() {
        // This test documents STRICT mode semantics
        // STRICT comparison requires all elements to match exactly including XMI IDs and ordering
        assertThat(ComparisonMode.STRICT.name()).isEqualTo("STRICT");
    }

    @Test
    @DisplayName("STRUCTURAL mode ignores XMI IDs but checks structure")
    void structuralModeSemantics() {
        // This test documents STRUCTURAL mode semantics
        // STRUCTURAL comparison ignores XMI IDs but requires same structure
        assertThat(ComparisonMode.STRUCTURAL.name()).isEqualTo("STRUCTURAL");
    }

    @Test
    @DisplayName("LENIENT mode ignores XMI IDs and ordering differences")
    void lenientModeSemantics() {
        // This test documents LENIENT mode semantics
        // LENIENT comparison ignores XMI IDs and ordering, only significant structural differences
        assertThat(ComparisonMode.LENIENT.name()).isEqualTo("LENIENT");
    }
}
