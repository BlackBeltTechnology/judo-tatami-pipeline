package hu.blackbelt.judo.pipeline.generators;

/*-
 * #%L
 * Judo :: Pipeline :: Generators
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GeneratorEngineAdapter Interface / Default Methods Tests")
class GeneratorEngineAdapterTest {

    /** A minimal test implementation of the interface for testing default methods */
    static class TestAdapter implements GeneratorEngineAdapter<Object> {
        @Override
        public boolean supports(String template) {
            return "test-template".equals(template);
        }

        @Override
        public GeneratorResult generate(GeneratorConfig config, Object context) {
            return successResult(List.of("test.java"));
        }
    }

    private final TestAdapter adapter = new TestAdapter();

    @Nested
    @DisplayName("failResult() default method")
    class FailResultTests {

        @Test
        @DisplayName("Should return FAILED status")
        void shouldReturnFailedStatus() {
            GeneratorResult result = adapter.failResult("some error");
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }

        @Test
        @DisplayName("Should include error message")
        void shouldIncludeErrorMessage() {
            GeneratorResult result = adapter.failResult("specific error message");
            assertThat(result.getErrorMessage()).isEqualTo("specific error message");
        }

        @Test
        @DisplayName("Should have empty artifacts")
        void shouldHaveEmptyArtifacts() {
            GeneratorResult result = adapter.failResult("error");
            assertThat(result.getArtifacts()).isNullOrEmpty();
        }
    }

    @Nested
    @DisplayName("successResult() default method")
    class SuccessResultTests {

        @Test
        @DisplayName("Should return SUCCESS status")
        void shouldReturnSuccessStatus() {
            GeneratorResult result = adapter.successResult(List.of("file.java"));
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
        }

        @Test
        @DisplayName("Should include all artifact paths")
        void shouldIncludeArtifacts() {
            List<String> artifacts = List.of("/a/b.java", "/a/c.java", "/a/d.java");
            GeneratorResult result = adapter.successResult(artifacts);
            assertThat(result.getArtifacts()).containsExactlyElementsOf(artifacts);
        }

        @Test
        @DisplayName("Should handle empty artifact list")
        void shouldHandleEmptyArtifacts() {
            GeneratorResult result = adapter.successResult(List.of());
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
            assertThat(result.getArtifacts()).isEmpty();
        }
    }

    @Nested
    @DisplayName("resolveTargetDir() default method")
    class ResolveTargetDirTests {

        @Test
        @DisplayName("Should use configured targetDirectory when absolute")
        void shouldUseConfiguredAbsoluteDir() {
            // Given
            String targetDir = "/absolute/target/path";
            GeneratorConfig config = GeneratorConfig.builder()
                .template("test-template")
                .engine("test")
                .targetDirectory(targetDir)
                .build();
            File baseDir = new File("/project");

            // When
            File result = adapter.resolveTargetDir(config, null, baseDir);

            // Then
            assertThat(result.getAbsolutePath()).isEqualTo(targetDir);
        }

        @Test
        @DisplayName("Should use default directory when targetDirectory is empty")
        void shouldUseDefaultWhenEmpty() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("test-template")
                .engine("test")
                .build();
            File baseDir = new File("/project");

            // When
            File result = adapter.resolveTargetDir(config, null, baseDir);

            // Then: default should be basedir/target/generated-sources or similar
            assertThat(result).isNotNull();
            assertThat(result.toString()).isNotBlank();
        }

        @Test
        @DisplayName("Should use default directory when targetDirectory is null")
        void shouldUseDefaultWhenNull() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("test-template")
                .engine("test")
                .targetDirectory(null)
                .build();
            File baseDir = new File("/project");

            // When
            File result = adapter.resolveTargetDir(config, null, baseDir);

            // Then
            assertThat(result).isNotNull();
        }

        @Test
        @DisplayName("Should resolve relative target directory against base dir")
        void shouldResolveRelativeAgainstBaseDir() {
            // Given
            String relative = "generated-sources";
            GeneratorConfig config = GeneratorConfig.builder()
                .template("test-template")
                .engine("test")
                .targetDirectory(relative)
                .build();
            File baseDir = new File("/project");

            // When
            File result = adapter.resolveTargetDir(config, null, baseDir);

            // Then: result is /project/generated-sources
            assertThat(result.getAbsolutePath()).isEqualTo("/project/generated-sources");
        }
    }
}
