package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GeneratorConfig Tests")
class GeneratorConfigTest {

    @Test
    @DisplayName("Should create GeneratorConfig with builder")
    void shouldCreateWithBuilder() {
        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("esm")
            .template("judo-esm-fullstack-project-template")
            .discriminator("actorType.name == 'RestActorType'")
            .targetDirectory("${project.basedir}/generated")
            .build();

        // Then
        assertThat(config.getEngine()).isEqualTo("esm");
        assertThat(config.getTemplate()).isEqualTo("judo-esm-fullstack-project-template");
        assertThat(config.getDiscriminator()).isEqualTo("actorType.name == 'RestActorType'");
        assertThat(config.getTargetDirectory()).isEqualTo("${project.basedir}/generated");
    }

    @Test
    @DisplayName("Should create with discriminator")
    void shouldCreateWithDiscriminator() {
        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("psm")
            .template("judo-psm-generator-sdk-core")
            .discriminator("actorType.name.startsWith('Rest')")
            .build();

        // Then
        assertThat(config.getDiscriminator()).isEqualTo("actorType.name.startsWith('Rest')");
    }

    @Test
    @DisplayName("Should create without discriminator")
    void shouldCreateWithoutDiscriminator() {
        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("jsl")
            .template("judo-jsl-fullstack-karaf-project-template")
            .build();

        // Then
        assertThat(config.getDiscriminator()).isNull();
    }

    @Test
    @DisplayName("Should create with target directory")
    void shouldCreateWithTargetDirectory() {
        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("ui")
            .template("judo-ui-react-template")
            .targetDirectory("${project.basedir}/generated-ui")
            .build();

        // Then
        assertThat(config.getTargetDirectory()).isEqualTo("${project.basedir}/generated-ui");
    }

    @Test
    @DisplayName("Should create with additional config")
    void shouldCreateWithAdditionalConfig() {
        // Given
        Map<String, Object> additionalConfig = Map.of(
            "packageName", "com.example.generated",
            "generateTests", true
        );

        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("psm")
            .template("judo-psm-generator-sdk-core")
            .config(additionalConfig)
            .build();

        // Then
        assertThat(config.getConfig()).isNotNull();
        assertThat(config.getConfig()).hasSize(2);
        assertThat(config.getConfig().get("packageName")).isEqualTo("com.example.generated");
        assertThat(config.getConfig().get("generateTests")).isEqualTo(true);
    }

    @Test
    @DisplayName("Should create with empty additional config")
    void shouldCreateWithEmptyAdditionalConfig() {
        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("esm")
            .template("judo-esm-fullstack-project-template")
            .build();

        // Then
        assertThat(config.getConfig()).isNotNull();
        assertThat(config.getConfig()).isEmpty();
    }

    @Test
    @DisplayName("Should support common generator engines")
    void shouldSupportCommonEngines() {
        // When/Then
        assertThat(GeneratorConfig.builder().engine("esm").build().getEngine()).isEqualTo("esm");
        assertThat(GeneratorConfig.builder().engine("psm").build().getEngine()).isEqualTo("psm");
        assertThat(GeneratorConfig.builder().engine("jsl").build().getEngine()).isEqualTo("jsl");
        assertThat(GeneratorConfig.builder().engine("ui").build().getEngine()).isEqualTo("ui");
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        GeneratorConfig config1 = GeneratorConfig.builder()
            .engine("esm")
            .template("judo-esm-fullstack-project-template")
            .discriminator("actorType.name == 'RestActorType'")
            .targetDirectory("${project.basedir}/generated")
            .build();
        GeneratorConfig config2 = GeneratorConfig.builder()
            .engine("esm")
            .template("judo-esm-fullstack-project-template")
            .discriminator("actorType.name == 'RestActorType'")
            .targetDirectory("${project.basedir}/generated")
            .build();

        // When/Then
        assertThat(config1).isEqualTo(config2);
        assertThat(config1.hashCode()).isEqualTo(config2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when engines differ")
    void shouldNotBeEqualWhenEnginesDiffer() {
        // Given
        GeneratorConfig config1 = GeneratorConfig.builder()
            .engine("esm")
            .template("template")
            .build();
        GeneratorConfig config2 = GeneratorConfig.builder()
            .engine("psm")
            .template("template")
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("Should not be equal when templates differ")
    void shouldNotBeEqualWhenTemplatesDiffer() {
        // Given
        GeneratorConfig config1 = GeneratorConfig.builder()
            .engine("esm")
            .template("template1")
            .build();
        GeneratorConfig config2 = GeneratorConfig.builder()
            .engine("esm")
            .template("template2")
            .build();

        // When/Then
        assertThat(config1).isNotEqualTo(config2);
    }

    @Test
    @DisplayName("toString should contain engine and template")
    void toStringShouldContainEngineAndTemplate() {
        // When
        GeneratorConfig config = GeneratorConfig.builder()
            .engine("esm")
            .template("judo-esm-fullstack-project-template")
            .build();

        // Then
        String str = config.toString();
        assertThat(str).contains("esm");
        assertThat(str).contains("judo-esm-fullstack-project-template");
    }
}
