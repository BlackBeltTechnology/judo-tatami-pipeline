package hu.blackbelt.judo.pipeline.generators;

/*-
 * #%L
 * Judo :: Pipeline :: Generators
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

import hu.blackbelt.judo.pipeline.GeneratorAdapter;
import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;

import java.io.File;
import java.util.Map;

/**
 * Extended adapter interface for typed generator engine implementations.
 * <p>
 * Bridges the generic {@link GeneratorAdapter} SPI with engine-specific execution
 * (ESM, PSM, JSL, UI generators). Implementations translate {@link GeneratorConfig}
 * into the engine-specific parameter object and invoke the underlying generator.
 *
 * @param <T> the discriminator type (e.g., {@code ActorType}, {@code Application})
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public interface GeneratorEngineAdapter<T> extends GeneratorAdapter {

    /**
     * Returns true if this adapter supports the given template name.
     * Implementations should match on well-known template names
     * (e.g., {@code "judo-esm-fullstack-project-template"}).
     *
     * @param template the template name from {@link GeneratorConfig#getTemplate()}
     * @return true if this adapter handles the template
     */
    @Override
    boolean supports(String template);

    /**
     * Generates code from the given configuration and optional model context.
     * <p>
     * The {@code context} parameter carries the resolved models map
     * ({@code Map<String, Object>}) produced by the transformation pipeline.
     * Implementations extract the relevant model (e.g., EsmModel, PsmModel)
     * from this context.
     *
     * @param config  generator configuration from pipeline.yaml
     * @param context map of named models or null when running standalone
     * @return the generation result with status and artifact list
     */
    @Override
    GeneratorResult generate(GeneratorConfig config, Object context);

    /**
     * Resolves the target directory file for the given discriminator element.
     * <p>
     * Default: uses {@link GeneratorConfig#getTargetDirectory()} as the base,
     * creating a sub-directory named after the discriminator element.
     *
     * @param config      the generator configuration
     * @param discriminator the discriminator element (actor type, application, etc.)
     * @param baseDir     the project base directory for relative path resolution
     * @return the resolved target directory
     */
    default File resolveTargetDir(GeneratorConfig config, T discriminator, File baseDir) {
        String target = config.getTargetDirectory();
        File base = (target != null && !target.isEmpty())
            ? new File(target)
            : new File(baseDir, "target/generated-sources");
        if (!base.isAbsolute()) {
            base = new File(baseDir, base.getPath());
        }
        return base;
    }

    /**
     * Returns a failure result with the given error message.
     */
    default GeneratorResult failResult(String errorMessage) {
        return GeneratorResult.builder()
            .status(GeneratorStatus.FAILED)
            .errorMessage(errorMessage)
            .build();
    }

    /**
     * Returns a success result with the given artifact list.
     */
    default GeneratorResult successResult(java.util.List<String> artifacts) {
        return GeneratorResult.builder()
            .status(GeneratorStatus.SUCCESS)
            .artifacts(artifacts)
            .build();
    }
}
