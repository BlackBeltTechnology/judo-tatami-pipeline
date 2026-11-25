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
 * The {@link GeneratorWorkFactory} of this module: creates a {@link GeneratorWork} per configured generator.
 * Registered in {@code META-INF/services/hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWorkFactory},
 * so {@code AbstractPipelineWorkflow} finds it with {@link java.util.ServiceLoader} as soon as this jar is on the
 * class path. See change: yaml-pipeline-generators.
 */
public class DefaultGeneratorWorkFactory implements GeneratorWorkFactory {

    @Override
    public Work create(GeneratorWorkConfig config, TransformationContext context, MetricsCollector metrics) {
        return new GeneratorWork(config, context, metrics);
    }
}
