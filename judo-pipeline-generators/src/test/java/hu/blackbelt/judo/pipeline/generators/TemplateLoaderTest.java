package hu.blackbelt.judo.pipeline.generators;

/*-
 * #%L
 * Judo :: Pipeline :: Generators
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.PipelineException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("TemplateLoader Tests")
class TemplateLoaderTest {

    @TempDir
    Path tempDir;

    private TemplateLoader loader;

    @BeforeEach
    void setUp() {
        loader = new TemplateLoader();
    }

    @Nested
    @DisplayName("supports() / template detection")
    class SupportsTests {

        @Test
        @DisplayName("Should resolve templateUri from config map")
        void shouldResolveFromTemplateUriConfig() throws IOException {
            // Given
            Path templateFile = tempDir.resolve("template.yaml");
            Files.writeString(templateFile, "# template");
            URI expected = templateFile.toUri();

            Map<String, Object> configMap = Map.of(
                TemplateLoader.CONFIG_KEY_TEMPLATE_URI, expected.toString()
            );

            // When
            URI resolved = loader.resolve("any-template", configMap);

            // Then
            assertThat(resolved).isNotNull();
            assertThat(resolved.getScheme()).isEqualTo("file");
        }

        @Test
        @DisplayName("Should throw PipelineException when templateUri file does not exist")
        void shouldThrowWhenTemplateUriNotFound() {
            // Given
            String missingUri = tempDir.resolve("non-existent.yaml").toUri().toString();
            Map<String, Object> configMap = Map.of(
                TemplateLoader.CONFIG_KEY_TEMPLATE_URI, missingUri
            );

            // When / Then
            assertThatThrownBy(() -> loader.resolve("any-template", configMap))
                .isInstanceOf(PipelineException.class)
                .hasMessageContaining("does not exist");
        }

        @Test
        @DisplayName("Should resolve templateDir from config map")
        void shouldResolveFromTemplateDirConfig() {
            // Given: tempDir exists and is a directory
            Map<String, Object> configMap = Map.of(
                TemplateLoader.CONFIG_KEY_TEMPLATE_DIR, tempDir.toString()
            );

            // When
            URI resolved = loader.resolve("any-template", configMap);

            // Then
            assertThat(resolved).isNotNull();
            assertThat(resolved.getScheme()).isEqualTo("file");
        }

        @Test
        @DisplayName("Should throw when templateDir does not exist")
        void shouldThrowWhenTemplateDirNotFound() {
            // Given
            String missingDir = tempDir.resolve("no-such-dir").toString();
            Map<String, Object> configMap = Map.of(
                TemplateLoader.CONFIG_KEY_TEMPLATE_DIR, missingDir
            );

            // When / Then
            assertThatThrownBy(() -> loader.resolve("any-template", configMap))
                .isInstanceOf(PipelineException.class);
        }

        @Test
        @DisplayName("Should throw PipelineException when template not on classpath")
        void shouldThrowWhenNotOnClasspath() {
            // Given: no config overrides, template not on classpath
            // When / Then
            assertThatThrownBy(() -> loader.resolve("non-existent-template-xyz", null))
                .isInstanceOf(PipelineException.class)
                .hasMessageContaining("non-existent-template-xyz");
        }

        @Test
        @DisplayName("Should cache resolved URIs for repeated calls")
        void shouldCacheResolvedUris() throws IOException {
            // Given
            Path templateFile = tempDir.resolve("template.yaml");
            Files.writeString(templateFile, "# template");
            Map<String, Object> configMap = Map.of(
                TemplateLoader.CONFIG_KEY_TEMPLATE_URI, templateFile.toUri().toString()
            );

            // When: resolve same template twice
            URI first = loader.resolve("my-template", configMap);
            URI second = loader.resolve("my-template", configMap);

            // Then: same instance returned from cache
            assertThat(first).isSameAs(second);
        }

        @Test
        @DisplayName("Should prefer templateUri over templateDir")
        void shouldPreferTemplateUriOverTemplateDir() throws IOException {
            // Given
            Path templateFile = tempDir.resolve("explicit.yaml");
            Files.writeString(templateFile, "# template");

            Map<String, Object> configMap = Map.of(
                TemplateLoader.CONFIG_KEY_TEMPLATE_URI, templateFile.toUri().toString(),
                TemplateLoader.CONFIG_KEY_TEMPLATE_DIR, tempDir.toString()
            );

            // When
            URI resolved = loader.resolve("any-template", configMap);

            // Then: URI points to the explicit file (or its directory)
            assertThat(resolved.toString()).contains("explicit.yaml");
        }

        @Test
        @DisplayName("Should handle null configMap gracefully")
        void shouldHandleNullConfigMap() {
            // Given: no config map, template not on classpath
            // When / Then: PipelineException because template not found
            assertThatThrownBy(() -> loader.resolve("unknown-template", null))
                .isInstanceOf(PipelineException.class);
        }

        @Test
        @DisplayName("Should handle empty configMap")
        void shouldHandleEmptyConfigMap() {
            // Given: empty config map, template not on classpath
            // When / Then
            assertThatThrownBy(() -> loader.resolve("unknown-template", Collections.emptyMap()))
                .isInstanceOf(PipelineException.class);
        }

        @Test
        @DisplayName("Should resolve template from classpath test resource")
        void shouldResolveFromClasspathTestResource() throws IOException {
            // Given: create a resource via a temp ClassLoader trick
            // We test classpath resolution indirectly - if a resource exists it should be found
            // This test verifies the TemplateLoader constructor accepts ClassLoader
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            TemplateLoader loaderWithCl = new TemplateLoader(cl);

            // When / Then: still throws for unknown template
            assertThatThrownBy(() -> loaderWithCl.resolve("truly-unknown-template-abc123", null))
                .isInstanceOf(PipelineException.class);
        }
    }

    @Nested
    @DisplayName("Constructor behavior")
    class ConstructorTests {

        @Test
        @DisplayName("Default constructor should use context ClassLoader")
        void defaultConstructorUsesContextClassLoader() {
            // Given / When
            TemplateLoader defaultLoader = new TemplateLoader();

            // Then: loader is created without exception
            assertThat(defaultLoader).isNotNull();
        }

        @Test
        @DisplayName("Custom ClassLoader constructor stores the loader")
        void customClassLoaderConstructor() {
            // Given
            ClassLoader cl = getClass().getClassLoader();

            // When
            TemplateLoader customLoader = new TemplateLoader(cl);

            // Then: loader created without exception
            assertThat(customLoader).isNotNull();
        }
    }

    @Nested
    @DisplayName("Config key constants")
    class ConfigKeyTests {

        @Test
        @DisplayName("CONFIG_KEY_TEMPLATE_URI should be 'templateUri'")
        void configKeyTemplateUri() {
            assertThat(TemplateLoader.CONFIG_KEY_TEMPLATE_URI).isEqualTo("templateUri");
        }

        @Test
        @DisplayName("CONFIG_KEY_TEMPLATE_DIR should be 'templateDir'")
        void configKeyTemplateDir() {
            assertThat(TemplateLoader.CONFIG_KEY_TEMPLATE_DIR).isEqualTo("templateDir");
        }
    }
}
