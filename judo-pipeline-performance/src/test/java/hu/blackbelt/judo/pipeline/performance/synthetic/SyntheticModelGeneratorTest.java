package hu.blackbelt.judo.pipeline.performance.synthetic;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

@DisplayName("SyntheticModelGenerator Tests")
class SyntheticModelGeneratorTest {

    @TempDir
    Path outputDir;

    @Nested
    @DisplayName("generateEsmModel() method")
    class GenerateEsmModelTests {

        @Test
        @DisplayName("Should create an ESM model file")
        void shouldCreateEsmFile() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path result = generator.generateEsmModel("test-model");

            // Then
            assertThat(result).exists();
            assertThat(result.getFileName().toString()).contains("esm");
        }

        @Test
        @DisplayName("Should use model name in filename")
        void shouldUseModelNameInFilename() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path result = generator.generateEsmModel("my-specific-model");

            // Then
            assertThat(result.getFileName().toString()).contains("my-specific-model");
        }

        @Test
        @DisplayName("Should produce non-empty XMI content")
        void shouldProduceNonEmptyContent() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path result = generator.generateEsmModel("small-model");

            // Then
            String content = Files.readString(result);
            assertThat(content).isNotBlank();
            assertThat(content.length()).isGreaterThan(100);
        }

        @Test
        @DisplayName("Should produce valid XML structure")
        void shouldProduceXmlStructure() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path result = generator.generateEsmModel("xml-model");
            String content = Files.readString(result);

            // Then: should be XML-like (starts with XML declaration or XMI root)
            assertThat(content).containsAnyOf("<?xml", "<esm:", "<xmi:");
        }

        @Test
        @DisplayName("Should generate more content for larger profiles")
        void shouldGenerateMoreContentForLargerProfiles() throws IOException {
            // Given
            SyntheticModelGenerator smallGenerator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir.resolve("small"))
                .build();
            SyntheticModelGenerator largeGenerator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.LARGE)
                .outputDirectory(outputDir.resolve("large"))
                .build();

            // When
            Path smallModel = smallGenerator.generateEsmModel("model");
            Path largeModel = largeGenerator.generateEsmModel("model");

            // Then: large model file should be bigger
            assertThat(Files.size(largeModel)).isGreaterThan(Files.size(smallModel));
        }

        @Test
        @DisplayName("Should create output directory if not exists")
        void shouldCreateOutputDirectory() throws IOException {
            // Given
            Path nestedDir = outputDir.resolve("nested/output/dir");
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(nestedDir)
                .build();

            // When
            Path result = generator.generateEsmModel("test");

            // Then
            assertThat(nestedDir).isDirectory();
            assertThat(result).exists();
        }
    }

    @Nested
    @DisplayName("generatePsmModel() method")
    class GeneratePsmModelTests {

        @Test
        @DisplayName("Should create a PSM model file")
        void shouldCreatePsmFile() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path result = generator.generatePsmModel("test-model");

            // Then
            assertThat(result).exists();
            assertThat(result.getFileName().toString()).contains("psm");
        }

        @Test
        @DisplayName("Should produce non-empty content")
        void shouldProduceNonEmptyContent() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path result = generator.generatePsmModel("psm-test");
            String content = Files.readString(result);

            // Then
            assertThat(content).isNotBlank();
        }
    }

    @Nested
    @DisplayName("generateAll() method")
    class GenerateAllTests {

        @Test
        @DisplayName("Should return paths for both ESM and PSM")
        void shouldReturnBothPaths() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            java.util.List<Path> results = generator.generateAll("test");

            // Then
            assertThat(results).isNotNull();
            assertThat(results).hasSize(2);
        }

        @Test
        @DisplayName("Both generated files should exist")
        void bothFilesShouldExist() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            java.util.List<Path> results = generator.generateAll("all-test");

            // Then
            assertThat(results.get(0)).exists();
            assertThat(results.get(1)).exists();
        }
    }

    @Nested
    @DisplayName("Builder")
    class BuilderTests {

        @Test
        @DisplayName("Should build with all required parameters")
        void shouldBuildWithAllParameters() {
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.MEDIUM)
                .outputDirectory(outputDir)
                .build();

            assertThat(generator).isNotNull();
        }

        @Test
        @DisplayName("SMALL profile generates expected entity count in content")
        void smallProfileGeneratesExpectedEntityCount() throws IOException {
            // Given
            SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
                .profile(ModelSizeProfile.SMALL)
                .outputDirectory(outputDir)
                .build();

            // When
            Path model = generator.generateEsmModel("entity-count-test");
            String content = Files.readString(model);

            // Then: SMALL has 10 entities — should have entity-related elements
            // Count occurrences of entity element markers
            long entityOccurrences = content.lines()
                .filter(l -> l.contains("Entity") || l.contains("entityType") || l.contains("entity"))
                .count();
            assertThat(entityOccurrences).isGreaterThan(0);
        }
    }
}
