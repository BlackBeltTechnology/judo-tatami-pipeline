package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("StageConfig Tests")
class StageConfigTest {

    @Test
    @DisplayName("Should create StageConfig with builder")
    void shouldCreateWithBuilder() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .enabled(true)
            .engine(TransformationEngine.ZETA)
            .build();

        // Then
        assertThat(config.getStage()).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(config.isEnabled()).isTrue();
        assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA);
    }

    @Test
    @DisplayName("Should create enabled stage config")
    void shouldCreateEnabledStageConfig() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.PSM2ASM)
            .enabled(true)
            .engine(TransformationEngine.ETL)
            .build();

        // Then
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create disabled stage config")
    void shouldCreateDisabledStageConfig() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ASM2RDBMS)
            .enabled(false)
            .engine(TransformationEngine.ZETA)
            .build();

        // Then
        assertThat(config.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should create with ZETA engine")
    void shouldCreateWithZetaEngine() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .build();

        // Then
        assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA);
    }

    @Test
    @DisplayName("Should create with ETL engine")
    void shouldCreateWithEtlEngine() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.PSM2ASM)
            .engine(TransformationEngine.ETL)
            .build();

        // Then
        assertThat(config.getEngine()).isEqualTo(TransformationEngine.ETL);
    }

    @Test
    @DisplayName("Should create with null engine (inherits from pipeline)")
    void shouldCreateWithNullEngine() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .build();

        // Then
        assertThat(config.getEngine()).isNull();
    }

    @Test
    @DisplayName("Should create with dialects for ASM2RDBMS stage")
    void shouldCreateWithDialects() {
        // Given
        List<DialectConfig> dialects = List.of(
            DialectConfig.builder().name("postgres").enabled(true).build(),
            DialectConfig.builder().name("mysql").enabled(false).build(),
            DialectConfig.builder().name("oracle").enabled(true).build()
        );

        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ASM2RDBMS)
            .dialects(dialects)
            .build();

        // Then
        assertThat(config.getDialects()).isNotNull();
        assertThat(config.getDialects()).hasSize(3);
        assertThat(config.getDialects().get(0).getName()).isEqualTo("postgres");
        assertThat(config.getDialects().get(1).getName()).isEqualTo("mysql");
        assertThat(config.getDialects().get(2).getName()).isEqualTo("oracle");
    }

    @Test
    @DisplayName("Should create with empty dialects")
    void shouldCreateWithEmptyDialects() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .build();

        // Then
        assertThat(config.getDialects()).isNotNull();
        assertThat(config.getDialects()).isEmpty();
    }

    @Test
    @DisplayName("Should support all pipeline stages")
    void shouldSupportAllPipelineStages() {
        // When/Then
        assertThat(StageConfig.builder().stage(PipelineStage.ESM2PSM).build().getStage())
            .isEqualTo(PipelineStage.ESM2PSM);
        assertThat(StageConfig.builder().stage(PipelineStage.PSM2ASM).build().getStage())
            .isEqualTo(PipelineStage.PSM2ASM);
        assertThat(StageConfig.builder().stage(PipelineStage.ASM2RDBMS).build().getStage())
            .isEqualTo(PipelineStage.ASM2RDBMS);
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        StageConfig config1 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .enabled(true)
            .engine(TransformationEngine.ZETA)
            .build();
        StageConfig config2 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .enabled(true)
            .engine(TransformationEngine.ZETA)
            .build();

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when stages differ")
    void shouldNotBeEqualWhenStagesDiffer() {
        // Given
        StageConfig config1 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .build();
        StageConfig config2 = StageConfig.builder()
            .stage(PipelineStage.PSM2ASM)
            .engine(TransformationEngine.ZETA)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when engines differ")
    void shouldNotBeEqualWhenEnginesDiffer() {
        // Given
        StageConfig config1 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ZETA)
            .build();
        StageConfig config2 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .engine(TransformationEngine.ETL)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when enabled status differs")
    void shouldNotBeEqualWhenEnabledDiffers() {
        // Given
        StageConfig config1 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .enabled(true)
            .build();
        StageConfig config2 = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .enabled(false)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("toString should contain stage and enabled status")
    void toStringShouldContainStageAndEnabled() {
        // When
        StageConfig config = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM)
            .enabled(true)
            .engine(TransformationEngine.ZETA)
            .build();

        // Then
        String str = config.toString();
        assertThat(str).contains("ESM2PSM");
        assertThat(str).contains("true");
        assertThat(str).contains("ZETA");
    }
}
