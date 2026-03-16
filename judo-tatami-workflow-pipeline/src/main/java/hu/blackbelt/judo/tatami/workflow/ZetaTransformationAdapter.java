package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.jsl.jsldsl.runtime.JslDslModel;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.asm2keycloak.zeta.Asm2KeycloakZetaTransformation;
import hu.blackbelt.judo.tatami.asm2rdbms.zeta.Asm2RdbmsZetaTransformation;
import hu.blackbelt.judo.tatami.asm2script.Asm2ScriptZeta;
import hu.blackbelt.judo.tatami.esm2psm.Esm2PsmZeta;
import hu.blackbelt.judo.tatami.esm2ui.zeta.Esm2UiZetaTransformation;
import hu.blackbelt.judo.tatami.jsl.jsl2psm.zeta.Jsl2PsmZetaTransformation;
import hu.blackbelt.judo.tatami.jsl.jsl2ui.zeta.Jsl2UiZetaTransformation;
import hu.blackbelt.judo.tatami.psm2asm.zeta.Psm2AsmZetaTransformation;
import hu.blackbelt.judo.tatami.psm2measure.zeta.Psm2MeasureZetaTransformation;
import hu.blackbelt.judo.tatami.rdbms2liquibase.zeta.Rdbms2LiquibaseZetaTransformation;
import hu.blackbelt.judo.tatami.script2operation.Script2OperationZeta;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.buildAsmModel;

/**
 * Adapter that wraps all Zeta-based transformation classes behind the {@link TransformationAdapter} interface.
 * <p>
 * Supported stages (11 total — ASM2EXPRESSION is excluded, it has no Zeta class):
 * ESM2PSM, JSL2PSM, PSM2ASM, PSM2MEASURE, ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS,
 * RDBMS2LIQUIBASE, SCRIPT2OPERATION, ESM2UI, JSL2UI.
 */
@Slf4j
public class ZetaTransformationAdapter implements TransformationAdapter {

    private static final Set<PipelineStage> SUPPORTED_STAGES = Set.of(
        PipelineStage.ESM2PSM,
        PipelineStage.JSL2PSM,
        PipelineStage.PSM2ASM,
        PipelineStage.PSM2MEASURE,
        PipelineStage.ASM2KEYCLOAK,
        PipelineStage.ASM2SCRIPT,
        PipelineStage.ASM2RDBMS,
        PipelineStage.RDBMS2LIQUIBASE,
        PipelineStage.SCRIPT2OPERATION,
        PipelineStage.ESM2UI,
        PipelineStage.JSL2UI
    );

    private final EsmModel esmModel;
    private final JslDslModel jslModel;
    private final PsmModel psmModel;
    private final AsmModel asmModel;
    private final MeasureModel measureModel;
    private final KeycloakModel keycloakModel;
    private final ScriptModel scriptModel;
    private final RdbmsModel rdbmsModel;
    private final LiquibaseModel liquibaseModel;
    private final UiModel uiModel;

    /**
     * Creates adapter with ESM source model (for ESM2PSM stage).
     */
    public ZetaTransformationAdapter(EsmModel esmModel, PsmModel targetPsmModel) {
        this.esmModel = esmModel;
        this.psmModel = targetPsmModel;
        this.jslModel = null;
        this.asmModel = null;
        this.measureModel = null;
        this.keycloakModel = null;
        this.scriptModel = null;
        this.rdbmsModel = null;
        this.liquibaseModel = null;
        this.uiModel = null;
    }

    /**
     * Creates adapter with PSM source model (for PSM2ASM stage).
     */
    public ZetaTransformationAdapter(PsmModel psmModel, AsmModel targetAsmModel) {
        this.esmModel = null;
        this.jslModel = null;
        this.psmModel = psmModel;
        this.asmModel = targetAsmModel;
        this.measureModel = null;
        this.keycloakModel = null;
        this.scriptModel = null;
        this.rdbmsModel = null;
        this.liquibaseModel = null;
        this.uiModel = null;
    }

    /**
     * Creates adapter with all models (for multi-stage pipelines).
     */
    public ZetaTransformationAdapter(EsmModel esmModel, PsmModel psmModel, AsmModel asmModel) {
        this.esmModel = esmModel;
        this.jslModel = null;
        this.psmModel = psmModel;
        this.asmModel = asmModel;
        this.measureModel = null;
        this.keycloakModel = null;
        this.scriptModel = null;
        this.rdbmsModel = null;
        this.liquibaseModel = null;
        this.uiModel = null;
    }

