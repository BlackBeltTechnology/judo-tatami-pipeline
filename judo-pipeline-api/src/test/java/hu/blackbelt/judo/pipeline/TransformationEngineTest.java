package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("TransformationEngine Enum Tests")
class TransformationEngineTest {

    @Test
    @DisplayName("Should have three values: ETL, ZETA, and JAVA")
    void shouldHaveTwoValues() {
        // When/Then
        assertThat(TransformationEngine.values())
            .hasSize(3);
        assertThat(TransformationEngine.values())
            .containsExactlyInAnyOrder(TransformationEngine.ETL, TransformationEngine.ZETA, TransformationEngine.JAVA);
    }

    @Test
    @DisplayName("Should return ETL when name() is called on ETL enum value")
    void shouldReturnEtlName() {
        // When
        String name = TransformationEngine.ETL.name();

        // Then
        assertThat(name).isEqualTo("ETL");
    }

    @Test
    @DisplayName("Should return ZETA when name() is called on ZETA enum value")
    void shouldReturnZetaName() {
        // When
        String name = TransformationEngine.ZETA.name();

        // Then
        assertThat(name).isEqualTo("ZETA");
    }

    @Test
    @DisplayName("Should return ETL when valueOf('ETL') is called")
    void shouldReturnEtlFromValueOf() {
        // When
        TransformationEngine engine = TransformationEngine.valueOf("ETL");

        // Then
        assertThat(engine).isSameAs(TransformationEngine.ETL);
    }

    @Test
    @DisplayName("Should return ZETA when valueOf('ZETA') is called")
    void shouldReturnZetaFromValueOf() {
        // When
        TransformationEngine engine = TransformationEngine.valueOf("ZETA");

        // Then
        assertThat(engine).isSameAs(TransformationEngine.ZETA);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when valueOf() is called with invalid name")
    void shouldThrowExceptionForInvalidValueOf() {
        // When/Then
        assertThatThrownBy(() -> TransformationEngine.valueOf("INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No enum constant hu.blackbelt.judo.pipeline.TransformationEngine.INVALID");
    }

    @Test
    @DisplayName("Should throw NullPointerException when valueOf() is called with null")
    void shouldThrowExceptionForNullValueOf() {
        // When/Then
        assertThatThrownBy(() -> TransformationEngine.valueOf(null))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @DisplayName("Should be same instance when valueOf() is called multiple times with same name")
    @EnumSource(TransformationEngine.class)
    void shouldBeSameInstanceForMultipleValueOfCalls(TransformationEngine engine) {
        // When
        TransformationEngine first = TransformationEngine.valueOf(engine.name());
        TransformationEngine second = TransformationEngine.valueOf(engine.name());

        // Then
        assertThat(first).isSameAs(second);
    }

    @Test
    @DisplayName("Should have consistent ordering for values()")
    void valuesShouldHaveConsistentOrdering() {
        // Given
        TransformationEngine[] firstCall = TransformationEngine.values();
        TransformationEngine[] secondCall = TransformationEngine.values();

        // When/Then - values() should return same array in same order
        assertThat(firstCall).isEqualTo(secondCall);
    }

    @Test
    @DisplayName("Should support enum comparison with == operator")
    void shouldSupportEnumComparison() {
        // Given
        TransformationEngine etl1 = TransformationEngine.ETL;
        TransformationEngine etl2 = TransformationEngine.ETL;
        TransformationEngine zeta = TransformationEngine.ZETA;

        // When/Then
        assertThat(etl1).isEqualTo(etl2);
        assertThat(etl1).isNotEqualTo(zeta);
        assertThat(etl1 == etl2).isTrue();
        assertThat(etl1 == zeta).isFalse();
    }

    @Test
    @DisplayName("toString() should return enum name")
    void toStringShouldReturnEnumName() {
        // When/Then
        assertThat(TransformationEngine.ETL.toString()).isEqualTo("ETL");
        assertThat(TransformationEngine.ZETA.toString()).isEqualTo("ZETA");
    }

    @Test
    @DisplayName("valueOf() should be case-sensitive")
    void valueOfShouldBeCaseSensitive() {
        // When/Then
        assertThatThrownBy(() -> TransformationEngine.valueOf("etl"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TransformationEngine.valueOf("Etl"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> TransformationEngine.valueOf("ZetA"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ordinal() should have consistent ordering")
    void ordinalShouldBeConsistent() {
        // When/Then
        assertThat(TransformationEngine.ETL.ordinal()).isEqualTo(0);
        assertThat(TransformationEngine.ZETA.ordinal()).isEqualTo(1);
        assertThat(TransformationEngine.JAVA.ordinal()).isEqualTo(2);
    }

    @Test
    @DisplayName("values() should return array in declaration order")
    void valuesShouldBeInDeclarationOrder() {
        // When/Then
        TransformationEngine[] values = TransformationEngine.values();
        assertThat(values[0]).isSameAs(TransformationEngine.ETL);
        assertThat(values[1]).isSameAs(TransformationEngine.ZETA);
        assertThat(values[2]).isSameAs(TransformationEngine.JAVA);
    }
}
