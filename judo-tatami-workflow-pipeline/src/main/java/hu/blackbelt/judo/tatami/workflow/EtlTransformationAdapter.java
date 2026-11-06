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

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.jsl.jsldsl.runtime.JslDslModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adapter that wraps ETL-based workflow classes ({@link DefaultWorkflow}, {@link EsmDefaultWorkflow},
 * {@link PsmDefaultWorkflow}, and the JSL workflow) behind the {@link TransformationAdapter} interface.
 * <p>
 * Supports all 11 ETL-compatible stages. ASM2EXPRESSION is excluded (no ETL file exists).
 * <p>
 * Stage-to-workflow routing:
 * <ul>
 *   <li>ESM source (ESM2PSM, ESM2UI): {@link EsmDefaultWorkflow}</li>
 *   <li>JSL source (JSL2PSM, JSL2UI): {@code JslDefaultWorkflow} from judo-tatami-jsl-workflow</li>
 *   <li>PSM source (PSM2ASM, PSM2MEASURE): {@link PsmDefaultWorkflow}</li>
 *   <li>ASM source (ASM2KEYCLOAK, ASM2SCRIPT, ASM2RDBMS, RDBMS2LIQUIBASE, SCRIPT2OPERATION): {@link DefaultWorkflow}</li>
 * </ul>
 */
@Slf4j
public class EtlTransformationAdapter implements TransformationAdapter {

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

    /**
     * The ESM-path workflow of the last single-stage run (its parameters and transformation context), for inspection by
     * tests of the single-stage ignore flags.
     */
    private volatile AbstractTatamiPipelineWorkflow lastEsmWorkflow;

    private final EsmModel esmModel;
    private final JslDslModel jslModel;
    private final PsmModel psmModel;

    /**
     * Creates adapter with ESM source model (for ESM-based workflows: ESM2PSM, ESM2UI).
     */
    public EtlTransformationAdapter(EsmModel esmModel) {
        this.esmModel = esmModel;
        this.jslModel = null;
        this.psmModel = null;
    }

    /**
     * Creates adapter with JSL source model (for JSL-based workflows: JSL2PSM, JSL2UI).
     */
    public EtlTransformationAdapter(JslDslModel jslModel) {
        this.esmModel = null;
        this.jslModel = jslModel;
        this.psmModel = null;
    }

    /**
     * Creates adapter with PSM source model (for PSM-based workflows: PSM2ASM, PSM2MEASURE).
     */
    public EtlTransformationAdapter(PsmModel psmModel) {
        this.esmModel = null;
        this.jslModel = null;
        this.psmModel = psmModel;
    }

    /**
     * Creates adapter with both ESM and PSM models.
     */
    public EtlTransformationAdapter(EsmModel esmModel, PsmModel psmModel) {
        this.esmModel = esmModel;
        this.jslModel = null;
        this.psmModel = psmModel;
    }

    @Override
    public TransformationEngine getEngine() {
        return TransformationEngine.ETL;
    }

    @Override
    public boolean supports(PipelineStage stage) {
        return SUPPORTED_STAGES.contains(stage);
    }

    /**
     * Builds parameters and executes the appropriate workflow for the given stage.
     * JSL stages use a separate workflow and parameter class from judo-tatami-jsl-workflow.
     */
    private void executeWithEsmWorkflow(PipelineStage stage, StageConfig config) {
        boolean parallel = config.isParallel();
        List<String> dialectList = resolveDialects(config);

        DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder builder =
            DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .dialectList(dialectList)
                .runInParallel(parallel)
                .useCache(true);

        if (esmModel != null) builder.esmModel(esmModel);
        if (psmModel != null) builder.psmModel(psmModel);

        configureEsmStageIgnores(stage, builder);

        AbstractTatamiPipelineWorkflow workflow = createEsmWorkflow(stage, builder.build());
        lastEsmWorkflow = workflow;
        WorkReport report = workflow.startDefaultWorkflow();
        if (report.getStatus() == WorkStatus.FAILED) {
            throw new RuntimeException(report.getError() != null
                ? report.getError().getMessage() : "ETL workflow failed for stage: " + stage);
        }
    }

    private void executeWithJslWorkflow(PipelineStage stage, StageConfig config) {
        boolean parallel = config.isParallel();

        hu.blackbelt.judo.tatami.jsl.workflow.DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder builder =
            hu.blackbelt.judo.tatami.jsl.workflow.DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .runInParallel(parallel)
                .useCache(true);

        if (jslModel != null) builder.jslModel(jslModel);

        configureJslStageIgnores(stage, builder);

        hu.blackbelt.judo.tatami.jsl.workflow.JslDefaultWorkflow workflow =
            new hu.blackbelt.judo.tatami.jsl.workflow.JslDefaultWorkflow(builder.build());
        WorkReport report = workflow.startDefaultWorkflow();
        if (report.getStatus() == WorkStatus.FAILED) {
            throw new RuntimeException(report.getError() != null
                ? report.getError().getMessage() : "JSL ETL workflow failed for stage: " + stage);
        }
    }

