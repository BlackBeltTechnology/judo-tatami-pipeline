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

import hu.blackbelt.judo.generator.commons.ModelGenerator;
import hu.blackbelt.judo.generator.commons.ModelGeneratorContext;
import hu.blackbelt.judo.generator.commons.TemplateHelperFinder;
import hu.blackbelt.judo.pipeline.GeneratedFile;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.pipeline.GeneratorPlacement;
import hu.blackbelt.judo.tatami.core.workflow.work.AbstractTransformationWork;
import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.MetricsCollector;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.Collections;

/**
 * The generic generator Work of the pipeline workflow (design D1, D1b, D2, D4): renders the templates of one
 * configured {@code psm}, {@code esm} or {@code ui} generator on the model that the transformation stages put into
 * the {@link TransformationContext}.
 * <p>
 * <b>Never stops the flow.</b> The Work always reports {@code COMPLETED}; its outcome (SUCCESS with the generated
 * files, or FAILED with the message) is recorded in the {@link GeneratorResults} of the context, so a failing
 * generator cannot prevent the transformations behind it from running and being saved (D1b).
 * <p>
 * Per run it: looks up the model (absent: failure naming the generator and the {@code after} stage); checks the
 * {@code actors} / {@code applications} names against the model; resolves the template URIs ({@link
 * TemplateUriResolver}); builds the generator's own class loader ({@link GeneratorClassLoaders}) and sets it as the
 * thread context class loader for the run (restored in {@code finally}); scans / loads the helpers and the
 * {@code @ContextAccessor}; builds the template variables in {@code variablePrecedence} order (D2); and calls the
 * engine with a non-null slf4j logger {@code generator.<name>}, so the engines never instantiate Epsilon's logger.
 * Without a {@link GeneratorEnvironment} in the context the {@linkplain GeneratorEnvironment#defaults() defaults}
 * apply. See change: yaml-pipeline-generators.
 */
public class GeneratorWork extends AbstractTransformationWork {

    private static final Logger LOG = LoggerFactory.getLogger(GeneratorWork.class);

    private final GeneratorWorkConfig config;

    public GeneratorWork(GeneratorWorkConfig config, TransformationContext context, MetricsCollector metrics) {
        super(context);
        this.config = config;
        this.metricsCollector = metrics;
    }

    /** The configuration of this generator. */
    public GeneratorWorkConfig getConfig() {
        return config;
    }

    @Override
    public String getName() {
        return "GeneratorWork - " + config.getName();
    }

    @Override
    public void execute() {
        runAndRecord();
    }

    /** Runs the generator, records the outcome, and reports COMPLETED whatever happened (D1b). */
    @Override
    public WorkReport call() {
        String metricName = "GeneratorWork:" + config.getName();
        if (metricsCollector != null) {
            metricsCollector.invokedTransformation(metricName);
        }
        long start = System.nanoTime();
        boolean failed = true;
        try {
            failed = !runAndRecord();
            return new DefaultWorkReport(WorkStatus.COMPLETED);
        } finally {
            if (metricsCollector != null) {
                metricsCollector.stoppedTransformation(metricName, System.nanoTime() - start, failed);
            }
        }
    }

    /** @return true when the generator succeeded */
    private boolean runAndRecord() {
        long start = System.nanoTime();
        GeneratorResult result;
        Error fatal = null;
        try {
            List<String> files = generate();
            result = GeneratorResult.builder()
                    .generatorName(config.getName())
                    .status(GeneratorStatus.SUCCESS)
                    .generatedFiles(files.stream().map(p -> GeneratedFile.builder().path(p).build()).collect(Collectors.toList()))
                    .executionTimeMs(millisSince(start))
                    .build();
        } catch (Throwable t) {
            String message = failureMessage(t);
            LOG.warn("{}", message, t);
            result = GeneratorResult.builder()
                    .generatorName(config.getName())
                    .status(GeneratorStatus.FAILED)
                    .error(message)
                    .errorMessage(message)
                    .executionTimeMs(millisSince(start))
                    .build();
            if (t instanceof VirtualMachineError) {
                fatal = (VirtualMachineError) t;
            }
        }
        resultsOf(getTransformationContext()).record(result);
        if (fatal != null) {
            throw fatal;
        }
        return result.getStatus() == GeneratorStatus.SUCCESS;
    }

