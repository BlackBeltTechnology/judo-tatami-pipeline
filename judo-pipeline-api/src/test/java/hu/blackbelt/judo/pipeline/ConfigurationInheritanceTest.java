package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Configuration Inheritance Tests")
class ConfigurationInheritanceTest {

    @Nested
    @DisplayName("Stage parallel inheritance")
    class StageParallelInheritance {

        @Test
        @DisplayName("Stage should inherit pipeline parallel setting when not specified")
        void stageShouldInheritPipelineParallel() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .parallel(true)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ESM2PSM)
                        .enabled(true)
                        // No parallel override
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getStages().get(0).isParallel()).isTrue();
        }

        @Test
        @DisplayName("Stage should override pipeline parallel setting when specified")
        void stageShouldOverridePipelineParallel() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .parallel(true)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ESM2PSM)
                        .enabled(true)
                        .parallel(false) // Override
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getStages().get(0).isParallel()).isFalse();
        }

        @Test
        @DisplayName("Stage should use default parallel=true when pipeline not specified")
        void stageShouldUseDefaultParallel() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                // No parallel specified
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ESM2PSM)
                        .enabled(true)
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.isParallel()).isTrue(); // Default
            assertThat(config.getStages().get(0).isParallel()).isTrue();
        }
    }

    @Nested
    @DisplayName("Stage engine inheritance")
    class StageEngineInheritance {

        @Test
        @DisplayName("Stage should inherit pipeline engine when not specified")
        void stageShouldInheritPipelineEngine() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ETL)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ESM2PSM)
                        .enabled(true)
                        // No engine override
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getStages().get(0).getEffectiveEngine())
                .isEqualTo(TransformationEngine.ETL);
        }

        @Test
        @DisplayName("Stage should override pipeline engine when specified")
        void stageShouldOverridePipelineEngine() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ETL)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ESM2PSM)
                        .enabled(true)
                        .engine(TransformationEngine.ZETA) // Override
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getStages().get(0).getEffectiveEngine())
                .isEqualTo(TransformationEngine.ZETA);
        }
    }

    @Nested
    @DisplayName("Generator defaults")
    class GeneratorDefaults {

        @Test
        @DisplayName("Generator should have default targetDirectory when not specified")
        void generatorShouldHaveDefaultTargetDirectory() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(
                    GeneratorConfig.builder()
                        .engine("esm")
                        .template("test-template")
                        // No targetDirectory
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo("target/generated-sources");
        }

        @Test
        @DisplayName("Generator should keep custom targetDirectory when specified")
        void generatorShouldKeepCustomTargetDirectory() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(
                    GeneratorConfig.builder()
                        .engine("esm")
                        .template("test-template")
                        .targetDirectory("custom/output")
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo("custom/output");
        }

        @Test
        @DisplayName("Generator should have default discriminator when not specified")
        void generatorShouldHaveDefaultDiscriminator() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .generators(List.of(
                    GeneratorConfig.builder()
                        .engine("esm")
                        .template("test-template")
                        // No discriminator
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            // Default discriminator should be null (match all) or a default expression
            assertThat(config.getGenerators().get(0).getDiscriminator()).isNull();
        }
    }

    @Nested
    @DisplayName("Multiple stage inheritance")
    class MultipleStageInheritance {

        @Test
        @DisplayName("All stages should inherit pipeline settings")
        void allStagesShouldInheritPipelineSettings() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .parallel(false)
                .stages(List.of(
                    StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
                    StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).build(),
                    StageConfig.builder().stage(PipelineStage.ASM2RDBMS).enabled(true)
                        .dialects(List.of(DialectConfig.builder().name("postgres").enabled(true).build()))
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getStages()).allMatch(stage -> !stage.isParallel());
            assertThat(config.getStages()).allMatch(stage ->
                stage.getEffectiveEngine() == TransformationEngine.ZETA);
        }

        @Test
        @DisplayName("Each stage can independently override settings")
        void eachStageCanIndependentlyOverride() {
            // Given
            PipelineConfig config = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .parallel(true)
                .stages(List.of(
                    StageConfig.builder()
                        .stage(PipelineStage.ESM2PSM)
                        .enabled(true)
                        .parallel(false) // Override
                        .build(),
                    StageConfig.builder()
                        .stage(PipelineStage.PSM2ASM)
                        .enabled(true)
                        .engine(TransformationEngine.ETL) // Override engine
                        .build(),
                    StageConfig.builder()
                        .stage(PipelineStage.ASM2RDBMS)
                        .enabled(true)
                        .dialects(List.of(DialectConfig.builder().name("postgres").enabled(true).build()))
                        .build()
                ))
                .build();

            // When
            config.resolveInheritance();

            // Then
            assertThat(config.getStages().get(0).isParallel()).isFalse(); // Overridden
            assertThat(config.getStages().get(0).getEffectiveEngine()).isEqualTo(TransformationEngine.ZETA); // Inherited

            assertThat(config.getStages().get(1).isParallel()).isTrue(); // Inherited
            assertThat(config.getStages().get(1).getEffectiveEngine()).isEqualTo(TransformationEngine.ETL); // Overridden

            assertThat(config.getStages().get(2).isParallel()).isTrue(); // Inherited
            assertThat(config.getStages().get(2).getEffectiveEngine()).isEqualTo(TransformationEngine.ZETA); // Inherited
        }
    }
}