    @Override
    public ExecutionResult execute(PipelineStage stage, StageConfig config) {
        log.debug("ETL adapter executing stage: {}", stage);

        long startTime = System.currentTimeMillis();
        List<PipelineError> errors = new ArrayList<>();

        try {
            if (stage == PipelineStage.JSL2PSM || stage == PipelineStage.JSL2UI) {
                executeWithJslWorkflow(stage, config);
            } else {
                executeWithEsmWorkflow(stage, config);
            }

            long executionTimeMs = System.currentTimeMillis() - startTime;
            return ExecutionResult.builder()
                .stage(stage)
                .engine(TransformationEngine.ETL)
                .status(PipelineStatus.SUCCESS)
                .metrics(ExecutionMetrics.builder().executionTimeMs(executionTimeMs).build())
                .build();

        } catch (Exception e) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            log.error("ETL adapter failed for stage {}: {}", stage, e.getMessage(), e);
            errors.add(PipelineError.builder()
                .category(ErrorCategory.TRANSFORMATION)
                .message("ETL execution exception: " + e.getMessage())
                .location(stage.name())
                .build());

            return ExecutionResult.builder()
                .stage(stage)
                .engine(TransformationEngine.ETL)
                .status(PipelineStatus.FAILED)
                .metrics(ExecutionMetrics.builder().executionTimeMs(executionTimeMs).build())
                .errors(errors)
                .build();
        }
    }

    private List<String> resolveDialects(StageConfig config) {
        List<String> dialectList = config.getDialects().stream()
            .filter(DialectConfig::isEnabled)
            .map(DialectConfig::getName)
            .collect(Collectors.toList());
        return dialectList.isEmpty() ? List.of("hsqldb") : dialectList;
    }

    /**
     * Sets ESM-path ignore flags so only the requested stage runs.
     */
    private void configureEsmStageIgnores(PipelineStage stage,
            DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder builder) {
        // All stages except the target are ignored
        if (stage != PipelineStage.ESM2PSM)         builder.ignoreEsm2Psm(true);
        if (stage != PipelineStage.PSM2ASM)         builder.ignorePsm2Asm(true);
        if (stage != PipelineStage.PSM2MEASURE)     builder.ignorePsm2Measure(true);
        if (stage != PipelineStage.ASM2EXPRESSION)  builder.ignoreAsm2Expression(true);
        if (stage != PipelineStage.ASM2QUERY)       builder.ignoreAsm2Query(true);
        if (stage != PipelineStage.ASM2KEYCLOAK)    builder.ignoreAsm2Keycloak(true);
        if (stage != PipelineStage.ASM2SCRIPT)      builder.ignoreAsm2Script(true);
        if (stage != PipelineStage.ASM2RDBMS)       builder.ignoreAsm2Rdbms(true);
        if (stage != PipelineStage.RDBMS2LIQUIBASE) builder.ignoreRdbms2Liquibase(true);
        if (stage != PipelineStage.SCRIPT2OPERATION) builder.ignoreScript2Operation(true);
    }

    /**
     * Sets JSL-path ignore flags so only the requested JSL stage runs.
     */
    private void configureJslStageIgnores(PipelineStage stage,
            hu.blackbelt.judo.tatami.jsl.workflow.DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder builder) {
        if (stage != PipelineStage.JSL2PSM) builder.ignoreJsl2Psm(true);
        if (stage != PipelineStage.JSL2UI)  builder.ignoreJsl2Ui(true);
    }

    /**
     * Creates the appropriate ESM-path workflow class for the given stage.
     */
    private AbstractTatamiPipelineWorkflow createEsmWorkflow(PipelineStage stage,
            DefaultWorkflowSetupParameters params) {
        switch (stage) {
            case ESM2PSM:
            case ESM2UI:
                return new EsmDefaultWorkflow(params);
            case PSM2ASM:
            case PSM2MEASURE:
                return new PsmDefaultWorkflow(params);
            case ASM2KEYCLOAK:
            case ASM2SCRIPT:
            case ASM2RDBMS:
            case RDBMS2LIQUIBASE:
            case SCRIPT2OPERATION:
                return new DefaultWorkflow(params);
            default:
                throw new IllegalArgumentException("Unsupported ESM-path ETL stage: " + stage);
        }
    }

    /**
     * @return the ESM-path workflow of the last single-stage run, {@code null} before the first one
     */
    AbstractTatamiPipelineWorkflow getLastEsmWorkflow() {
        return lastEsmWorkflow;
    }
}
