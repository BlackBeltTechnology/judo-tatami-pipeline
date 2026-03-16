package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineResult Tests")
class PipelineResultTest {

    @Test
    @DisplayName("Should create PipelineResult with builder")
    void shouldCreateWithBuilder() {
        // Given
        ExecutionResult executionResult = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .status(PipelineStatus.SUCCESS)
            .metrics(ExecutionMetrics.builder().executionTimeMs(1000).build())
            .build();

        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .executionResults(List.of(executionResult))
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(result.getExecutionResults()).hasSize(1);
        assertThat(result.getExecutionResults().get(0).getStage()).isEqualTo(PipelineStage.ESM2PSM);
    }

    @Test
    @DisplayName("Should create with SUCCESS status")
    void shouldCreateWithSuccessStatus() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }

    @Test
    @DisplayName("Should create with PARTIAL status")
    void shouldCreateWithPartialStatus() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.PARTIAL)
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.PARTIAL);
    }

    @Test
    @DisplayName("Should create with FAILED status")
    void shouldCreateWithFailedStatus() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.FAILED)
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
    }

    @Test
    @DisplayName("Should create with execution results")
    void shouldCreateWithExecutionResults() {
        // Given
        List<ExecutionResult> executionResults = List.of(
            ExecutionResult.builder()
                .stage(PipelineStage.ESM2PSM)
                .status(PipelineStatus.SUCCESS)
                .build(),
            ExecutionResult.builder()
                .stage(PipelineStage.PSM2ASM)
                .status(PipelineStatus.SUCCESS)
                .build(),
            ExecutionResult.builder()
                .stage(PipelineStage.ASM2RDBMS)
                .status(PipelineStatus.SUCCESS)
                .build()
        );

        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .executionResults(executionResults)
            .build();

        // Then
        assertThat(result.getExecutionResults()).hasSize(3);
        assertThat(result.getExecutionResults().get(0).getStage()).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(result.getExecutionResults().get(1).getStage()).isEqualTo(PipelineStage.PSM2ASM);
        assertThat(result.getExecutionResults().get(2).getStage()).isEqualTo(PipelineStage.ASM2RDBMS);
    }

    @Test
    @DisplayName("Should create with generator results")
    void shouldCreateWithGeneratorResults() {
        // Given
        List<GeneratorResult> generatorResults = List.of(
            GeneratorResult.builder()
                .generatorName("ESM generator")
                .executionTimeMs(500)
                .build(),
            GeneratorResult.builder()
                .generatorName("PSM generator")
                .executionTimeMs(750)
                .build()
        );

        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .generatorResults(generatorResults)
            .build();

        // Then
        assertThat(result.getGeneratorResults()).hasSize(2);
        assertThat(result.getGeneratorResults().get(0).getGeneratorName()).isEqualTo("ESM generator");
        assertThat(result.getGeneratorResults().get(1).getGeneratorName()).isEqualTo("PSM generator");
    }

    @Test
    @DisplayName("Should create with errors")
    void shouldCreateWithErrors() {
        // Given
        List<PipelineError> errors = List.of(
            PipelineError.builder()
                .category(ErrorCategory.MODEL)
                .message("Model file not found")
                .build(),
            PipelineError.builder()
                .category(ErrorCategory.TRANSFORMATION)
                .message("Transformation failed")
                .build()
        );

        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.FAILED)
            .errors(errors)
            .build();

        // Then
        assertThat(result.getErrors()).hasSize(2);
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.MODEL);
        assertThat(result.getErrors().get(1).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
    }

    @Test
    @DisplayName("Should create with empty execution results")
    void shouldCreateWithEmptyExecutionResults() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .executionResults(List.of())
            .build();

        // Then
        assertThat(result.getExecutionResults()).isEmpty();
    }

    @Test
    @DisplayName("Should create with empty generator results")
    void shouldCreateWithEmptyGeneratorResults() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .generatorResults(List.of())
            .build();

        // Then
        assertThat(result.getGeneratorResults()).isEmpty();
    }

    @Test
    @DisplayName("Should create with empty errors")
    void shouldCreateWithEmptyErrors() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .errors(List.of())
            .build();

        // Then
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("Should check if successful")
    void shouldCheckIfSuccessful() {
        // Given
        PipelineResult successResult = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .build();
        PipelineResult failedResult = PipelineResult.builder()
            .status(PipelineStatus.FAILED)
            .build();
        PipelineResult partialResult = PipelineResult.builder()
            .status(PipelineStatus.PARTIAL)
            .build();

        // When/Then
        assertThat(successResult.isSuccess()).isTrue();
        assertThat(failedResult.isSuccess()).isFalse();
        assertThat(partialResult.isSuccess()).isFalse();
    }

    @Test
    @DisplayName("Should check if has errors")
    void shouldCheckIfHasErrors() {
        // Given
        PipelineResult withErrors = PipelineResult.builder()
            .status(PipelineStatus.PARTIAL)
            .errors(List.of(
                PipelineError.builder()
                    .category(ErrorCategory.CONFIG)
                    .message("Error")
                    .build()
            ))
            .build();
        PipelineResult withoutErrors = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .errors(List.of())
            .build();

        // When/Then
        assertThat(withErrors.hasErrors()).isTrue();
        assertThat(withoutErrors.hasErrors()).isFalse();
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        PipelineResult result1 = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .build();
        PipelineResult result2 = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .build();

        // When/Then
        assertThat(result1).isEqualTo(result2);
        assertThat(result1.hashCode()).isEqualTo(result2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when status differs")
    void shouldNotBeEqualWhenStatusDiffers() {
        // Given
        PipelineResult result1 = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .build();
        PipelineResult result2 = PipelineResult.builder()
            .status(PipelineStatus.FAILED)
            .build();

        // When/Then
        assertThat(result1).isNotEqualTo(result2);
    }

    @Test
    @DisplayName("toString should contain status")
    void toStringShouldContainStatus() {
        // When
        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        String str = result.toString();
        assertThat(str).contains("SUCCESS");
    }

    @Test
    @DisplayName("Should get total execution time from all stage results")
    void shouldGetTotalExecutionTime() {
        // Given
        List<ExecutionResult> executionResults = List.of(
            ExecutionResult.builder()
                .stage(PipelineStage.ESM2PSM)
                .status(PipelineStatus.SUCCESS)
                .metrics(ExecutionMetrics.builder().executionTimeMs(1000).build())
                .build(),
            ExecutionResult.builder()
                .stage(PipelineStage.PSM2ASM)
                .status(PipelineStatus.SUCCESS)
                .metrics(ExecutionMetrics.builder().executionTimeMs(2000).build())
                .build()
        );

        PipelineResult result = PipelineResult.builder()
            .status(PipelineStatus.SUCCESS)
            .executionResults(executionResults)
            .build();

        // When
        long totalTime = result.getExecutionResults().stream()
            .filter(er -> er.getMetrics() != null)
            .mapToLong(er -> er.getMetrics().getExecutionTimeMs())
            .sum();

        // Then
        assertThat(totalTime).isEqualTo(3000);
    }
}
