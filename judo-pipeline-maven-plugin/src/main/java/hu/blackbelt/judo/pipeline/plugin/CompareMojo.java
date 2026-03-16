package hu.blackbelt.judo.pipeline.plugin;

/*-
 * #%L
 * Judo :: Pipeline :: Maven :: Plugin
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

import hu.blackbelt.judo.pipeline.ComparisonMode;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;

import java.io.File;

/**
 * Compares ETL and Zeta transformation outputs to verify equivalence.
 * <p>
 * Runs the pipeline in both ETL and Zeta modes and compares the resulting models.
 * Useful for validating that Zeta transformations produce the same output as the ETL baseline.
 * <p>
 * Comparison modes:
 * <ul>
 *   <li>{@code STRICT} — exact match required (including XMI IDs and ordering)</li>
 *   <li>{@code STRUCTURAL} — ignores XMI IDs and element ordering</li>
 *   <li>{@code LENIENT} — ignores minor formatting differences</li>
 * </ul>
 */
@Mojo(
    name = "compare",
    defaultPhase = LifecyclePhase.VERIFY,
    requiresDependencyResolution = ResolutionScope.COMPILE,
    threadSafe = true
)
public class CompareMojo extends AbstractMojo {

    /**
     * The Maven project.
     */
    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    /**
     * Path to the pipeline configuration YAML file.
     */
    @Parameter(property = "pipeline.config", defaultValue = "${project.basedir}/pipeline.yaml")
    private File config;

    /**
     * Comparison mode: {@code STRICT}, {@code STRUCTURAL}, or {@code LENIENT}.
     * Defaults to {@code STRUCTURAL}.
     */
    @Parameter(property = "pipeline.comparisonMode", defaultValue = "STRUCTURAL")
    private String comparisonMode;

    /**
     * Base directory for resolving relative model file paths.
     */
    @Parameter(property = "pipeline.basedir", defaultValue = "${project.basedir}")
    private File basedir;

    /**
     * Output results as JSON to stdout.
     */
    @Parameter(property = "pipeline.json", defaultValue = "false")
    private boolean json;

    /**
     * Skip plugin execution.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    /**
     * Fail the build when differences are found.
     * Defaults to {@code true}.
     */
    @Parameter(property = "pipeline.failOnError", defaultValue = "true")
    private boolean failOnError;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline compare skipped (pipeline.skip=true)");
            return;
        }

        // Validate comparison mode
        ComparisonMode mode;
        try {
            mode = ComparisonMode.valueOf(comparisonMode.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new MojoExecutionException(
                "Invalid comparison mode: '" + comparisonMode + "'. Valid values: STRICT, STRUCTURAL, LENIENT");
        }

        getLog().info("Pipeline comparison mode: " + mode);
        getLog().info("Config: " + (config != null ? config.getAbsolutePath() : "none"));

        // TODO: Implement full ETL vs Zeta comparison when both engines are available.
        // This requires:
        // 1. Execute pipeline with ETL engine → collect model outputs
        // 2. Execute pipeline with Zeta engine → collect model outputs
        // 3. Compare outputs using selected ComparisonMode
        // 4. Report differences

        getLog().warn("Pipeline comparison is not yet fully implemented. "
            + "Zeta transformations are stubs pending judo-zeta dependency availability.");
        getLog().info("Comparison goal registered with mode: " + mode);
    }
}
