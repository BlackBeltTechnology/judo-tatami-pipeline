package hu.blackbelt.judo.tatami.workflow.pipeline;

/*-
 * #%L
 * Judo :: Tatami :: Workflow Pipeline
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
import hu.blackbelt.judo.tatami.asm.validation.AsmValidationZetaWork;
import hu.blackbelt.judo.tatami.core.TransformationMode;
import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.esm.validation.EsmValidationWork;
import hu.blackbelt.judo.tatami.esm.validation.ValidationMode;
import hu.blackbelt.judo.tatami.expression.asm.validation.ExpressionValidationOnAsmZetaWork;
import hu.blackbelt.judo.tatami.psm.validation.PsmValidationZetaWork;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;

import static hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakWork.Asm2KeycloakWorkParameter.asm2KeycloakWorkParameter;
import static hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsWork.Asm2RdbmsWorkParameter.asm2RdbmsWorkParameter;
import static hu.blackbelt.judo.tatami.asm2script.Asm2ScriptWork.Asm2ScriptWorkParameter.asm2ScriptWorkParameter;
import static hu.blackbelt.judo.tatami.esm.validation.EsmValidationWork.EsmValidationWorkParameter.esmValidationWorkParameter;
import static hu.blackbelt.judo.tatami.esm2psm.Esm2PsmWork.Esm2PsmWorkParameter.esm2PsmWorkParameter;
import static hu.blackbelt.judo.tatami.esm2ui.Esm2UiWork.Esm2UiWorkParameter.esm2UiWorkParameter;
import static hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork.Psm2AsmWorkParameter.psm2AsmWorkParameter;
import static hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureWork.Psm2MeasureWorkParameter.psm2MeasureWorkParameter;
import static hu.blackbelt.judo.tatami.rdbms2liquibase.Rdbms2LiquibaseWork.Rdbms2LiquibaseWorkParameter.rdbms2LiquibaseWorkParameter;
import static hu.blackbelt.judo.tatami.script2operation.Script2OperationWork.Script2OperationWorkParameter.script2OperationWorkParameter;

/**
 * ESM → full-pipeline workflow using Zeta transformations and Zeta validations exclusively.
 *
 * <p>Validation Work classes that have not yet implemented Zeta support throw
 * {@link UnsupportedOperationException}. This pipeline catches those exceptions, logs a warning,
 * and continues — the comparison report will show which validations were skipped.
 */
@Slf4j
public class ZetaPipelineWorkflow extends AbstractPipelineWorkflow {

    public ZetaPipelineWorkflow(PipelineParameters parameters, EsmModel esmModel) {
        super(parameters);
        loadEsmModel(esmModel, null);
    }

    /**
     * Creates the workflow over the caller's context: the ESM model, and everything the pipeline produces, is put
     * into {@code transformationContext}.
     *
     * @throws NullPointerException if {@code transformationContext} is null
     */
    public ZetaPipelineWorkflow(PipelineParameters parameters, EsmModel esmModel, TransformationContext transformationContext) {
        super(parameters, transformationContext);
        loadEsmModel(esmModel, null);
    }

    public ZetaPipelineWorkflow(PipelineParameters parameters, URI esmModelSourceURI) {
        super(parameters);
        loadEsmModel(null, esmModelSourceURI);
    }

    // -------------------------------------------------------------------------
    // Put ZETA-mode parameters into context so Work classes pick them up
    // -------------------------------------------------------------------------

    @Override
    protected void setupWorkParameters() {
        PipelineParameters p = parameters;
        transformationContext.put(esm2PsmWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .stringMaxLength(p.getStringMaxLength())
                .useCache(p.getUseCache())
                .parallel(p.getRunInParallel())
                .generateActors(p.isGenerateActors())
                .generateOperations(p.isGenerateOperations())
                .generateBehaviours(p.isGenerateBehaviours())
                .generateTransferObjectTypes(p.isGenerateTransferObjectTypes())
                .generateDefaultTransferObjectTypes(p.isGenerateDefaultTransferObjectTypes())
                .build());
        transformationContext.put(esm2UiWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .useCache(p.getUseCache())
                .parallel(p.getRunInParallel())
                .build());
        transformationContext.put(psm2AsmWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .useCache(p.getUseCache())
                .parallel(p.getRunInParallel())
                .build());
        transformationContext.put(psm2MeasureWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .useCache(p.getUseCache())
                .parallel(p.getRunInParallel())
                .build());
        transformationContext.put(asm2KeycloakWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .useCache(p.getUseCache())
                .parallel(p.getRunInParallel())
                .build());
        transformationContext.put(asm2ScriptWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .build());
        transformationContext.put(asm2RdbmsWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .useCache(p.getUseCache())
                .parallel(p.getRunInParallel())
                .createSimpleName(p.getRdbmsCreateSimpleName())
                .nameSize(p.getRdbmsNameSize())
                .shortNameSize(p.getRdbmsShortNameSize())
                .tableNameMaxSize(p.getRdbmsTableNameMaxSize())
                .columnMaxNameSize(p.getRdbmsColumnMaxNameSize())
                .tablePrefix(p.getRdbmsTablePrefix())
                .columnPrefix(p.getRdbmsColumnPrefix())
                .foreignKeyPrefix(p.getRdbmsForeignKeyPrefix())
                .inverseForeignKeyPrefix(p.getRdbmsInverseForeignKeyPrefix())
                .junctionTablePrefix(p.getRdbmsJunctionTablePrefix())
                .build());
        transformationContext.put(rdbms2LiquibaseWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .build());
        transformationContext.put(script2OperationWorkParameter()
                .transformationMode(TransformationMode.ZETA)
                .build());
    }

    // -------------------------------------------------------------------------
    // Pattern B: Zeta validation Work classes
    // UnsupportedOperationException is caught and logged — pipeline continues
    // -------------------------------------------------------------------------

    @Override
    protected Work createEsmValidationWork() {
        return wrapWithFallback(
                new EsmValidationWork(transformationContext,
                        esmValidationWorkParameter()
                                .validationMode(ValidationMode.ZETA)
                                .build())
                        .withMetricsCollector(metrics),
                "ESM validation");
    }

    @Override
    protected Work createPsmValidationWork() {
        return wrapWithFallback(
                new PsmValidationZetaWork(transformationContext).withMetricsCollector(metrics),
                "PSM validation (Zeta)");
    }

    @Override
    protected Work createAsmValidationWork() {
        return wrapWithFallback(
                new AsmValidationZetaWork(transformationContext).withMetricsCollector(metrics),
                "ASM validation (Zeta)");
    }

    @Override
    protected Work createExpressionValidationWork() {
        return wrapWithFallback(
                new ExpressionValidationOnAsmZetaWork(transformationContext).withMetricsCollector(metrics),
                "Expression-on-ASM validation (Zeta)");
    }

    // -------------------------------------------------------------------------
    // Wrapper: catch UnsupportedOperationException, log warning, continue
    // -------------------------------------------------------------------------

    private Work wrapWithFallback(Work delegate, String stageName) {
        return new Work() {
            @Override
            public WorkReport call() {
                try {
                    return delegate.call();
                } catch (UnsupportedOperationException e) {
                    log.warn("Zeta validation not yet implemented for stage '{}' — skipping. ({})",
                            stageName, e.getMessage());
                    return new DefaultWorkReport(WorkStatus.COMPLETED);
                }
            }

            @Override
            public String getName() {
                return stageName + " (with Zeta fallback)";
            }
        };
    }
}
