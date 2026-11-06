package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ConfigTranslator Tests")
class ConfigTranslatorTest {

    // =========================================================================
    // 2.1 — Stage enabled/disabled → ignore flag mapping
    // =========================================================================

    @Nested
    @DisplayName("Stage ignore flag mapping")
    class StageIgnoreFlags {

        @Test
        @DisplayName("All stages enabled → all ignore flags false")
        void allStagesEnabled() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.PSM2MEASURE).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.ASM2RDBMS).enabled(true)
                                    .dialects(List.of(DialectConfig.builder().name("hsqldb").enabled(true).build()))
                                    .build(),
                            StageConfig.builder().stage(PipelineStage.ASM2KEYCLOAK).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.RDBMS2LIQUIBASE).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.ASM2EXPRESSION).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.ASM2SCRIPT).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.SCRIPT2OPERATION).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.ESM2UI).enabled(true).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getIgnoreEsm2Psm()).isFalse();
            assertThat(params.getIgnorePsm2Asm()).isFalse();
            assertThat(params.getIgnorePsm2Measure()).isFalse();
            assertThat(params.getIgnoreAsm2Rdbms()).isFalse();
            assertThat(params.getIgnoreAsm2Keycloak()).isFalse();
            assertThat(params.getIgnoreRdbms2Liquibase()).isFalse();
            assertThat(params.getIgnoreAsm2Expression()).isFalse();
            assertThat(params.getIgnoreAsm2Script()).isFalse();
            assertThat(params.getIgnoreScript2Operation()).isFalse();
            assertThat(params.getIgnoreEsm2Ui()).isFalse();
        }

        @Test
        @DisplayName("Stage disabled → corresponding ignore flag true")
        void stageDisabled() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
                            StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(false).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getIgnoreEsm2Psm()).isFalse();
            assertThat(params.getIgnorePsm2Asm()).isTrue();
        }

        @Test
        @DisplayName("Stage absent from config → treated as ignored")
        void stageAbsent() {
            // Only ESM2PSM configured — everything else should be ignored
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getIgnoreEsm2Psm()).isFalse();
            assertThat(params.getIgnorePsm2Asm()).isTrue();
            assertThat(params.getIgnoreAsm2Keycloak()).isTrue();
            assertThat(params.getIgnoreAsm2Rdbms()).isTrue();
            assertThat(params.getIgnoreRdbms2Liquibase()).isTrue();
            assertThat(params.getIgnoreAsm2Expression()).isTrue();
            assertThat(params.getIgnoreAsm2Script()).isTrue();
            assertThat(params.getIgnoreScript2Operation()).isTrue();
            assertThat(params.getIgnoreEsm2Ui()).isTrue();
            assertThat(params.getIgnorePsm2Measure()).isTrue();
        }

        @Test
        @DisplayName("Empty stages list → all stages ignored")
        void emptyStages() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getIgnoreEsm2Psm()).isTrue();
            assertThat(params.getIgnorePsm2Asm()).isTrue();
            assertThat(params.getIgnoreAsm2Rdbms()).isTrue();
        }
    }

    // =========================================================================
    // persisted-query-model — ASM2QUERY → ignoreAsm2Query
    // =========================================================================

    @Nested
    @DisplayName("Query stage mapping")
    class QueryStageMapping {

        private PipelineConfig config(StageConfig... stages) {
            return PipelineConfig.builder().engine(TransformationEngine.ZETA).stages(List.of(stages)).build();
        }

        private StageConfig stage(PipelineStage stage, boolean enabled) {
            return StageConfig.builder().stage(stage).enabled(enabled).build();
        }

        @Test
        @DisplayName("ASM2QUERY enabled next to ASM2EXPRESSION → ignoreAsm2Query false")
        void queryStageEnabled() {
            PipelineParameters params = ConfigTranslator.toPipelineParameters(config(
                    stage(PipelineStage.PSM2ASM, true), stage(PipelineStage.PSM2MEASURE, true),
                    stage(PipelineStage.ASM2EXPRESSION, true), stage(PipelineStage.ASM2QUERY, true)));

            assertThat(params.getIgnoreAsm2Query()).isFalse();
            assertThat(params.getIgnoreAsm2Expression()).isFalse();
        }

        @Test
        @DisplayName("ASM2QUERY absent → ignoreAsm2Query true")
        void queryStageAbsent() {
            PipelineParameters params = ConfigTranslator.toPipelineParameters(config(
                    stage(PipelineStage.PSM2ASM, true), stage(PipelineStage.ASM2EXPRESSION, true)));

            assertThat(params.getIgnoreAsm2Query()).isTrue();
        }

        @Test
        @DisplayName("ASM2QUERY disabled → ignoreAsm2Query true")
        void queryStageDisabled() {
            PipelineParameters params = ConfigTranslator.toPipelineParameters(config(
                    stage(PipelineStage.PSM2ASM, true), stage(PipelineStage.ASM2EXPRESSION, true),
                    stage(PipelineStage.ASM2QUERY, false)));

            assertThat(params.getIgnoreAsm2Query()).isTrue();
        }

        @Test
        @DisplayName("ASM2QUERY without ASM2EXPRESSION → both flags as configured, translation does not fail")
        void queryStageWithoutExpressionStage() {
            PipelineParameters params = ConfigTranslator.toPipelineParameters(config(
                    stage(PipelineStage.PSM2ASM, true), stage(PipelineStage.ASM2QUERY, true)));

            assertThat(params.getIgnoreAsm2Query()).isFalse();
            assertThat(params.getIgnoreAsm2Expression()).isTrue();
        }
    }

    // =========================================================================
    // 2.2 — Dialect list extraction
    // =========================================================================

    @Nested
    @DisplayName("Dialect list extraction")
    class DialectExtraction {

        @Test
        @DisplayName("Multiple dialects enabled → extracted in order")
        void multipleDialectsEnabled() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ASM2RDBMS).enabled(true)
                                    .dialects(List.of(
                                            DialectConfig.builder().name("hsqldb").enabled(true).build(),
                                            DialectConfig.builder().name("postgresql").enabled(true).build(),
                                            DialectConfig.builder().name("oracle").enabled(false).build()
                                    )).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getDialectList()).containsExactly("hsqldb", "postgresql");
        }

        @Test
        @DisplayName("No dialects configured → default hsqldb")
        void noDialectsConfigured() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ASM2RDBMS).enabled(true).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getDialectList()).containsExactly("hsqldb");
        }

        @Test
        @DisplayName("ASM2RDBMS stage disabled → dialect list defaults")
        void asm2rdbmsDisabled() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ASM2RDBMS).enabled(false)
                                    .dialects(List.of(
                                            DialectConfig.builder().name("postgresql").enabled(true).build()
                                    )).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getIgnoreAsm2Rdbms()).isTrue();
            // When stage disabled, dialects list should still be populated (workflow may need it)
            assertThat(params.getDialectList()).isNotNull();
        }

        @Test
        @DisplayName("No ASM2RDBMS stage at all → default dialect")
        void noAsm2rdbmsStage() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .stages(List.of(
                            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getDialectList()).containsExactly("hsqldb");
        }
    }

    // =========================================================================
    // 2.3 — Parallel, validation, metrics settings
    // =========================================================================

    @Nested
    @DisplayName("Execution settings mapping")
    class ExecutionSettings {

        @Test
        @DisplayName("Parallel enabled with validation → mapped correctly")
        void parallelEnabledWithValidation() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .parallel(true)
                    .validation(ValidationConfig.builder().enabled(true).build())
                    .metrics(MetricsConfig.builder().enabled(true).build())
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getRunInParallel()).isTrue();
            assertThat(params.getValidateModels()).isTrue();
            assertThat(params.getEnableMetrics()).isTrue();
        }

        @Test
        @DisplayName("Parallel disabled → mapped correctly")
        void parallelDisabled() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .parallel(false)
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getRunInParallel()).isFalse();
        }

        @Test
        @DisplayName("Defaults when validation/metrics not specified")
        void defaults() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            // No validation section → validateModels=false
            assertThat(params.getValidateModels()).isFalse();
            // No metrics section → enableMetrics=true (default)
            assertThat(params.getEnableMetrics()).isTrue();
        }
    }

    // =========================================================================
    // 2.4 — Properties mapping (RDBMS config, stringMaxLength, ESM2PSM flags)
    // =========================================================================

    @Nested
    @DisplayName("Properties mapping")
    class PropertiesMapping {

        @Test
        @DisplayName("RDBMS properties set → mapped to typed fields")
        void rdbmsProperties() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .properties(Map.of(
                            "rdbmsTablePrefix", "TBL_",
                            "rdbmsNameSize", "100",
                            "rdbmsColumnPrefix", "COL_",
                            "rdbmsForeignKeyPrefix", "FK_TEST_",
                            "rdbmsInverseForeignKeyPrefix", "FK_INV_TEST_",
                            "rdbmsJunctionTablePrefix", "J_TEST_",
                            "rdbmsShortNameSize", "50",
                            "rdbmsTableNameMaxSize", "200",
                            "rdbmsColumnMaxNameSize", "150",
                            "rdbmsCreateSimpleName", "true"
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getRdbmsTablePrefix()).isEqualTo("TBL_");
            assertThat(params.getRdbmsNameSize()).isEqualTo(100);
            assertThat(params.getRdbmsColumnPrefix()).isEqualTo("COL_");
            assertThat(params.getRdbmsForeignKeyPrefix()).isEqualTo("FK_TEST_");
            assertThat(params.getRdbmsInverseForeignKeyPrefix()).isEqualTo("FK_INV_TEST_");
            assertThat(params.getRdbmsJunctionTablePrefix()).isEqualTo("J_TEST_");
            assertThat(params.getRdbmsShortNameSize()).isEqualTo(50);
            assertThat(params.getRdbmsTableNameMaxSize()).isEqualTo(200);
            assertThat(params.getRdbmsColumnMaxNameSize()).isEqualTo(150);
            assertThat(params.getRdbmsCreateSimpleName()).isTrue();
        }

        @Test
        @DisplayName("String max length set → mapped to typed field")
        void stringMaxLength() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .properties(Map.of("stringMaxLength", "1024"))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getStringMaxLength()).isEqualTo(1024);
        }

        @Test
        @DisplayName("No properties specified → all defaults")
        void noProperties() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            // Check defaults from PipelineParameters
            assertThat(params.getStringMaxLength()).isEqualTo(65536);
            assertThat(params.getRdbmsTablePrefix()).isEqualTo("T_");
            assertThat(params.getRdbmsColumnPrefix()).isEqualTo("C_");
            assertThat(params.getRdbmsNameSize()).isEqualTo(-1);
            assertThat(params.getRdbmsCreateSimpleName()).isFalse();
        }

        @Test
        @DisplayName("ESM2PSM generation flags disabled → mapped correctly")
        void generationFlagsDisabled() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .properties(Map.of(
                            "generateActors", "false",
                            "generateOperations", "false",
                            "generateBehaviours", "false",
                            "generateTransferObjectTypes", "false",
                            "generateDefaultTransferObjectTypes", "false"
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.isGenerateActors()).isFalse();
            assertThat(params.isGenerateOperations()).isFalse();
            assertThat(params.isGenerateBehaviours()).isFalse();
            assertThat(params.isGenerateTransferObjectTypes()).isFalse();
            assertThat(params.isGenerateDefaultTransferObjectTypes()).isFalse();
        }

        @Test
        @DisplayName("ESM2PSM generation flags not specified → defaults to true")
        void generationFlagsDefaults() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.isGenerateActors()).isTrue();
            assertThat(params.isGenerateOperations()).isTrue();
            assertThat(params.isGenerateBehaviours()).isTrue();
            assertThat(params.isGenerateTransferObjectTypes()).isTrue();
            assertThat(params.isGenerateDefaultTransferObjectTypes()).isTrue();
        }
    }

    // =========================================================================
    // Generator config translation
    // =========================================================================

    @Nested
    @DisplayName("Generator config translation")
    class GeneratorTranslation {

        @Test
        @DisplayName("Generator entries translated to GeneratorWorkConfig list")
        void generatorEntriesTranslated() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .generators(List.of(
                            GeneratorConfig.builder()
                                    .engine("psm")
                                    .template("judo-psm-generator-sdk-core")
                                    .targetDirectory("target/generated-sources/sdk")
                                    .config(Map.of(
                                            "name", "sdk-generation",
                                            "type", "psm-sdk-core",
                                            "after", "esm2psm",
                                            "uris", List.of("mvn:group:artifact:1.0", "mvn:group:artifact2:1.0"),
                                            "templateParameters", Map.of("apiPrefix", "com.example.api")
                                    ))
                                    .build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getGenerators()).hasSize(1);
            GeneratorWorkConfig gen = params.getGenerators().get(0);
            assertThat(gen.getName()).isEqualTo("sdk-generation");
            assertThat(gen.getEngine()).isEqualTo("psm");
            assertThat(gen.getType()).isEqualTo("psm-sdk-core");
            assertThat(gen.getAfter()).isEqualTo("esm2psm");
            assertThat(gen.getUris()).containsExactly("mvn:group:artifact:1.0", "mvn:group:artifact2:1.0");
            assertThat(gen.getTargetDirectory()).isEqualTo("target/generated-sources/sdk");
            assertThat(gen.getTemplateParameters()).containsEntry("apiPrefix", "com.example.api");
        }

        @Test
        @DisplayName("No generators → empty list")
        void noGenerators() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getGenerators()).isEmpty();
        }

        @Test
        @DisplayName("Generator with minimal config uses defaults")
        void minimalGeneratorConfig() {
            PipelineConfig config = PipelineConfig.builder()
                    .engine(TransformationEngine.ZETA)
                    .generators(List.of(
                            GeneratorConfig.builder()
                                    .engine("esm")
                                    .template("fullstack")
                                    .build()
                    ))
                    .build();

            PipelineParameters params = ConfigTranslator.toPipelineParameters(config);

            assertThat(params.getGenerators()).hasSize(1);
            GeneratorWorkConfig gen = params.getGenerators().get(0);
            assertThat(gen.getEngine()).isEqualTo("esm");
            assertThat(gen.getType()).isEqualTo("fullstack");
            assertThat(gen.getAfter()).isNull();
            assertThat(gen.getUris()).isEmpty();
            assertThat(gen.getTemplateParameters()).isEmpty();
        }
    }
}
