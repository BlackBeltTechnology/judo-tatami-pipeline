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
import hu.blackbelt.judo.pipeline.PipelineAggregator;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineError;
import hu.blackbelt.judo.pipeline.PipelineResult;
import hu.blackbelt.judo.pipeline.PipelineStatus;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Executes the full JUDO transformation pipeline using pipeline.yaml configuration.
 * <p>
 * Reads configuration from {@code pipeline.yaml} (by default in the project base directory),
 * applies any parameter overrides, and executes all enabled stages followed by generators.
 * <p>
 * Parameter priority: CLI &gt; YAML &gt; POM defaults.
 */
@Mojo(
    name = "execute",
    defaultPhase = LifecyclePhase.COMPILE,
    requiresDependencyResolution = ResolutionScope.COMPILE,
    threadSafe = true
)
public class PipelineMojo extends AbstractMojo {

    /**
     * The Maven project.
     */
    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    /**
     * Path to the pipeline configuration YAML file.
     * Defaults to {@code ${project.basedir}/pipeline.yaml}.
     */
    @Parameter(property = "pipeline.config", defaultValue = "${project.basedir}/pipeline.yaml")
    private File config;

    /**
     * Override the transformation engine for all stages.
     * Valid values: {@code ETL}, {@code ZETA}.
     * If not set, uses the value from pipeline.yaml.
     */
    @Parameter(property = "pipeline.engine")
    private String engine;

    /**
     * Execute only a single named stage (e.g., {@code esm2psm}, {@code psm2asm}, {@code asm2rdbms}).
     * If not set, all enabled stages are executed.
     */
    @Parameter(property = "pipeline.stage")
    private String stage;

    /**
     * Override the parallel execution setting.
     * If not set, uses the value from pipeline.yaml (default: true).
     */
    @Parameter(property = "pipeline.parallel")
    private Boolean parallel;

    /**
     * Base directory for resolving relative model file paths.
     * Defaults to {@code ${project.basedir}}.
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
     * Set {@code -Dpipeline.skip=true} to skip.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    /**
     * Fail the build on pipeline failure.
     * Defaults to {@code true}. Set to {@code false} to continue build on pipeline failure.
     */
    @Parameter(property = "pipeline.failOnError", defaultValue = "true")
    private boolean failOnError;

