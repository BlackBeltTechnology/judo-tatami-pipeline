package hu.blackbelt.judo.pipeline.performance.metrics;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PerformanceMetricsCollector Tests")
class PerformanceMetricsCollectorTest {

    private PerformanceMetricsCollector collector;

    @BeforeEach
    void setUp() {
        collector = new PerformanceMetricsCollector();
    }

    @Nested
    @DisplayName("Initial state")
    class InitialStateTests {

        @Test
        @DisplayName("Should start with zero measurements")
        void shouldStartWithZeroMeasurements() {
            assertThat(collector.getMeasurementCount()).isEqualTo(0);
        }

        @Test
        @DisplayName("Should return 0 median when no measurements")
        void shouldReturnZeroMedianWhenEmpty() {
            assertThat(collector.getMedianMs()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Should return 0 min when no measurements")
        void shouldReturnZeroMinWhenEmpty() {
            assertThat(collector.getMinMs()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Should return 0 max when no measurements")
        void shouldReturnZeroMaxWhenEmpty() {
            assertThat(collector.getMaxMs()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Should return 0 avg when no measurements")
        void shouldReturnZeroAvgWhenEmpty() {
            assertThat(collector.getAvgMs()).isEqualTo(0.0);
        }
    }

    @Nested
    @DisplayName("start() / stop() measurement cycle")
    class MeasurementCycleTests {

        @Test
        @DisplayName("Should record one measurement after one start/stop cycle")
        void shouldRecordOneMeasurement() throws InterruptedException {
            // Given / When
            collector.start();
            Thread.sleep(5);
            collector.stop();

            // Then
            assertThat(collector.getMeasurementCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("Should record multiple measurements")
        void shouldRecordMultipleMeasurements() throws InterruptedException {
            // Given / When
            for (int i = 0; i < 3; i++) {
                collector.start();
                Thread.sleep(1);
                collector.stop();
            }

            // Then
            assertThat(collector.getMeasurementCount()).isEqualTo(3);
        }

        @Test
        @DisplayName("Elapsed time should be positive after sleep")
        void elapsedTimeShouldBePositive() throws InterruptedException {
            // Given / When
            collector.start();
            Thread.sleep(10);
            collector.stop();

            // Then
            assertThat(collector.getLastElapsedMs()).isGreaterThanOrEqualTo(5L);
        }

        @Test
        @DisplayName("Median should be within measured range")
        void medianShouldBeWithinRange() throws InterruptedException {
            // Given
            for (int i = 0; i < 5; i++) {
                collector.start();
                Thread.sleep(5);
                collector.stop();
            }

            // Then
            long median = collector.getMedianMs();
            assertThat(median).isGreaterThanOrEqualTo(collector.getMinMs());
            assertThat(median).isLessThanOrEqualTo(collector.getMaxMs());
        }

        @Test
        @DisplayName("Min should be <= Median <= Max")
        void minLtMedianLtMax() throws InterruptedException {
            // Given
            for (int i = 0; i < 3; i++) {
                collector.start();
                Thread.sleep(5);
                collector.stop();
            }

            // Then
            assertThat(collector.getMinMs()).isLessThanOrEqualTo(collector.getMedianMs());
            assertThat(collector.getMedianMs()).isLessThanOrEqualTo(collector.getMaxMs());
        }
    }

    @Nested
    @DisplayName("Warmup phase")
    class WarmupPhaseTests {

        @Test
        @DisplayName("Measurements during warmup should be discarded")
        void warmupMeasurementsShouldBeDiscarded() throws InterruptedException {
            // Given: add measurements during warmup
            collector.startWarmup();
            for (int i = 0; i < 3; i++) {
                collector.start();
                Thread.sleep(1);
                collector.stop();
            }

            // When: end warmup
            collector.endWarmup();

            // Then: no measurements recorded
            assertThat(collector.getMeasurementCount()).isEqualTo(0);
        }

        @Test
        @DisplayName("Measurements after endWarmup should be recorded")
        void measurementsAfterWarmupShouldBeRecorded() throws InterruptedException {
            // Given: run warmup
            collector.startWarmup();
            collector.start();
            Thread.sleep(1);
            collector.stop();
            collector.endWarmup();

            // When: run measured iterations
            for (int i = 0; i < 2; i++) {
                collector.start();
                Thread.sleep(1);
                collector.stop();
            }

            // Then: only measured iterations recorded
            assertThat(collector.getMeasurementCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("endWarmup() clears any pre-existing measurements")
        void endWarmupClearsPreviousMeasurements() throws InterruptedException {
            // Given: add some measurements first
            collector.start();
            Thread.sleep(1);
            collector.stop();
            assertThat(collector.getMeasurementCount()).isEqualTo(1);

            // When: run warmup then end it
            collector.startWarmup();
            collector.endWarmup();

            // Then: previous measurements cleared
            assertThat(collector.getMeasurementCount()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("reset() method")
    class ResetTests {

        @Test
        @DisplayName("Should clear all measurements on reset")
        void shouldClearMeasurementsOnReset() throws InterruptedException {
            // Given
            for (int i = 0; i < 3; i++) {
                collector.start();
                Thread.sleep(1);
                collector.stop();
            }
            assertThat(collector.getMeasurementCount()).isEqualTo(3);

            // When
            collector.reset();

            // Then
            assertThat(collector.getMeasurementCount()).isEqualTo(0);
            assertThat(collector.getMedianMs()).isEqualTo(0L);
        }

        @Test
        @DisplayName("Should allow collecting after reset")
        void shouldAllowCollectingAfterReset() throws InterruptedException {
            // Given
            collector.start();
            Thread.sleep(1);
            collector.stop();
            collector.reset();

            // When
            collector.start();
            Thread.sleep(1);
            collector.stop();

            // Then
            assertThat(collector.getMeasurementCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("getThroughputPerSecond() method")
    class ThroughputTests {

        @Test
        @DisplayName("Should return 0 when no measurements")
        void shouldReturnZeroWhenNoMeasurements() {
            assertThat(collector.getThroughputPerSecond(100)).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Should return positive throughput when measured")
        void shouldReturnPositiveThroughput() throws InterruptedException {
            // Given
            collector.start();
            Thread.sleep(10);
            collector.stop();

            // When
            double throughput = collector.getThroughputPerSecond(1000);

            // Then
            assertThat(throughput).isGreaterThan(0.0);
        }

        @Test
        @DisplayName("Higher element count should give higher throughput for same time")
        void higherElementCountHigherThroughput() throws InterruptedException {
            // Given
            collector.start();
            Thread.sleep(100);
            collector.stop();

            // When
            double t100 = collector.getThroughputPerSecond(100);
            double t1000 = collector.getThroughputPerSecond(1000);

            // Then
            assertThat(t1000).isGreaterThan(t100);
        }
    }

    @Nested
    @DisplayName("getStdDevMs() method")
    class StdDevTests {

        @Test
        @DisplayName("Should return 0 with single measurement")
        void shouldReturnZeroWithSingleMeasurement() throws InterruptedException {
            collector.start();
            Thread.sleep(1);
            collector.stop();

            assertThat(collector.getStdDevMs()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Should return 0 with no measurements")
        void shouldReturnZeroWithNoMeasurements() {
            assertThat(collector.getStdDevMs()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Should return non-negative value for multiple measurements")
        void shouldReturnNonNegativeForMultipleMeasurements() throws InterruptedException {
            for (int i = 0; i < 3; i++) {
                collector.start();
                Thread.sleep(i * 5 + 1);
                collector.stop();
            }

            assertThat(collector.getStdDevMs()).isGreaterThanOrEqualTo(0.0);
        }
    }

    @Nested
    @DisplayName("Memory profiling")
    class MemoryProfilingTests {

        @Test
        @DisplayName("Should return 0 peak memory when profiling disabled")
        void shouldReturnZeroWhenProfilingDisabled() throws InterruptedException {
            // Given: default constructor (no memory profiling)
            collector.start();
            Thread.sleep(1);
            collector.stop();

            // Then
            assertThat(collector.getPeakMemoryMb()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Should return positive peak memory when profiling enabled")
        void shouldReturnPositivePeakMemoryWhenEnabled() throws InterruptedException {
            // Given: enable memory profiling
            PerformanceMetricsCollector memCollector = new PerformanceMetricsCollector(true);
            memCollector.start();
            // Allocate some memory
            byte[] data = new byte[1024 * 1024]; // 1 MB
            Thread.sleep(5);
            memCollector.stop();

            // Then: peak memory should be > 0
            assertThat(memCollector.getPeakMemoryMb()).isGreaterThan(0.0);
            // Suppress unused warning
            assertThat(data.length).isGreaterThan(0);
        }

        @Test
        @DisplayName("enableMemoryProfiling() should return new instance with profiling enabled")
        void enableMemoryProfilingShouldReturnNewInstance() {
            // Given: collector without profiling
            PerformanceMetricsCollector withProfiling = collector.enableMemoryProfiling();

            // Then: original is unchanged, new instance has profiling
            assertThat(withProfiling).isNotSameAs(collector);
        }
    }

    @Nested
    @DisplayName("getMeasurements() method")
    class GetMeasurementsTests {

        @Test
        @DisplayName("Should return unmodifiable list")
        void shouldReturnUnmodifiableList() throws InterruptedException {
            collector.start();
            Thread.sleep(1);
            collector.stop();

            var measurements = collector.getMeasurements();
            assertThatThrownBy(() -> measurements.add(99L))
                .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        @DisplayName("Should return copy of measurements")
        void shouldReturnCopyOfMeasurements() throws InterruptedException {
            collector.start();
            Thread.sleep(1);
            collector.stop();

            var m1 = collector.getMeasurements();
            var m2 = collector.getMeasurements();
            assertThat(m1).isEqualTo(m2);
            assertThat(m1).isNotSameAs(m2);
        }
    }
}
