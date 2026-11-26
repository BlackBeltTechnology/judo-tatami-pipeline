package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("YamlConfigLoader Tests")
class YamlConfigLoaderTest {

    @TempDir
    Path tempDir;

    @Nested
    @DisplayName("Load valid configuration")
    class LoadValidConfig {

        @Test
        @DisplayName("Should load minimal valid configuration")
        void shouldLoadMinimalValidConfig() {
            // Given
            String yaml = """
                engine: ZETA
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config).isNotNull();
            assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA);
        }

        @Test
        @DisplayName("Should load ETL engine configuration")
        void shouldLoadEtlEngineConfig() {
            // Given
            String yaml = "engine: ETL";

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getEngine()).isEqualTo(TransformationEngine.ETL);
        }

        @Test
        @DisplayName("Should load ZETA engine configuration")
        void shouldLoadZetaEngineConfig() {
            // Given
            String yaml = "engine: ZETA";

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA);
        }

        @Test
        @DisplayName("Should load parallel configuration")
        void shouldLoadParallelConfig() {
            // Given
            String yaml = """
                engine: ZETA
                parallel: false
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.isParallel()).isFalse();
        }

        @Test
        @DisplayName("Should load parallel true configuration")
        void shouldLoadParallelTrueConfig() {
            // Given
            String yaml = """
                engine: ZETA
                parallel: true
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.isParallel()).isTrue();
        }
    }

    @Nested
    @DisplayName("Load stage configuration")
    class LoadStageConfig {

        @Test
        @DisplayName("Should load stages configuration")
        void shouldLoadStagesConfig() {
            // Given
            String yaml = """
                engine: ZETA
                stages:
                  esm2psm:
                    enabled: true
                  psm2asm:
                    enabled: false
                  asm2rdbms:
                    enabled: true
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getStages()).hasSize(3);

            StageConfig esm2psm = config.getStage("esm2psm");
            assertThat(esm2psm).isNotNull();
            assertThat(esm2psm.isEnabled()).isTrue();

            StageConfig psm2asm = config.getStage("psm2asm");
            assertThat(psm2asm).isNotNull();
            assertThat(psm2asm.isEnabled()).isFalse();

