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

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Everything a {@link GeneratorWork} needs from its caller (the Maven plugin, or a test) and that is not in the
 * models: the base directory, the project properties, the artifact resolver, the parent class loader and the
 * environment variables. It is put into the {@code TransformationContext} (keyed by this class) before the workflow
 * starts; it is usable without Maven, the artifact resolver is a plain function.
 * <p>
 * {@code artifactResolver} maps a Maven coordinate (the text after {@code mvn:} and before {@code !}, e.g.
 * {@code g:a:v}) to the artifact file; {@code dependencyResolver} (optional) maps it to the artifact file plus its
 * transitive compile/runtime dependencies, in class path order, and is what the per-generator class loader uses;
 * without it the class loader contains the artifact file only.
 * <p>
 * The environment also owns the extract-once registry of the template archives of one run: concurrent generators
 * that need the same {@code mvn:} archive wait for the same extraction instead of racing (design D4).
 * See change: yaml-pipeline-generators.
 */
public final class GeneratorEnvironment {

    /** Relative location (under the base directory) where {@code mvn:} template archives are extracted. */
    public static final String DEFAULT_TEMPLATE_DIRECTORY = "target/pipeline-templates";

    private final File baseDirectory;
    private final Map<String, String> projectProperties;
    private final Function<String, File> artifactResolver;
    private final Function<String, List<File>> dependencyResolver;
    private final ClassLoader parentClassLoader;
    private final Supplier<Map<String, String>> environmentVariables;
    private final File templateDirectory;
    private final ConcurrentMap<String, CompletableFuture<File>> extractions = new ConcurrentHashMap<>();

    private GeneratorEnvironment(Builder builder) {
        this.baseDirectory = builder.baseDirectory != null ? builder.baseDirectory : new File(System.getProperty("user.dir"));
        this.projectProperties = builder.projectProperties != null
                ? Collections.unmodifiableMap(new LinkedHashMap<>(builder.projectProperties)) : Collections.emptyMap();
        this.artifactResolver = builder.artifactResolver;
        this.dependencyResolver = builder.dependencyResolver;
        this.parentClassLoader = builder.parentClassLoader != null
                ? builder.parentClassLoader : GeneratorEnvironment.class.getClassLoader();
        this.environmentVariables = builder.environmentVariables != null ? builder.environmentVariables : System::getenv;
        this.templateDirectory = builder.templateDirectory != null
                ? builder.templateDirectory : new File(this.baseDirectory, DEFAULT_TEMPLATE_DIRECTORY);
    }

    /**
     * The environment used when the context holds none (plain Java callers, unit tests): base directory
     * {@code user.dir}, the class loader of this library as parent, no project properties, no artifact resolver
     * ({@code mvn:} URIs fail with a clear message).
     *
     * @return a new default environment
     */
    public static GeneratorEnvironment defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Base directory that relative template URIs, target directories and parameter files are resolved against. */
    public File getBaseDirectory() {
        return baseDirectory;
    }

    /** Project properties (the {@code projectProperties} variable source), never null. */
    public Map<String, String> getProjectProperties() {
        return projectProperties;
    }

    /** Resolves a Maven coordinate to the artifact file; null when the caller supplied none. */
    public Function<String, File> getArtifactResolver() {
        return artifactResolver;
    }

    /** Resolves a Maven coordinate to the artifact file and its transitive dependencies; may be null. */
    public Function<String, List<File>> getDependencyResolver() {
        return dependencyResolver;
    }

    /** Parent of every per-generator class loader. */
    public ClassLoader getParentClassLoader() {
        return parentClassLoader;
    }

    /** Source of the {@code environmentVariables} variable source ({@code System::getenv} by default). */
    public Supplier<Map<String, String>> getEnvironmentVariables() {
        return environmentVariables;
    }

    /** Directory under which {@code mvn:} template archives are extracted ({@code <base>/target/pipeline-templates}). */
    public File getTemplateDirectory() {
        return templateDirectory;
    }

    /** Extract-once registry of this run, keyed by artifact coordinate. */
    ConcurrentMap<String, CompletableFuture<File>> extractions() {
        return extractions;
    }

    /**
     * Resolves one artifact coordinate to its file.
     *
     * @param coordinate the Maven coordinate without the {@code mvn:} prefix
     * @return the artifact file
     * @throws IllegalStateException when the environment has no artifact resolver, or it returned no existing file
     */
    File resolveArtifact(String coordinate) {
        if (artifactResolver == null) {
            throw new IllegalStateException("mvn:" + coordinate + " cannot be resolved: no artifact resolver is "
                    + "available (the GeneratorEnvironment of the run has none)");
        }
        File file = artifactResolver.apply(coordinate);
        if (file == null || !file.exists()) {
            throw new IllegalStateException("mvn:" + coordinate + " could not be resolved to an existing file"
                    + (file != null ? " (" + file.getAbsolutePath() + ")" : ""));
        }
        return file;
    }

    /**
     * Resolves one coordinate to the files of the class loader: the dependency resolver's result, else the artifact.
     *
     * @param coordinate the Maven coordinate without the {@code mvn:} prefix
     * @return the artifact and its transitive dependencies, never empty
     */
    List<File> resolveClasspath(String coordinate) {
        if (dependencyResolver != null) {
            List<File> files = dependencyResolver.apply(coordinate);
            if (files == null || files.isEmpty()) {
                throw new IllegalStateException("mvn:" + coordinate + " could not be resolved with its dependencies");
            }
            return files;
        }
        return Collections.singletonList(resolveArtifact(coordinate));
    }

    @Override
    public String toString() {
        return "GeneratorEnvironment{baseDirectory=" + baseDirectory + ", templateDirectory=" + templateDirectory + "}";
    }

    /** Builder; every setter is optional. */
    public static final class Builder {
        private File baseDirectory;
        private Map<String, String> projectProperties;
        private Function<String, File> artifactResolver;
        private Function<String, List<File>> dependencyResolver;
        private ClassLoader parentClassLoader;
        private Supplier<Map<String, String>> environmentVariables;
        private File templateDirectory;

        public Builder baseDirectory(File baseDirectory) {
            this.baseDirectory = baseDirectory;
            return this;
        }

        public Builder projectProperties(Map<String, String> projectProperties) {
            this.projectProperties = projectProperties;
            return this;
        }

        public Builder artifactResolver(Function<String, File> artifactResolver) {
            this.artifactResolver = artifactResolver;
            return this;
        }

        public Builder dependencyResolver(Function<String, List<File>> dependencyResolver) {
            this.dependencyResolver = dependencyResolver;
            return this;
        }

        public Builder parentClassLoader(ClassLoader parentClassLoader) {
            this.parentClassLoader = parentClassLoader;
            return this;
        }

        public Builder environmentVariables(Supplier<Map<String, String>> environmentVariables) {
            this.environmentVariables = Objects.requireNonNull(environmentVariables);
            return this;
        }

        public Builder templateDirectory(File templateDirectory) {
            this.templateDirectory = templateDirectory;
            return this;
        }

        public GeneratorEnvironment build() {
            return new GeneratorEnvironment(this);
        }
    }
}
