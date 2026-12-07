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
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EContentAdapter;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * TP-36 (JNG-6461): a parallel YAML pipeline run leaves the shared models with single adapters. One measure-change
 * content adapter on the measure ResourceSet (judo-meta-expression-asm singleton dispatcher), and one
 * {@code EsmModelCache} content adapter on the ESM root, installed single-threaded before the phases are built (the
 * pre-warm in {@code AbstractPipelineWorkflow.startPipeline}) and kept for the whole run (idempotent registration in
 * judo-meta-esm). See change: adopt-yaml-pipeline.
 */
@DisplayName("TP-36: parallel pipeline keeps single adapters on the shared ESM and measure models")
class ParallelSharedModelAdaptersTest {

    private static final String ESM_CACHE_ADAPTER = "EsmModelCache$CacheContentAdapterForResourceSet";

    /** Captures the ESM cache adapters while the phases are built, i.e. before any work runs. */
    private static final class CapturingWorkflow extends ZetaPipelineWorkflow {
        List<Adapter> esmCacheAdaptersAtBuild;

        CapturingWorkflow(PipelineParameters parameters, EsmModel esmModel, TransformationContext context) {
            super(parameters, esmModel, context);
        }

        @Override
        protected Work createEsm2PsmWork() {
            EsmModel esm = transformationContext.getByClass(EsmModel.class).orElseThrow();
            esmCacheAdaptersAtBuild = esmCacheAdapters(esmRoot(esm));
            return super.createEsm2PsmWork();
        }
    }

    /**
     * Northwind ESM in a new ResourceSet, as the plugin loads it from a file: the built demo model already carries
     * an EsmModelCache adapter (its construction uses the cache), a freshly loaded one does not.
     */
    private static EsmModel freshNorthwindEsm() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NorthwindEsmModel.fullDemo().saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().validateModel(false)
                .inputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assertThat(esmCacheAdapters(esmRoot(esm))).as("freshly loaded ESM has no EsmModelCache adapter").isEmpty();
        return esm;
    }

    private static EObject esmRoot(EsmModel esm) {
        return esm.getResource().getContents().get(0);
    }

    private static List<Adapter> esmCacheAdapters(Notifier notifier) {
        return notifier.eAdapters().stream()
                .filter(a -> a.getClass().getName().endsWith(ESM_CACHE_ADAPTER))
                .collect(Collectors.toList());
    }

    private static long contentAdapters(Notifier notifier) {
        return notifier.eAdapters().stream().filter(EContentAdapter.class::isInstance).count();
    }

    @Test
    @DisplayName("Northwind, parallel, validation off: one measure adapter, one ESM cache adapter from the pre-warm")
    void parallelRunLeavesSingleAdapters() throws Exception {
        PipelineParameters parameters = PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .modelVersion("1.0.0")
                .runInParallel(true)
                .validateModels(false)
                .build();
        EsmModel esm = freshNorthwindEsm();
        TransformationContext context = new TransformationContext(null);
        CapturingWorkflow workflow = new CapturingWorkflow(parameters, esm, context);

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        MeasureModel measure = context.getByClass(MeasureModel.class).orElseThrow();
        List<Adapter> afterRun = esmCacheAdapters(esmRoot(esm));
        SoftAssertions.assertSoftly(softly -> {
            softly.assertThat(contentAdapters(measure.getResourceSet()))
                    .as("measure-change content adapters on the measure ResourceSet")
                    .isEqualTo(1);
            softly.assertThat(afterRun).as("EsmModelCache content adapters on the ESM root after the run").hasSize(1);
            softly.assertThat(workflow.esmCacheAdaptersAtBuild)
                    .as("EsmModelCache adapter on the ESM root when the phases are built (single-threaded pre-warm)")
                    .hasSize(1);
            if (afterRun.size() == 1 && workflow.esmCacheAdaptersAtBuild.size() == 1) {
                softly.assertThat(afterRun.get(0))
                        .as("the pre-warmed EsmModelCache adapter is kept for the whole run")
                        .isSameAs(workflow.esmCacheAdaptersAtBuild.get(0));
            }
        });
    }
}
