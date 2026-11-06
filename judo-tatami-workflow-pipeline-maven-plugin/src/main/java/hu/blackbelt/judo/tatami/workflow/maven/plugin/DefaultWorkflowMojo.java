package hu.blackbelt.judo.tatami.workflow.maven.plugin;

/*-
 * #%L
 * Judo :: Tatami :: Workflow :: Maven :: Plugin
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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.*;
import lombok.Builder;
import lombok.SneakyThrows;
import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.ArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.compressors.CompressorInputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.utils.FileNameUtils;
import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DependencyResolutionRequiredException;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugin.descriptor.PluginDescriptor;
import org.apache.maven.plugins.annotations.*;
import org.apache.maven.project.MavenProject;
import org.codehaus.plexus.classworlds.realm.ClassRealm;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.repository.RemoteRepository;
import org.eclipse.aether.resolution.ArtifactRequest;
import org.eclipse.aether.resolution.ArtifactResolutionException;
import org.eclipse.aether.resolution.ArtifactResult;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.resource.ResourceSet;

import java.io.*;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.*;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@Mojo(name = "default-workflow",
        defaultPhase = LifecyclePhase.COMPILE,
        requiresDependencyResolution = ResolutionScope.COMPILE)
public class DefaultWorkflowMojo extends AbstractMojo {

    final int BUFFER_SIZE = 4096;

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

    @Parameter(property = "esm")
    private String esm;

    @Parameter(property = "psm")
    private String psm;

    @Parameter(property = "asm")
    private String asm;

    @Parameter(property = "psm2AsmTrace")
    private String psm2AsmTrace;

    @Parameter(property = "measure")
    private String measure;

    @Parameter(property = "psm2MeasureTrace")
    private String psm2MeasureTrace;

    @Parameter(property = "expression")
    private String expression;

    @Parameter(property = "script")
    private String script;

    @Parameter(property = "keycloak")
    private String keycloak;

    @Parameter(property = "asm2KeycloakTrace")
    private String asm2KeycloakTrace;

    @Parameter(property = "operation")
    private String operation;

    @Parameter
    private Map<String, DialectParam> dialects;

    @Parameter(property = "destination")
    private File destination;

    @Parameter(property = "modelVersion", defaultValue = "${project.version}")
    private String modelVersion;

    @Parameter(property = "dialectList")
    private List<String> dialectList;

    @Parameter(property = "runInParallel", defaultValue = "true")
    private Boolean runInParallel = true;

    @Parameter(property = "enableMetrics", defaultValue = "true")
    private Boolean enableMetrics = true;

    @Parameter(property = "ignoreEsm2Psm", defaultValue = "false")
    private Boolean ignoreEsm2Psm = false;

    @Parameter(property = "ignoreEsm2PsmTrace", defaultValue = "true")
    private Boolean ignoreEsm2PsmTrace = true;

    @Parameter(property = "ignorePsm2Asm", defaultValue = "false")
    private Boolean ignorePsm2Asm = false;

    @Parameter(property = "ignorePsm2AsmTrace", defaultValue = "true")
    private Boolean ignorePsm2AsmTrace = true;

    @Parameter(property = "ignorePsm2Measure", defaultValue = "false")
    private Boolean ignorePsm2Measure = false;

    @Parameter(property = "ignorePsm2MeasureTrace", defaultValue = "true")
    private Boolean ignorePsm2MeasureTrace = true;

    @Parameter(property = "ignoreAsm2Rdbms", defaultValue = "false")
    private Boolean ignoreAsm2Rdbms = false;

    @Parameter(property = "ignoreAsm2RdbmsTrace", defaultValue = "false")
    private Boolean ignoreAsm2RdbmsTrace = false;

    @Parameter(property = "ignoreAsm2Keycloak", defaultValue = "false")
    private Boolean ignoreAsm2Keycloak = false;

    @Parameter(property = "ignoreAsm2KeycloakTrace", defaultValue = "false")
    private Boolean ignoreAsm2KeycloakTrace = false;

    @Parameter(property = "ignoreRdbms2Liquibase", defaultValue = "false")
    private Boolean ignoreRdbms2Liquibase = false;

    @Parameter(property = "ignoreAsm2Expression", defaultValue = "false")
    private Boolean ignoreAsm2Expression = false;

    @Parameter(property = "ignoreAsm2Query", defaultValue = "false")
    private Boolean ignoreAsm2Query = false;

    @Parameter(property = "ignoreAsm2Script", defaultValue = "false")
    private Boolean ignoreAsm2Script = false;

    @Parameter(property = "ignoreScript2Operation", defaultValue = "false")
    private Boolean ignoreScript2Operation = false;

    @Parameter(property = "validateModels", defaultValue = "false")
    private Boolean validateModels = false;

    @Parameter(property = "saveModels", defaultValue = "true")
    private Boolean saveModels = true;

    @Parameter(property = "useCache", defaultValue = "false")
    private Boolean useCache = true;

    @Parameter(property = "stringMaxLength", defaultValue = "65536")
    private Integer stringMaxLength = 65536;

    @Parameter(property = "rdbmsCreateSimpleName", defaultValue = "false")
    private boolean rdbmsCreateSimpleName = false;

    @Parameter(property = "rdbmsNameSize", defaultValue = "-1")
    private Integer rdbmsNameSize = -1;

    @Parameter(property = "rdbmsShortNameSize", defaultValue = "-1")
    private Integer rdbmsShortNameSize = -1;

    @Parameter(property = "rdbmsTableNameMaxSize", defaultValue = "-1")
    private Integer rdbmsTableNameMaxSize = -1;

    @Parameter(property = "rdbmsColumnMaxNameSize", defaultValue = "-1")
    private Integer rdbmsColumnMaxNameSize = -1;

    @Parameter(property = "rdbmsTablePrefix", defaultValue = "T_")
    private String rdbmsTablePrefix;

    @Parameter(property = "rdbmsColumnPrefix", defaultValue = "C_")
    private String rdbmsColumnPrefix;

    @Parameter(property = "rdbmsForeignKeyPrefix", defaultValue = "FK_")
    private String rdbmsForeignKeyPrefix;

    @Parameter(property = "rdbmsInverseForeignKeyPrefix", defaultValue = "FK_INV_")
    private String rdbmsInverseForeignKeyPrefix;

    @Parameter(property = "rdbmsJunctionTablePrefix", defaultValue = "J_")
    private String rdbmsJunctionTablePrefix;

    @Parameter(property = "generateActors", defaultValue = "true")
    Boolean generateActors = true;

    @Parameter(property = "generateOperations", defaultValue = "true")
    Boolean generateOperations = true;

    @Parameter(property = "generateBehaviours", defaultValue = "true")
    Boolean generateBehaviours = true;

    @Parameter(property = "generateTransferObjectTypes", defaultValue = "true")
    Boolean generateTransferObjectTypes = true;

    @Parameter(property = "generateDefaultTransferObjectTypes", defaultValue = "true")
    Boolean generateDefaultTransferObjectTypes = true;

    Set<URL> classPathUrls = new HashSet<>();

    private void setContextClassLoader() throws DependencyResolutionRequiredException, MalformedURLException {
        // Project dependencies
        for (Object mavenCompilePath : project.getCompileClasspathElements()) {
            String currentPathProcessed = (String) mavenCompilePath;
            classPathUrls.add(new File(currentPathProcessed).toURI().toURL());
        }

        // Add plugin defined dependencies
        for (Artifact artifact : pluginDescriptor.getArtifacts()) {
            classPathUrls.add(getArtifactFile(artifact));
        }

        // Plugin dependencies
        final ClassRealm classRealm = pluginDescriptor.getClassRealm();
        for (URL url : classRealm.getURLs()) {
            classPathUrls.add(url);
        }

        URL[] urlsForClassLoader = classPathUrls.toArray(new URL[classPathUrls.size()]);
        getLog().debug("Set urls for URLClassLoader: " + Arrays.asList(urlsForClassLoader));

        // need to define parent classloader which knows all dependencies of the plugin
        ClassLoader classLoader = new URLClassLoader(urlsForClassLoader, DefaultWorkflowMojo.class.getClassLoader());
        Thread.currentThread().setContextClassLoader(classLoader);
    }

    @SneakyThrows({MalformedURLException.class})
    private URL getArtifactFile(Artifact artifact) {
        return artifact.getFile().toURI().toURL();
    }


    /**
     * Get the artifact file from the given url.
     * @param url
     * @return
     * @throws MojoExecutionException
     */
    public File getArtifact(String url) throws MojoExecutionException {
        if (url.startsWith("mvn:")) {
            String mvnUrl = url;
            String subUrl = "";
            if (mvnUrl.contains("!")) {
                subUrl = mvnUrl.substring(mvnUrl.lastIndexOf("!") + 1);
                mvnUrl = mvnUrl.substring(0, mvnUrl.lastIndexOf("!"));
            }
            ArtifactResult resolutionResult = getArtifactResult(mvnUrl);
            // The file should exists, but we never know.
            File file = resolutionResult.getArtifact().getFile();
            if (file == null || !file.exists()) {
                getLog().warn("Artifact " + url.toString() + " has no attached file. Its content will not be copied in the target model directory.");
            }

            if (subUrl.equals("")) {
                return file;
            } else {
                // Extract file from JAR or ZIP
                File fileFromArchive = null;
                try {
                    fileFromArchive = getFileFromArchive(file, subUrl);
                } catch (IOException e) {
                    throw new MojoExecutionException("Could not decompress: " + fileFromArchive.getAbsolutePath() + " file: " + fileFromArchive);
                }
                if (fileFromArchive == null || !fileFromArchive.exists()) {
                    throw new MojoExecutionException("File " + subUrl + " does not exists in " + file.getAbsolutePath());
                }
                return fileFromArchive;
            }
        } else {
            File file = new File(url);
            if (file == null || !file.exists()) {
                getLog().warn("File " + url.toString() + " does not exists.");
            }
            return file;
        }
    }

    public File getFileFromArchive(File archive, String path) throws IOException {
        CompressorInputStream compressorInputStream = null;
        ArchiveInputStream archiveInputStream = null;
        File outFile = null;
        try {
            if (archive.getName().toLowerCase().endsWith(".tgz") || archive.getName().toLowerCase().endsWith(".tar.gz")) {
                compressorInputStream = new GzipCompressorInputStream(new FileInputStream(archive));
                archiveInputStream = new TarArchiveInputStream(compressorInputStream);
            } else if (archive.getName().toLowerCase().endsWith(".zip") || archive.getName().toLowerCase().endsWith(".jar")) {
                archiveInputStream = new ZipArchiveInputStream(new FileInputStream(archive));
            } else if (archive.getName().toLowerCase().endsWith(".bz2") || archive.getName().toLowerCase().endsWith(".tar.bzip2")) {
                compressorInputStream = new BZip2CompressorInputStream(new FileInputStream(archive));
                archiveInputStream = new TarArchiveInputStream(compressorInputStream);
            }

            if (archiveInputStream == null) {
                throw new IOException("Could not open: " + archive.getAbsolutePath());
            }
            if (archiveInputStream != null) {
                ArchiveEntry entry;
                while ((entry = archiveInputStream.getNextEntry()) != null) {
                    if (!entry.isDirectory() && entry.getName().equals(path)) {
                        FileNameUtils.getExtension(path);
                        outFile = File.createTempFile("artifacthandler", entry.getName().replaceAll("/", "_"));
                        int count;
                        byte data[] = new byte[BUFFER_SIZE];
                        FileOutputStream fos = new FileOutputStream(outFile, false);
                        try (BufferedOutputStream dest = new BufferedOutputStream(fos, BUFFER_SIZE)) {
                            while ((count = archiveInputStream.read(data, 0, BUFFER_SIZE)) != -1) {
                                dest.write(data, 0, count);
                            }
                        }
                        return outFile;
                    }
                }
            }
        } finally {
            if (compressorInputStream != null) {
                try {
                    compressorInputStream.close();
                } catch (Exception e) {
                }
            }

            if (archiveInputStream != null) {
                try {
                    archiveInputStream.close();
                } catch (Exception e) {
                }
            }
        }
        return null;
    }

    /**
     * Get the artifact result from the given url.
     * @param url
     * @return
     * @throws MojoExecutionException
     */
    public ArtifactResult getArtifactResult(String url) throws MojoExecutionException {
        org.eclipse.aether.artifact.Artifact artifact = new DefaultArtifact(url.toString().substring(4));
        ArtifactRequest req = new ArtifactRequest().setRepositories(this.repositories).setArtifact(artifact);
        ArtifactResult resolutionResult;
        try {
            resolutionResult = repoSystem.resolveArtifact(repoSession, req);

        } catch (ArtifactResolutionException e) {
            throw new MojoExecutionException("Artifact " + url.toString() + " could not be resolved.", e);
        }
        return resolutionResult;
    }

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {

        // Needed for to access project's dependencies.
        // Info: http://blog.chalda.cz/2018/02/17/Maven-plugin-and-fight-with-classloading.html
        try {
            setContextClassLoader();
        } catch (Exception e) {
            throw new MojoExecutionException("Failed to set classloader", e);
        }

        String modelName = null;

        WorkflowMetrics metricsCollector = enableMetrics ? new DefaultWorkflowMetricsCollector() : null;
        TransformationContext transformationContext = new TransformationContext(modelName);
        WorkflowHelper workflowHelper = new WorkflowHelper(transformationContext, metricsCollector);

        // Load ESM model
        EsmModel esmModel = null;
        URI esmUri = null;
        if (esm != null && !esm.trim().equals("")) {
            esmUri = getArtifact(esm).toURI();
        }

        // Load PSM model if defined. It will override ESM
        PsmModel psmModel = null;
        URI psmUri = null;
        if (psm != null && !psm.trim().equals("")) {
            psmUri = getArtifact(psm).toURI();
        }

        if (esm != null && !esm.trim().equals("")) {
            workflowHelper.loadEsmModel(esmModel, esmUri, modelVersion);
            getLog().info("ESM model version: " + workflowHelper.getEsmRoot().getVersion());
            Model model = workflowHelper.getEsmRoot();
            modelName = model.getName();
            modelVersion = model.getVersion();
        }

        if (psm != null) {
            workflowHelper.loadPsmModel(psmModel, psmUri, modelVersion);
            getLog().info("PSM model version: " + workflowHelper.getPsmRoot().getVersion());
            hu.blackbelt.judo.meta.psm.namespace.Model model = workflowHelper.getPsmRoot();
            modelName = model.getName();
            modelVersion = model.getVersion();
        }

        if (asm != null && (ignorePsm2AsmTrace || psm2AsmTrace != null)) {
            workflowHelper.loadAsmModel(modelName, null, getArtifact(asm).toURI(),
                    null, getArtifact(psm2AsmTrace).toURI());
            String version = new AsmUtils(transformationContext.getByClass(AsmModel.class).get().getResourceSet()).getVersion();
            getLog().info("ASM model version: " + version);
            if (version != null && !version.isBlank()) {
                modelVersion = version;
            }
        }

        if (measure != null && (ignorePsm2MeasureTrace || psm2MeasureTrace != null)) {
            workflowHelper.loadMeasureModel(modelName, null, getArtifact(measure).toURI(),
                    null, getArtifact(psm2MeasureTrace).toURI());
        }

        if (script != null) {
            workflowHelper.loadScriptModel(modelName, null, getArtifact(script).toURI());
        }

        if (expression != null) {
            workflowHelper.loadExpressionModel(modelName, null, getArtifact(expression).toURI());
        }

        if (keycloak != null && (ignoreAsm2KeycloakTrace || asm2KeycloakTrace != null)) {
            workflowHelper.loadKeycloakModel(modelName, null, getArtifact(keycloak).toURI(),
                    null, getArtifact(asm2KeycloakTrace).toURI());
        }

        if (operation != null) {
            workflowHelper.loadScriptOperation(null, getArtifact(operation).toURI());
        }

        if (dialects != null) {
            for (Map.Entry<String, DialectParam> entry : dialects.entrySet()) {

                if (entry.getValue().getRdbms() != null && entry.getValue().getAsm2rdbmsTrace() != null) {
                    workflowHelper.loadRdbmsModel(modelName, entry.getKey(), null, getArtifact(entry.getValue().getRdbms()).toURI(),
                            null, getArtifact(entry.getValue().getAsm2rdbmsTrace()).toURI());
                    getLog().info("RDBMS (" + entry.getKey() + ") model version: " + workflowHelper.getRdbmsRoot(entry.getKey()).getVersion());
                }
                if (entry.getValue().getLiquibase() != null) {
                    workflowHelper.loadLiquibaseModel(modelName, entry.getKey(), null, getArtifact(entry.getValue().getLiquibase()).toURI());
                }
            }
        }

        DefaultWorkflow defaultWorkflow;

        DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder parameters =
                DefaultWorkflowSetupParameters
                        .defaultWorkflowSetupParameters()
                        .runInParallel(runInParallel)
                        .useCache(useCache)
                        .enableMetrics(enableMetrics)
                        .ignoreEsm2Psm(ignoreEsm2Psm)
                        .ignorePsm2Asm(ignorePsm2Asm)
                        .ignoreAsm2Rdbms(ignoreAsm2Rdbms)
                        .ignoreAsm2Keycloak(ignoreAsm2Keycloak)
                        .ignoreAsm2Expression(ignoreAsm2Expression)
                        .ignoreAsm2Query(ignoreAsm2Query)
                        .ignoreAsm2Script(ignoreAsm2Script)
                        .ignorePsm2Measure(ignorePsm2Measure)
                        .ignoreScript2Operation(ignoreScript2Operation)
                        .ignoreRdbms2Liquibase(ignoreRdbms2Liquibase)
                        .ignoreEsm2PsmTrace(ignoreEsm2PsmTrace)
                        .ignorePsm2AsmTrace(ignorePsm2AsmTrace)
                        .ignorePsm2MeasureTrace(ignorePsm2MeasureTrace)
                        .ignoreAsm2KeycloakTrace(ignoreAsm2KeycloakTrace)
                        .ignoreAsm2RdbmsTrace(ignoreAsm2RdbmsTrace)
                        .validateModels(validateModels)
                        .stringMaxLength(stringMaxLength)
                        .rdbmsNameSize(rdbmsNameSize)
                        .rdbmsShortNameSize(rdbmsShortNameSize)
                        .rdbmsTableNameMaxSize(rdbmsTableNameMaxSize)
                        .rdbmsColumnMaxNameSize(rdbmsColumnMaxNameSize)
                        .rdbmsCreateSimpleName(rdbmsCreateSimpleName)
                        .rdbmsTablePrefix(rdbmsTablePrefix.trim().replace("-", ""))
                        .rdbmsColumnPrefix(rdbmsColumnPrefix.trim().replace("-", ""))
                        .rdbmsForeignKeyPrefix(rdbmsForeignKeyPrefix.trim().replace("-", ""))
                        .rdbmsInverseForeignKeyPrefix(rdbmsInverseForeignKeyPrefix.trim().replace("-", ""))
                        .rdbmsJunctionTablePrefix(rdbmsJunctionTablePrefix.trim().replace("-", ""))
                        .generateActors(generateActors)
                        .generateOperations(generateOperations)
                        .generateBehaviours(generateBehaviours)
                        .generateTransferObjectTypes(generateTransferObjectTypes)
                        .generateDefaultTransferObjectTypes(generateDefaultTransferObjectTypes)
                        .dialectList(dialectList);

        defaultWorkflow = new DefaultWorkflow(parameters.build(), transformationContext, metricsCollector);
        Exception error = null;
        try {
            defaultWorkflow.startDefaultWorkflow();
        } catch (IllegalStateException e) {
            error = e;
        }

        if (error != null || saveModels) {
            destination.mkdirs();
            try {
                DefaultWorkflowSave.saveModels(defaultWorkflow.getTransformationContext(), destination, dialectList);
            } catch (Exception e) {
                if (error != null) {
                    throw new MojoFailureException("An error occurred during the execution phase of the workflow.", error);
                }
                throw new MojoFailureException("An error occurred during the saving phase of the workflow.", e);
            }
        }
        if (error != null) {
            throw new MojoFailureException("An error occurred during the execution phase of the workflow.", error);
        }
    }

    public <T> Stream<T> getStreamOf(ResourceSet resourceSet, final Class<T> clazz) {
        final Iterable<Notifier> contents = resourceSet::getAllContents;
        return StreamSupport.stream(contents.spliterator(), false)
                .filter(e -> clazz.isAssignableFrom(e.getClass())).map(e -> (T) e);
    }

}