    /**
     * Write per-module JSON result to {@code ${project.build.directory}/pipeline-result.json}.
     * Enables multi-module result aggregation via the {@code aggregate} goal.
     * Defaults to {@code true}.
     */
    @Parameter(property = "pipeline.writeResult", defaultValue = "true")
    private boolean writeResult;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline execution skipped (pipeline.skip=true)");
            return;
        }

        getLog().info("Executing JUDO Pipeline: " + (config != null ? config.getAbsolutePath() : "no config"));

        // 1. Load YAML config
        PipelineConfig pipelineConfig = loadConfig();

        // 2. Apply CLI overrides (engine, parallel)
        pipelineConfig = applyOverrides(pipelineConfig);

        // 3. Build aggregator
        PipelineAggregator aggregator = PipelineAggregator.builder()
            .config(pipelineConfig)
            .build();

        // 4. Execute (single stage or full pipeline)
        PipelineResult result;
        try {
            if (stage != null && !stage.trim().isEmpty()) {
                getLog().info("Executing single stage: " + stage);
                var stageResult = aggregator.executeStage(stage.trim());
                result = PipelineResult.builder()
                    .status(stageResult.getStatus())
                    .executionResults(java.util.List.of(stageResult))
                    .generatorResults(java.util.Collections.emptyList())
                    .errors(java.util.Collections.emptyList())
                    .build();
            } else {
                result = aggregator.execute();
            }
        } catch (IllegalArgumentException e) {
            throw new MojoExecutionException("Invalid pipeline configuration: " + e.getMessage(), e);
        } catch (UnsupportedOperationException e) {
            throw new MojoExecutionException("Pipeline stage not implemented: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new MojoExecutionException("Pipeline execution failed: " + e.getMessage(), e);
        }

        // 5. Report results
        reportResult(result);

        // 5b. Write per-module result JSON for multi-module aggregation
        if (writeResult) {
            writeModuleResult(result);
        }

        // 6. Fail build on pipeline failure
        if (result.getStatus() == PipelineStatus.FAILED && failOnError) {
            StringBuilder msg = new StringBuilder("Pipeline execution FAILED");
            if (!result.getErrors().isEmpty()) {
                msg.append(":\n");
                for (PipelineError error : result.getErrors()) {
                    msg.append("  [").append(error.getCategory()).append("] ")
                       .append(error.getLocation() != null ? error.getLocation() + ": " : "")
                       .append(error.getMessage()).append("\n");
                }
            }
            throw new MojoFailureException(msg.toString().trim());
        }
    }

    /**
     * Loads the pipeline configuration from YAML.
     * Returns empty config if no file exists (allows running without pipeline.yaml in test scenarios).
     */
    private PipelineConfig loadConfig() throws MojoExecutionException {
        if (config == null || !config.exists()) {
            if (config != null) {
                getLog().warn("Pipeline config file not found: " + config.getAbsolutePath()
                    + " — using default empty configuration");
            }
            return PipelineConfig.builder().build();
        }

        // Collect Maven project properties for ${...} expansion
        Map<String, String> properties = buildPropertyMap();

        try {
            Path configPath = config.toPath();
            getLog().debug("Loading pipeline config from: " + configPath);
            return YamlConfigLoader.load(configPath, properties);
        } catch (ConfigException e) {
            throw new MojoExecutionException(
                "Failed to load pipeline configuration from " + config.getAbsolutePath()
                + ": " + e.getMessage(), e);
        }
    }

    /**
     * Builds a property map from Maven project properties for ${property.name} expansion in YAML.
     */
    private Map<String, String> buildPropertyMap() {
        Map<String, String> props = new HashMap<>();
        if (project != null) {
            props.put("project.basedir", project.getBasedir().getAbsolutePath());
            props.put("project.build.directory", project.getBuild().getDirectory());
            props.put("project.version", project.getVersion());
            props.put("project.artifactId", project.getArtifactId());
            props.put("project.groupId", project.getGroupId());

            // Include all Maven project properties
            if (project.getProperties() != null) {
                for (Map.Entry<Object, Object> entry : project.getProperties().entrySet()) {
                    props.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }
        return props;
    }

    /**
     * Applies CLI parameter overrides on top of YAML config.
     * Priority: CLI parameter > YAML value.
     */
    private PipelineConfig applyOverrides(PipelineConfig loaded) throws MojoExecutionException {
        PipelineConfig.Builder builder = PipelineConfig.builder()
            .stages(loaded.getStages())
            .generators(loaded.getGenerators())
            .validation(loaded.getValidation())
            .metrics(loaded.getMetrics())
            .properties(loaded.getProperties());

        // Engine override
        if (engine != null && !engine.trim().isEmpty()) {
            try {
                TransformationEngine overrideEngine = TransformationEngine.valueOf(engine.trim().toUpperCase());
                getLog().info("Engine override: " + overrideEngine);
                builder.engine(overrideEngine);
            } catch (IllegalArgumentException e) {
                throw new MojoExecutionException(
                    "Invalid engine value '" + engine + "'. Valid values: ETL, ZETA");
            }
        } else {
            builder.engine(loaded.getEngine());
        }

        // Parallel override
        if (parallel != null) {
            getLog().debug("Parallel override: " + parallel);
            builder.parallel(parallel);
        } else {
            builder.parallel(loaded.isParallel());
        }

        return builder.build();
    }

    private void reportResult(PipelineResult result) {
        if (json) {
            printJsonResult(result);
        } else {
            printTextResult(result);
        }
    }

    private void printTextResult(PipelineResult result) {
        getLog().info("Pipeline status: " + result.getStatus());
        getLog().info("Stages executed: " + result.getExecutionResults().size());
        getLog().info("Generators run: " + result.getGeneratorResults().size());

        if (!result.getErrors().isEmpty()) {
            getLog().warn("Errors encountered:");
            for (PipelineError error : result.getErrors()) {
                getLog().warn("  [" + error.getCategory() + "] "
                    + (error.getLocation() != null ? error.getLocation() + ": " : "")
                    + error.getMessage());
            }
        }
    }

    private void printJsonResult(PipelineResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"status\": \"").append(result.getStatus()).append("\",\n");
        sb.append("  \"stagesExecuted\": ").append(result.getExecutionResults().size()).append(",\n");
        sb.append("  \"generatorsRun\": ").append(result.getGeneratorResults().size()).append(",\n");
        sb.append("  \"errors\": [");
        if (!result.getErrors().isEmpty()) {
            sb.append("\n");
            for (int i = 0; i < result.getErrors().size(); i++) {
                PipelineError error = result.getErrors().get(i);
                sb.append("    { \"category\": \"").append(error.getCategory()).append("\"");
                if (error.getLocation() != null) {
                    sb.append(", \"location\": \"").append(error.getLocation()).append("\"");
                }
                sb.append(", \"message\": \"").append(escapeJson(error.getMessage())).append("\" }");
                if (i < result.getErrors().size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ");
        }
        sb.append("]\n}");
        System.out.println(sb);
    }

    /**
     * Writes a minimal per-module result JSON to {@code target/pipeline-result.json}.
     * The {@link AggregateMojo} reads these files to produce a cross-module summary.
     */
    private void writeModuleResult(PipelineResult result) {
        if (project == null) return;

        File buildDir = new File(project.getBuild().getDirectory());
        buildDir.mkdirs();

        File resultFile = new File(buildDir, "pipeline-result.json");

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"artifactId\": \"").append(escapeJson(project.getArtifactId())).append("\",\n");
        sb.append("  \"status\": \"").append(result.getStatus()).append("\",\n");
        sb.append("  \"stagesExecuted\": ").append(result.getExecutionResults().size()).append(",\n");
        sb.append("  \"generatorsRun\": ").append(result.getGeneratorResults().size()).append(",\n");
        sb.append("  \"errorCount\": ").append(result.getErrors().size()).append(",\n");
        sb.append("  \"errors\": [");
        if (!result.getErrors().isEmpty()) {
            sb.append("\n");
            for (int i = 0; i < result.getErrors().size(); i++) {
                PipelineError error = result.getErrors().get(i);
                sb.append("    { \"category\": \"").append(escapeJson(error.getCategory().name())).append("\"");
                if (error.getLocation() != null) {
                    sb.append(", \"location\": \"").append(escapeJson(error.getLocation())).append("\"");
                }
                sb.append(", \"message\": \"").append(escapeJson(error.getMessage())).append("\" }");
                if (i < result.getErrors().size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("  ");
        }
        sb.append("]\n}");

        try {
            Files.write(resultFile.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            getLog().debug("Wrote pipeline result to: " + resultFile.getAbsolutePath());
        } catch (IOException e) {
            getLog().warn("Could not write pipeline result file: " + e.getMessage());
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
