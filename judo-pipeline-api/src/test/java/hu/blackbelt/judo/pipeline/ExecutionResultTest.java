package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ExecutionResult Tests")
class ExecutionResultTest {

    @Test
    @DisplayName("Should create ExecutionResult with builder")
    void shouldCreateWithBuilder() {
        // Given
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(1500)
            .peakMemoryMb(256)
            .build();

        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .status(PipelineStatus.SUCCESS)
            .metrics(metrics)
            .build();

        // Then
        assertThat(result.getStage()).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(result.getEngine()).isEqualTo(TransformationEngine.ZETA);
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(result.getMetrics()).isEqualTo(metrics);
    }

    @Test
    @DisplayName("Should create with ESM2PSM stage")
    void shouldCreateWithEsm2PsmStage() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getStage()).isEqualTo(PipelineStage.ESM2PSM);
    }

    @Test
    @DisplayName("Should create with PSM2ASM stage")
    void shouldCreateWithPsm2AsmStage() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.PSM2ASM)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getStage()).isEqualTo(PipelineStage.PSM2ASM);
    }

    @Test
    @DisplayName("Should create with ASM2RDBMS stage")
    void shouldCreateWithAsm2RdbmsStage() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ASM2RDBMS)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getStage()).isEqualTo(PipelineStage.ASM2RDBMS);
    }

    @Test
    @DisplayName("Should create with ZETA engine")
    void shouldCreateWithZetaEngine() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getEngine()).isEqualTo(TransformationEngine.ZETA);
    }

    @Test
    @DisplayName("Should create with ETL engine")
    void shouldCreateWithEtlEngine() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ETL)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getEngine()).isEqualTo(TransformationEngine.ETL);
    }

    @Test
    @DisplayName("Should create with SUCCESS status")
    void shouldCreateWithSuccessStatus() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }

    @Test
    @DisplayName("Should create with PARTIAL status")
    void shouldCreateWithPartialStatus() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.PARTIAL)
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.PARTIAL);
    }

    @Test
    @DisplayName("Should create with FAILED status")
    void shouldCreateWithFailedStatus() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.FAILED)
            .build();

        // Then
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
    }

    @Test
    @DisplayName("Should create with metrics")
    void shouldCreateWithMetrics() {
        // Given
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(5000)
            .peakMemoryMb(512)
            .build();

        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.SUCCESS)
            .metrics(metrics)
            .build();

        // Then
        assertThat(result.getMetrics()).isNotNull();
        assertThat(result.getMetrics().getExecutionTimeMs()).isEqualTo(5000);
        assertThat(result.getMetrics().getPeakMemoryMb()).isEqualTo(512);
    }

    @Test
    @DisplayName("Should create with errors")
    void shouldCreateWithErrors() {
        // Given
        List<PipelineError> errors = List.of(
            PipelineError.builder()
                .category(ErrorCategory.MODEL)
                .message("Model not found")
                .build(),
            PipelineError.builder()
                .category(ErrorCategory.TRANSFORMATION)
                .message("Transformation failed")
                .build()
        );

        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.FAILED)
            .errors(errors)
            .build();

        // Then
        assertThat(result.getErrors()).isNotNull();
        assertThat(result.getErrors()).hasSize(2);
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.MODEL);
        assertThat(result.getErrors().get(1).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
    }

    @Test
    @DisplayName("Should create with empty errors")
    void shouldCreateWithEmptyErrors() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.SUCCESS)
            .errors(List.of())
            .build();

        // Then
        assertThat(result.getErrors()).isEmpty();
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        ExecutionResult result1 = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .status(PipelineStatus.SUCCESS)
            .build();
        ExecutionResult result2 = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .status(PipelineStatus.SUCCESS)
            .build();

        // When/Then
        assertThat(result1).isEqualTo(result2);
        assertThat(result1.hashCode()).isEqualTo(result2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when stages differ")
    void shouldNotBeEqualWhenStagesDiffer() {
        // Given
        ExecutionResult result1 = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.SUCCESS)
            .build();
        ExecutionResult result2 = ExecutionResult.builder()
            .stage(PipelineStage.PSM2ASM)
            .status(PipelineStatus.SUCCESS)
            .build();

        // When/Then
        assertThat(result1).isNotEqualTo(result2);
    }

    @Test
    @DisplayName("Should not be equal when status differs")
    void shouldNotBeEqualWhenStatusDiffers() {
        // Given
        ExecutionResult result1 = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.SUCCESS)
            .build();
        ExecutionResult result2 = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .status(PipelineStatus.FAILED)
            .build();

        // When/Then
        assertThat(result1).isNotEqualTo(result2);
    }

    @Test
    @DisplayName("toString should contain stage and status")
    void toStringShouldContainStageAndStatus() {
        // When
        ExecutionResult result = ExecutionResult.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .status(PipelineStatus.SUCCESS)
            .build();

        // Then
        String str = result.toString();
        assertThat(str).contains("ESM2PSM");
        assertThat(str).contains("SUCCESS");
        assertThat(str).contains("ZETA");
    }
}
