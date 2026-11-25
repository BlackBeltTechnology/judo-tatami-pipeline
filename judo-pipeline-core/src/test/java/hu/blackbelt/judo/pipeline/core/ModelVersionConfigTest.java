package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The {@code modelVersion} key: YAML (with property expansion) to {@code PipelineConfig} to
 * {@code PipelineParameters}, raw and un-normalized. See change: yaml-pipeline-output-parity (TP-11).
 */
@DisplayName("modelVersion configuration round trip")
class ModelVersionConfigTest {

    private static PipelineConfig load(String yaml, Map<String, String> properties) {
        return YamlConfigLoader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)), properties);
    }

    @Test
    @DisplayName("TP-11 YAML modelVersion: ${project.version} is expanded and reaches PipelineParameters un-normalized")
    void yamlModelVersionReachesParameters() {
        PipelineConfig config = load("engine: ZETA\nmodelVersion: ${project.version}\n", Map.of("project.version", "1.0.0-SNAPSHOT"));

        assertThat(config.getModelVersion()).isEqualTo("1.0.0-SNAPSHOT");
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(config);
        assertThat(parameters.getModelVersion()).isEqualTo("1.0.0-SNAPSHOT");
    }

    @Test
    @DisplayName("an absent modelVersion key is null all the way")
    void absentModelVersionIsNull() {
        PipelineConfig config = load("engine: ZETA\n", Map.of());

        assertThat(config.getModelVersion()).isNull();
        assertThat(ConfigTranslator.toPipelineParameters(config).getModelVersion()).isNull();
    }

    @Test
    @DisplayName("PipelineConfig equals/hashCode/toString distinguish configs differing only in modelVersion")
    void equalsHashCodeToStringIncludeModelVersion() {
        PipelineConfig a = PipelineConfig.builder().modelVersion("1.2.3").build();
        PipelineConfig same = PipelineConfig.builder().modelVersion("1.2.3").build();
        PipelineConfig b = PipelineConfig.builder().modelVersion("1.2.4").build();
        PipelineConfig none = PipelineConfig.builder().build();

        assertThat(a).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(a).isNotEqualTo(b).isNotEqualTo(none);
        assertThat(none).isNotEqualTo(a);
        assertThat(a.hashCode()).isNotEqualTo(b.hashCode());
        assertThat(a.toString()).contains("modelVersion=1.2.3");
        assertThat(none.toString()).contains("modelVersion=null");
    }
}
