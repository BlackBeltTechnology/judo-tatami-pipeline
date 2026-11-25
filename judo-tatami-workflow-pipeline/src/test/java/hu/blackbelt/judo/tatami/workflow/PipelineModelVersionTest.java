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


import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Where the pipeline workflows replace the ESM version placeholder (the shared {@code AbstractPipelineWorkflow}):
 * a concrete or null root version is kept, the Epsilon workflow replaces it at construction.
 * See change: yaml-pipeline-output-parity (TP-7, TP-8).
 */
@DisplayName("Pipeline workflows: ESM model version")
class PipelineModelVersionTest {

    private static EsmModel esm() throws Exception {
        return NorthwindEsmModel.fullDemo();
    }

    private static Model root(EsmModel esm) {
        return esm.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst().orElseThrow();
    }

    private static PipelineParameters parameters(String modelVersion) {
        return PipelineParameters.pipelineParameters()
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
                .ignoreEsm2Ui(true)
                .runInParallel(false)
                .build();
    }

    @Test
    @DisplayName("TP-7 a concrete ESM root version wins over the configured one, a null one stays null; no exception")
    void concreteOrNullEsmVersionIsKept() throws Exception {
        EsmModel concrete = esm();
        root(concrete).setVersion("3.1.4");
        ZetaPipelineWorkflow zetaConcrete = new ZetaPipelineWorkflow(parameters("9.9.9"), concrete, new TransformationContext(null));
        zetaConcrete.startPipeline();
        assertThat(root(concrete).getVersion()).isEqualTo("3.1.4");
        assertThat(zetaConcrete.getTransformationContext().getByClass(EsmModel.class).orElseThrow()).isSameAs(concrete);

        EsmModel nullVersion = esm();
        root(nullVersion).setVersion(null);
        ZetaPipelineWorkflow zetaNull = new ZetaPipelineWorkflow(parameters("9.9.9"), nullVersion, new TransformationContext(null));
        assertThat(root(nullVersion).getVersion()).as("kept null, no NPE at load").isNull();
        zetaNull.startPipeline();
        assertThat(root(nullVersion).getVersion()).isNull();
    }

    @Test
    @DisplayName("the Zeta workflow replaces the placeholder with the configured version at construction")
    void zetaReplacesPlaceholderAtConstruction() throws Exception {
        EsmModel placeholder = esm();
        assertThat(root(placeholder).getVersion()).isEqualTo(WorkflowHelper.MODEL_VERSION_PLACEHOLDER);

        new ZetaPipelineWorkflow(parameters("1.2.3"), placeholder, new TransformationContext(null));

        assertThat(root(placeholder).getVersion()).isEqualTo("1.2.3");
    }

    @Test
    @DisplayName("TP-8 the Epsilon workflow replaces the placeholder at construction (no ETL run)")
    void epsilonReplacesPlaceholderAtConstruction() throws Exception {
        EsmModel placeholder = esm();
        assertThat(root(placeholder).getVersion()).isEqualTo(WorkflowHelper.MODEL_VERSION_PLACEHOLDER);
        TransformationContext ctx = new TransformationContext(null);

        new EpsilonPipelineWorkflow(parameters("1.2.3"), placeholder, ctx);

        EsmModel inContext = ctx.getByClass(EsmModel.class).orElseThrow();
        assertThat(root(inContext).getVersion()).isEqualTo("1.2.3");
    }

    @Test
    @DisplayName("an unset configured version becomes 1.0.0.<timestamp>_SNAPSHOT, a -SNAPSHOT one a timestamped snapshot")
    void unsetOrSnapshotVersionIsTimestamped() throws Exception {
        EsmModel unset = esm();
        new ZetaPipelineWorkflow(parameters(null), unset, new TransformationContext(null));
        assertThat(root(unset).getVersion()).matches("1\\.0\\.0\\.\\d{8}_\\d{6}_SNAPSHOT");

        EsmModel snapshot = esm();
        new ZetaPipelineWorkflow(parameters("2.0.0-SNAPSHOT"), snapshot, new TransformationContext(null));
        assertThat(root(snapshot).getVersion()).matches("2\\.0\\.0\\.\\d{8}_\\d{6}_SNAPSHOT");
    }
}
