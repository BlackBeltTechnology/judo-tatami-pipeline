package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GeneratorResult Tests")
class GeneratorResultTest {

    @Test
    @DisplayName("Should create GeneratorResult with builder")
    void shouldCreateWithBuilder() {
        // Given
        List<GeneratedFile> files = List.of(
            GeneratedFile.builder()
                .path("generated/Model.java")
                .content("// model code")
                .build()
        );

        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("ESM generator")
            .discriminator("actorType.name == 'RestActorType'")
            .generatedFiles(files)
            .executionTimeMs(1000)
            .build();

        // Then
        assertThat(result.getGeneratorName()).isEqualTo("ESM generator");
        assertThat(result.getDiscriminator()).isEqualTo("actorType.name == 'RestActorType'");
        assertThat(result.getGeneratedFiles()).hasSize(1);
        assertThat(result.getExecutionTimeMs()).isEqualTo(1000);
    }

    @Test
    @DisplayName("Should create with generator name")
    void shouldCreateWithGeneratorName() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("PSM SDK generator")
            .build();

        // Then
        assertThat(result.getGeneratorName()).isEqualTo("PSM SDK generator");
    }

    @Test
    @DisplayName("Should create with discriminator")
    void shouldCreateWithDiscriminator() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("ESM generator")
            .discriminator("actorType.name.startsWith('Rest')")
            .build();

        // Then
        assertThat(result.getDiscriminator()).isEqualTo("actorType.name.startsWith('Rest')");
    }

    @Test
    @DisplayName("Should create without discriminator")
    void shouldCreateWithoutDiscriminator() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("JSL generator")
            .build();

        // Then
        assertThat(result.getDiscriminator()).isNull();
    }

    @Test
    @DisplayName("Should create with generated files")
    void shouldCreateWithGeneratedFiles() {
        // Given
        List<GeneratedFile> files = List.of(
            GeneratedFile.builder().path("file1.java").content("code1").build(),
            GeneratedFile.builder().path("file2.java").content("code2").build(),
            GeneratedFile.builder().path("file3.java").content("code3").build()
        );

        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("ESM generator")
            .generatedFiles(files)
            .build();

        // Then
        assertThat(result.getGeneratedFiles()).hasSize(3);
        assertThat(result.getGeneratedFiles().get(0).getPath()).isEqualTo("file1.java");
        assertThat(result.getGeneratedFiles().get(1).getPath()).isEqualTo("file2.java");
        assertThat(result.getGeneratedFiles().get(2).getPath()).isEqualTo("file3.java");
    }

    @Test
    @DisplayName("Should create with empty generated files")
    void shouldCreateWithEmptyGeneratedFiles() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("UI generator")
            .generatedFiles(List.of())
            .build();

        // Then
        assertThat(result.getGeneratedFiles()).isEmpty();
    }

    @Test
    @DisplayName("Should create with execution time")
    void shouldCreateWithExecutionTime() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("PSM generator")
            .executionTimeMs(5432)
            .build();

        // Then
        assertThat(result.getExecutionTimeMs()).isEqualTo(5432);
    }

    @Test
    @DisplayName("Should create with error")
    void shouldCreateWithError() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("ESM generator")
            .error("Template not found: unknown-template")
            .build();

        // Then
        assertThat(result.getError()).isEqualTo("Template not found: unknown-template");
    }

    @Test
    @DisplayName("Should create without error (success)")
    void shouldCreateWithoutError() {
        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("ESM generator")
            .executionTimeMs(1000)
            .build();

        // Then
        assertThat(result.getError()).isNull();
    }

    @Test
    @DisplayName("Should check if successful")
    void shouldCheckIfSuccessful() {
        // Given
        GeneratorResult successResult = GeneratorResult.builder()
            .generatorName("ESM generator")
            .executionTimeMs(1000)
            .build();
        GeneratorResult errorResult = GeneratorResult.builder()
            .generatorName("ESM generator")
            .error("Template error")
            .build();

        // When/Then
        assertThat(successResult.getError()).isNull();
        assertThat(errorResult.getError()).isNotNull();
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        GeneratorResult result1 = GeneratorResult.builder()
            .generatorName("ESM generator")
            .discriminator("actorType.name == 'RestActorType'")
            .executionTimeMs(1000)
            .build();
        GeneratorResult result2 = GeneratorResult.builder()
            .generatorName("ESM generator")
            .discriminator("actorType.name == 'RestActorType'")
            .executionTimeMs(1000)
            .build();

        // When/Then
        assertThat(result1).isEqualTo(result2);
        assertThat(result1.hashCode()).isEqualTo(result2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when generator names differ")
    void shouldNotBeEqualWhenNamesDiffer() {
        // Given
        GeneratorResult result1 = GeneratorResult.builder()
            .generatorName("Generator1")
            .build();
        GeneratorResult result2 = GeneratorResult.builder()
            .generatorName("Generator2")
            .build();

        // When/Then
        assertThat(result1).isNotEqualTo(result2);
    }

    @Test
    @DisplayName("toString should contain generator name and file count")
    void toStringShouldContainNameAndFileCount() {
        // Given
        List<GeneratedFile> files = List.of(
            GeneratedFile.builder().path("file1.java").content("code").build(),
            GeneratedFile.builder().path("file2.java").content("code").build()
        );

        // When
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("ESM generator")
            .generatedFiles(files)
            .executionTimeMs(1000)
            .build();

        // Then
        String str = result.toString();
        assertThat(str).contains("ESM generator");
        assertThat(str).contains("2"); // file count
    }

    @Test
    @DisplayName("Should accept the SKIPPED status")
    void shouldAcceptSkippedStatus() {
        GeneratorResult result = GeneratorResult.builder()
            .generatorName("psm-sdk")
            .status(GeneratorStatus.SKIPPED)
            .build();

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.SKIPPED);
        assertThat(result.getGeneratorName()).isEqualTo("psm-sdk");
        assertThat(GeneratorStatus.valueOf("SKIPPED")).isEqualTo(GeneratorStatus.SKIPPED);
    }
}
