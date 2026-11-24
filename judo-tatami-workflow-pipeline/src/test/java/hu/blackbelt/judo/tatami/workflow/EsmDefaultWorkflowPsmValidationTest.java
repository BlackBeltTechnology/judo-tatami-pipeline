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

import ch.qos.logback.classic.Level;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.tatami.core.workflow.flow.ParallelFlow;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.psm.validation.PsmValidationWork;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The forked legacy {@link EsmDefaultWorkflow} (judo-tatami-workflow-pipeline) validates the PSM that esm2psm produced, before psm2asm, in both
 * execution modes (judo-tatami TP-7, TP-8, TP-9; fork parity TP-25). Northwind ESM; the stages after psm2asm are not under test and are ignored.
 * See change: yaml-pipeline-adoption-blockers (D6).
 */
public class EsmDefaultWorkflowPsmValidationTest {

    private static final String PSM_VALIDATION = "Executing PSM validation";
    private static final String PSM_TO_ASM = "Executing PSM to ASM transformation";
    private static final String PHASE_CALL = "Call work '";

    private static byte[] esmBytes;

    @BeforeAll
    static void createEsmBytes() throws Exception {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NorthwindEsmModel.fullDemo().saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        esmBytes = bytes.toByteArray();
    }

    private static final class Run {
        final EsmDefaultWorkflow workflow;
        final WorkReport report;
        final WorkflowLogCapture log;

        Run(EsmDefaultWorkflow workflow, WorkReport report, WorkflowLogCapture log) {
            this.workflow = workflow;
            this.report = report;
            this.log = log;
        }
    }

    private static Run run(boolean validateModels, boolean runInParallel) throws Exception {
        final EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
        final EsmDefaultWorkflow workflow = new EsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .esmModel(esm)
                .dialectList(List.of("hsqldb"))
                .validateModels(validateModels)
                .runInParallel(runInParallel)
                .enableMetrics(true)
                .ignorePsm2Measure(true)
                .ignoreAsm2Rdbms(true)
                .ignoreAsm2Keycloak(true)
                .ignoreAsm2Expression(true)
                .ignoreAsm2Query(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true));
        try (WorkflowLogCapture log = new WorkflowLogCapture()
                .capture(PsmValidationWork.class, Level.INFO)
                .capture(Psm2AsmWork.class, Level.INFO)
                .capture(ParallelFlow.class, Level.DEBUG)) {
            final WorkReport report = workflow.startDefaultWorkflow();
            return new Run(workflow, report, log);
        }
    }

    /** TP-7: sequential: PSM validation runs once, after esm2psm (the PSM exists only then) and before psm2asm. */
    @Test
    void sequentialModeValidatesPsmAfterEsm2PsmAndBeforePsm2Asm() throws Exception {
        final Run run = run(true, false);

        assertThat(run.report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(run.workflow.getMetrics().getInvocationCounts().get("PsmValidationWork"), equalTo(1));
        assertEquals(1, run.log.count(PSM_VALIDATION), run.log.messages().toString());
        assertThat(run.log.indexOf(PSM_VALIDATION), greaterThan(-1));
        assertThat(run.log.indexOf(PSM_TO_ASM), greaterThan(run.log.indexOf(PSM_VALIDATION)));
        assertTrue(run.workflow.getTransformationContext().getByClass(PsmModel.class).isPresent());
        assertTrue(run.workflow.getTransformationContext().getByClass(AsmModel.class).isPresent());
    }

    /** TP-8: parallel: the "PSM Validations" phase runs after "Parallel ESM Transformations", before "Parallel PSM Transformations". */
    @Test
    void parallelModeRunsPsmValidationsPhaseBetweenEsmAndPsmTransformations() throws Exception {
        final Run run = run(true, true);

        assertThat(run.report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(run.workflow.getMetrics().getInvocationCounts().get("PsmValidationWork"), equalTo(1));
        assertEquals(1, run.log.count(PSM_VALIDATION), run.log.messages().toString());

        final int validations = run.log.indexOf(PHASE_CALL + "Parallel Validations'");
        final int esmTransformations = run.log.indexOf(PHASE_CALL + "Parallel ESM Transformations'");
        final int psmValidations = run.log.indexOf(PHASE_CALL + "PSM Validations'");
        final int psmTransformations = run.log.indexOf(PHASE_CALL + "Parallel PSM Transformations'");
        assertThat(validations, greaterThan(-1));
        assertThat(esmTransformations, greaterThan(validations));
        assertThat(psmValidations, greaterThan(esmTransformations));
        assertThat(psmTransformations, greaterThan(psmValidations));

        // PSM validation is no member of the "Parallel Validations" phase any more
        assertFalse(run.log.messages().get(validations).contains("PsmValidation"), run.log.messages().get(validations));
        assertTrue(run.log.messages().get(psmValidations).contains("PsmValidation"), run.log.messages().get(psmValidations));
        assertThat(run.log.indexOf(PSM_VALIDATION), greaterThan(psmValidations));
        assertThat(run.log.indexOf(PSM_VALIDATION), lessThan(run.log.indexOf(PSM_TO_ASM)));
    }

    /** TP-9: validateModels=false: no PSM validation work runs, the outputs are produced as before. */
    @Test
    void validationDisabledRunsNoPsmValidation() throws Exception {
        for (boolean parallel : new boolean[]{false, true}) {
            final Run run = run(false, parallel);

            assertThat(run.report.getStatus(), equalTo(WorkStatus.COMPLETED));
            assertFalse(run.workflow.getMetrics().getInvocationCounts().containsKey("PsmValidationWork"), "parallel=" + parallel);
            assertFalse(run.workflow.getMetrics().getInvocationCounts().containsKey("EsmValidationWork"), "parallel=" + parallel);
            assertEquals(0, run.log.count(PSM_VALIDATION));
            assertTrue(run.workflow.getTransformationContext().getByClass(PsmModel.class).isPresent());
            assertTrue(run.workflow.getTransformationContext().getByClass(AsmModel.class).isPresent());
        }
    }
}
