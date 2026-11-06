package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineStage Enum Tests")
class PipelineStageTest {

    @Test
    @DisplayName("Should have 13 values covering all transformation stages")
    void shouldHaveTwelveValues() {
        assertThat(PipelineStage.values()).hasSize(13);
    }

    @Test
    @DisplayName("Should contain all 13 expected stage names")
    void shouldContainAllExpectedStages() {
        assertThat(PipelineStage.values()).extracting(PipelineStage::name)
            .containsExactlyInAnyOrder(
                "ESM2PSM", "JSL2PSM", "PSM2ASM", "PSM2MEASURE",
                "ASM2EXPRESSION", "ASM2QUERY", "ASM2KEYCLOAK", "ASM2SCRIPT", "ASM2RDBMS",
                "RDBMS2LIQUIBASE", "SCRIPT2OPERATION", "ESM2UI", "JSL2UI"
            );
    }

    @Test
    @DisplayName("Should return ESM2PSM when name() is called on ESM2PSM enum value")
    void shouldReturnEsm2PsmName() {
        assertThat(PipelineStage.ESM2PSM.name()).isEqualTo("ESM2PSM");
    }

    @Test
    @DisplayName("Should return PSM2ASM when name() is called on PSM2ASM enum value")
    void shouldReturnPsm2AsmName() {
        assertThat(PipelineStage.PSM2ASM.name()).isEqualTo("PSM2ASM");
    }

    @Test
    @DisplayName("Should return ASM2RDBMS when name() is called on ASM2RDBMS enum value")
    void shouldReturnAsm2RdbmsName() {
        assertThat(PipelineStage.ASM2RDBMS.name()).isEqualTo("ASM2RDBMS");
    }

    @Test
    @DisplayName("Should return PSM2MEASURE from valueOf")
    void shouldReturnPsm2MeasureFromValueOf() {
        assertThat(PipelineStage.valueOf("PSM2MEASURE")).isSameAs(PipelineStage.PSM2MEASURE);
    }

    @Test
    @DisplayName("Should return ASM2EXPRESSION from valueOf")
    void shouldReturnAsm2ExpressionFromValueOf() {
        assertThat(PipelineStage.valueOf("ASM2EXPRESSION")).isSameAs(PipelineStage.ASM2EXPRESSION);
    }

    @Test
    @DisplayName("Should return ASM2QUERY from valueOf")
    void shouldReturnAsm2QueryFromValueOf() {
        assertThat(PipelineStage.valueOf("ASM2QUERY")).isSameAs(PipelineStage.ASM2QUERY);
    }

    @Test
    @DisplayName("Should return ASM2KEYCLOAK from valueOf")
    void shouldReturnAsm2KeycloakFromValueOf() {
        assertThat(PipelineStage.valueOf("ASM2KEYCLOAK")).isSameAs(PipelineStage.ASM2KEYCLOAK);
    }

    @Test
    @DisplayName("Should return ASM2SCRIPT from valueOf")
    void shouldReturnAsm2ScriptFromValueOf() {
        assertThat(PipelineStage.valueOf("ASM2SCRIPT")).isSameAs(PipelineStage.ASM2SCRIPT);
    }

    @Test
    @DisplayName("Should return RDBMS2LIQUIBASE from valueOf")
    void shouldReturnRdbms2LiquibaseFromValueOf() {
        assertThat(PipelineStage.valueOf("RDBMS2LIQUIBASE")).isSameAs(PipelineStage.RDBMS2LIQUIBASE);
    }

    @Test
    @DisplayName("Should return SCRIPT2OPERATION from valueOf")
    void shouldReturnScript2OperationFromValueOf() {
        assertThat(PipelineStage.valueOf("SCRIPT2OPERATION")).isSameAs(PipelineStage.SCRIPT2OPERATION);
    }

    @Test
    @DisplayName("Should return ESM2UI from valueOf")
    void shouldReturnEsm2UiFromValueOf() {
        assertThat(PipelineStage.valueOf("ESM2UI")).isSameAs(PipelineStage.ESM2UI);
    }

