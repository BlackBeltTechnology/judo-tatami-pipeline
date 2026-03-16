package hu.blackbelt.judo.pipeline.performance.benchmark;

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

import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.pipeline.performance.synthetic.ModelSizeProfile;

/**
 * Result of a single benchmark run for one model/engine combination.
 */
public final class BenchmarkResult {

    private final String modelName;
    private final ModelSizeProfile sizeProfile;
    private final TransformationEngine engine;
    private final long medianMs;
    private final long minMs;
    private final long maxMs;
    private final double stdDevMs;
    private final double peakMemoryMb;
    private final double throughputPerSecond;
    private final int iterations;
    private final boolean failed;
    private final String errorMessage;

    private BenchmarkResult(Builder builder) {
        this.modelName = builder.modelName;
        this.sizeProfile = builder.sizeProfile;
        this.engine = builder.engine;
        this.medianMs = builder.medianMs;
        this.minMs = builder.minMs;
        this.maxMs = builder.maxMs;
        this.stdDevMs = builder.stdDevMs;
        this.peakMemoryMb = builder.peakMemoryMb;
        this.throughputPerSecond = builder.throughputPerSecond;
        this.iterations = builder.iterations;
        this.failed = builder.failed;
        this.errorMessage = builder.errorMessage;
    }

    public String getModelName() { return modelName; }
    public ModelSizeProfile getSizeProfile() { return sizeProfile; }
    public TransformationEngine getEngine() { return engine; }
    public long getMedianMs() { return medianMs; }
    public long getMinMs() { return minMs; }
    public long getMaxMs() { return maxMs; }
    public double getStdDevMs() { return stdDevMs; }
    public double getPeakMemoryMb() { return peakMemoryMb; }
    public double getThroughputPerSecond() { return throughputPerSecond; }
    public int getIterations() { return iterations; }
    public boolean isFailed() { return failed; }
    public String getErrorMessage() { return errorMessage; }

    @Override
    public String toString() {
        return String.format("BenchmarkResult{model='%s', engine=%s, median=%dms, "
            + "min=%dms, max=%dms, σ=%.1fms, mem=%.1fMB, throughput=%.0f/s}",
            modelName, engine, medianMs, minMs, maxMs, stdDevMs,
            peakMemoryMb, throughputPerSecond);
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String modelName;
        private ModelSizeProfile sizeProfile;
        private TransformationEngine engine;
        private long medianMs;
        private long minMs;
        private long maxMs;
        private double stdDevMs;
        private double peakMemoryMb;
        private double throughputPerSecond;
        private int iterations;
        private boolean failed;
        private String errorMessage;

        public Builder modelName(String n) { this.modelName = n; return this; }
        public Builder sizeProfile(ModelSizeProfile p) { this.sizeProfile = p; return this; }
        public Builder engine(TransformationEngine e) { this.engine = e; return this; }
        public Builder medianMs(long v) { this.medianMs = v; return this; }
        public Builder minMs(long v) { this.minMs = v; return this; }
        public Builder maxMs(long v) { this.maxMs = v; return this; }
        public Builder stdDevMs(double v) { this.stdDevMs = v; return this; }
        public Builder peakMemoryMb(double v) { this.peakMemoryMb = v; return this; }
        public Builder throughputPerSecond(double v) { this.throughputPerSecond = v; return this; }
        public Builder iterations(int v) { this.iterations = v; return this; }
        public Builder failed(boolean v) { this.failed = v; return this; }
        public Builder errorMessage(String v) { this.errorMessage = v; return this; }

        public BenchmarkResult build() { return new BenchmarkResult(this); }
    }
}
