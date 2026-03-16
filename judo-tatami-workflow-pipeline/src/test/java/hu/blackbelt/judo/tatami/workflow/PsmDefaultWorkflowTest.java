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

import static hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave.saveModels;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static hu.blackbelt.judo.tatami.workflow.PsmTestModel.*;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import hu.blackbelt.judo.meta.psm.runtime.PsmModel.PsmValidationException;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;

public class PsmDefaultWorkflowTest {

    PsmDefaultWorkflow defaultWorkflow;

    public static final File TARGET_TEST_CLASSES = new File("target/test-classes/psm");

    public static final String TARGET_CLASSES = "target/test-classes/psm";

    public static final List<String> DIALECT_LIST = new ArrayList<>(Arrays.asList("hsqldb", "oracle"));

    private WorkReport workReport;

    private File asmModel;
    private File measureModel;
    private List<File> rdbmsModels = new ArrayList<>();
    private File keycloakModel;
    private List<File> liquibaseModels = new ArrayList<>();
    private File psm2asmTransformationTrace;
    private File psm2measureTransformationTrace;
    private List<File> asm2rdbmsTransformationTraces = new ArrayList<>();

        @BeforeEach
    void setUp() throws IOException, PsmValidationException {

        createPsmModelelAndSave();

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

        defaultWorkflow = new PsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .psmModelSourceURI(new File(FILE_LOCATION).toURI())
                .dialectList(DIALECT_LIST));
        workReport = defaultWorkflow.startDefaultWorkflow();
        saveModels(defaultWorkflow.getTransformationContext(), TARGET_TEST_CLASSES, DIALECT_LIST);
    }

    @Test
    void testDefaultWorkflow() {

        assertThat(workReport.getStatus(), equalTo(WorkStatus.COMPLETED));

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
}