    @Test
    @DisplayName("Should return JSL2PSM from valueOf")
    void shouldReturnJsl2PsmFromValueOf() {
        assertThat(PipelineStage.valueOf("JSL2PSM")).isSameAs(PipelineStage.JSL2PSM);
    }

    @Test
    @DisplayName("Should return JSL2UI from valueOf")
    void shouldReturnJsl2UiFromValueOf() {
        assertThat(PipelineStage.valueOf("JSL2UI")).isSameAs(PipelineStage.JSL2UI);
    }

    @Test
    @DisplayName("Should return ESM2PSM when valueOf('ESM2PSM') is called")
    void shouldReturnEsm2PsmFromValueOf() {
        assertThat(PipelineStage.valueOf("ESM2PSM")).isSameAs(PipelineStage.ESM2PSM);
    }

    @Test
    @DisplayName("Should return PSM2ASM when valueOf('PSM2ASM') is called")
    void shouldReturnPsm2AsmFromValueOf() {
        assertThat(PipelineStage.valueOf("PSM2ASM")).isSameAs(PipelineStage.PSM2ASM);
    }

    @Test
    @DisplayName("Should return ASM2RDBMS when valueOf('ASM2RDBMS') is called")
    void shouldReturnAsm2RdbmsFromValueOf() {
        assertThat(PipelineStage.valueOf("ASM2RDBMS")).isSameAs(PipelineStage.ASM2RDBMS);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when valueOf() is called with invalid name")
    void shouldThrowExceptionForInvalidValueOf() {
        assertThatThrownBy(() -> PipelineStage.valueOf("INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("No enum constant hu.blackbelt.judo.pipeline.PipelineStage.INVALID");
    }

    @Test
    @DisplayName("Should throw NullPointerException when valueOf() is called with null")
    void shouldThrowExceptionForNullValueOf() {
        assertThatThrownBy(() -> PipelineStage.valueOf(null))
            .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @DisplayName("Should be same instance when valueOf() is called multiple times with same name")
    @EnumSource(PipelineStage.class)
    void shouldBeSameInstanceForMultipleValueOfCalls(PipelineStage stage) {
        PipelineStage first = PipelineStage.valueOf(stage.name());
        PipelineStage second = PipelineStage.valueOf(stage.name());
        assertThat(first).isSameAs(second);
    }

    @Test
    @DisplayName("Should have consistent ordering for values()")
    void valuesShouldHaveConsistentOrdering() {
        PipelineStage[] firstCall = PipelineStage.values();
        PipelineStage[] secondCall = PipelineStage.values();
        assertThat(firstCall).isEqualTo(secondCall);
    }

    @Test
    @DisplayName("Should support enum comparison with == operator")
    void shouldSupportEnumComparison() {
        PipelineStage esm1 = PipelineStage.ESM2PSM;
        PipelineStage esm2 = PipelineStage.ESM2PSM;
        PipelineStage psm = PipelineStage.PSM2ASM;

        assertThat(esm1).isEqualTo(esm2);
        assertThat(esm1).isNotEqualTo(psm);
        assertThat(esm1 == esm2).isTrue();
        assertThat(esm1 == psm).isFalse();
    }

    @Test
    @DisplayName("valueOf() should be case-sensitive")
    void valueOfShouldBeCaseSensitive() {
        assertThatThrownBy(() -> PipelineStage.valueOf("esm2psm"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PipelineStage.valueOf("Esm2Psm"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PipelineStage.valueOf("ESM2psm"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("ESM2PSM ordinal should precede PSM2ASM (dependency order)")
    void esm2PsmOrdinalPrecedesPsm2Asm() {
        assertThat(PipelineStage.ESM2PSM.ordinal()).isLessThan(PipelineStage.PSM2ASM.ordinal());
    }

    @Test
    @DisplayName("PSM2ASM ordinal should precede ASM2RDBMS (dependency order)")
    void psm2AsmOrdinalPrecedesAsm2Rdbms() {
        assertThat(PipelineStage.PSM2ASM.ordinal()).isLessThan(PipelineStage.ASM2RDBMS.ordinal());
    }
}
