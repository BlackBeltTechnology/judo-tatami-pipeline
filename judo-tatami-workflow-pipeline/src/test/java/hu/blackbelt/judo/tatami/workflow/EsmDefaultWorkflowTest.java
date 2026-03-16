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
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSetupParameters;
import hu.blackbelt.judo.tatami.workflow.EsmDefaultWorkflow;
import hu.blackbelt.judo.tatami.workflow.WorkflowHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave.saveModels;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static hu.blackbelt.judo.tatami.workflow.EsmTestModel.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EsmDefaultWorkflowTest {

    EsmDefaultWorkflow defaultWorkflow;

    public static final File TARGET_TEST_CLASSES = new File("target/test-classes/esm");

    public static final String TARGET_CLASSES = "target/test-classes/esm";

    public static final List<String> DIALECT_LIST = new ArrayList<>(Arrays.asList("hsqldb", "oracle"));

    private WorkReport workReport;

    private File psmModel;
    private File asmModel;
    private File measureModel;
    private List<File> rdbmsModels = new ArrayList<>();
    private File keycloakModel;
    private List<File> liquibaseModels = new ArrayList<>();
    private File psm2asmTransformationTrace;
    private File psm2measureTransformationTrace;
    private List<File> asm2rdbmsTransformationTraces = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException, EsmModel.EsmValidationException {
        createEsmModelAndSave();

        psmModel = new File(TARGET_CLASSES, MODEL_NAME + "-psm.model");
        psmModel.delete();

        asmModel = new File(TARGET_CLASSES, MODEL_NAME + "-asm.model");
        asmModel.delete();
        measureModel = new File(TARGET_CLASSES, MODEL_NAME + "-measure.model");
        measureModel.delete();
        DIALECT_LIST.forEach(dialect -> rdbmsModels.add(new File(TARGET_CLASSES, MODEL_NAME + "-rdbms_" + dialect + ".model")));
        rdbmsModels.forEach(rdbmsModel -> rdbmsModel.delete());
        keycloakModel = new File(TARGET_CLASSES, MODEL_NAME + "-keycloak.model");
        keycloakModel.delete();
        DIALECT_LIST.forEach(dialect -> liquibaseModels.add(new File(TARGET_CLASSES, MODEL_NAME + "-liquibase_" + dialect + ".changelog.xml")));
        liquibaseModels.forEach(liquibaseModel -> liquibaseModel.delete());
        psm2asmTransformationTrace = new File(TARGET_CLASSES, MODEL_NAME + "-psm2asm.model");
        psm2asmTransformationTrace.delete();
        psm2measureTransformationTrace = new File(TARGET_CLASSES, MODEL_NAME + "-psm2measure.model");
        psm2measureTransformationTrace.delete();
        DIALECT_LIST.forEach(dialect -> asm2rdbmsTransformationTraces.add(new File(TARGET_CLASSES, MODEL_NAME + "-asm2rdbms_" + dialect + ".model")));
        asm2rdbmsTransformationTraces.forEach(asm2rdbmsTransformationTrace -> asm2rdbmsTransformationTrace.delete());

        defaultWorkflow = new EsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .esmModelSourceURI(new File(FILE_LOCATION).toURI())
                .dialectList(DIALECT_LIST));
        workReport = defaultWorkflow.startDefaultWorkflow();
        saveModels(defaultWorkflow.getTransformationContext(), TARGET_TEST_CLASSES, DIALECT_LIST);
    }



    @Test
    void testDefaultWorkflow() {

        assertThat(workReport.getStatus(), equalTo(WorkStatus.COMPLETED));

        assertTrue(psmModel.exists());
        assertTrue(asmModel.exists());
        assertTrue(measureModel.exists());
        rdbmsModels.forEach(rdbmsModel -> assertTrue(rdbmsModel.exists()));
        assertTrue(keycloakModel.exists());
        liquibaseModels.forEach(liquibaseModel -> assertTrue(liquibaseModel.exists()));

        assertTrue(psm2asmTransformationTrace.exists());
        assertTrue(psm2measureTransformationTrace.exists());
        asm2rdbmsTransformationTraces
                .forEach(asm2rdbmsTransformationTrace -> assertTrue(asm2rdbmsTransformationTrace.exists()));
    }

    @Test
    void testTrasformationContextLoad() {
        // Test reload
        defaultWorkflow = new EsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .esmModelSourceURI(new File(FILE_LOCATION).toURI())
                .dialectList(DIALECT_LIST));

        WorkflowHelper workflowHelper = new WorkflowHelper(defaultWorkflow);

        workflowHelper.loadEsmModel(null, new File(TARGET_CLASSES, MODEL_NAME + "-esm.model").toURI(), "1.0.0");

        workflowHelper.loadPsmModel(null, new File(TARGET_CLASSES, MODEL_NAME + "-psm.model").toURI(), "1.0.0");

        workflowHelper.loadMeasureModel(MODEL_NAME, null, new File(TARGET_CLASSES, MODEL_NAME + "-psm.model").toURI(), null,
                new File(TARGET_CLASSES, MODEL_NAME + "-psm2measure.model").toURI());

        workflowHelper.loadAsmModel(MODEL_NAME, null, new File(TARGET_CLASSES, MODEL_NAME + "-asm.model").toURI(), null,
                new File(TARGET_CLASSES, MODEL_NAME + "-psm2asm.model").toURI());

        workflowHelper.loadExpressionModel(MODEL_NAME, null, new File(TARGET_CLASSES, MODEL_NAME + "-expression.model").toURI());

        workflowHelper.loadScriptModel(MODEL_NAME, null, new File(TARGET_CLASSES, MODEL_NAME + "-script.model").toURI());

        workflowHelper.loadKeycloakModel(MODEL_NAME, null, new File(TARGET_CLASSES, MODEL_NAME + "-keycloak.model").toURI(), null,
                new File(TARGET_CLASSES, MODEL_NAME + "-asm2keycloak.model").toURI());

        workflowHelper.loadScriptOperation(null, new File(TARGET_CLASSES, MODEL_NAME + "-script2operation.jar").toURI());

        DIALECT_LIST.forEach(dialect ->
                workflowHelper.loadRdbmsModel(MODEL_NAME, dialect, null, new File(TARGET_CLASSES, MODEL_NAME + "-rdbms_" + dialect + ".model").toURI(),
                        null, new File(TARGET_CLASSES, MODEL_NAME + "-asm2rdbms_" + dialect + ".model").toURI()));

        DIALECT_LIST.forEach(dialect ->
                workflowHelper.loadLiquibaseModel(MODEL_NAME, dialect, null, new File(TARGET_CLASSES, MODEL_NAME + "-liquibase_" + dialect + ".changelog.xml").toURI()));

        workReport = defaultWorkflow.startDefaultWorkflow();
    }


    @Test
    void testTrasformationContextPartialLoad() {
        // Test reload
        defaultWorkflow = new EsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .esmModelSourceURI(new File(FILE_LOCATION).toURI())
                .dialectList(DIALECT_LIST));

        WorkflowHelper workflowHelper = new WorkflowHelper(defaultWorkflow);

        workflowHelper.loadEsmModel(null, new File(TARGET_CLASSES, MODEL_NAME + "-esm.model").toURI(), "1.0.0");

        workflowHelper.loadPsmModel(null, new File(TARGET_CLASSES, MODEL_NAME + "-psm.model").toURI(), "1.0.0");

        workflowHelper.loadAsmModel(MODEL_NAME, null, new File(TARGET_CLASSES, MODEL_NAME + "-asm.model").toURI(), null,
                new File(TARGET_CLASSES, MODEL_NAME + "-psm2asm.model").toURI());


        assertFalse(defaultWorkflow.getTransformationContext().getByClass(MeasureModel.class).isPresent());

        workReport = defaultWorkflow.startDefaultWorkflow();

        assertTrue(defaultWorkflow.getTransformationContext().getByClass(MeasureModel.class).isPresent());

    }
}
