package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineStatus Enum Tests")
class PipelineStatusTest {

    @Test
    @DisplayName("Should have three values: SUCCESS, PARTIAL, FAILED")
    void shouldHaveThreeValues() {
        // When/Then
        assertThat(PipelineStatus.values())
            .hasSize(3);
        assertThat(PipelineStatus.values())
            .containsExactly(PipelineStatus.SUCCESS, PipelineStatus.PARTIAL, PipelineStatus.FAILED);
    }

    @Test
    @DisplayName("Should return SUCCESS when name() is called on SUCCESS enum value")
    void shouldReturnSuccessName() {
        // When
        String name = PipelineStatus.SUCCESS.name();

        // Then
        assertThat(name).isEqualTo("SUCCESS");
    }

    @Test
    @DisplayName("Should return PARTIAL when name() is called on PARTIAL enum value")
    void shouldReturnPartialName() {
        // When
        String name = PipelineStatus.PARTIAL.name();

        // Then
        assertThat(name).isEqualTo("PARTIAL");
    }

    @Test
    @DisplayName("Should return FAILED when name() is called on FAILED enum value")
    void shouldReturnFailedName() {
        // When
        String name = PipelineStatus.FAILED.name();

        // Then
        assertThat(name).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("Should return SUCCESS when valueOf('SUCCESS') is called")
    void shouldReturnSuccessFromValueOf() {
        // When
        PipelineStatus status = PipelineStatus.valueOf("SUCCESS");

        // Then
        assertThat(status).isSameAs(PipelineStatus.SUCCESS);
    }

    @Test
    @DisplayName("Should return PARTIAL when valueOf('PARTIAL') is called")
    void shouldReturnPartialFromValueOf() {
        // When
        PipelineStatus status = PipelineStatus.valueOf("PARTIAL");

        // Then
        assertThat(status).isSameAs(PipelineStatus.PARTIAL);
    }

    @Test
    @DisplayName("Should return FAILED when valueOf('FAILED') is called")
    void shouldReturnFailedFromValueOf() {
        // When
        PipelineStatus status = PipelineStatus.valueOf("FAILED");

        // Then
        assertThat(status).isSameAs(PipelineStatus.FAILED);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when valueOf() is called with invalid name")
    void shouldThrowExceptionForInvalidValueOf() {
        // When/Then
        assertThatThrownBy(() -> PipelineStatus.valueOf("INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No enum constant hu.blackbelt.judo.pipeline.PipelineStatus.INVALID");
    }

    @Test
    @DisplayName("Should throw NullPointerException when valueOf() is called with null")
    void shouldThrowExceptionForNullValueOf() {
        // When/Then
        assertThatThrownBy(() -> PipelineStatus.valueOf(null))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @DisplayName("Should be same instance when valueOf() is called multiple times with same name")
    @EnumSource(PipelineStatus.class)
    void shouldBeSameInstanceForMultipleValueOfCalls(PipelineStatus status) {
        // When
        PipelineStatus first = PipelineStatus.valueOf(status.name());
        PipelineStatus second = PipelineStatus.valueOf(status.name());

        // Then
        assertThat(first).isSameAs(second);
    }

    @Test
    @DisplayName("Should have consistent ordering for values()")
    void valuesShouldHaveConsistentOrdering() {
        // Given
        PipelineStatus[] firstCall = PipelineStatus.values();
        PipelineStatus[] secondCall = PipelineStatus.values();

        // When/Then - values() should return same array in same order
        assertThat(firstCall).isEqualTo(secondCall);
    }

    @Test
    @DisplayName("Should support enum comparison with == operator")
    void shouldSupportEnumComparison() {
        // Given
        PipelineStatus success1 = PipelineStatus.SUCCESS;
        PipelineStatus success2 = PipelineStatus.SUCCESS;
        PipelineStatus failed = PipelineStatus.FAILED;

        // When/Then
        assertThat(success1).isEqualTo(success2);
        assertThat(success1).isNotEqualTo(failed);
        assertThat(success1 == success2).isTrue();
        assertThat(success1 == failed).isFalse();
    }

    @Test
    @DisplayName("toString() should return enum name")
    void toStringShouldReturnEnumName() {
        // When/Then
        assertThat(PipelineStatus.SUCCESS.toString()).isEqualTo("SUCCESS");
        assertThat(PipelineStatus.PARTIAL.toString()).isEqualTo("PARTIAL");
        assertThat(PipelineStatus.FAILED.toString()).isEqualTo("FAILED");
    }

    @Test
    @DisplayName("valueOf() should be case-sensitive")
    void valueOfShouldBeCaseSensitive() {
        // When/Then
        assertThatThrownBy(() -> PipelineStatus.valueOf("success"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PipelineStatus.valueOf("Success"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PipelineStatus.valueOf("partial"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ordinal() should have consistent ordering")
    void ordinalShouldBeConsistent() {
        // When/Then
        assertThat(PipelineStatus.SUCCESS.ordinal()).isEqualTo(0);
        assertThat(PipelineStatus.PARTIAL.ordinal()).isEqualTo(1);
        assertThat(PipelineStatus.FAILED.ordinal()).isEqualTo(2);
    }

    @Test
    @DisplayName("values() should return array in declaration order")
    void valuesShouldBeInDeclarationOrder() {
        // When/Then
        PipelineStatus[] values = PipelineStatus.values();
        assertThat(values[0]).isSameAs(PipelineStatus.SUCCESS);
        assertThat(values[1]).isSameAs(PipelineStatus.PARTIAL);
        assertThat(values[2]).isSameAs(PipelineStatus.FAILED);
    }

    @Test
    @DisplayName("SUCCESS status indicates all operations completed successfully")
    void successIndicatesAllOperationsCompleted() {
        // This test documents the semantics of SUCCESS status
        // Used when all pipeline stages, generators, and validations complete without errors
        assertThat(PipelineStatus.SUCCESS.name()).isEqualTo("SUCCESS");
    }

    @Test
    @DisplayName("PARTIAL status indicates some operations failed but pipeline continued")
    void partialIndicatesSomeOperationsFailed() {
        // This test documents the semantics of PARTIAL status
        // Used when some operations fail but pipeline continues with remaining work
        assertThat(PipelineStatus.PARTIAL.name()).isEqualTo("PARTIAL");
    }

    @Test
    @DisplayName("FAILED status indicates pipeline execution failed")
    void failedIndicatesPipelineFailed() {
        // This test documents the semantics of FAILED status
        // Used when critical operations fail and pipeline cannot continue
        assertThat(PipelineStatus.FAILED.name()).isEqualTo("FAILED");
    }
}
