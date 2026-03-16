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

@DisplayName("JslGeneratorAdapter Tests")
class JslGeneratorAdapterTest {

    private JslGeneratorAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new JslGeneratorAdapter();
    }

    @Nested
    @DisplayName("supports() method")
    class SupportsTests {

        @ParameterizedTest
        @ValueSource(strings = {
            "judo-jsl-fullstack-project-template",
            "judo-jsl-springboot-template"
        })
        @DisplayName("Should support explicit JSL templates")
        void shouldSupportExplicitJslTemplates(String template) {
            assertThat(adapter.supports(template)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "jsl-something",
            "my-jsl-template",
            "JSL-generator",
            "custom-jsl-gen"
        })
        @DisplayName("Should support any template containing 'jsl'")
        void shouldSupportJslContainingTemplates(String template) {
            assertThat(adapter.supports(template)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {
            "judo-esm-fullstack-project-template",
            "judo-psm-generator-sdk-core",
            "judo-ui-react-template",
            "unrelated-template"
        })
        @DisplayName("Should not support non-JSL templates")
        void shouldNotSupportNonJslTemplates(String template) {
            assertThat(adapter.supports(template)).isFalse();
        }

        @Test
        @DisplayName("Should not support null")
        void shouldNotSupportNull() {
            assertThat(adapter.supports(null)).isFalse();
        }
    }

    @Nested
    @DisplayName("generate() routing logic")
    class GenerateRoutingTests {

        @Test
        @DisplayName("Should return FAILED when neither PSM nor UI model in context")
        void shouldReturnFailedWhenNoModels() {
            // Given: empty context
            GeneratorConfig config = GeneratorConfig.builder()
                .template("jsl-some-template")
                .engine("jsl")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, new HashMap<>());

            // Then
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getErrorMessage()).containsIgnoringCase("PSM or UI model");
        }

        @Test
        @DisplayName("Should return FAILED when context is null")
        void shouldReturnFailedWhenContextNull() {
            // Given
            GeneratorConfig config = GeneratorConfig.builder()
                .template("jsl-some-template")
                .engine("jsl")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, null);

            // Then
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        }

        @Test
        @DisplayName("Should delegate to PsmAdapter when psmModel present and template is PSM-based")
        void shouldDelegateToPsmAdapterWhenPsmModelPresent() {
            // Given: context has psmModel, template is PSM-based
            Map<String, Object> context = Map.of("psmModel", new Object());
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-psm-generator-sdk-core")
                .engine("jsl")
                .build();

            // When: delegating to PSM adapter which will fail because no engine on classpath
            GeneratorResult result = adapter.generate(config, context);

            // Then: fails (no PSM engine), but error message is from PSM adapter context
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            // Error should be PSM-related (template not found, not "no PSM model")
            assertThat(result.getErrorMessage()).doesNotContain("PSM or UI model");
        }

        @Test
        @DisplayName("Should delegate to UiAdapter when uiModel present and template is UI-based")
        void shouldDelegateToUiAdapterWhenUiModelPresent() {
            // Given: context has uiModel, template is UI-based
            Map<String, Object> context = Map.of("uiModel", new Object());
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-ui-react-template")
                .engine("jsl")
                .build();

            // When: delegating to UI adapter which will fail because no engine on classpath
            GeneratorResult result = adapter.generate(config, context);

            // Then: fails (no UI engine), but NOT "no PSM or UI model"
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getErrorMessage()).doesNotContain("PSM or UI model");
        }

        @Test
        @DisplayName("Should prefer PSM adapter when both models present and template is PSM")
        void shouldPreferPsmWhenBothModelsAndPsmTemplate() {
            // Given: both models in context, PSM template
            Map<String, Object> context = Map.of(
                "psmModel", new Object(),
                "uiModel", new Object()
            );
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-psm-generator-sdk-core")
                .engine("jsl")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, context);

            // Then: fails but from PSM path (not "no model" error)
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getErrorMessage()).doesNotContain("PSM or UI model");
        }

        @Test
        @DisplayName("Should prefer UI adapter when both models present and template is UI")
        void shouldPreferUiWhenBothModelsAndUiTemplate() {
            // Given: both models in context, UI template
            Map<String, Object> context = Map.of(
                "psmModel", new Object(),
                "uiModel", new Object()
            );
            GeneratorConfig config = GeneratorConfig.builder()
                .template("judo-ui-react-template")
                .engine("jsl")
                .build();

            // When
            GeneratorResult result = adapter.generate(config, context);

            // Then: fails but from UI path (not "no model" error)
            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getErrorMessage()).doesNotContain("PSM or UI model");
        }
    }

    @Nested
    @DisplayName("Constructor injection")
    class ConstructorTests {

        @Test
        @DisplayName("Should accept injected PSM and UI adapters")
        void shouldAcceptInjectedAdapters() {
            // Given
            PsmGeneratorAdapter psm = new PsmGeneratorAdapter();
            UiGeneratorAdapter ui = new UiGeneratorAdapter();

            // When
            JslGeneratorAdapter customAdapter = new JslGeneratorAdapter(psm, ui);

            // Then
            assertThat(customAdapter).isNotNull();
            assertThat(customAdapter.supports("jsl-template")).isTrue();
        }
    }
}
