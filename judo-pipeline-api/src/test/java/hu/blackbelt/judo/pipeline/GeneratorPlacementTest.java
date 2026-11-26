package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GeneratorPlacement (design D3 table)")
class GeneratorPlacementTest {

    @ParameterizedTest(name = "{0} after {1} -> phase {2}")
    @CsvSource({
            "psm, ,                4",
            "ui,  ,                3",
            "esm, ,                2",
            "esm, load,            2",
            "psm, esm2psm,         4",
            "psm, esm2ui,          4",
            "ui,  esm2psm,         3",
            "psm, psm2asm,         5",
            "psm, PSM2MEASURE,     5",
            "psm, asm2expression,  7",
            "psm, asm2rdbms,       7",
            "psm, script2operation, 9",
            "psm, rdbms2liquibase, 9",
            "psm, asm2query,       9",
            "ui,  asm2query,       9"})
    void parallelPhaseTable(String engine, String after, int expected) {
        assertThat(GeneratorPlacement.parallelPhase(engine, after)).isEqualTo(expected);
    }

    @Test
    @DisplayName("minimum phases and default after per engine")
    void engineDefaults() {
        assertThat(GeneratorPlacement.minimumPhase("esm")).isEqualTo(2);
        assertThat(GeneratorPlacement.minimumPhase("ui")).isEqualTo(3);
        assertThat(GeneratorPlacement.minimumPhase("psm")).isEqualTo(4);
        assertThat(GeneratorPlacement.defaultAfter("esm")).isEqualTo("load");
        assertThat(GeneratorPlacement.defaultAfter("ui")).isEqualTo("esm2ui");
        assertThat(GeneratorPlacement.defaultAfter("psm")).isEqualTo("esm2psm");
        assertThat(GeneratorPlacement.ENGINES).containsExactly("psm", "esm", "ui");
    }

    @Test
    @DisplayName("after validation: load and stages yes, jsl stages and unknown names no")
    void validAfter() {
        assertThat(GeneratorPlacement.isValidAfter(null)).isTrue();
        assertThat(GeneratorPlacement.isValidAfter("LOAD")).isTrue();
        assertThat(GeneratorPlacement.isValidAfter("asm2query")).isTrue();
        assertThat(GeneratorPlacement.isValidAfter("jsl2psm")).isFalse();
        assertThat(GeneratorPlacement.isValidAfter("jsl2ui")).isFalse();
        assertThat(GeneratorPlacement.isValidAfter("foo")).isFalse();
    }

    @Test
    @DisplayName("unsupported engine, unknown after and jsl stage fail with IllegalArgumentException")
    void invalidInput() {
        assertThatThrownBy(() -> GeneratorPlacement.parallelPhase("jsl", null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("psm, esm or ui");
        assertThatThrownBy(() -> GeneratorPlacement.parallelPhase("psm", "foo"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("'foo'");
        assertThatThrownBy(() -> GeneratorPlacement.parallelPhase("psm", "jsl2psm"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("jsl2psm");
    }

    @Test
    @DisplayName("after earlier than the stage producing the engine's model fails (same rule as ConfigValidator), never clamped")
    void tooEarlyAfter() {
        assertThatThrownBy(() -> GeneratorPlacement.parallelPhase("psm", "load"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("earliest allowed stage is 'esm2psm'");
        assertThatThrownBy(() -> GeneratorPlacement.parallelPhase("ui", "load"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("earliest allowed stage is 'esm2ui'");
    }
}
