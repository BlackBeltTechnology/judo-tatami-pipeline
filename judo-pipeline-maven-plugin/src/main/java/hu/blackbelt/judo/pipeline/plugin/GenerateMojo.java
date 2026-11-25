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
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.ConfigValidator;
import hu.blackbelt.judo.pipeline.PipelineError;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.pipeline.core.ConfigTranslator;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorEnvironment;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorReport;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorRunException;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorRunner;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.repository.RemoteRepository;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs the code generators configured in pipeline.yaml on the saved models, without executing the transformation
 * stages.
 * <p>
 * Loads the generator configurations from pipeline.yaml and runs the selected (enabled) generators one after the other
 * through the same {@code GeneratorWork} the {@code execute} goal runs inside the workflow. The models the generators
 * need ({@code <modelName>-psm.model}, {@code -esm.model}, {@code -ui.model}) are loaded from {@code destination}
 * (the directory {@code execute} saved them to). Useful to regenerate code in a consumer module of a multi-module
 * project (with {@code -Dpipeline.generator=<name>}) against the model module's {@code destination}.
 * <p>
 * A failed generator fails the build by default; use {@code -Dpipeline.failOnError=false} to only warn. A missing or
 * ambiguous model file, an unknown generator name and the removed {@code pipeline.discriminator} are errors.
 * The goal runs the same logic as {@link GeneratorRunner}.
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

    @Component
    public RepositorySystem repoSystem;

    @Parameter(defaultValue = "${repositorySystemSession}", readonly = true, required = true)
    public RepositorySystemSession repoSession;

    @Parameter(defaultValue = "${project.remoteProjectRepositories}", readonly = true, required = true)
    public List<RemoteRepository> repositories;

    /**
     * Path to the pipeline configuration YAML file.
     */
    @Parameter(property = "pipeline.config", defaultValue = "${project.basedir}/pipeline.yaml")
    private File config;

    /**
     * Directory that holds the saved models ({@code <modelName>-psm.model} etc.), the {@code destination} of the
     * {@code execute} goal.
     */
    @Parameter(property = "pipeline.destination", defaultValue = "${project.build.directory}/generated-resources/model")
    private File destination;

    /**
     * Model name: the models are {@code <modelName>-psm.model}, {@code -esm.model}, {@code -ui.model}. When not set,
     * the single model of each needed kind in {@code destination} is used; none or several is an error.
     */
    @Parameter(property = "pipeline.modelName")
    private String modelName;

    /**
     * Run only the named generator(s) (the {@code name} of the generator entry; comma-separated).
     * If not set, all enabled generators are run. A name that matches no generator is an error.
     */
    @Parameter(property = "pipeline.generator")
    private String generator;

    /**
     * Removed. Setting it is an error: select the actors / applications with {@code actors} / {@code applications}
     * in the generator configuration.
     */
    @Parameter(property = "pipeline.discriminator")
    private String discriminator;

    /**
     * Skip plugin execution.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    /**
     * Fail the build when a generator fails (default {@code true}); {@code false} only logs a warning.
     */
    @Parameter(property = "pipeline.failOnError", defaultValue = "true")
    private boolean failOnError;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline generate skipped (pipeline.skip=true)");
            return;
        }

        PipelineConfig pipelineConfig = loadConfig();
        failOnInvalidGenerators(pipelineConfig);
        List<GeneratorWorkConfig> generators = ConfigTranslator.toPipelineParameters(pipelineConfig).getGenerators();
        if (generators.isEmpty()) {
            getLog().info("No generators configured.");
            return;
        }

        ClassLoader realm = GenerateMojo.class.getClassLoader();
        GeneratorSupport.checkRealm(realm);
        GeneratorEnvironment environment = GeneratorSupport.environment(project,
                new MavenArtifactResolver(repoSystem, repoSession, repositories), realm);

        GeneratorRunner.Outcome outcome;
        try {
            outcome = new GeneratorRunner(environment).run(generators, destination, modelName, generator, failOnError, discriminator);
        } catch (GeneratorRunException e) {
            throw new MojoFailureException(e.getMessage(), e);
        }
        for (GeneratorResult result : outcome.getResults()) {
            getLog().info("  Generator " + GeneratorReport.line(result));
        }
        for (String warning : outcome.getWarnings()) {
            getLog().warn(warning);
        }
        getLog().info("Generators complete: " + outcome.getResults().size() + " generator(s)");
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

    private void failOnInvalidGenerators(PipelineConfig pipelineConfig) throws MojoExecutionException {
        List<PipelineError> generatorErrors = ConfigValidator.validateGenerators(pipelineConfig);
        if (!generatorErrors.isEmpty()) {
            StringBuilder sb = new StringBuilder("Invalid generators configuration:");
            for (PipelineError error : generatorErrors) {
                sb.append("\n  - ").append(error.getLocation() != null ? error.getLocation() + ": " : "")
                        .append(error.getMessage());
            }
            throw new MojoExecutionException(sb.toString());
        }
    }
}
