package hu.blackbelt.judo.pipeline.testing.comparison;

/*-
 * #%L
 * Judo :: Pipeline :: Testing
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

import hu.blackbelt.judo.pipeline.ComparisonMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Result of comparing ETL and Zeta transformation outputs.
 * <p>
 * A comparison result is considered {@link ComparisonStatus#EQUIVALENT} when no differences
 * are found under the selected {@link ComparisonMode}. It is {@link ComparisonStatus#DIFFERENT}
 * when at least one structural difference is detected.
 */
public final class ComparisonResult {

    /**
     * Comparison status indicating whether the two outputs are equivalent.
     */
    public enum ComparisonStatus {
        /** Outputs are structurally equivalent under the selected comparison mode. */
        EQUIVALENT,
        /** Outputs differ in at least one aspect. */
        DIFFERENT,
        /** Comparison could not be completed (e.g., one or both models missing). */
        SKIPPED
    }

    private final String modelName;
    private final ComparisonMode mode;
    private final ComparisonStatus status;
    private final List<ModelDifference> differences;
    private final long etlExecutionTimeMs;
    private final long zetaExecutionTimeMs;
    private final String skipReason;

    private ComparisonResult(Builder builder) {
        this.modelName = builder.modelName;
        this.mode = builder.mode;
        this.status = builder.status;
        this.differences = builder.differences != null
            ? Collections.unmodifiableList(new ArrayList<>(builder.differences))
            : Collections.emptyList();
        this.etlExecutionTimeMs = builder.etlExecutionTimeMs;
        this.zetaExecutionTimeMs = builder.zetaExecutionTimeMs;
        this.skipReason = builder.skipReason;
    }

    public String getModelName() { return modelName; }
    public ComparisonMode getMode() { return mode; }
    public ComparisonStatus getStatus() { return status; }
    public List<ModelDifference> getDifferences() { return differences; }
    public long getEtlExecutionTimeMs() { return etlExecutionTimeMs; }
    public long getZetaExecutionTimeMs() { return zetaExecutionTimeMs; }
    public String getSkipReason() { return skipReason; }

    public boolean isEquivalent() { return status == ComparisonStatus.EQUIVALENT; }
    public boolean isDifferent() { return status == ComparisonStatus.DIFFERENT; }
    public boolean isSkipped() { return status == ComparisonStatus.SKIPPED; }

    /**
     * Returns the speedup ratio (ETL time / Zeta time), or {@code 0} if either time is zero.
     */
    public double getSpeedupRatio() {
        if (zetaExecutionTimeMs == 0) return 0;
        return (double) etlExecutionTimeMs / zetaExecutionTimeMs;
    }

    public static Builder builder() { return new Builder(); }

    @Override
    public String toString() {
        return "ComparisonResult{model='" + modelName + "', mode=" + mode
            + ", status=" + status + ", differences=" + differences.size()
            + ", etlMs=" + etlExecutionTimeMs + ", zetaMs=" + zetaExecutionTimeMs + "}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ComparisonResult that)) return false;
        return etlExecutionTimeMs == that.etlExecutionTimeMs
            && zetaExecutionTimeMs == that.zetaExecutionTimeMs
            && Objects.equals(modelName, that.modelName)
            && mode == that.mode
            && status == that.status
            && Objects.equals(differences, that.differences);
    }

    @Override
    public int hashCode() {
        return Objects.hash(modelName, mode, status, differences, etlExecutionTimeMs, zetaExecutionTimeMs);
    }

    public static final class Builder {
        private String modelName;
        private ComparisonMode mode = ComparisonMode.STRUCTURAL;
        private ComparisonStatus status;
        private List<ModelDifference> differences = new ArrayList<>();
        private long etlExecutionTimeMs;
        private long zetaExecutionTimeMs;
        private String skipReason;

        public Builder modelName(String modelName) { this.modelName = modelName; return this; }
        public Builder mode(ComparisonMode mode) { this.mode = mode; return this; }
        public Builder status(ComparisonStatus status) { this.status = status; return this; }
        public Builder differences(List<ModelDifference> differences) { this.differences = differences; return this; }
        public Builder etlExecutionTimeMs(long ms) { this.etlExecutionTimeMs = ms; return this; }
        public Builder zetaExecutionTimeMs(long ms) { this.zetaExecutionTimeMs = ms; return this; }
        public Builder skipReason(String reason) { this.skipReason = reason; return this; }

        public ComparisonResult equivalent() {
            this.status = ComparisonStatus.EQUIVALENT;
            return build();
        }

        public ComparisonResult different(List<ModelDifference> diffs) {
            this.status = ComparisonStatus.DIFFERENT;
            this.differences = diffs;
            return build();
        }

        public ComparisonResult skipped(String reason) {
            this.status = ComparisonStatus.SKIPPED;
            this.skipReason = reason;
            return build();
        }

        public ComparisonResult build() {
            if (status == null) {
                status = differences != null && !differences.isEmpty()
                    ? ComparisonStatus.DIFFERENT
                    : ComparisonStatus.EQUIVALENT;
            }
            return new ComparisonResult(this);
        }
    }
}
