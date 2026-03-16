package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.*;

@DisplayName("MetricsConfig Tests")
class MetricsConfigTest {

    @Test
    @DisplayName("Should create MetricsConfig with builder")
    void shouldCreateWithBuilder() {
        // When
        MetricsConfig config = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();

        // Then
        assertThat(config.isEnabled()).isTrue();
        assertThat(config.getOutput()).isEqualTo("target/metrics.json");
    }

    @Test
    @DisplayName("Should create enabled metrics config")
    void shouldCreateEnabledConfig() {
        // When
        MetricsConfig config = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();

        // Then
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create disabled metrics config")
    void shouldCreateDisabledConfig() {
        // When
        MetricsConfig config = MetricsConfig.builder()
            .enabled(false)
            .build();

        // Then
        assertThat(config.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should create with default output path")
    void shouldCreateWithDefaultOutput() {
        // When
        MetricsConfig config = MetricsConfig.builder()
            .enabled(true)
            .build();

        // Then
        assertThat(config.getOutput()).isEqualTo("target/metrics.json"); // default
    }

    @Test
    @DisplayName("Should create with default enabled=false")
    void shouldCreateWithDefaultEnabled() {
        // When
        MetricsConfig config = MetricsConfig.builder()
            .output("custom/metrics.json")
            .build();

        // Then
        assertThat(config.isEnabled()).isFalse(); // default
    }

    @Test
    @DisplayName("Should support custom output paths")
    void shouldSupportCustomOutputPaths() {
        // When/Then
        MetricsConfig config1 = MetricsConfig.builder()
            .enabled(true)
            .output("metrics/output.json")
            .build();
        assertThat(config1.getOutput()).isEqualTo("metrics/output.json");

        MetricsConfig config2 = MetricsConfig.builder()
            .enabled(true)
            .output("/absolute/path/metrics.json")
            .build();
        assertThat(config2.getOutput()).isEqualTo("/absolute/path/metrics.json");
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        MetricsConfig config1 = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();
        MetricsConfig config2 = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when enabled status differs")
    void shouldNotBeEqualWhenEnabledDiffers() {
        // Given
        MetricsConfig config1 = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();
        MetricsConfig config2 = MetricsConfig.builder()
            .enabled(false)
            .output("target/metrics.json")
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when output paths differ")
    void shouldNotBeEqualWhenOutputDiffers() {
        // Given
        MetricsConfig config1 = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();
        MetricsConfig config2 = MetricsConfig.builder()
            .enabled(true)
            .output("custom/metrics.json")
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("toString should contain enabled and output")
    void toStringShouldContainEnabledAndOutput() {
        // When
        MetricsConfig config = MetricsConfig.builder()
            .enabled(true)
            .output("target/metrics.json")
            .build();

        // Then
        String str = config.toString();
        assertThat(str).contains("true");
        assertThat(str).contains("target/metrics.json");
    }
}
