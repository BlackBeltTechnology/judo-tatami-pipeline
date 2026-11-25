package hu.blackbelt.judo.tatami.workflow.pipeline.generator;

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
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test support: the Northwind ESM and the PSM / UI models of its esm2psm / esm2ui stages, built once per JVM and shared
 * (the generators only read them). {@link #context()} gives a fresh {@code TransformationContext} holding them.
 * See change: yaml-pipeline-generators.
 */
final class NorthwindModels {

    private static EsmModel esm;
    private static PsmModel psm;
    private static UiModel ui;

    private NorthwindModels() {
    }

    private static synchronized void build() throws Exception {
        if (esm != null) {
            return;
        }
        PipelineParameters parameters = PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .modelVersion("1.0.0")
                .ignorePsm2Asm(true)
                .ignorePsm2Measure(true)
                .ignoreAsm2Rdbms(true)
                .ignoreAsm2Keycloak(true)
                .ignoreRdbms2Liquibase(true)
                .ignoreAsm2Expression(true)
                .ignoreAsm2Query(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true)
                .runInParallel(false)
                .build();
        TransformationContext context = new TransformationContext(null);
        // NorthwindEsmModel.fullDemo() would validate with Epsilon; the generator tests run on an Epsilon-free class path
        // (D1a, TP-24), so the model is only loaded - the Zeta esm2psm / esm2ui stages work on the loaded model
        EsmModel source = EsmModel.loadEsmModel(EsmModel.LoadArguments.esmLoadArgumentsBuilder()
                .uri(org.eclipse.emf.common.util.URI.createURI(NorthwindEsmModel.getNorthwindEsmModelUri().toString())));
        assertThat(new ZetaPipelineWorkflow(parameters, source, context).startPipeline().getStatus())
                .isEqualTo(WorkStatus.COMPLETED);
        psm = context.getByClass(PsmModel.class).orElseThrow();
        ui = context.getByClass(UiModel.class).orElseThrow();
        esm = source;
    }

    /** A fresh context with the ESM, PSM and UI model of Northwind. */
    static TransformationContext context() throws Exception {
        build();
        TransformationContext context = new TransformationContext("northwind");
        context.put(esm);
        context.put(psm);
        context.put(ui);
        return context;
    }

    static synchronized EsmModel esm() throws Exception {
        build();
        return esm;
    }

    static synchronized PsmModel psm() throws Exception {
        build();
        return psm;
    }

    static synchronized UiModel ui() throws Exception {
        build();
        return ui;
    }
}
