package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ExecutionMetrics Tests")
class ExecutionMetricsTest {

    @Test
    @DisplayName("Should create ExecutionMetrics with builder")
    void shouldCreateWithBuilder() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(1500)
            .peakMemoryMb(256)
            .build();

        // Then
        assertThat(metrics.getExecutionTimeMs()).isEqualTo(1500);
        assertThat(metrics.getPeakMemoryMb()).isEqualTo(256);
    }

    @Test
    @DisplayName("Should create with execution time")
    void shouldCreateWithExecutionTime() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(5432)
            .build();

        // Then
        assertThat(metrics.getExecutionTimeMs()).isEqualTo(5432);
    }

    @Test
    @DisplayName("Should create with memory usage")
    void shouldCreateWithMemoryUsage() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .peakMemoryMb(512)
            .build();

        // Then
        assertThat(metrics.getPeakMemoryMb()).isEqualTo(512);
    }

    @Test
    @DisplayName("Should create with zero execution time")
    void shouldCreateWithZeroExecutionTime() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(0)
            .build();

        // Then
        assertThat(metrics.getExecutionTimeMs()).isZero();
    }

    @Test
    @DisplayName("Should create with zero memory usage")
    void shouldCreateWithZeroMemoryUsage() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .peakMemoryMb(0)
            .build();

        // Then
        assertThat(metrics.getPeakMemoryMb()).isZero();
    }

    @Test
    @DisplayName("Should create with both time and memory")
    void shouldCreateWithBothTimeAndMemory() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(12345)
            .peakMemoryMb(1024)
            .build();

        // Then
        assertThat(metrics.getExecutionTimeMs()).isEqualTo(12345);
        assertThat(metrics.getPeakMemoryMb()).isEqualTo(1024);
    }

    @Test
    @DisplayName("Should support large execution times")
    void shouldSupportLargeExecutionTimes() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(Long.MAX_VALUE)
            .build();

        // Then
        assertThat(metrics.getExecutionTimeMs()).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    @DisplayName("Should support large memory values")
    void shouldSupportLargeMemoryValues() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .peakMemoryMb(Integer.MAX_VALUE)
            .build();

        // Then
        assertThat(metrics.getPeakMemoryMb()).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        ExecutionMetrics metrics1 = ExecutionMetrics.builder()
            .executionTimeMs(1000)
            .peakMemoryMb(256)
            .build();
        ExecutionMetrics metrics2 = ExecutionMetrics.builder()
            .executionTimeMs(1000)
            .peakMemoryMb(256)
            .build();

        // When/Then
        assertThat(metrics1).isEqualTo(metrics2);
        assertThat(metrics1.hashCode()).isEqualTo(metrics2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when execution times differ")
    void shouldNotBeEqualWhenExecutionTimesDiffer() {
        // Given
        ExecutionMetrics metrics1 = ExecutionMetrics.builder()
            .executionTimeMs(1000)
            .build();
        ExecutionMetrics metrics2 = ExecutionMetrics.builder()
            .executionTimeMs(2000)
            .build();

        // When/Then
        assertThat(metrics1).isNotEqualTo(metrics2);
    }

    @Test
    @DisplayName("Should not be equal when memory usage differs")
    void shouldNotBeEqualWhenMemoryDiffers() {
        // Given
        ExecutionMetrics metrics1 = ExecutionMetrics.builder()
            .peakMemoryMb(256)
            .build();
        ExecutionMetrics metrics2 = ExecutionMetrics.builder()
            .peakMemoryMb(512)
            .build();

        // When/Then
        assertThat(metrics1).isNotEqualTo(metrics2);
    }

    @Test
    @DisplayName("toString should contain time and memory")
    void toStringShouldContainTimeAndMemory() {
        // When
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(5000)
            .peakMemoryMb(512)
            .build();

        // Then
        String str = metrics.toString();
        assertThat(str).contains("5000");
        assertThat(str).contains("512");
    }

    @Test
    @DisplayName("Should calculate throughput as elements per second")
    void shouldCalculateThroughput() {
        // Given
        ExecutionMetrics metrics = ExecutionMetrics.builder()
            .executionTimeMs(2000)
            .build();
        int elementCount = 1000;

        // When
        double throughput = (double) elementCount / (metrics.getExecutionTimeMs() / 1000.0);

        // Then
        assertThat(throughput).isEqualTo(500.0); // 1000 elements / 2 seconds
    }
}