    /**
     * Full constructor for all models.
     */
    public ZetaTransformationAdapter(EsmModel esmModel, JslDslModel jslModel, PsmModel psmModel,
            AsmModel asmModel, MeasureModel measureModel, KeycloakModel keycloakModel,
            ScriptModel scriptModel, RdbmsModel rdbmsModel, LiquibaseModel liquibaseModel,
            UiModel uiModel) {
        this.esmModel = esmModel;
        this.jslModel = jslModel;
        this.psmModel = psmModel;
        this.asmModel = asmModel;
        this.measureModel = measureModel;
        this.keycloakModel = keycloakModel;
        this.scriptModel = scriptModel;
        this.rdbmsModel = rdbmsModel;
        this.liquibaseModel = liquibaseModel;
        this.uiModel = uiModel;
    }

    @Override
    public TransformationEngine getEngine() {
        return TransformationEngine.ZETA;
    }

    @Override
    public boolean supports(PipelineStage stage) {
        return SUPPORTED_STAGES.contains(stage);
    }

    @Override
    public ExecutionResult execute(PipelineStage stage, StageConfig config) {
        log.debug("Zeta adapter executing stage: {}", stage);

        long startTime = System.currentTimeMillis();
        List<PipelineError> errors = new ArrayList<>();

        try {
            switch (stage) {
                case ESM2PSM:
                    executeEsm2Psm(config);
                    break;
                case JSL2PSM:
                    executeJsl2Psm(config);
                    break;
                case PSM2ASM:
                    executePsm2Asm(config);
                    break;
                case PSM2MEASURE:
                    executePsm2Measure(config);
                    break;
                case ASM2KEYCLOAK:
                    executeAsm2Keycloak(config);
                    break;
                case ASM2SCRIPT:
                    executeAsm2Script(config);
                    break;
                case ASM2RDBMS:
                    executeAsm2Rdbms(config);
                    break;
                case RDBMS2LIQUIBASE:
                    executeRdbms2Liquibase(config);
                    break;
                case SCRIPT2OPERATION:
                    executeScript2Operation(config);
                    break;
                case ESM2UI:
                    executeEsm2Ui(config);
                    break;
                case JSL2UI:
                    executeJsl2Ui(config);
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported Zeta stage: " + stage);
            }

            long executionTimeMs = System.currentTimeMillis() - startTime;
            return ExecutionResult.builder()
                .stage(stage)
                .engine(TransformationEngine.ZETA)
                .status(PipelineStatus.SUCCESS)
                .metrics(ExecutionMetrics.builder().executionTimeMs(executionTimeMs).build())
                .build();

        } catch (Exception e) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            log.error("Zeta adapter failed for stage {}: {}", stage, e.getMessage(), e);
            errors.add(PipelineError.builder()
                .category(ErrorCategory.TRANSFORMATION)
                .message("Zeta execution exception: " + e.getMessage())
                .location(stage.name())
                .build());

            return ExecutionResult.builder()
                .stage(stage)
                .engine(TransformationEngine.ZETA)
                .status(PipelineStatus.FAILED)
                .metrics(ExecutionMetrics.builder().executionTimeMs(executionTimeMs).build())
                .errors(errors)
                .build();
        }
    }

    private void executeEsm2Psm(StageConfig config) throws Exception {
        if (esmModel == null) throw new IllegalStateException("ESM model is required for ESM2PSM stage");
        if (psmModel == null) throw new IllegalStateException("Target PSM model is required for ESM2PSM stage");

        Esm2PsmZeta.executeEsm2PsmTransformation(
            Esm2PsmZeta.Esm2PsmZetaParameter.esm2PsmZetaParameter()
                .esmModel(esmModel)
                .psmModel(psmModel)
                .parallel(false)
                .build()
        );
    }

    private void executeJsl2Psm(StageConfig config) {
        if (jslModel == null) throw new IllegalStateException("JSL model is required for JSL2PSM stage");
        if (psmModel == null) throw new IllegalStateException("Target PSM model is required for JSL2PSM stage");

        Jsl2PsmZetaTransformation.builder()
            .jslModel(jslModel)
            .psmModel(psmModel)
            .defaultModelName("model")
            .generateBehaviours(true)
            .build()
            .execute();
    }

    private void executePsm2Asm(StageConfig config) {
        if (psmModel == null) throw new IllegalStateException("PSM model is required for PSM2ASM stage");

        AsmModel targetAsm = asmModel != null ? asmModel : buildAsmModel().build();

        Psm2AsmZetaTransformation.builder()
            .psmModel(psmModel)
            .asmModel(targetAsm)
            .build()
            .execute();
    }

    private void executePsm2Measure(StageConfig config) {
        if (psmModel == null) throw new IllegalStateException("PSM model is required for PSM2MEASURE stage");

        MeasureModel targetMeasure = measureModel != null ? measureModel
            : MeasureModel.buildMeasureModel().build();

        Psm2MeasureZetaTransformation.builder()
            .psmModel(psmModel)
            .measureModel(targetMeasure)
            .build()
            .execute();
    }

    private void executeAsm2Keycloak(StageConfig config) {
        if (asmModel == null) throw new IllegalStateException("ASM model is required for ASM2KEYCLOAK stage");

        KeycloakModel targetKeycloak = keycloakModel != null ? keycloakModel
            : KeycloakModel.buildKeycloakModel().build();

        Asm2KeycloakZetaTransformation.builder()
            .asmModel(asmModel)
            .keycloakModel(targetKeycloak)
            .build()
            .execute();
    }

    private void executeAsm2Script(StageConfig config) throws Exception {
        if (asmModel == null) throw new IllegalStateException("ASM model is required for ASM2SCRIPT stage");

        ScriptModel targetScript = scriptModel != null ? scriptModel
            : ScriptModel.buildScriptModel().build();

        Asm2ScriptZeta.executeAsm2ScriptTransformation(
            Asm2ScriptZeta.Asm2ScriptZetaParameter.asm2ScriptZetaParameter()
                .asmModel(asmModel)
                .measureModel(measureModel)
                .scriptModel(targetScript)
                .build()
        );
    }

    private void executeAsm2Rdbms(StageConfig config) {
        if (asmModel == null) throw new IllegalStateException("ASM model is required for ASM2RDBMS stage");

        List<String> dialects = config.getDialects().stream()
            .filter(DialectConfig::isEnabled)
            .map(DialectConfig::getName)
            .collect(Collectors.toList());

        if (dialects.isEmpty()) {
            dialects = List.of("hsqldb");
        }

        for (String dialect : dialects) {
            log.debug("Executing ASM2RDBMS Zeta for dialect: {}", dialect);
            RdbmsModel targetRdbms = rdbmsModel != null ? rdbmsModel
                : RdbmsModel.buildRdbmsModel().build();

            Asm2RdbmsZetaTransformation.builder()
                .asmModel(asmModel)
                .rdbmsModel(targetRdbms)
                .dialect(dialect)
                .build()
                .execute();
        }
    }

    private void executeRdbms2Liquibase(StageConfig config) {
        if (rdbmsModel == null) throw new IllegalStateException("RDBMS model is required for RDBMS2LIQUIBASE stage");

        List<String> dialects = config.getDialects().stream()
            .filter(DialectConfig::isEnabled)
            .map(DialectConfig::getName)
            .collect(Collectors.toList());

        if (dialects.isEmpty()) {
            dialects = List.of("hsqldb");
        }

        for (String dialect : dialects) {
            LiquibaseModel targetLiquibase = liquibaseModel != null ? liquibaseModel
                : LiquibaseModel.buildLiquibaseModel().build();

            Rdbms2LiquibaseZetaTransformation.builder()
                .rdbmsModel(rdbmsModel)
                .liquibaseModel(targetLiquibase)
                .dialect(dialect)
                .build()
                .execute();
        }
    }

    private void executeScript2Operation(StageConfig config) throws Exception {
        if (scriptModel == null) throw new IllegalStateException("Script model is required for SCRIPT2OPERATION stage");

        Script2OperationZeta.executeScript2OperationTransformation(
            Script2OperationZeta.Script2OperationZetaParameter.script2OperationZetaParameter()
                .scriptModel(scriptModel)
                .build()
        );
    }

    private void executeEsm2Ui(StageConfig config) {
        if (esmModel == null) throw new IllegalStateException("ESM model is required for ESM2UI stage");

        UiModel targetUi = uiModel != null ? uiModel : UiModel.buildUiModel().build();

        new Esm2UiZetaTransformation().execute(esmModel, targetUi, "CRUD", 2);
    }

    private void executeJsl2Ui(StageConfig config) {
        if (jslModel == null) throw new IllegalStateException("JSL model is required for JSL2UI stage");

        UiModel targetUi = uiModel != null ? uiModel : UiModel.buildUiModel().build();

        Jsl2UiZetaTransformation.builder()
            .jslModel(jslModel)
            .uiModel(targetUi)
            .defaultModelName("model")
            .build()
            .execute();
    }
}