    private static long millisSince(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    private static GeneratorResults resultsOf(TransformationContext context) {
        synchronized (context) {
            return context.getByClass(GeneratorResults.class).orElseGet(() -> {
                GeneratorResults created = new GeneratorResults();
                context.put(created);
                return created;
            });
        }
    }

    // -------------------------------------------------------------------------
    // The generation
    // -------------------------------------------------------------------------

    private List<String> generate() throws Exception {
        long prepareStart = System.nanoTime();
        TransformationContext context = getTransformationContext();
        String name = config.getName();
        GeneratorEngines engine = GeneratorEngines.of(config.getEngine());
        if (engine == null) {
            throw new IllegalArgumentException("generator '" + name + "': engine '" + config.getEngine()
                    + "' is not supported (psm, esm or ui)");
        }
        GeneratorEnvironment environment = context.getByClass(GeneratorEnvironment.class)
                .orElseGet(GeneratorEnvironment::defaults);

        Object model = context.getByClass(engine.modelType()).orElseThrow(() -> new IllegalStateException(
                "generator '" + name + "': " + engine.engine() + " model not available (stage '"
                        + (config.getAfter() != null ? config.getAfter() : GeneratorPlacement.defaultAfter(engine.engine()))
                        + "' disabled or failed)"));

        if (!engine.misplacedFilterOf(config).isEmpty()) {
            throw new IllegalArgumentException("generator '" + name + "': engine '" + engine.engine() + "' filters by '"
                    + engine.filterName() + "', not by " + engine.misplacedFilterOf(config));
        }
        Set<String> selected = new LinkedHashSet<>(engine.filterOf(config));
        if (!selected.isEmpty()) {
            Set<String> available;
            synchronized (model) {
                available = engine.discriminatorNames(model);
            }
            Set<String> unknown = new LinkedHashSet<>(selected);
            unknown.removeAll(available);
            if (!unknown.isEmpty()) {
                throw new IllegalArgumentException("generator '" + name + "': unknown " + engine.filterName() + " "
                        + unknown + " (model has " + new TreeSet<>(available) + ")");
            }
        }

        if (config.getType() == null || config.getType().isBlank()) {
            throw new IllegalArgumentException("generator '" + name + "': no template type (descriptor name)");
        }
        if (config.getUris().isEmpty()) {
            throw new IllegalArgumentException("generator '" + name + "': no template uris");
        }
        if (config.getTargetDirectory() == null || config.getTargetDirectory().isBlank()) {
            throw new IllegalArgumentException("generator '" + name + "': no targetDirectory");
        }
        File target = resolveFile(environment, config.getTargetDirectory());

        Map<String, Object> variables = variables(environment, engine, target);
        LinkedHashMap<String, URI> uris = new TemplateUriResolver(environment).resolveAll(config.getUris());

        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        URLClassLoader loader = GeneratorClassLoaders.create(environment, config);
        thread.setContextClassLoader(loader);
        try {
            Collection<Class> helpers = new LinkedHashSet<>();
            for (String helper : config.getHelpers()) {
                helpers.add(load(loader, helper, "helper"));
            }
            Class contextAccessor = null;
            if (config.isScanDependencies()) {
                helpers.addAll(TemplateHelperFinder.collectHelpersAsClass(config.getScanPackages(), loader));
                if (config.getContextAccessor() == null || config.getContextAccessor().isBlank()) {
                    contextAccessor = TemplateHelperFinder.findContextAccessorAsClass(config.getScanPackages(), loader).orElse(null);
                }
            }
            if (config.getContextAccessor() != null && !config.getContextAccessor().isBlank()) {
                contextAccessor = load(loader, config.getContextAccessor().trim(), "contextAccessor");
            }

            ModelGeneratorContext generatorContext = ModelGenerator.createGeneratorContext(
                    ModelGenerator.CreateGeneratorContextArgument.builder()
                            .descriptorName(config.getType())
                            .uris(uris)
                            .helpers(helpers)
                            .contextAccessor(contextAccessor)
                            .generatorTemplateMixin(engine.templateMixin())
                            .build());

            // The engines build a *ModelResourceSupport over the shared model's resource set (setupRelativeUriRoot
            // rewrites resource contents), which is not thread safe: two generators of one parallel phase on the same
            // model failed with ArrayIndexOutOfBounds / NoSuchElement. The engine run is therefore serialized per model;
            // template loading, class loaders and everything above stay parallel.
            long lockRequested = System.nanoTime();
            synchronized (model) {
                long engineStart = System.nanoTime();
                List<String> files = engine.generate(model, generatorContext, selected, target,
                        LoggerFactory.getLogger("generator." + name), () -> variables, config.isValidateChecksum());
                long engineEnd = System.nanoTime();
                // prepare = uris, class loader, helpers, templates; wait = blocked by another generator on the
                // same model (the engine run is serialized per model); engine = the generation itself
                LOG.info(String.format(java.util.Locale.ROOT,
                        "generator %s timing: prepare %.2f s, wait for %s model %.2f s, engine %.2f s, %d files",
                        name, (lockRequested - prepareStart) / 1e9, engine.engine(), (engineStart - lockRequested) / 1e9,
                        (engineEnd - engineStart) / 1e9, files == null ? 0 : files.size()));
                return files;
            }
        } catch (LinkageError e) {
            throw new IllegalStateException("generator '" + name + "': a class of the engine or of the templates could "
                    + "not be loaded (" + e.getClass().getSimpleName() + ": " + e.getMessage()
                    + "); generator class path: " + GeneratorClassLoaders.describe(loader), e);
        } finally {
            thread.setContextClassLoader(previous);
            try {
                loader.close();
            } catch (IOException e) {
                LOG.debug("could not close the class loader of generator {}", name, e);
            }
        }
    }

    private static Class load(ClassLoader loader, String className, String what) {
        try {
            return loader.loadClass(className);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("could not load " + what + " class '" + className + "'", e);
        }
    }

    private static File resolveFile(GeneratorEnvironment environment, String path) {
        File file = new File(path);
        if (!file.isAbsolute()) {
            file = new File(environment.getBaseDirectory(), path);
        }
        return file.toPath().toAbsolutePath().normalize().toFile();
    }

    // -------------------------------------------------------------------------
    // D2: template variables
    // -------------------------------------------------------------------------

    /**
     * The extra template variables: for each source in {@code variablePrecedence} (default: projectProperties,
     * templateVariables, propertiesFiles, environmentVariables) its entries are put, a later source overwrites an
     * earlier one; keys go through the engine's {@code generalizeName}. The map is synchronized because the engines
     * hand it to the context accessor and read it from parallel template tasks.
     */
    private Map<String, Object> variables(GeneratorEnvironment environment, GeneratorEngines engine, File target)
            throws IOException {
        Map<String, Object> extras = Collections.synchronizedMap(new LinkedHashMap<>());
        List<String> precedence = config.getVariablePrecedence().isEmpty()
                ? GeneratorWorkConfig.DEFAULT_VARIABLE_PRECEDENCE : config.getVariablePrecedence();
        for (String source : precedence) {
            switch (source.trim().toLowerCase(Locale.ROOT)) {
                case "projectproperties":
                    putAll(extras, engine, environment.getProjectProperties());
                    break;
                case "templatevariables":
                    putAll(extras, engine, config.getTemplateParameters());
                    break;
                case "propertiesfiles":
                    for (String parameterFile : config.getParameterFiles()) {
                        putAll(extras, engine, readParameterFile(environment, parameterFile, target));
                    }
                    break;
                case "environmentvariables":
                case "systemvariables": // alias of environmentVariables, as in the legacy plugins
                    putAll(extras, engine, environment.getEnvironmentVariables().get());
                    break;
                case "systemproperties":
                    Map<String, String> properties = new LinkedHashMap<>();
                    System.getProperties().stringPropertyNames().forEach(k -> properties.put(k, System.getProperty(k)));
                    putAll(extras, engine, properties);
                    break;
                default:
                    throw new IllegalArgumentException("generator '" + config.getName() + "': unknown variablePrecedence "
                            + "source '" + source + "' (projectProperties, templateVariables, propertiesFiles, "
                            + "environmentVariables, systemProperties)");
            }
        }
        return extras;
    }

    private static void putAll(Map<String, Object> extras, GeneratorEngines engine, Map<String, String> source) {
        if (source == null) {
            return;
        }
        source.forEach((k, v) -> {
            if (k != null && v != null) {
                extras.put(engine.generalizeName(k), v);
            }
        });
    }

    /** A parameter file is resolved against the base directory, then the target directory; a missing one fails. */
    private Map<String, String> readParameterFile(GeneratorEnvironment environment, String path, File target)
            throws IOException {
        File file = resolveFile(environment, path);
        if (!file.exists() && !new File(path).isAbsolute()) {
            File inTarget = new File(target, path);
            if (inTarget.exists()) {
                file = inTarget;
            }
        }
        if (!file.isFile()) {
            throw new IllegalArgumentException("generator '" + config.getName() + "': parameter file does not exist: "
                    + file.getAbsolutePath());
        }
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        Map<String, String> values = new LinkedHashMap<>();
        properties.stringPropertyNames().forEach(k -> values.put(k, properties.getProperty(k)));
        return values;
    }

    // -------------------------------------------------------------------------
    // Failure text
    // -------------------------------------------------------------------------

    /** {@code generator '<name>': <message>} followed by the distinct messages of the causes. */
    private String failureMessage(Throwable t) {
        List<String> parts = new ArrayList<>();
        Throwable current = t;
        for (int depth = 0; current != null && depth < 8; depth++) {
            String text = current.getMessage() != null && !current.getMessage().isBlank()
                    ? current.getMessage() : current.getClass().getName();
            if (!parts.contains(text)) {
                parts.add(text);
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        String head = parts.get(0);
        String prefix = "generator '" + config.getName() + "': ";
        String message = head.startsWith(prefix) ? head : prefix + head;
        if (parts.size() > 1) {
            message += " (caused by: " + String.join(" <- ", parts.subList(1, parts.size())) + ")";
        }
        return message;
    }
}
