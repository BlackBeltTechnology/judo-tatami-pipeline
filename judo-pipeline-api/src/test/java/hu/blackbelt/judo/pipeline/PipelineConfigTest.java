package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineConfig Tests")
class PipelineConfigTest {

    @Test
    @DisplayName("Should create PipelineConfig with builder")
    void shouldCreateWithBuilder() {
        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(true)
            .build();

        // Then
        assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA);
        assertThat(config.isParallel()).isTrue();
    }

    @Test
    @DisplayName("Should create with ZETA engine")
    void shouldCreateWithZetaEngine() {
        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .build();

        // Then
        assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA);
    }

    @Test
    @DisplayName("Should create with ETL engine")
    void shouldCreateWithEtlEngine() {
        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ETL)
            .build();

        // Then
        assertThat(config.getEngine()).isEqualTo(TransformationEngine.ETL);
    }

    @Test
    @DisplayName("Should have parallel enabled by default")
    void shouldHaveParallelEnabledByDefault() {
        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .build();

        // Then
        assertThat(config.isParallel()).isTrue(); // default
    }

    @Test
    @DisplayName("Should create with parallel disabled")
    void shouldCreateWithParallelDisabled() {
        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(false)
            .build();

        // Then
        assertThat(config.isParallel()).isFalse();
    }

    @Test
    @DisplayName("Should create with stages")
    void shouldCreateWithStages() {
        // Given
        List<StageConfig> stages = List.of(
            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).engine(TransformationEngine.ZETA).build(),
            StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).engine(TransformationEngine.ZETA).build(),
            StageConfig.builder().stage(PipelineStage.ASM2RDBMS).enabled(true).engine(TransformationEngine.ZETA).build()
        );

        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .stages(stages)
            .build();

        // Then
        assertThat(config.getStages()).isNotNull();
        assertThat(config.getStages()).hasSize(3);
        assertThat(config.getStages().get(0).getStage()).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(config.getStages().get(1).getStage()).isEqualTo(PipelineStage.PSM2ASM);
        assertThat(config.getStages().get(2).getStage()).isEqualTo(PipelineStage.ASM2RDBMS);
    }

    @Test
    @DisplayName("Should get stage by name")
    void shouldGetStageByName() {
        // Given
        List<StageConfig> stages = List.of(
            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
            StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(false).build()
        );
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .stages(stages)
            .build();

        // When
        StageConfig esm2psm = config.getStage("esm2psm");
        StageConfig psm2asm = config.getStage("psm2asm");

        // Then
        assertThat(esm2psm).isNotNull();
        assertThat(esm2psm.getStage()).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(esm2psm.isEnabled()).isTrue();

        assertThat(psm2asm).isNotNull();
        assertThat(psm2asm.getStage()).isEqualTo(PipelineStage.PSM2ASM);
        assertThat(psm2asm.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should return null for unknown stage name")
    void shouldReturnNullForUnknownStageName() {
        // Given
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .stages(List.of(
                StageConfig.builder().stage(PipelineStage.ESM2PSM).build()
            ))
            .build();

        // When
        StageConfig unknown = config.getStage("unknown");

        // Then
        assertThat(unknown).isNull();
    }

    @Test
    @DisplayName("Should create with generators")
    void shouldCreateWithGenerators() {
        // Given
        List<GeneratorConfig> generators = List.of(
            GeneratorConfig.builder()
                .engine("esm")
                .template("judo-esm-fullstack-project-template")
                .discriminator("actorType.name == 'RestActorType'")
                .build(),
            GeneratorConfig.builder()
                .engine("psm")
                .template("judo-psm-generator-sdk-core")
                .build()
        );

        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .generators(generators)
            .build();

        // Then
        assertThat(config.getGenerators()).isNotNull();
        assertThat(config.getGenerators()).hasSize(2);
        assertThat(config.getGenerators().get(0).getEngine()).isEqualTo("esm");
        assertThat(config.getGenerators().get(1).getEngine()).isEqualTo("psm");
    }

    @Test
    @DisplayName("Should create with validation config")
    void shouldCreateWithValidationConfig() {
        // Given
        ValidationConfig validationConfig = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();

        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .validation(validationConfig)
            .build();

        // Then
        assertThat(config.getValidation()).isNotNull();
        assertThat(config.getValidation().getFramework()).isEqualTo("zeta");
        assertThat(config.getValidation().isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create with metrics config")
    void shouldCreateWithMetricsConfig() {
        // Given
        MetricsConfig metricsConfig = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();

        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .metrics(metricsConfig)
            .build();

        // Then
        assertThat(config.getMetrics()).isNotNull();
        assertThat(config.getMetrics().isEnabled()).isTrue();
        assertThat(config.getMetrics().getOutput()).isEqualTo("target/metrics.json");
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        PipelineConfig config1 = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(true)
            .build();
        PipelineConfig config2 = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(true)
            .build();

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when engines differ")
    void shouldNotBeEqualWhenEnginesDiffer() {
        // Given
        PipelineConfig config1 = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .build();
        PipelineConfig config2 = PipelineConfig.builder()
            .engine(TransformationEngine.ETL)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when parallel setting differs")
    void shouldNotBeEqualWhenParallelDiffers() {
        // Given
        PipelineConfig config1 = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(true)
            .build();
        PipelineConfig config2 = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(false)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("toString should contain engine and parallel status")
    void toStringShouldContainEngineAndParallel() {
        // When
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA)
            .parallel(true)
            .build();

        // Then
        String str = config.toString();
        assertThat(str).contains("ZETA");
        assertThat(str).contains("true");
    }
}
