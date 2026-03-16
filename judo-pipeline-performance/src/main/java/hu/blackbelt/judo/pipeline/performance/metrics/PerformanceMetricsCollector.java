package hu.blackbelt.judo.pipeline.performance.metrics;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Collects execution metrics during pipeline benchmark runs.
 * <p>
 * Measures:
 * <ul>
 *   <li>Execution time in milliseconds</li>
 *   <li>Peak heap memory usage in MB (when memory profiling is enabled)</li>
 *   <li>Throughput (elements per second) based on entity count</li>
 * </ul>
 * <p>
 * Memory profiling adds overhead (~5-15%) and should be disabled for pure
 * throughput benchmarks. Enable it with {@code --memory-profiling} or by
 * calling {@link #enableMemoryProfiling()}.
 * <p>
 * <b>Note on variance:</b> JVM JIT compilation can cause variance in early
 * iterations. Always run warmup iterations before collecting measurements.
 * The collector supports this via {@link #startWarmup()} / {@link #endWarmup()}.
 */
public class PerformanceMetricsCollector {

    private final boolean memoryProfiling;
    private final MemoryMXBean memoryBean;

    private long startTimeMs;
    private long endTimeMs;
    private long peakMemoryBytes;
    private boolean inWarmup;
    private boolean running;

    private final List<Long> measurements = new ArrayList<>();
    private final List<Long> memoryMeasurements = new ArrayList<>();

    public PerformanceMetricsCollector() {
        this(false);
    }

    public PerformanceMetricsCollector(boolean memoryProfiling) {
        this.memoryProfiling = memoryProfiling;
        this.memoryBean = ManagementFactory.getMemoryMXBean();
    }

    public PerformanceMetricsCollector enableMemoryProfiling() {
        return new PerformanceMetricsCollector(true);
    }

    /**
     * Marks the start of a warmup phase. Measurements during warmup are discarded.
     */
    public void startWarmup() {
        this.inWarmup = true;
    }

    /**
     * Ends the warmup phase. Subsequent calls to {@link #start()} begin measured runs.
     */
    public void endWarmup() {
        this.inWarmup = false;
        measurements.clear();
        memoryMeasurements.clear();
    }

    /**
     * Starts timing a single run.
     */
    public void start() {
        if (memoryProfiling) {
            System.gc();
            peakMemoryBytes = usedMemoryBytes();
        }
        startTimeMs = System.currentTimeMillis();
        running = true;
    }

    /**
     * Stops timing and records the measurement (unless in warmup phase).
     */
    public void stop() {
        endTimeMs = System.currentTimeMillis();
        running = false;

        long elapsed = endTimeMs - startTimeMs;

        if (memoryProfiling) {
            long peakNow = usedMemoryBytes();
            if (peakNow > peakMemoryBytes) {
                peakMemoryBytes = peakNow;
            }
        }

        if (!inWarmup) {
            measurements.add(elapsed);
            if (memoryProfiling) {
                memoryMeasurements.add(peakMemoryBytes);
            }
        }
    }

    /**
     * Returns the last measured elapsed time in milliseconds.
     */
    public long getLastElapsedMs() {
        return endTimeMs - startTimeMs;
    }

    /**
     * Returns the median elapsed time across all non-warmup measurements.
     * Returns 0 if no measurements have been recorded.
     */
    public long getMedianMs() {
        if (measurements.isEmpty()) return 0;
        List<Long> sorted = new ArrayList<>(measurements);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
    }

    /**
     * Returns the minimum elapsed time in milliseconds.
     */
    public long getMinMs() {
        return measurements.stream().mapToLong(Long::longValue).min().orElse(0);
    }

    /**
     * Returns the maximum elapsed time in milliseconds.
     */
    public long getMaxMs() {
        return measurements.stream().mapToLong(Long::longValue).max().orElse(0);
    }

    /**
     * Returns the average elapsed time in milliseconds.
     */
    public double getAvgMs() {
        return measurements.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    /**
     * Returns the standard deviation of measurements in milliseconds.
     */
    public double getStdDevMs() {
        if (measurements.size() < 2) return 0;
        double avg = getAvgMs();
        double variance = measurements.stream()
            .mapToDouble(m -> (m - avg) * (m - avg))
            .average()
            .orElse(0);
        return Math.sqrt(variance);
    }

    /**
     * Returns the peak memory usage in megabytes.
     * Returns 0 if memory profiling is disabled.
     */
    public double getPeakMemoryMb() {
        if (!memoryProfiling || memoryMeasurements.isEmpty()) return 0;
        long peak = memoryMeasurements.stream().mapToLong(Long::longValue).max().orElse(0);
        return peak / (1024.0 * 1024.0);
    }

    /**
     * Calculates throughput in elements per second.
     *
     * @param elementCount the number of model elements processed
     * @return throughput in elements/second, or 0 if median time is 0
     */
    public double getThroughputPerSecond(int elementCount) {
        long medianMs = getMedianMs();
        if (medianMs == 0) return 0;
        return (elementCount * 1000.0) / medianMs;
    }

    /**
     * Returns the number of completed (non-warmup) measurements.
     */
    public int getMeasurementCount() {
        return measurements.size();
    }

    /**
     * Returns an immutable copy of all measurements.
     */
    public List<Long> getMeasurements() {
        return Collections.unmodifiableList(new ArrayList<>(measurements));
    }

    /**
     * Resets all measurements (clears warmup and measured data).
     */
    public void reset() {
        measurements.clear();
        memoryMeasurements.clear();
        startTimeMs = 0;
        endTimeMs = 0;
        peakMemoryBytes = 0;
        inWarmup = false;
        running = false;
    }

    private long usedMemoryBytes() {
        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        return heap.getUsed();
    }
}
