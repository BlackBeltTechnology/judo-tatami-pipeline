package hu.blackbelt.judo.tatami.workflow;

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
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.PipelineStage;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;


import ch.qos.logback.classic.Level;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link DefaultWorkflowSave#saveModels} and the UI model: the failure of its save is logged (WARN with the file and
 * the exception) and does not stop the other saves. See change: yaml-pipeline-output-parity (TP-14).
 */
@DisplayName("DefaultWorkflowSave: UI model")
class UiModelSaveTest {

    @TempDir
    Path tempDir;

    /** A context holding the Northwind ESM and the UI model of its esm2ui stage (no other stage runs). */
    private static TransformationContext uiContext(String modelVersion) throws Exception {
        PipelineParameters parameters = PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .modelVersion(modelVersion)
                .ignoreEsm2Psm(true)
                .ignorePsm2Asm(true)
                .ignorePsm2Measure(true)
                .ignoreAsm2Rdbms(true)
                .ignoreAsm2Keycloak(true)
                .ignoreRdbms2Liquibase(true)
                .ignoreAsm2Expression(true)
                .ignoreAsm2Query(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true)
                .ignoreEsm2Ui(false)
                .runInParallel(false)
                .build();
        TransformationContext context = new TransformationContext(null);
        assertThat(new ZetaPipelineWorkflow(parameters, NorthwindEsmModel.fullDemo(), context).startPipeline().getStatus())
                .isEqualTo(WorkStatus.COMPLETED);
        assertThat(context.getByClass(UiModel.class)).as("esm2ui ran").isPresent();
        return context;
    }

    @Test
    @DisplayName("a UI model in the context is saved as <name>-ui.model and <name>-ui.json")
    void uiModelIsSaved() throws Exception {
        TransformationContext context = uiContext("1.2.3");
        File dir = Files.createDirectories(tempDir.resolve("ok")).toFile();

        DefaultWorkflowSave.saveModels(false, context, dir, List.of("hsqldb"));

        String name = context.getModelName();
        assertThat(new File(dir, name + "-esm.model")).isFile();
        assertThat(new File(dir, name + "-ui.model")).isFile().isNotEmpty();
        assertThat(new File(dir, name + "-ui.json")).isFile().isNotEmpty();
    }

    @Test
    @DisplayName("TP-14 a failing UI JSON export is logged as WARN naming <name>-ui.json and the exception; -ui.model and -esm.model are written")
    void uiJsonSaveFailureIsLoggedAndOtherModelsAreSaved() throws Exception {
        TransformationContext context = uiContext("1.2.3");
        String name = context.getModelName();
        File dir = Files.createDirectories(tempDir.resolve("broken")).toFile();
        // a directory at the JSON target: the JSON export fails after the .model was written
        Files.createDirectory(new File(dir, name + "-ui.json").toPath());

        try (WorkflowLogCapture log = new WorkflowLogCapture().capture(DefaultWorkflowSave.class, Level.WARN)) {
            DefaultWorkflowSave.saveModels(true, context, dir, List.of("hsqldb"));

            assertThat(log.messages()).as("the UI save failure is logged, not swallowed")
                    .anyMatch(m -> m.contains(name + "-ui.json") && m.contains("FileNotFoundException"));
        }

        assertThat(new File(dir, name + "-ui.model")).as("written before the failing JSON export").isFile().isNotEmpty();
        assertThat(new File(dir, name + "-esm.model")).isFile().isNotEmpty();
        assertThat(new File(dir, name + "-ui.json")).as("still the directory").isDirectory();
    }

    @Test
    @DisplayName("the UI save failure does not propagate with catchError=false either, and the other models are saved")
    void uiFailureDoesNotPropagate() throws Exception {
        TransformationContext context = uiContext("1.2.3");
        String name = context.getModelName();
        File dir = Files.createDirectories(tempDir.resolve("broken-strict")).toFile();
        Files.createDirectory(new File(dir, name + "-ui.json").toPath());

        DefaultWorkflowSave.saveModels(false, context, dir, List.of("hsqldb"));

        assertThat(new File(dir, name + "-ui.model")).isFile();
        assertThat(new File(dir, name + "-esm.model")).isFile();
    }

    @Test
    @DisplayName("no UI model in the context: no -ui file, no warning")
    void noUiModelNoFiles() throws Exception {
        EsmModel esm = NorthwindEsmModel.fullDemo();
        TransformationContext context = new TransformationContext(null);
        context.put(esm);
        context.setModelName("northwind");
        File dir = Files.createDirectories(tempDir.resolve("none")).toFile();

        try (WorkflowLogCapture log = new WorkflowLogCapture().capture(DefaultWorkflowSave.class, Level.WARN)) {
            DefaultWorkflowSave.saveModels(false, context, dir, List.of("hsqldb"));
            assertThat(log.messages()).noneMatch(m -> m.contains("UI model"));
        }

        assertThat(dir.list()).noneMatch(n -> n.contains("-ui."));
        assertThat(new File(dir, "northwind-esm.model")).isFile();
    }
}
