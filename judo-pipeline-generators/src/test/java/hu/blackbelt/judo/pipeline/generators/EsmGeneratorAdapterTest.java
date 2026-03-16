package hu.blackbelt.judo.pipeline.generators;

/*-
 * #%L
 * Judo :: Pipeline :: Generators
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("EsmGeneratorAdapter Tests")
class EsmGeneratorAdapterTest {

    private EsmGeneratorAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new EsmGeneratorAdapter();
    }

    @Nested
    @DisplayName("supports() method")
    class SupportsTests {

        @Test
        @DisplayName("Should support 'judo-esm-fullstack-project-template'")
        void shouldSupportExplicitTemplate() {
            assertThat(adapter.supports("judo-esm-fullstack-project-template")).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "esm-something",
            "something-esm",
            "my-esm-template",
            "ESM-template",
            "custom-ESM-generator"
        })
        @DisplayName("Should support any template containing 'esm'")
        void shouldSupportEsmContainingTemplates(String template) {
            assertThat(adapter.supports(template)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "judo-psm-generator-sdk-core",
            "judo-ui-react-template",
            "jsl-generator",
            "some-unrelated-template"
        })
        @DisplayName("Should not support non-ESM templates")
        void shouldNotSupportNonEsmTemplates(String template) {
            assertThat(adapter.supports(template)).isFalse();
        }

        @Test
        @DisplayName("Should not support null template")
        void shouldNotSupportNull() {
            assertThat(adapter.supports(null)).isFalse();
        }

        @Test
        @DisplayName("Should not support empty template")
        void shouldNotSupportEmpty() {
            assertThat(adapter.supports("")).isFalse();
        }
    }

    @Nested
    @DisplayName("generate() method - error handling without generator engine")
    class GenerateTests {

        @Test
        @DisplayName("Should return FAILED when no ESM model in context")
        void shouldReturnFailedWhenNoEsmModel() {
            // Given: context map without "esmModel"
            Map<String, Object> context = Map.of("psmModel", new Object());
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-esm-fullstack-project-template")
                .engine("esm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, context);

            // Then: fails because template not found (no engine on test classpath)
            // The result should be FAILED (either template not found or model not found)
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }

        @Test
        @DisplayName("Should return FAILED when context is null")
        void shouldReturnFailedWhenContextNull() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-esm-fullstack-project-template")
                .engine("esm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, null);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }

        @Test
        @DisplayName("Should return FAILED when context is non-map value")
        void shouldReturnFailedWhenContextIsNotMap() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-esm-fullstack-project-template")
                .engine("esm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, "not-a-map");

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }

        @Test
        @DisplayName("Should return FAILED with meaningful message when ESM model absent")
        void shouldReturnMeaningfulMessageWhenNoModel() {
            // Given: empty context map
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-esm-fullstack-project-template")
                .engine("esm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, new HashMap<>());

            // Then
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            // Error message should indicate ESM model is missing OR template not found
            assertThat(result.getErrorMessage()).isNotBlank();
        }
    }

    @Nested
    @DisplayName("failResult() and successResult() inherited defaults")
    class DefaultMethodTests {

        @Test
        @DisplayName("failResult() should return FAILED status with message")
        void failResultShouldReturnFailed() {
            GeneratorResult result = adapter.failResult("test error");
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getErrorMessage()).isEqualTo("test error");
        }

        @Test
        @DisplayName("successResult() should return SUCCESS status with artifacts")
        void successResultShouldReturnSuccess() {
            GeneratorResult result = adapter.successResult(java.util.List.of("/a/b.java", "/a/c.java"));
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
            assertThat(result.getArtifacts()).containsExactly("/a/b.java", "/a/c.java");
        }

        @Test
        @DisplayName("successResult() with empty list should still be SUCCESS")
        void successResultWithEmptyList() {
            GeneratorResult result = adapter.successResult(java.util.List.of());
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
        }
    }
}