            StageConfig asm2rdbms = config.getStage("asm2rdbms");
            assertThat(asm2rdbms).isNotNull();
            assertThat(asm2rdbms.isEnabled()).isTrue();
        }

        @Test
        @DisplayName("Should load stage with engine override")
        void shouldLoadStageWithEngineOverride() {
            // Given
            String yaml = """
                engine: ZETA
                stages:
                  esm2psm:
                    enabled: true
                    engine: ETL
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            StageConfig stage = config.getStage("esm2psm");
            assertThat(stage.getEngine()).isEqualTo(TransformationEngine.ETL);
        }

        @Test
        @DisplayName("Should load stage with dialects")
        void shouldLoadStageWithDialects() {
            // Given
            String yaml = """
                engine: ZETA
                stages:
                  asm2rdbms:
                    enabled: true
                    dialects:
                      - name: postgres
                        enabled: true
                      - name: mysql
                        enabled: false
                      - name: oracle
                        enabled: true
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            StageConfig stage = config.getStage("asm2rdbms");
            assertThat(stage.getDialects()).hasSize(3);
            assertThat(stage.getDialects().get(0).getName()).isEqualTo("postgres");
            assertThat(stage.getDialects().get(0).isEnabled()).isTrue();
            assertThat(stage.getDialects().get(1).getName()).isEqualTo("mysql");
            assertThat(stage.getDialects().get(1).isEnabled()).isFalse();
        }
    }

    @Nested
    @DisplayName("Load generator configuration")
    class LoadGeneratorConfig {

        @Test
        @DisplayName("Should load generators configuration")
        void shouldLoadGeneratorsConfig() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: judo-esm-fullstack-project-template
                    discriminator: actorType.name == 'RestActorType'
                    targetDirectory: ${project.basedir}/generated
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getGenerators()).hasSize(1);
            GeneratorConfig gen = config.getGenerators().get(0);
            assertThat(gen.getEngine()).isEqualTo("esm");
            assertThat(gen.getTemplate()).isEqualTo("judo-esm-fullstack-project-template");
            assertThat(gen.getDiscriminator()).isEqualTo("actorType.name == 'RestActorType'");
            assertThat(gen.getTargetDirectory()).isEqualTo("${project.basedir}/generated");
        }

        @Test
        @DisplayName("Should load generator without discriminator")
        void shouldLoadGeneratorWithoutDiscriminator() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: psm
                    template: judo-psm-generator-sdk-core
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            GeneratorConfig gen = config.getGenerators().get(0);
            assertThat(gen.getDiscriminator()).isNull();
        }

        @Test
        @DisplayName("Should load generator with custom config")
        void shouldLoadGeneratorWithCustomConfig() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    config:
                      packageName: com.example
                      generateTests: true
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            GeneratorConfig gen = config.getGenerators().get(0);
            assertThat(gen.getConfig()).isNotNull();
            assertThat(gen.getConfig().get("packageName")).isEqualTo("com.example");
            assertThat(gen.getConfig().get("generateTests")).isEqualTo(true);
        }
    }

    @Nested
    @DisplayName("Load validation and metrics configuration")
    class LoadValidationMetricsConfig {

        @Test
        @DisplayName("Should load validation configuration")
        void shouldLoadValidationConfig() {
            // Given
            String yaml = """
                engine: ZETA
                validation:
                  framework: zeta
                  enabled: true
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getValidation()).isNotNull();
            assertThat(config.getValidation().getFramework()).isEqualTo("zeta");
            assertThat(config.getValidation().isEnabled()).isTrue();
        }

        @Test
        @DisplayName("Should load metrics configuration")
        void shouldLoadMetricsConfig() {
            // Given
            String yaml = """
                engine: ZETA
                metrics:
                  enabled: true
                  output: custom/metrics.json
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getMetrics()).isNotNull();
            assertThat(config.getMetrics().isEnabled()).isTrue();
            assertThat(config.getMetrics().getOutput()).isEqualTo("custom/metrics.json");
        }
    }

    @Nested
    @DisplayName("Error handling")
    class ErrorHandling {

        @Test
        @DisplayName("Should throw ConfigException for invalid YAML syntax")
        void shouldThrowForInvalidYaml() {
            // Given
            String yaml = "engine: ZETA\n  invalid: indentation";

            // When/Then
            assertThatThrownBy(() -> YamlConfigLoader.load(toInputStream(yaml)))
                .isInstanceOf(ConfigException.class);
        }

        @Test
        @DisplayName("Should throw ConfigException for unknown engine")
        void shouldThrowForUnknownEngine() {
            // Given
            String yaml = "engine: UNKNOWN";

            // When/Then
            assertThatThrownBy(() -> YamlConfigLoader.load(toInputStream(yaml)))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("UNKNOWN");
        }

        @Test
        @DisplayName("Should throw ConfigException for invalid stage name")
        void shouldThrowForInvalidStageName() {
            // Given
            String yaml = """
                engine: ZETA
                stages:
                  unknown_stage:
                    enabled: true
                """;

            // When/Then
            assertThatThrownBy(() -> YamlConfigLoader.load(toInputStream(yaml)))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("unknown_stage");
        }
    }

    @Nested
    @DisplayName("Default values")
    class DefaultValues {

        @Test
        @DisplayName("Should use default parallel=true when not specified")
        void shouldUseDefaultParallel() {
            // Given
            String yaml = "engine: ZETA";

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.isParallel()).isTrue(); // default
        }

        @Test
        @DisplayName("Should use default ZETA engine when not specified")
        void shouldUseDefaultEngine() {
            // Given
            String yaml = "parallel: true";

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA); // default
        }

        @Test
        @DisplayName("Should handle empty configuration")
        void shouldHandleEmptyConfig() {
            // Given
            String yaml = "";

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml));

            // Then
            assertThat(config).isNotNull();
            assertThat(config.getEngine()).isEqualTo(TransformationEngine.ZETA); // default
            assertThat(config.isParallel()).isTrue(); // default
        }
    }

    @Nested
    @DisplayName("Load from file")
    class LoadFromFile {

        @Test
        @DisplayName("Should load from file path")
        void shouldLoadFromFilePath() throws IOException {
            // Given
            String yaml = "engine: ETL\nparallel: false";
            Path file = tempDir.resolve("pipeline.yaml");
            Files.writeString(file, yaml);

            // When
            PipelineConfig config = YamlConfigLoader.load(file);

            // Then
            assertThat(config.getEngine()).isEqualTo(TransformationEngine.ETL);
            assertThat(config.isParallel()).isFalse();
        }

        @Test
        @DisplayName("Should throw ConfigException when file does not exist")
        void shouldThrowWhenFileNotExists() {
            // Given
            Path nonExistent = tempDir.resolve("non-existent.yaml");

            // When/Then
            assertThatThrownBy(() -> YamlConfigLoader.load(nonExistent))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("not found");
        }
    }

    @Nested
    @DisplayName("Property expansion")
    class PropertyExpansion {

        @Test
        @DisplayName("Should expand ${property.name} from provided properties")
        void shouldExpandPropertyFromMap() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    targetDirectory: ${project.basedir}/generated
                """;
            Map<String, String> properties = Map.of("project.basedir", "/my/project");

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml), properties);

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo("/my/project/generated");
        }

        @Test
        @DisplayName("Should expand property from system properties when not in map")
        void shouldExpandPropertyFromSystemProperties() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    targetDirectory: ${java.io.tmpdir}/output
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml), Collections.emptyMap());

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo(System.getProperty("java.io.tmpdir") + "/output");
        }

        @Test
        @DisplayName("Should expand multiple properties in one value")
        void shouldExpandMultipleProperties() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    targetDirectory: ${base}/${sub}/out
                """;
            Map<String, String> properties = Map.of("base", "/root", "sub", "project");

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml), properties);

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo("/root/project/out");
        }

        @Test
        @DisplayName("Should expand nested property ${${outer.property}}")
        void shouldExpandNestedProperty() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    targetDirectory: ${${dir.key}}/output
                """;
            Map<String, String> properties = Map.of(
                "dir.key", "actual.dir",
                "actual.dir", "/resolved/path"
            );

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml), properties);

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo("/resolved/path/output");
        }

        @Test
        @DisplayName("Should throw ConfigException for undefined property")
        void shouldThrowForUndefinedProperty() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    targetDirectory: ${undefined.property}/output
                """;

            // When/Then
            assertThatThrownBy(() -> YamlConfigLoader.load(toInputStream(yaml), Collections.emptyMap()))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("undefined.property");
        }

        @Test
        @DisplayName("Should not expand when no properties present in value")
        void shouldNotExpandWhenNoProperties() {
            // Given
            String yaml = """
                engine: ZETA
                generators:
                  - engine: esm
                    template: template
                    targetDirectory: /fixed/path/output
                """;

            // When
            PipelineConfig config = YamlConfigLoader.load(toInputStream(yaml), Collections.emptyMap());

            // Then
            assertThat(config.getGenerators().get(0).getTargetDirectory())
                .isEqualTo("/fixed/path/output");
        }
    }

    @Nested
    @DisplayName("Example configs and generator keys (yaml-pipeline-generators)")
    class ExampleConfigs {

        @Test
        @DisplayName("TP-30 every judo-pipeline-examples/configs YAML loads and validates without error")
        void everyExampleConfigIsValid() throws IOException {
            Path configs = Path.of("..", "judo-pipeline-examples", "configs");
            List<Path> files;
            try (java.util.stream.Stream<Path> stream = Files.list(configs)) {
                files = stream.filter(p -> p.getFileName().toString().endsWith(".yaml")).sorted()
                    .collect(java.util.stream.Collectors.toList());
            }
            assertThat(files).isNotEmpty();

            for (Path file : files) {
                PipelineConfig config = YamlConfigLoader.load(file, YamlConfigLoaderStagesTest.EXAMPLE_PROPERTIES);
                assertThat(ConfigValidator.validate(config)).as(file.getFileName() + " validation errors").isEmpty();
            }
        }

        @Test
        @DisplayName("TP-30 the generator examples use the D6 schema (engine, type, uris, no legacy template)")
        void exampleGeneratorsUseTheNewSchema() {
            PipelineConfig full = YamlConfigLoader.load(
                Path.of("..", "judo-pipeline-examples", "configs", "pipeline-full.yaml"),
                YamlConfigLoaderStagesTest.EXAMPLE_PROPERTIES);

            assertThat(full.getGenerators()).isNotEmpty();
            for (GeneratorConfig generator : full.getGenerators()) {
                assertThat(generator.getEngine()).isIn("psm", "esm", "ui");
                assertThat(generator.getType()).isNotBlank();
                assertThat(generator.getUris()).isNotEmpty();
                assertThat(generator.getTemplate()).isNull();
            }
        }

        @Test
        @DisplayName("Should read every D6 generator key as written, and a scalar list as comma separated")
        void shouldReadGeneratorKeys() {
            String yaml = """
                engine: ZETA
                generators:
                  - name: g
                    engine: ui
                    type: ui-react
                    uris: [a, b]
                    classpath: mvn:x:y:1
                    after: esm2ui
                    templateParameters: {z: 1, a: two}
                    actors: [ns::A]
                    applications: ns::app::B, ns::app::C
                    helpers: [h]
                    contextAccessor: c.Acc
                    scanDependencies: false
                    scanPackages: [p]
                    validateChecksum: false
                    variablePrecedence: [projectProperties, templateVariables]
                    parameterFiles: [f.properties]
                    enabled: false
                """;

            GeneratorConfig gen = YamlConfigLoader.load(toInputStream(yaml), Collections.emptyMap())
                .getGenerators().get(0);

            assertThat(gen.getName()).isEqualTo("g");
            assertThat(gen.getUris()).containsExactly("a", "b");
            assertThat(gen.getClasspath()).containsExactly("mvn:x:y:1");
            assertThat(gen.getTemplateParameters()).containsExactly(Map.entry("z", "1"), Map.entry("a", "two"));
            assertThat(gen.getApplications()).containsExactly("ns::app::B", "ns::app::C");
            assertThat(gen.isScanDependencies()).isFalse();
            assertThat(gen.isValidateChecksum()).isFalse();
            assertThat(gen.isEnabled()).isFalse();
            assertThat(gen.getVariablePrecedence()).containsExactly("projectProperties", "templateVariables");
        }

        @Test
        @DisplayName("Should reject a map where a list is expected")
        void shouldRejectMapForList() {
            String yaml = """
                engine: ZETA
                generators:
                  - engine: psm
                    uris: {a: b}
                """;
            assertThatThrownBy(() -> YamlConfigLoader.load(toInputStream(yaml), Collections.emptyMap()))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("uris");
        }
    }

    // Helper method
    private InputStream toInputStream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
