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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PsmGeneratorAdapter Tests")
class PsmGeneratorAdapterTest {

    private PsmGeneratorAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new PsmGeneratorAdapter();
    }

    @Nested
    @DisplayName("supports() method")
    class SupportsTests {

        @ParameterizedTest
        @ValueSource(strings = {
            "judo-psm-generator-sdk-core",
            "judo-psm-generator-jaxrs",
            "judo-psm-generator-restassured",
            "judo-psm-generator-report"
        })
        @DisplayName("Should support known PSM template names")
        void shouldSupportKnownPsmTemplates(String template) {
            assertThat(adapter.supports(template)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "psm-something",
            "something-psm",
            "my-psm-generator",
            "PSM-template",
            "custom-PSM-gen"
        })
        @DisplayName("Should support any template containing 'psm'")
        void shouldSupportPsmContainingTemplates(String template) {
            assertThat(adapter.supports(template)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "judo-esm-fullstack-project-template",
            "judo-ui-react-template",
            "jsl-generator",
            "unrelated-template"
        })
        @DisplayName("Should not support non-PSM templates")
        void shouldNotSupportNonPsmTemplates(String template) {
            assertThat(adapter.supports(template)).isFalse();
        }

        @Test
        @DisplayName("Should not support null")
        void shouldNotSupportNull() {
            assertThat(adapter.supports(null)).isFalse();
        }
    }

    @Nested
    @DisplayName("generate() method - without PSM generator engine on classpath")
    class GenerateTests {

        @Test
        @DisplayName("Should return FAILED when no PSM model in context")
        void shouldReturnFailedWhenNoPsmModel() {
            // Given
            Map<String, Object> context = Map.of("esmModel", new Object());
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-psm-generator-sdk-core")
                .engine("psm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, context);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }

        @Test
        @DisplayName("Should return FAILED with message when context is null")
        void shouldReturnFailedWhenContextNull() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-psm-generator-sdk-core")
                .engine("psm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, null);

            // Then
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getErrorMessage()).isNotBlank();
        }

        @Test
        @DisplayName("Should return FAILED with message when context is empty map")
        void shouldReturnFailedWhenEmptyContext() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-psm-generator-sdk-core")
                .engine("psm")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, new HashMap<>());

            // Then
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }
    }
}
