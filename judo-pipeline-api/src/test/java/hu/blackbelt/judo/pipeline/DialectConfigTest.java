package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.*;

@DisplayName("DialectConfig Tests")
class DialectConfigTest {

    @Test
    @DisplayName("Should create DialectConfig with builder")
    void shouldCreateWithBuilder() {
        // When
        DialectConfig config = DialectConfig.builder()
            .name("postgres")
            .enabled(true)
            .build();

        // Then
        assertThat(config.getName()).isEqualTo("postgres");
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create enabled DialectConfig")
    void shouldCreateEnabledDialectConfig() {
        // When
        DialectConfig config = DialectConfig.builder()
            .name("mysql")
            .enabled(true)
            .build();

        // Then
        assertThat(config.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Should create disabled DialectConfig")
    void shouldCreateDisabledDialectConfig() {
        // When
        DialectConfig config = DialectConfig.builder()
            .name("oracle")
            .enabled(false)
            .build();

        // Then
        assertThat(config.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should create DialectConfig with default enabled=true")
    void shouldCreateWithDefaultEnabled() {
        // When
        DialectConfig config = DialectConfig.builder()
            .name("h2")
            .build();

        // Then
        assertThat(config.isEnabled()).isTrue(); // default
    }

    @Test
    @DisplayName("Should support common RDBMS dialect names")
    void shouldSupportCommonDialectNames() {
        // When/Then
        assertThat(DialectConfig.builder().name("postgres").build().getName()).isEqualTo("postgres");
        assertThat(DialectConfig.builder().name("mysql").build().getName()).isEqualTo("mysql");
        assertThat(DialectConfig.builder().name("oracle").build().getName()).isEqualTo("oracle");
        assertThat(DialectConfig.builder().name("mssql").build().getName()).isEqualTo("mssql");
        assertThat(DialectConfig.builder().name("h2").build().getName()).isEqualTo("h2");
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        DialectConfig config1 = DialectConfig.builder()
            .name("postgres")
            .enabled(true)
            .build();
        DialectConfig config2 = DialectConfig.builder()
            .name("postgres")
            .enabled(true)
            .build();

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when names differ")
    void shouldNotBeEqualWhenNamesDiffer() {
        // Given
        DialectConfig config1 = DialectConfig.builder()
            .name("postgres")
            .enabled(true)
            .build();
        DialectConfig config2 = DialectConfig.builder()
            .name("mysql")
            .enabled(true)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when enabled status differs")
    void shouldNotBeEqualWhenEnabledDiffers() {
        // Given
        DialectConfig config1 = DialectConfig.builder()
            .name("postgres")
            .enabled(true)
            .build();
        DialectConfig config2 = DialectConfig.builder()
            .name("postgres")
            .enabled(false)
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("toString should contain name and enabled status")
    void toStringShouldContainNameAndEnabled() {
        // When
        DialectConfig config = DialectConfig.builder()
            .name("postgres")
            .enabled(true)
            .build();

        // Then
        String str = config.toString();
        assertThat(str).contains("postgres");
        assertThat(str).contains("true");
    }
}
