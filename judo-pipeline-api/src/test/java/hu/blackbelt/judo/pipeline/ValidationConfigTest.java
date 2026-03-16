package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ValidationConfig Tests")
class ValidationConfigTest {

    @Test
    @DisplayName("Should create ValidationConfig with builder")
    void shouldCreateWithBuilder() {
        // When
        ValidationConfig config = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();

        // Then
        assertThat(config.getFramework()).isEqualTo("zeta");
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create enabled Zeta validation config")
    void shouldCreateEnabledZetaConfig() {
        // When
        ValidationConfig config = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();

        // Then
        assertThat(config.getFramework()).isEqualTo("zeta");
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create enabled EVL validation config")
    void shouldCreateEnabledEvlConfig() {
        // When
        ValidationConfig config = ValidationConfig.builder()
            .framework("evl")
            .enabled(true)
            .build();

        // Then
        assertThat(config.getFramework()).isEqualTo("evl");
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create disabled validation config")
    void shouldCreateDisabledConfig() {
        // When
        ValidationConfig config = ValidationConfig.builder()
            .framework("zeta")
            .enabled(false)
            .build();

        // Then
        assertThat(config.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should create with default enabled=true")
    void shouldCreateWithDefaultEnabled() {
        // When
        ValidationConfig config = ValidationConfig.builder()
            .framework("zeta")
            .build();

        // Then
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        ValidationConfig config1 = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();
        ValidationConfig config2 = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when frameworks differ")
    void shouldNotBeEqualWhenFrameworksDiffer() {
        // Given
        ValidationConfig config1 = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();
        ValidationConfig config2 = ValidationConfig.builder()
            .framework("evl")
            .enabled(true)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when enabled status differs")
    void shouldNotBeEqualWhenEnabledDiffers() {
        // Given
        ValidationConfig config1 = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();
        ValidationConfig config2 = ValidationConfig.builder()
            .framework("zeta")
            .enabled(false)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("toString should contain framework and enabled status")
    void toStringShouldContainFrameworkAndEnabled() {
        // When
        ValidationConfig config = ValidationConfig.builder()
            .framework("zeta")
            .enabled(true)
            .build();

        // Then
        String str = config.toString();
        assertThat(str).contains("zeta");
        assertThat(str).contains("true");
    }
}
