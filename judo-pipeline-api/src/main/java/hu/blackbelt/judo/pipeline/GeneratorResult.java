package hu.blackbelt.judo.pipeline;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Result from a code generator execution.
 * <p>
 * Supports two usage patterns:
 * <ul>
 *   <li><b>Template generator</b> (GeneratorAdapter): status, artifacts, errorMessage</li>
 *   <li><b>Legacy generator</b>: generatorName, discriminator, generatedFiles, executionTimeMs, error</li>
 * </ul>
 */
public class GeneratorResult {

    // Template generator fields
    private final GeneratorStatus status;
    private final List<String> artifacts;
    private final String errorMessage;

    // Legacy generator fields
    private final String generatorName;
    private final String discriminator;
    private final List<GeneratedFile> generatedFiles;
    private final long executionTimeMs;
    private final String error;

    private GeneratorResult(Builder builder) {
        this.status = builder.status;
        this.artifacts = builder.artifacts != null
                ? Collections.unmodifiableList(builder.artifacts)
                : Collections.emptyList();
        this.errorMessage = builder.errorMessage;
        this.generatorName = builder.generatorName;
        this.discriminator = builder.discriminator;
        this.generatedFiles = builder.generatedFiles != null
                ? Collections.unmodifiableList(builder.generatedFiles)
                : Collections.emptyList();
        this.executionTimeMs = builder.executionTimeMs;
        this.error = builder.error;
    }

    public GeneratorStatus getStatus() {
        return status;
    }

    public List<String> getArtifacts() {
        return artifacts;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getGeneratorName() {
        return generatorName;
    }

    public String getDiscriminator() {
        return discriminator;
    }

    public List<GeneratedFile> getGeneratedFiles() {
        return generatedFiles;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public String getError() {
        return error;
    }

    public boolean isSuccess() {
        return error == null;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GeneratorResult that = (GeneratorResult) o;
        return executionTimeMs == that.executionTimeMs
                && Objects.equals(status, that.status)
                && Objects.equals(artifacts, that.artifacts)
                && Objects.equals(errorMessage, that.errorMessage)
                && Objects.equals(generatorName, that.generatorName)
                && Objects.equals(discriminator, that.discriminator)
                && Objects.equals(generatedFiles, that.generatedFiles)
                && Objects.equals(error, that.error);
    }

    @Override
    public int hashCode() {
        return Objects.hash(status, artifacts, errorMessage, generatorName, discriminator,
                generatedFiles, executionTimeMs, error);
    }

    @Override
    public String toString() {
        return "GeneratorResult{" +
                "generatorName='" + generatorName + '\'' +
                ", discriminator='" + discriminator + '\'' +
                ", fileCount=" + generatedFiles.size() +
                ", executionTimeMs=" + executionTimeMs +
                ", error='" + error + '\'' +
                ", status=" + status +
                '}';
    }

    public static class Builder {
        private GeneratorStatus status;
        private List<String> artifacts;
        private String errorMessage;
        private String generatorName;
        private String discriminator;
        private List<GeneratedFile> generatedFiles;
        private long executionTimeMs;
        private String error;

        public Builder status(GeneratorStatus status) {
            this.status = status;
            return this;
        }

        public Builder artifacts(List<String> artifacts) {
            this.artifacts = artifacts;
            return this;
        }

        public Builder errorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
            return this;
        }

        public Builder generatorName(String generatorName) {
            this.generatorName = generatorName;
            return this;
        }

        public Builder discriminator(String discriminator) {
            this.discriminator = discriminator;
            return this;
        }

        public Builder generatedFiles(List<GeneratedFile> generatedFiles) {
            this.generatedFiles = generatedFiles;
            return this;
        }

        public Builder executionTimeMs(long executionTimeMs) {
            this.executionTimeMs = executionTimeMs;
            return this;
        }

        public Builder error(String error) {
            this.error = error;
            return this;
        }

        public GeneratorResult build() {
            return new GeneratorResult(this);
        }
    }
}
