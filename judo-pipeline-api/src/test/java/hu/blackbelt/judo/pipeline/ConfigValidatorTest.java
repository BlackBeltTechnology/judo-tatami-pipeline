package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ConfigValidator Tests")
class ConfigValidatorTest {

    @Nested
    @DisplayName("Validate engine values")
    class ValidateEngineValues {

        @Test
        @DisplayName("Should accept ETL engine")
        void shouldAcceptEtlEngine() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ETL)
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }

        @Test
        @DisplayName("Should accept ZETA engine")
        void shouldAcceptZetaEngine() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    @DisplayName("Validate stage dependencies")
    class ValidateStageDependencies {

        @Test
        @DisplayName("Should accept stages in correct order")
        void shouldAcceptCorrectOrder() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .stages(List.of(
                    StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
                    StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).build(),
                    StageConfig.builder()
                        .stage(PipelineStage.ASM2RDBMS)
                        .enabled(true)
                        .dialects(List.of(
                            DialectConfig.builder().name("postgres").enabled(true).build()
                        ))
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }

        @Test
        @DisplayName("Should accept subset of stages")
        void shouldAcceptSubsetOfStages() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .stages(List.of(
                    StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
                    StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }

        @Test
        @DisplayName("Should accept disabled stages")
        void shouldAcceptDisabledStages() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .stages(List.of(
                    StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
                    StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(false).build(),
                    StageConfig.builder()
                        .stage(PipelineStage.ASM2RDBMS)
                        .enabled(false)
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    @DisplayName("Validate ASM2RDBMS dialects")
    class ValidateDialects {

        @Test
        @DisplayName("Should accept ASM2RDBMS with at least one dialect")
        void shouldAcceptWithDialects() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ASM2RDBMS)
                        .enabled(true)
                        .dialects(List.of(
                            DialectConfig.builder().name("postgres").enabled(true).build()
                        ))
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }

        @Test
        @DisplayName("Should warn when ASM2RDBMS has no dialects")
        void shouldWarnWhenNoDialects() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ASM2RDBMS)
                        .enabled(true)
                        .dialects(List.of())
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isNotEmpty();
            assertThat(errors.get(0).getCategory()).isEqualTo(ErrorCategory.CONFIG);
            assertThat(errors.get(0).getMessage()).containsIgnoringCase("dialect");
        }

        @Test
        @DisplayName("Should accept ASM2RDBMS when disabled with no dialects")
        void shouldAcceptDisabledWithNoDialects() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ASM2RDBMS)
                        .enabled(false)
                        .dialects(List.of())
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    @DisplayName("Validate generators")
    class ValidateGenerators {

        @Test
        @DisplayName("Should accept generator with template")
        void shouldAcceptWithTemplate() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(
                    GeneratorConfig.builder()
                        .engine("esm")
                        .template("judo-esm-fullstack-project-template")
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isEmpty();
        }

        @Test
        @DisplayName("Should warn when generator has no template")
        void shouldWarnWhenNoTemplate() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(
                    GeneratorConfig.builder()
                        .engine("esm")
                        .build()
                ))
                .build();

            // When
            List<PipelineError> errors = ConfigValidator.validate(config);

            // Then
            assertThat(errors).isNotEmpty();
            assertThat(errors.get(0).getMessage()).containsIgnoringCase("template");
        }
    }

    @Nested
    @DisplayName("Validate null config")
    class ValidateNullConfig {

        @Test
        @DisplayName("Should throw exception when config is null")
        void shouldThrowWhenNull() {
            // When/Then
            assertThatThrownBy(() -> ConfigValidator.validate(null))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
