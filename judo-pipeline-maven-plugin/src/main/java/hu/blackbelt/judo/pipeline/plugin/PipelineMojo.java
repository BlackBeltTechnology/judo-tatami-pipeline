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

import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.pipeline.core.ConfigTranslator;
import hu.blackbelt.judo.pipeline.core.PipelineFacade;
import hu.blackbelt.judo.pipeline.core.PipelineWorkflowFactories;
import hu.blackbelt.judo.pipeline.core.WorkflowFactory;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.ModelVersions;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorEnvironment;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorReport;
import org.apache.maven.artifact.Artifact;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.descriptor.PluginDescriptor;
import org.apache.maven.plugins.annotations.*;
import org.apache.maven.project.MavenProject;
import org.codehaus.plexus.classworlds.realm.ClassRealm;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.repository.RemoteRepository;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Executes the full JUDO transformation pipeline using pipeline.yaml configuration.
 * <p>
 * Delegates to {@link PipelineFacade} which runs the workflow pipeline
 * (built by {@link PipelineWorkflowFactories#forEngine}: Zeta or Epsilon workflow over the facade's context).
 * The generators configured in {@code generators:} are created and run by the workflow itself, as Work classes
 * ({@code GeneratorWork}) placed after the stage their {@code after} names, in parallel with the transformations of the
 * same phase; they read the in-memory models from the context. This goal supplies what the generators need from
 * Maven (base directory, project properties, artifact resolver, plugin realm) as a {@code GeneratorEnvironment} in the
 * context, and checks the plugin realm for template classes first.
 * <p>
 * After execution, saves all transformed models to the destination directory (also when a generator failed), then
 * fails the build listing the failed generators.
 */
@Mojo(
    name = "execute",
    defaultPhase = LifecyclePhase.COMPILE,
    requiresDependencyResolution = ResolutionScope.COMPILE,
    threadSafe = true
)
public class PipelineMojo extends AbstractMojo {

    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    @Component
    public RepositorySystem repoSystem;

    @Parameter(defaultValue = "${repositorySystemSession}", readonly = true, required = true)
    public RepositorySystemSession repoSession;

    @Parameter(defaultValue = "${project.remoteProjectRepositories}", readonly = true, required = true)
    public List<RemoteRepository> repositories;

    @Parameter(defaultValue = "${plugin}", readonly = true)
    private PluginDescriptor pluginDescriptor;

    /** Path to the pipeline configuration YAML file. */
    @Parameter(property = "pipeline.config", defaultValue = "${project.basedir}/pipeline.yaml")
    private File config;

    /** ESM model file path or mvn: URI. */
    @Parameter(property = "pipeline.esm")
    private String esm;

    /** Override the transformation engine (ETL or ZETA). */
    @Parameter(property = "pipeline.engine")
    private String engine;

    /** Override the parallel execution setting. */
    @Parameter(property = "pipeline.parallel")
    private Boolean parallel;

    /**
     * Model version override. Source order: this parameter, then the YAML {@code modelVersion}, then the project
     * version (blank counts as unset). There is deliberately no {@code defaultValue}: it would make an explicit value
     * indistinguishable from the default, so the YAML key could never win.
     */
    @Parameter(property = "pipeline.modelVersion")
    private String modelVersion;

    /** Destination directory for saved model artifacts. */
    @Parameter(property = "pipeline.destination", defaultValue = "${project.build.directory}/generated-resources/model")
    private File destination;

    /** Whether to save model artifacts on success. Always saves on failure for debugging. */
    @Parameter(property = "pipeline.saveModels", defaultValue = "true")
    private boolean saveModels;

    /** Skip plugin execution. */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    /** Fail the build on pipeline failure. */
    @Parameter(property = "pipeline.failOnError", defaultValue = "true")
    private boolean failOnError;

    /** Write per-module JSON result. */
    @Parameter(property = "pipeline.writeResult", defaultValue = "true")
    private boolean writeResult;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline execution skipped (pipeline.skip=true)");
            return;
        }

        if (esm == null || esm.trim().isEmpty()) {
            getLog().warn("No ESM model specified (pipeline.esm). Skipping pipeline execution.");
            return;
        }

        // 1. Set classloader for Work classes and generator templates
        setContextClassLoader();

        // 2. Load pipeline config from YAML
        PipelineConfig pipelineConfig = loadConfig();
        pipelineConfig = applyOverrides(pipelineConfig);
        failOnInvalidGenerators(pipelineConfig);

        // 3. Translate config to parameters (needed for dialect list in save step)
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(pipelineConfig);

        // 4. Load ESM model
        MavenArtifactResolver resolver = new MavenArtifactResolver(repoSystem, repoSession, repositories);
        EsmModel esmModel = loadEsmModel(resolver);
        String modelName = extractModelName(esmModel);
        getLog().info("Pipeline executing for model: " + modelName);

        // 5. Determine engine
        TransformationEngine engineToUse = pipelineConfig.getEngine() != null
                ? pipelineConfig.getEngine() : TransformationEngine.ZETA;

        // 6. Create workflow factory: the workflow fills the facade's context, so the models are saved from it
        WorkflowFactory factory = PipelineWorkflowFactories.forEngine(engineToUse, esmModel);
        if (GeneratorSupport.hasEnabledGenerators(parameters.getGenerators())) {
            // generators run inside the workflow: it needs the Maven inputs, and a plugin realm free of template classes
            ClassLoader realm = PipelineMojo.class.getClassLoader();
            GeneratorSupport.checkRealm(realm);
            GeneratorEnvironment environment = GeneratorSupport.environment(project, resolver, realm);
            WorkflowFactory workflowFactory = factory;
            factory = (workflowParameters, context) -> {
                context.put(environment);
                return workflowFactory.create(workflowParameters, context);
            };
        }

        // 7. Execute via facade
        PipelineFacade facade = PipelineFacade.withEsm(pipelineConfig, factory);
        PipelineResult result = facade.execute();

        // 8. Get transformation context for model saving
        TransformationContext transformationContext = facade.getTransformationContext();
        if (transformationContext != null) {
            // the version the models actually carry (the workflow replaced the placeholder, a concrete ESM version wins)
            getLog().info("ESM model version: " + extractModelVersion(transformationContext));
        }
        if (transformationContext != null) {
            transformationContext.setModelName(modelName);
        }

        // 9. Save models — ALWAYS on failure (for debugging), conditionally on success
        boolean shouldSave = (result.getStatus() == PipelineStatus.FAILED) || saveModels;
        if (shouldSave && transformationContext != null) {
            saveModels(transformationContext, parameters);
        }

        // 10. Report and write result
        reportResult(result);
        if (writeResult) {
            writeModuleResult(result);
        }

        // 11. Fail build if pipeline failed
        if (result.getStatus() == PipelineStatus.FAILED && failOnError) {
            StringBuilder msg = new StringBuilder("Pipeline execution FAILED");
            List<String> failedGenerators = GeneratorReport.failedNames(result.getGeneratorResults());
            if (!failedGenerators.isEmpty()) {
                msg.append(" (failed generators: ").append(String.join(", ", failedGenerators)).append(")");
            }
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

    // -------------------------------------------------------------------------
    // ESM model loading
    // -------------------------------------------------------------------------

    private EsmModel loadEsmModel(MavenArtifactResolver resolver) throws MojoExecutionException {
        try {
            File esmFile = resolver.resolve(esm);
            return EsmModel.loadEsmModel(
                    EsmModel.LoadArguments.esmLoadArgumentsBuilder()
                            .inputStream(esmFile.toURI().toURL().openStream())
                            .build());
        } catch (Exception e) {
            throw new MojoExecutionException("Failed to load ESM model from: " + esm, e);
        }
    }

    private String extractModelName(EsmModel esmModel) {
        try {
            var support = hu.blackbelt.judo.meta.esm.support.EsmModelResourceSupport
                    .esmModelResourceSupportBuilder()
                    .resourceSet(esmModel.getResourceSet())
                    .build();
            return support.getStreamOfEsmNamespaceModel()
                    .findFirst()
                    .map(Model::getName)
                    .orElse("unknown");
        } catch (Exception e) {
            getLog().warn("Could not extract model name from ESM: " + e.getMessage());
            return "unknown";
        }
    }

    private String extractModelVersion(TransformationContext context) {
        try {
            return context.getByClass(EsmModel.class)
                    .flatMap(m -> m.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst())
                    .map(Model::getVersion)
                    .orElse(null);
        } catch (Exception e) {
            getLog().warn("Could not extract model version from ESM: " + e.getMessage());
            return null;
        }
    }

    // -------------------------------------------------------------------------
    // Model saving
    // -------------------------------------------------------------------------

    private void saveModels(TransformationContext context, PipelineParameters parameters) {
        destination.mkdirs();
        try {
            DefaultWorkflowSave.saveModels(true, context, destination, parameters.getDialectList());
            getLog().info("Models saved to: " + destination.getAbsolutePath());
        } catch (Exception e) {
            getLog().warn("Error saving models: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Classloader setup
    // -------------------------------------------------------------------------

    private void setContextClassLoader() {
        Set<URL> urls = new HashSet<>();

        // Project compile classpath
        try {
            for (Object cp : project.getCompileClasspathElements()) {
                urls.add(new File((String) cp).toURI().toURL());
            }
        } catch (Exception e) {
            getLog().warn("Could not add project compile classpath: " + e.getMessage());
        }

        // Plugin artifacts
        if (pluginDescriptor != null) {
            for (Artifact artifact : pluginDescriptor.getArtifacts()) {
                try {
                    urls.add(artifact.getFile().toURI().toURL());
                } catch (MalformedURLException e) {
                    getLog().warn("Could not add plugin artifact: " + e.getMessage());
                }
            }

            // Plugin classrealm URLs
            ClassRealm classRealm = pluginDescriptor.getClassRealm();
            if (classRealm != null) {
                urls.addAll(Arrays.asList(classRealm.getURLs()));
            }
        }

        URL[] urlArray = urls.toArray(new URL[0]);
        ClassLoader classLoader = new URLClassLoader(urlArray, PipelineMojo.class.getClassLoader());
        Thread.currentThread().setContextClassLoader(classLoader);
    }

    // -------------------------------------------------------------------------
    // Config loading (reused from original PipelineMojo)
    // -------------------------------------------------------------------------

    private PipelineConfig loadConfig() throws MojoExecutionException {
        if (config == null || !config.exists()) {
            if (config != null) {
                getLog().warn("Pipeline config not found: " + config.getAbsolutePath() + " — using defaults");
            }
            return PipelineConfig.builder().build();
        }

        Map<String, String> properties = buildPropertyMap();
        try {
            return YamlConfigLoader.load(config.toPath(), properties);
        } catch (ConfigException e) {
            throw new MojoExecutionException("Failed to load pipeline config: " + e.getMessage(), e);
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

    private PipelineConfig applyOverrides(PipelineConfig loaded) throws MojoExecutionException {
        PipelineConfig.Builder builder = PipelineConfig.builder()
            .stages(loaded.getStages())
            .generators(loaded.getGenerators())
            .validation(loaded.getValidation())
            .metrics(loaded.getMetrics())
            .properties(loaded.getProperties())
            // raw (un-normalized) value: the workflow normalizes it once per run
            .modelVersion(ModelVersions.resolve(modelVersion, loaded.getModelVersion(),
                    project != null ? project.getVersion() : null));

        if (engine != null && !engine.trim().isEmpty()) {
            try {
                builder.engine(TransformationEngine.valueOf(engine.trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new MojoExecutionException("Invalid engine: '" + engine + "'. Valid: ETL, ZETA");
            }
        } else {
            builder.engine(loaded.getEngine());
        }

        builder.parallel(parallel != null ? parallel : loaded.isParallel());
        return builder.build();
    }

    // -------------------------------------------------------------------------
    // Reporting
    // -------------------------------------------------------------------------

    private void reportResult(PipelineResult result) {
        getLog().info("Pipeline status: " + result.getStatus());
        for (GeneratorResult generatorResult : result.getGeneratorResults()) {
            getLog().info("  Generator " + GeneratorReport.line(generatorResult));
        }
        if (!result.getErrors().isEmpty()) {
            getLog().warn("Errors:");
            for (PipelineError error : result.getErrors()) {
                getLog().warn("  [" + error.getCategory() + "] "
                    + (error.getLocation() != null ? error.getLocation() + ": " : "")
                    + error.getMessage());
            }
        }
    }

    private void writeModuleResult(PipelineResult result) {
        if (project == null) return;
        File buildDir = new File(project.getBuild().getDirectory());
        buildDir.mkdirs();
        File resultFile = new File(buildDir, "pipeline-result.json");

        String json = "{\n"
            + "  \"artifactId\": \"" + esc(project.getArtifactId()) + "\",\n"
            + "  \"status\": \"" + result.getStatus() + "\",\n"
            + "  \"errorCount\": " + result.getErrors().size() + "\n"
            + "}";

        try {
            Files.write(resultFile.toPath(), json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            getLog().warn("Could not write result file: " + e.getMessage());
        }
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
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
