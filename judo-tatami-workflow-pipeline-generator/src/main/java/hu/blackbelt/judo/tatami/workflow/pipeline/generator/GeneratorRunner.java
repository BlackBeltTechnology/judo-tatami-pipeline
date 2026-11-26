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

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.LoadArguments.psmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.ui.runtime.UiModel.LoadArguments.uiLoadArgumentsBuilder;

/**
 * The logic of the {@code generate} goal (design D7), kept out of the mojo so that it is unit-testable: loads the
 * models the selected generators need ({@code <modelName>-psm.model}, {@code -esm.model}, {@code -ui.model}) from the
 * {@code destination} directory into a fresh {@link TransformationContext} (with the caller's
 * {@link GeneratorEnvironment}) and runs the selected generators <b>sequentially</b> through {@link GeneratorWork}.
 * <ul>
 *   <li>{@code modelName}: when null/blank, the single {@code *-<kind>.model} of each needed kind in the directory;
 *       none or several is an error naming the directory. When set, {@code <modelName>-<kind>.model} must exist.</li>
 *   <li>{@code filter} (property {@code pipeline.generator}): comma-separated generator names; a name that matches no
 *       configured generator is an error. Null/blank selects every enabled generator.</li>
 *   <li>{@code discriminator} (the removed {@code pipeline.discriminator}): set is an error pointing to
 *       {@code actors} / {@code applications}.</li>
 *   <li>{@code failOnError}: a failed generator throws a {@link GeneratorRunException} listing the failed
 *       generators (after all selected generators ran); with {@code false} it is only a warning.</li>
 * </ul>
 * See change: yaml-pipeline-generators.
 */
public final class GeneratorRunner {

    private static final Logger LOG = LoggerFactory.getLogger(GeneratorRunner.class);

    private final GeneratorEnvironment environment;

    /**
     * @param environment the environment of the <em>current</em> module (base directory, properties, resolver, realm)
     */
    public GeneratorRunner(GeneratorEnvironment environment) {
        this.environment = environment != null ? environment : GeneratorEnvironment.defaults();
    }

    /** The outcome of a run that did not throw. */
    public static final class Outcome {
        private final List<GeneratorResult> results;
        private final List<String> warnings;

        Outcome(List<GeneratorResult> results, List<String> warnings) {
            this.results = results;
            this.warnings = warnings;
        }

        /** One result per selected generator (SKIPPED for a disabled one), in configuration order. */
        public List<GeneratorResult> getResults() {
            return results;
        }

        /** Warnings (also logged): failed generators with {@code failOnError=false}, skipped disabled generators. */
        public List<String> getWarnings() {
            return warnings;
        }
    }

    /**
     * Runs the selected generators.
     *
     * @param generators    the configured generators
     * @param destination   the directory that holds the {@code <modelName>-<kind>.model} files
     * @param modelName     the model name, null/blank = detect
     * @param filter        comma-separated generator names, null/blank = all enabled
     * @param failOnError   whether a failed generator is an error
     * @param discriminator the removed {@code pipeline.discriminator}; must be null/blank
     * @return the outcome
     * @throws GeneratorRunException on any of the errors above
     */
    public Outcome run(List<GeneratorWorkConfig> generators, File destination, String modelName, String filter,
                       boolean failOnError, String discriminator) {
        if (discriminator != null && !discriminator.isBlank()) {
            throw new GeneratorRunException("pipeline.discriminator '" + discriminator + "' is no longer supported; "
                    + "select the actors / applications with `actors` / `applications` in the generator configuration");
        }
        List<String> warnings = new ArrayList<>();
        List<GeneratorWorkConfig> selected = select(generators, filter, warnings);
        if (selected.isEmpty()) {
            throw new GeneratorRunException("no enabled generator to run"
                    + (filter != null && !filter.isBlank() ? " (pipeline.generator='" + filter + "')" : "")
                    + "; configured generators: " + names(generators));
        }

        TransformationContext context = loadModels(selected, destination, modelName);
        context.put(environment);
        context.put(new GeneratorResults());

        List<GeneratorResult> results = new ArrayList<>();
        for (GeneratorWorkConfig config : generators) {
            if (!selected.contains(config)) {
                if (!config.isEnabled() && isNamed(config, filter)) {
                    results.add(GeneratorResult.builder().generatorName(config.getName()).status(GeneratorStatus.SKIPPED).build());
                }
                continue;
            }
            new GeneratorWork(config, context, null).call();
            results.add(context.getByClass(GeneratorResults.class)
                    .flatMap(r -> r.get(config.getName()))
                    .orElseThrow(() -> new IllegalStateException("generator '" + config.getName() + "' recorded no result")));
        }

        List<GeneratorResult> failed = results.stream()
                .filter(r -> r.getStatus() == GeneratorStatus.FAILED).collect(Collectors.toList());
        if (!failed.isEmpty()) {
            String description = failed.stream()
                    .map(r -> r.getError() != null ? r.getError() : "generator '" + r.getGeneratorName() + "' failed")
                    .collect(Collectors.joining("; "));
            if (failOnError) {
                throw new GeneratorRunException(failed.size() + " generator(s) failed: " + description
                        + " (set failOnError=false to continue)");
            }
            String warning = failed.size() + " generator(s) failed (failOnError=false): " + description;
            warnings.add(warning);
            LOG.warn(warning);
        }
        return new Outcome(results, warnings);
    }

