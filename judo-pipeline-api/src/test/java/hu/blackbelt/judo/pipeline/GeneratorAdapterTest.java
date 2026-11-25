package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GeneratorAdapter Tests")
class GeneratorAdapterTest {

    // Stub implementation used for interface contract tests
    static class TestGeneratorAdapter implements GeneratorAdapter {
        private final String supportedTemplate;

        TestGeneratorAdapter(String template) {
            this.supportedTemplate = template;
        }

        @Override
        public boolean supports(String template) {
            return supportedTemplate.equals(template);
        }

        @Override
        public GeneratorResult generate(GeneratorConfig config, Object context) {
            if (config == null) {
                return GeneratorResult.builder()
                    .status(GeneratorStatus.FAILED)
                    .errorMessage("GeneratorConfig must not be null")
                    .artifacts(List.of())
                    .build();
            }
            return GeneratorResult.builder()
                .status(GeneratorStatus.SUCCESS)
                .artifacts(List.of())
                .build();
        }
    }

    @Test
    @DisplayName("supports() should return true for matching template")
    void shouldSupportMatchingTemplate() {
        GeneratorAdapter adapter = new TestGeneratorAdapter("psm-sdk-core");
        assertThat(adapter.supports("psm-sdk-core")).isTrue();
    }

    @Test
    @DisplayName("supports() should return false for non-matching template")
    void shouldNotSupportNonMatchingTemplate() {
        GeneratorAdapter adapter = new TestGeneratorAdapter("psm-sdk-core");
        assertThat(adapter.supports("ui-react")).isFalse();
        assertThat(adapter.supports("esm-fullstack")).isFalse();
        assertThat(adapter.supports("")).isFalse();
    }

    @Test
    @DisplayName("generate() with valid config should return SUCCESS result")
    void generateWithValidConfigShouldReturnSuccess() {
        GeneratorAdapter adapter = new TestGeneratorAdapter("psm-sdk-core");
        GeneratorConfig config = GeneratorConfig.builder().template("psm-sdk-core").build();

        GeneratorResult result = adapter.generate(config, null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
    }

    @Test
    @DisplayName("generate() with null config should return FAILED result")
    void generateWithNullConfigShouldReturnFailed() {
        GeneratorAdapter adapter = new TestGeneratorAdapter("psm-sdk-core");

        GeneratorResult result = adapter.generate(null, null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getErrorMessage()).isNotBlank();
    }

    @Test
    @DisplayName("GeneratorResult should have status, artifacts, and errorMessage fields")
    void generatorResultShouldHaveRequiredFields() {
        GeneratorResult success = GeneratorResult.builder()
            .status(GeneratorStatus.SUCCESS)
            .artifacts(List.of())
            .build();

        assertThat(success.getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(success.getArtifacts()).isEmpty();
        assertThat(success.getErrorMessage()).isNull();

        GeneratorResult failed = GeneratorResult.builder()
            .status(GeneratorStatus.FAILED)
            .errorMessage("Something went wrong")
            .artifacts(List.of())
            .build();

        assertThat(failed.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(failed.getErrorMessage()).isEqualTo("Something went wrong");
    }

    @Test
    @DisplayName("GeneratorStatus enum should have SUCCESS, FAILED and SKIPPED values")
    void generatorStatusShouldHaveTwoValues() {
        // SKIPPED (disabled generator, or phase never reached) was added by yaml-pipeline-generators (design D5)
        assertThat(GeneratorStatus.values()).containsExactlyInAnyOrder(
            GeneratorStatus.SUCCESS, GeneratorStatus.FAILED, GeneratorStatus.SKIPPED);
    }
}
