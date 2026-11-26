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

import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.tatami.core.workflow.work.MetricsCollector;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;

/**
 * Engine-free hook that creates the Work of one configured generator.
 * <p>
 * {@code AbstractPipelineWorkflow} finds the implementation with {@link java.util.ServiceLoader} (registered in
 * {@code META-INF/services} of {@code judo-tatami-workflow-pipeline-generator}) when the pipeline has enabled
 * generators, and places the created Works into the flow. This interface lives in the OSGi bundle so that the
 * bundle needs no generator engine, Handlebars, ClassGraph or Epsilon package.
 * <p>
 * The created Work must report {@code COMPLETED} to the flow even when its generator fails, and record its own
 * outcome in the {@link GeneratorResults} of the context (a failed generator must not stop the transformations).
 * See change: yaml-pipeline-generators.
 */
public interface GeneratorWorkFactory {

    /**
     * Creates the Work of one generator. The work name must be unique within the workflow.
     *
     * @param config  the generator configuration, never null
     * @param context the transformation context that holds the models and the {@link GeneratorResults}
     * @param metrics the metrics collector of the run, may be null
     * @return the Work
     */
    Work create(GeneratorWorkConfig config, TransformationContext context, MetricsCollector metrics);
}
