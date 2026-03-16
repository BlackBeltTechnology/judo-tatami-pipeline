package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GeneratedFile Tests")
class GeneratedFileTest {

    @Test
    @DisplayName("Should create GeneratedFile with builder")
    void shouldCreateWithBuilder() {
        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("src/main/java/com/example/Generated.java")
            .content("public class Generated {}")
            .build();

        // Then
        assertThat(file.getPath()).isEqualTo("src/main/java/com/example/Generated.java");
        assertThat(file.getContent()).isEqualTo("public class Generated {}");
    }

    @Test
    @DisplayName("Should create with relative path")
    void shouldCreateWithRelativePath() {
        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("generated/Model.java")
            .content("// model code")
            .build();

        // Then
        assertThat(file.getPath()).isEqualTo("generated/Model.java");
    }

    @Test
    @DisplayName("Should create with absolute path")
    void shouldCreateWithAbsolutePath() {
        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("/home/user/project/generated/Model.java")
            .content("// model code")
            .build();

        // Then
        assertThat(file.getPath()).isEqualTo("/home/user/project/generated/Model.java");
    }

    @Test
    @DisplayName("Should create with file content")
    void shouldCreateWithFileContent() {
        // Given
        String content = """
            package com.example;

            public class GeneratedModel {
                private String name;
            }
            """;

        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("GeneratedModel.java")
            .content(content)
            .build();

        // Then
        assertThat(file.getContent()).isEqualTo(content);
        assertThat(file.getContent()).contains("public class GeneratedModel");
    }

    @Test
    @DisplayName("Should create with empty content")
    void shouldCreateWithEmptyContent() {
        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("empty.txt")
            .content("")
            .build();

        // Then
        assertThat(file.getContent()).isEmpty();
    }

    @Test
    @DisplayName("Should create with multi-line content")
    void shouldCreateWithMultiLineContent() {
        // Given
        String content = "line1\nline2\nline3";

        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("multi-line.txt")
            .content(content)
            .build();

        // Then
        assertThat(file.getContent()).isEqualTo(content);
        assertThat(file.getContent().split("\n")).hasSize(3);
    }

    @Test
    @DisplayName("Should get file name from path")
    void shouldGetFileNameFromPath() {
        // Given
        GeneratedFile file = GeneratedFile.builder()
            .path("src/main/java/com/example/GeneratedModel.java")
            .content("// content")
            .build();

        // When
        String fileName = Paths.get(file.getPath()).getFileName().toString();

        // Then
        assertThat(fileName).isEqualTo("GeneratedModel.java");
    }

    @Test
    @DisplayName("Should be equal when all properties match")
    void shouldBeEqualWhenPropertiesMatch() {
        // Given
        GeneratedFile file1 = GeneratedFile.builder()
            .path("generated/File.java")
            .content("// content")
            .build();
        GeneratedFile file2 = GeneratedFile.builder()
            .path("generated/File.java")
            .content("// content")
            .build();

        // When/Then
        assertThat(file1).isEqualTo(file2);
        assertThat(file1.hashCode()).isEqualTo(file2.hashCode());
    }

    @Test
    @DisplayName("Should not be equal when paths differ")
    void shouldNotBeEqualWhenPathsDiffer() {
        // Given
        GeneratedFile file1 = GeneratedFile.builder()
            .path("file1.java")
            .content("// content")
            .build();
        GeneratedFile file2 = GeneratedFile.builder()
            .path("file2.java")
            .content("// content")
            .build();

        // When/Then
        assertThat(file1).isNotEqualTo(file2);
    }

    @Test
    @DisplayName("Should not be equal when content differs")
    void shouldNotBeEqualWhenContentDiffers() {
        // Given
        GeneratedFile file1 = GeneratedFile.builder()
            .path("file.java")
            .content("content1")
            .build();
        GeneratedFile file2 = GeneratedFile.builder()
            .path("file.java")
            .content("content2")
            .build();

        // When/Then
        assertThat(file1).isNotEqualTo(file2);
    }

    @Test
    @DisplayName("toString should contain path and content length")
    void toStringShouldContainPathAndContentLength() {
        // When
        GeneratedFile file = GeneratedFile.builder()
            .path("generated/Model.java")
            .content("// model content")
            .build();

        // Then
        String str = file.toString();
        assertThat(str).contains("generated/Model.java");
        assertThat(str).contains("16"); // content length
    }
}
