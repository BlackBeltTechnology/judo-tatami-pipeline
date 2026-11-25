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

import hu.blackbelt.judo.pipeline.ConfigException;
import hu.blackbelt.judo.pipeline.ConfigValidator;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineError;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.pipeline.core.ConfigTranslator;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorReport;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates the pipeline configuration file (pipeline.yaml) without executing any transformations.
 * <p>
 * Useful for CI/CD pre-checks, detecting configuration errors early, and verifying
 * that stage names, engine values, and generator templates are valid.
 */
@Mojo(
    name = "validate",
    defaultPhase = LifecyclePhase.VALIDATE,
    threadSafe = true
)
public class ValidateMojo extends AbstractMojo {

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
     * Skip plugin execution.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    /**
     * Fail the build when configuration validation errors are found.
     * Defaults to {@code true}.
     */
    @Parameter(property = "pipeline.failOnError", defaultValue = "true")
    private boolean failOnError;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline validate skipped (pipeline.skip=true)");
            return;
        }

        if (config == null || !config.exists()) {
            getLog().debug("No pipeline.yaml found at: "
                + (config != null ? config.getAbsolutePath() : "null") + " — skipping validation");
            return;
        }

        getLog().info("Validating pipeline configuration: " + config.getAbsolutePath());

        Map<String, String> properties = buildPropertyMap();

        PipelineConfig pipelineConfig;
        try {
            pipelineConfig = YamlConfigLoader.load(config.toPath(), properties);
        } catch (ConfigException e) {
            String msg = "Pipeline configuration is invalid: " + e.getMessage();
            if (failOnError) {
                throw new MojoFailureException(msg, e);
            }
            getLog().error(msg);
            return;
        }

        // Run structural validation
        List<PipelineError> validationErrors = ConfigValidator.validate(pipelineConfig);

        if (validationErrors.isEmpty()) {
            getLog().info("Pipeline configuration is valid.");
            getLog().info("  Engine: " + pipelineConfig.getEngine());
            getLog().info("  Stages: " + pipelineConfig.getStages().size());
            getLog().info("  Generators: " + pipelineConfig.getGenerators().size());
            logGenerators(pipelineConfig);
        } else {
            StringBuilder sb = new StringBuilder("Pipeline configuration validation failed:\n");
            for (PipelineError error : validationErrors) {
                String line = (error.getLocation() != null ? error.getLocation() + ": " : "")
                    + error.getMessage();
                sb.append("  - ").append(line).append("\n");
                getLog().error("  - " + line);
            }
            if (failOnError) {
                throw new MojoFailureException(sb.toString().trim());
            }
        }
    }

    /** One line per generator: engine, type, URI count, {@code after} and phase. */
    private void logGenerators(PipelineConfig pipelineConfig) {
        if (pipelineConfig.getGenerators().isEmpty()) {
            return;
        }
        try {
            for (GeneratorWorkConfig generator : ConfigTranslator.toPipelineParameters(pipelineConfig).getGenerators()) {
                getLog().info("    " + GeneratorReport.describe(generator));
            }
        } catch (RuntimeException e) {
            getLog().warn("  Could not describe the generators: " + e.getMessage());
        }
    }

    private Map<String, String> buildPropertyMap() {
        Map<String, String> props = new HashMap<>();
        if (project != null) {
            props.put("project.basedir", project.getBasedir().getAbsolutePath());
            props.put("project.build.directory", project.getBuild().getDirectory());
            props.put("project.version", project.getVersion());
            props.put("project.artifactId", project.getArtifactId());
            props.put("project.groupId", project.getGroupId());
            if (project.getProperties() != null) {
                for (Map.Entry<Object, Object> entry : project.getProperties().entrySet()) {
                    props.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }
        return props;
    }
}