    // -------------------------------------------------------------------------
    // Selection
    // -------------------------------------------------------------------------

    private static List<GeneratorWorkConfig> select(List<GeneratorWorkConfig> generators, String filter, List<String> warnings) {
        if (filter == null || filter.isBlank()) {
            return generators.stream().filter(GeneratorWorkConfig::isEnabled).collect(Collectors.toList());
        }
        Set<String> wanted = Arrays.stream(filter.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> known = generators.stream().map(GeneratorWorkConfig::getName).collect(Collectors.toSet());
        List<String> unknown = wanted.stream().filter(n -> !known.contains(n)).collect(Collectors.toList());
        if (!unknown.isEmpty()) {
            throw new GeneratorRunException("no generator named " + unknown + " (pipeline.generator='" + filter
                    + "'); configured generators: " + names(generators));
        }
        List<GeneratorWorkConfig> selected = new ArrayList<>();
        for (GeneratorWorkConfig config : generators) {
            if (wanted.contains(config.getName())) {
                if (config.isEnabled()) {
                    selected.add(config);
                } else {
                    String warning = "generator '" + config.getName() + "' is disabled (enabled: false) and is skipped";
                    warnings.add(warning);
                    LOG.warn(warning);
                }
            }
        }
        return selected;
    }

    private static boolean isNamed(GeneratorWorkConfig config, String filter) {
        return filter != null && Arrays.stream(filter.split(",")).map(String::trim).anyMatch(config.getName()::equals);
    }

    private static List<String> names(List<GeneratorWorkConfig> generators) {
        return generators.stream().map(GeneratorWorkConfig::getName).collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Model files
    // -------------------------------------------------------------------------

    private static TransformationContext loadModels(List<GeneratorWorkConfig> selected, File destination, String modelName) {
        // kind -> generators that need it, in order
        Map<String, List<String>> needed = new LinkedHashMap<>();
        for (GeneratorWorkConfig config : selected) {
            GeneratorEngines engine = GeneratorEngines.of(config.getEngine());
            if (engine == null) {
                throw new GeneratorRunException("generator '" + config.getName() + "': engine '" + config.getEngine()
                        + "' is not supported (psm, esm or ui)");
            }
            needed.computeIfAbsent(engine.engine(), k -> new ArrayList<>()).add(config.getName());
        }

        Map<String, File> files = new LinkedHashMap<>();
        final boolean explicitName = modelName != null && !modelName.isBlank();
        String resolvedName = explicitName ? modelName.trim() : null;
        for (Map.Entry<String, List<String>> entry : needed.entrySet()) {
            String kind = entry.getKey();
            String suffix = "-" + kind + ".model";
            File file;
            if (explicitName) {
                file = new File(destination, resolvedName + suffix);
                if (!file.isFile()) {
                    throw new GeneratorRunException("model file " + file.getAbsolutePath() + " not found (needed by "
                            + "generator(s) " + entry.getValue() + "); run `judo-pipeline:execute` with the "
                            + kind + " stage enabled first");
                }
            } else {
                File[] found = destination.listFiles((dir, n) -> n.endsWith(suffix));
                if (found == null || found.length == 0) {
                    throw new GeneratorRunException("no *" + suffix + " model file in " + destination.getAbsolutePath()
                            + " (needed by generator(s) " + entry.getValue() + "); run `judo-pipeline:execute` first "
                            + "or set pipeline.modelName");
                }
                if (found.length > 1) {
                    String list = Arrays.stream(found).map(File::getName).sorted().collect(Collectors.joining(", "));
                    throw new GeneratorRunException("several *" + suffix + " model files in "
                            + destination.getAbsolutePath() + " (" + list + "); set pipeline.modelName");
                }
                file = found[0];
                String name = file.getName().substring(0, file.getName().length() - suffix.length());
                // every needed kind is detected on its own (exactly one file each); all must name the same model
                if (resolvedName != null && !resolvedName.equals(name)) {
                    throw new GeneratorRunException("model files of different models in "
                            + destination.getAbsolutePath() + " ('" + resolvedName + "' and '" + name
                            + "'); set pipeline.modelName");
                }
                resolvedName = name;
            }
            files.put(kind, file);
        }

        TransformationContext context = new TransformationContext(resolvedName);
        for (Map.Entry<String, File> entry : files.entrySet()) {
            File file = entry.getValue();
            try {
                switch (entry.getKey()) {
                    case "psm":
                        context.put(PsmModel.loadPsmModel(psmLoadArgumentsBuilder().file(file).validateModel(false)));
                        break;
                    case "esm":
                        context.put(EsmModel.loadEsmModel(esmLoadArgumentsBuilder().file(file).validateModel(false)));
                        break;
                    default:
                        context.put(UiModel.loadUiModel(uiLoadArgumentsBuilder().file(file).name(file.getName()
                                .substring(0, file.getName().length() - "-ui.model".length())).validateModel(false)));
                        break;
                }
            } catch (Exception e) {
                throw new GeneratorRunException("could not load the model file " + file.getAbsolutePath() + ": "
                        + e.getMessage(), e);
            }
        }
        return context;
    }
}
