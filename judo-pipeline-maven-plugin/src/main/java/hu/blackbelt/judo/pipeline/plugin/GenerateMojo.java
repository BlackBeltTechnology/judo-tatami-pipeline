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
import hu.blackbelt.judo.pipeline.GeneratorAdapter;
import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.PipelineConfig;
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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * Runs code generators configured in pipeline.yaml without executing transformation stages.
 * <p>
 * Loads generator configurations from pipeline.yaml and runs the specified generators.
 * Useful for regenerating code from existing models without re-running the full transformation pipeline.
 * <p>
 * Generator errors are non-fatal by default (build continues). Use {@code -Dpipeline.failOnError=true} to make them fatal.
 */
@Mojo(
    name = "generate",
    defaultPhase = LifecyclePhase.GENERATE_SOURCES,
    requiresDependencyResolution = ResolutionScope.COMPILE,
    threadSafe = true
)
public class GenerateMojo extends AbstractMojo {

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
     * Run only the named generator (by template name).
     * If not set, all configured generators are run.
     */
    @Parameter(property = "pipeline.generator")
    private String generator;

    /**
     * Override discriminator expression for the selected generator.
     */
    @Parameter(property = "pipeline.discriminator")
    private String discriminator;

    /**
     * Skip plugin execution.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    /**
     * Fail the build when a generator error occurs.
     * Defaults to {@code false} (generator errors are non-fatal).
     */
    @Parameter(property = "pipeline.failOnError", defaultValue = "false")
    private boolean failOnError;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline generate skipped (pipeline.skip=true)");
            return;
        }

        PipelineConfig pipelineConfig = loadConfig();
        List<GeneratorConfig> generatorsToRun = selectGenerators(pipelineConfig);

        if (generatorsToRun.isEmpty()) {
            getLog().info("No generators configured or selected.");
            return;
        }

        getLog().info("Running " + generatorsToRun.size() + " generator(s)...");

        // Discover adapters via ServiceLoader (or direct instantiation when registered)
        List<GeneratorAdapter> adapters = loadAdapters();

        int succeeded = 0;
        int failed = 0;
        List<String> failedNames = new ArrayList<>();

        for (GeneratorConfig genConfig : generatorsToRun) {
            String templateName = genConfig.getTemplate();
            getLog().info("  Generator: " + templateName);

            GeneratorAdapter adapter = adapters.stream()
                .filter(a -> a.supports(templateName))
                .findFirst()
                .orElse(null);

            if (adapter == null) {
                String msg = "No adapter found for generator template: " + templateName;
                if (failOnError) {
                    throw new MojoFailureException(msg);
                }
                getLog().warn(msg);
                failed++;
                failedNames.add(templateName);
                continue;
            }

            // Apply discriminator override if provided
            GeneratorConfig effectiveConfig = discriminator != null && !discriminator.isEmpty()
                ? GeneratorConfig.builder()
                    .engine(genConfig.getEngine())
                    .template(genConfig.getTemplate())
                    .discriminator(discriminator)
                    .targetDirectory(genConfig.getTargetDirectory())
                    .config(new HashMap<>(genConfig.getConfig()))
                    .build()
                : genConfig;

            GeneratorResult result = adapter.generate(effectiveConfig, null);

            if (result.getStatus() == GeneratorStatus.SUCCESS) {
                getLog().info("    [OK] " + templateName);
                succeeded++;
            } else {
                String errorMsg = "Generator failed: " + templateName
                    + (result.getErrorMessage() != null ? " — " + result.getErrorMessage() : "");
                if (failOnError) {
                    throw new MojoFailureException(errorMsg);
                }
                getLog().warn("    [FAILED] " + errorMsg);
                failed++;
                failedNames.add(templateName);
            }
        }

        getLog().info("Generators complete: " + succeeded + " succeeded, " + failed + " failed");
        if (failed > 0 && failOnError) {
            throw new MojoFailureException("Generator(s) failed: " + failedNames);
        }
    }

    private PipelineConfig loadConfig() throws MojoExecutionException {
        if (config == null || !config.exists()) {
            if (config != null) {
                getLog().warn("Pipeline config not found: " + config.getAbsolutePath());
            }
            return PipelineConfig.builder().build();
        }

        Map<String, String> properties = buildPropertyMap();
        try {
            return YamlConfigLoader.load(config.toPath(), properties);
        } catch (ConfigException e) {
            throw new MojoExecutionException(
                "Failed to load pipeline configuration: " + e.getMessage(), e);
        }
    }

    private List<GeneratorConfig> selectGenerators(PipelineConfig pipelineConfig) {
        if (generator == null || generator.trim().isEmpty()) {
            return pipelineConfig.getGenerators();
        }

        String selectedTemplate = generator.trim();
        List<GeneratorConfig> selected = new ArrayList<>();
        for (GeneratorConfig gen : pipelineConfig.getGenerators()) {
            if (selectedTemplate.equals(gen.getTemplate())) {
                selected.add(gen);
            }
        }

        if (selected.isEmpty()) {
            getLog().warn("No generator found with template name: " + selectedTemplate);
        }
        return selected;
    }

    private List<GeneratorAdapter> loadAdapters() {
        List<GeneratorAdapter> adapters = new ArrayList<>();
        // Load via ServiceLoader - adapters register themselves
        ServiceLoader<GeneratorAdapter> loader = ServiceLoader.load(
            GeneratorAdapter.class, Thread.currentThread().getContextClassLoader());
        for (GeneratorAdapter adapter : loader) {
            adapters.add(adapter);
        }
        return adapters;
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
