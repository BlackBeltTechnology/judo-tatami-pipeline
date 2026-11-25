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
        @DisplayName("Should accept generator with engine, type and uris")
        void shouldAcceptWithTemplate() {
            // Given (a lone legacy 'template:' is no longer a valid entry, see ValidateGeneratorRules)
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(
                    GeneratorConfig.builder()
                        .engine("esm")
                        .type("esm-fullstack-project")
                        .uris(List.of("mvn:hu.blackbelt.judo.generator:judo-esm-fullstack-project-template:1.0.0"))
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
    @DisplayName("Validate generator rules (decision table)")
    class ValidateGeneratorRules {

        private static final List<String> URIS = List.of("mvn:hu.blackbelt.judo.generator:judo-psm-generator-sdk-core-common:1.0.0");

        private GeneratorConfig.Builder valid(String engine) {
            return GeneratorConfig.builder().engine(engine).type(engine + "-type").uris(URIS)
                .targetDirectory("target/" + engine);
        }

        private List<PipelineError> validate(GeneratorConfig... generators) {
            return ConfigValidator.validate(PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(generators))
                .build());
        }

        @Test
        @DisplayName("TP-3 valid psm, esm and ui entries yield no error")
        void validEntries() {
            assertThat(validate(
                valid("psm").build(),
                valid("esm").build(),
                valid("ui").build(),
                valid("psm").name("late").after("rdbms2liquibase").targetDirectory("target/late").build(),
                valid("psm").name("upper").after("PSM2ASM").targetDirectory("target/upper").build(),
                valid("esm").name("loaded").after("load").targetDirectory("target/loaded").build(),
                valid("ui").name("off").enabled(false).build()))
                .isEmpty();
        }

        @Test
        @DisplayName("TP-3 unknown engine sdk")
        void unknownEngine() {
            List<PipelineError> errors = validate(valid("psm").engine("sdk").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getLocation()).isEqualTo("generators[0]");
            assertThat(errors.get(0).getMessage()).contains("unknown engine 'sdk'").contains("psm, esm, ui");
        }

        @Test
        @DisplayName("TP-3 jsl engine")
        void jslEngine() {
            List<PipelineError> errors = validate(valid("psm").engine("jsl").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("JSL generators are not supported by the YAML pipeline");
        }

        @Test
        @DisplayName("TP-3 missing engine")
        void missingEngine() {
            List<PipelineError> errors = validate(valid("psm").engine(null).build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("missing the required 'engine'");
        }

        @Test
        @DisplayName("TP-3 legacy template: without type")
        void legacyTemplateWithoutType() {
            List<PipelineError> errors = validate(GeneratorConfig.builder().engine("psm")
                .template("judo-psm-generator-sdk-core").uris(URIS).targetDirectory("target/x").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getLocation()).isEqualTo("generators[0]");
            assertThat(errors.get(0).getMessage())
                .contains("legacy 'template: judo-psm-generator-sdk-core'")
                .contains("set 'engine', 'type'")
                .contains("'uris'");
        }

        @Test
        @DisplayName("TP-3 empty uris")
        void emptyUris() {
            List<PipelineError> errors = validate(valid("psm").uris(List.of()).build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("no 'uris'");
        }

        @Test
        @DisplayName("TP-3 discriminator")
        void discriminator() {
            List<PipelineError> errors = validate(valid("psm").discriminator("name == 'x'").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("'discriminator'").contains("'actors' / 'applications'");
        }

        @Test
        @DisplayName("TP-3 after foo")
        void unknownAfter() {
            List<PipelineError> errors = validate(valid("psm").after("foo").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("invalid 'after' value 'foo'").contains("load").contains("psm2asm");
        }

        @Test
        @DisplayName("TP-3 after jsl2psm")
        void jslAfter() {
            List<PipelineError> errors = validate(valid("psm").after("jsl2psm").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("jsl2psm has no phase in the YAML pipeline");
        }

        @Test
        @DisplayName("TP-3 psm after load is earlier than the producing stage")
        void psmAfterLoad() {
            List<PipelineError> errors = validate(valid("psm").after("load").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("earliest allowed stage is 'esm2psm'");
        }

        @Test
        @DisplayName("TP-3 ui after load is earlier than the producing stage")
        void uiAfterLoad() {
            List<PipelineError> errors = validate(valid("ui").after("load").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getMessage()).contains("earliest allowed stage is 'esm2ui'");
        }

        @Test
        @DisplayName("TP-3 duplicate explicit name")
        void duplicateName() {
            List<PipelineError> errors = validate(
                valid("psm").name("sdk").targetDirectory("target/a").build(),
                valid("psm").name("sdk").targetDirectory("target/b").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getLocation()).isEqualTo("generators[1]");
            assertThat(errors.get(0).getMessage()).contains("duplicates the name of generators[0]");
        }

        @Test
        @DisplayName("TP-3 same normalized targetDirectory of two enabled generators")
        void sameTargetDirectory() {
            List<PipelineError> errors = validate(
                valid("psm").name("a").targetDirectory("target/gen").build(),
                valid("psm").name("b").targetDirectory("target/./gen/").build());
            assertThat(errors).hasSize(1);
            assertThat(errors.get(0).getLocation()).isEqualTo("generators[1]");
            assertThat(errors.get(0).getMessage()).contains("same targetDirectory 'target/gen' as generators[0]");
        }

        @Test
        @DisplayName("TP-3 a disabled generator may share a targetDirectory")
        void disabledSharesTargetDirectory() {
            assertThat(validate(
                valid("psm").name("a").targetDirectory("target/gen").build(),
                valid("psm").name("b").targetDirectory("target/gen").enabled(false).build()))
                .isEmpty();
        }

        @Test
        @DisplayName("TP-3 keys under config: count (uris, type, after)")
        void configFallbackCounts() {
            assertThat(validate(GeneratorConfig.builder().engine("psm").targetDirectory("target/x")
                .config(java.util.Map.of("type", "psm-sdk-core", "uris", List.of("mvn:g:a:1"), "after", "psm2asm"))
                .build())).isEmpty();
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
