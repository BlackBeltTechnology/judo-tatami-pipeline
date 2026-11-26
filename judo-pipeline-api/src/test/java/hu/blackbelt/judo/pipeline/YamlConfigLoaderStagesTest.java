package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Stage names, settings keys and the example configs of {@link YamlConfigLoader} (persisted-query-model, TP-61).
 */
@DisplayName("YamlConfigLoader stage names, keys and example configs")
class YamlConfigLoaderStagesTest {

    /** The stages the workflow's {@code ConfigTranslator} maps to ignore flags (without the query stage). */
    private static final List<String> TRANSLATOR_STAGES = List.of(
            "esm2psm", "psm2asm", "psm2measure", "asm2expression", "asm2keycloak", "asm2script",
            "asm2rdbms", "rdbms2liquibase", "script2operation", "esm2ui");

    /** Properties the example configs reference: the build directory and the template versions of the generators. */
    static final Map<String, String> EXAMPLE_PROPERTIES = Map.of(
            "project.build.directory", "target",
            "judo-psm-generator-sdk-core-version", "1.0.0",
            "judo-psm-generator-jaxrs-version", "1.0.0",
            "judo-psm-generator-restassured-version", "1.0.0",
            "judo-ui-react-template-version", "1.0.0");

    private static InputStream yaml(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String stagesYaml(List<String> names) {
        StringBuilder sb = new StringBuilder("engine: ZETA\nstages:\n");
        for (String name : names) {
            sb.append("  ").append(name).append(":\n    enabled: true\n");
            if (name.equalsIgnoreCase("asm2rdbms")) {
                sb.append("    dialects:\n      - name: hsqldb\n        enabled: true\n");
            }
        }
        return sb.toString();
    }

    @Test
    @DisplayName("TP-61 (a) every stage ConfigTranslator maps is accepted and found by name")
    void everyMappedStageIsAccepted() {
        PipelineConfig config = YamlConfigLoader.load(yaml(stagesYaml(TRANSLATOR_STAGES)));

        assertThat(config.getStages()).hasSize(TRANSLATOR_STAGES.size());
        for (String name : TRANSLATOR_STAGES) {
            StageConfig stage = config.getStage(name);
            assertThat(stage).as(name).isNotNull();
            assertThat(stage.getStage()).isEqualTo(PipelineStage.valueOf(name.toUpperCase()));
            assertThat(stage.isEnabled()).isTrue();
        }
    }

    @Test
    @DisplayName("TP-61 (b) the asm2query stage name is accepted, in any case")
    void asm2queryIsAccepted() {
        PipelineConfig lower = YamlConfigLoader.load(yaml(stagesYaml(List.of("asm2query"))));
        PipelineConfig upper = YamlConfigLoader.load(yaml(stagesYaml(List.of("ASM2QUERY"))));

        assertThat(lower.getStage("asm2query").getStage()).isEqualTo(PipelineStage.ASM2QUERY);
        assertThat(upper.getStage("asm2query").getStage()).isEqualTo(PipelineStage.ASM2QUERY);
    }

    @Test
    @DisplayName("TP-61 (c) an unknown stage name throws a ConfigException naming the stage and the valid ones")
    void unknownStageNameNamesTheStage() {
        assertThatThrownBy(() -> YamlConfigLoader.load(yaml(stagesYaml(List.of("esm2psm", "asm2nothing")))))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("asm2nothing")
                .hasMessageContaining("asm2query");
    }

    @Test
    @DisplayName("TP-61 (e) jsl2psm and jsl2ui throw 'not supported by this workflow'")
    void jslStagesAreNotSupported() {
        for (String name : List.of("jsl2psm", "jsl2ui", "JSL2PSM")) {
            assertThatThrownBy(() -> YamlConfigLoader.load(yaml(stagesYaml(List.of(name)))))
                    .as(name)
                    .isInstanceOf(ConfigException.class)
                    .hasMessageContaining(name.toLowerCase())
                    .hasMessageContaining("not supported by this workflow");
        }
    }

    @Test
    @DisplayName("TP-61 (f) an upper-case stage key keeps its enabled flag and dialects")
    void upperCaseKeyKeepsItsSettings() {
        PipelineConfig config = YamlConfigLoader.load(yaml("""
                engine: ZETA
                stages:
                  ASM2RDBMS:
                    enabled: false
                    dialects:
                      - name: hsqldb
                        enabled: true
                """));

        StageConfig stage = config.getStage("asm2rdbms");
        assertThat(stage).isNotNull();
        assertThat(stage.isEnabled()).isFalse();
        assertThat(stage.getDialects()).extracting(DialectConfig::getName).containsExactly("hsqldb");
    }

    @Test
    @DisplayName("the valid stage names are the mapped stages plus asm2query, and the aggregator message lists them")
    void validStageNamesAreTheMappedStagesPlusQuery() {
        assertThat(YamlConfigLoader.validStageNames())
                .containsExactlyInAnyOrderElementsOf(
                        Stream.concat(TRANSLATOR_STAGES.stream(), Stream.of("asm2query")).collect(Collectors.toList()))
                .doesNotContain("jsl2psm", "jsl2ui");

        PipelineAggregator aggregator = PipelineAggregator.builder()
                .config(YamlConfigLoader.load(yaml(stagesYaml(List.of("esm2psm")))))
                .build();
        assertThatThrownBy(() -> aggregator.executeStage("asm2query"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Valid stages: " + YamlConfigLoader.validStageNames());
    }

    @Test
    @DisplayName("TP-61 (d) every judo-pipeline-examples/configs/*.yaml loads")
    void everyExampleConfigLoads() throws IOException {
        Path configs = Path.of("..", "judo-pipeline-examples", "configs");
        assertThat(configs).isDirectory();
        List<Path> files;
        try (Stream<Path> stream = Files.list(configs)) {
            files = stream.filter(p -> p.getFileName().toString().endsWith(".yaml")).sorted().collect(Collectors.toList());
        }
        assertThat(files).extracting(p -> p.getFileName().toString()).containsExactlyInAnyOrder(
                "pipeline-benchmark.yaml", "pipeline-comparison.yaml", "pipeline-full.yaml",
                "pipeline-minimal.yaml", "pipeline-rest-only.yaml", "pipeline-ui-only.yaml");

        Map<String, String> properties = EXAMPLE_PROPERTIES;
        for (Path file : files) {
            PipelineConfig config = YamlConfigLoader.load(file, properties);
            assertThat(config.getStages()).as(file.toString()).isNotEmpty();
            assertThat(ConfigValidator.validate(config)).as(file + " validation errors").isEmpty();
        }
    }

    @Test
    @DisplayName("pipeline-full.yaml lists every stage of the runtime file contract and asm2query, all enabled")
    void fullConfigListsTheRuntimeFileContract() {
        PipelineConfig config = YamlConfigLoader.load(
                Path.of("..", "judo-pipeline-examples", "configs", "pipeline-full.yaml"),
                EXAMPLE_PROPERTIES);

        // <name>-asm, -measure, -expression, -rdbms_<dialect>, -asm2rdbms_<dialect> trace, -liquibase_<dialect>, -query
        for (String name : Arrays.asList("esm2psm", "psm2asm", "psm2measure", "asm2expression", "asm2rdbms",
                "rdbms2liquibase", "asm2keycloak", "asm2script", "script2operation", "asm2query")) {
            assertThat(config.getStage(name)).as(name).isNotNull();
            assertThat(config.getStage(name).isEnabled()).as(name + " enabled").isTrue();
        }
        assertThat(config.getStage("asm2rdbms").getDialects()).extracting(DialectConfig::getName).contains("hsqldb");
    }
}
