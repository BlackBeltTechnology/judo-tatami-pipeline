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

import hu.blackbelt.judo.generator.commons.GeneratedFile;
import hu.blackbelt.judo.generator.commons.GeneratorParameter;
import hu.blackbelt.judo.generator.commons.ModelGenerator;
import hu.blackbelt.judo.generator.commons.ModelGeneratorContext;
import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.generator.engine.EsmGenerator;
import hu.blackbelt.judo.meta.esm.generator.engine.EsmGeneratorParameter;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.support.EsmModelResourceSupport;
import hu.blackbelt.judo.meta.psm.PsmUtils;
import hu.blackbelt.judo.meta.psm.generator.engine.PsmGenerator;
import hu.blackbelt.judo.meta.psm.generator.engine.PsmGeneratorParameter;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.psm.support.PsmModelResourceSupport;
import hu.blackbelt.judo.meta.ui.Application;
import hu.blackbelt.judo.meta.ui.generator.engine.UiGenerator;
import hu.blackbelt.judo.meta.ui.generator.engine.UiGeneratorParameter;
import hu.blackbelt.judo.meta.ui.generator.engine.UiGeneratorTemplateMixin;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.meta.ui.support.UiModelResourceSupport;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import org.slf4j.Logger;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The three generator engines (PSM, ESM, UI) behind one small interface, so that {@link GeneratorWork} is generic
 * (design D1). Each binding knows its model class, how the engine names its actors / applications, how it
 * normalises template variable names, and how to call the engine with the legacy-equal parameters: the global and
 * the per-actor / per-application target directory resolver both return the target directory, the filter is a
 * predicate on {@code ns::Name} (PSM, ESM: {@code getFQName}) or on the application FQName (UI), and the log is
 * always supplied (the engines then never create Epsilon's logger).
 * <p>
 * The engine's {@code execute} result is captured around {@code ModelGenerator.generateToDirectory} so that the
 * generated file list is the engine's own result.
 * See change: yaml-pipeline-generators.
 */
abstract class GeneratorEngines {

    /** Engine name as configured: {@code psm}, {@code esm} or {@code ui}. */
    abstract String engine();

    /** The model class looked up in the {@code TransformationContext}. */
    abstract Class<?> modelType();

    /** Name of the filter list: {@code actors} or {@code applications}. */
    abstract String filterName();

    /** The configured filter list of this engine. */
    abstract List<String> filterOf(GeneratorWorkConfig config);

    /** The configured list of the other engines, which this one cannot honour (empty when none is set). */
    abstract List<String> misplacedFilterOf(GeneratorWorkConfig config);

    /** The names the filter list is matched against, in the model. */
    abstract Set<String> discriminatorNames(Object model);

    /** The engine's template variable name normalisation ({@code generalizeName}). */
    abstract String generalizeName(String name);

    /** Optional Jackson mixin of the template descriptor class (UI: {@code applicationBased}). */
    Supplier<Class<?>> templateMixin() {
        return null;
    }

    /**
     * Runs the engine and writes the files.
     *
     * @param model            the model from the context
     * @param context          the generator context (descriptor, templates, helpers, context accessor)
     * @param selected         the selected actor / application names, empty = all
     * @param target           the target directory (global and per-discriminator)
     * @param log              the log handed to the engine, never null
     * @param variables        the extra template context variables
     * @param validateChecksum the checksum protection of generated files
     * @return the generated files, relative to the target directory
     * @throws Exception whatever the engine throws
     */
    abstract List<String> generate(Object model, ModelGeneratorContext context, Set<String> selected, File target,
                                   Logger log, Supplier<Map<String, ?>> variables, boolean validateChecksum) throws Exception;

    /** The binding of an engine name, or null when the name is not {@code psm|esm|ui}. */
    static GeneratorEngines of(String engine) {
        if (engine == null) {
            return null;
        }
        switch (engine.trim().toLowerCase()) {
            case "psm":
                return new Psm();
            case "esm":
                return new Esm();
            case "ui":
                return new Ui();
            default:
                return null;
        }
    }

    private static <T> Predicate<T> predicate(Set<String> selected, Function<T, String> name) {
        return selected.isEmpty() ? t -> true : t -> selected.contains(name.apply(t));
    }

    /**
     * Calls {@code ModelGenerator.generateToDirectory} with the engine's mapped parameters, but with an executor that
     * records the engine's result; returns the paths of the files the engine generated.
     */
    private static <T> List<String> write(GeneratorParameter<T> mapped,
                                          Function<GeneratorParameter<T>, hu.blackbelt.judo.generator.commons.GeneratorResult<T>> executor)
            throws Exception {
        AtomicReference<hu.blackbelt.judo.generator.commons.GeneratorResult<T>> captured = new AtomicReference<>();
        GeneratorParameter<T> recording = GeneratorParameter.<T>generatorParameter()
                .generatorContext(mapped.getGeneratorContext())
                .discriminatorPredicate(mapped.getDiscriminatorPredicate())
                .discriminatorTargetDirectoryResolver(mapped.getDiscriminatorTargetDirectoryResolver())
                .discriminatorTargetNameResolver(mapped.getDiscriminatorTargetNameResolver())
                .targetDirectoryResolver(mapped.getTargetDirectoryResolver())
                .log(mapped.getLog())
                .extraContextVariables(mapped.getExtraContextVariables())
                .validateChecksum(mapped.isValidateChecksum())
                .normalizerRegistry(mapped.getNormalizerRegistry())
                .performExecutor(p -> {
                    hu.blackbelt.judo.generator.commons.GeneratorResult<T> result = executor.apply(p);
                    captured.set(result);
                    return result;
                })
                .build();
        ModelGenerator.generateToDirectory(recording);

        List<String> paths = new ArrayList<>();
        hu.blackbelt.judo.generator.commons.GeneratorResult<T> result = captured.get();
        if (result != null) {
            result.getGenerated().stream().filter(GeneratedFile::isCondition).forEach(f -> paths.add(f.getPath()));
            result.getGeneratedByDiscriminator().entrySet().stream()
                    .filter(e -> mapped.getDiscriminatorPredicate().test(e.getKey()))
                    .forEach(e -> e.getValue().stream().filter(GeneratedFile::isCondition).forEach(f -> paths.add(f.getPath())));
        }
        return paths;
    }

    // -------------------------------------------------------------------------
    // PSM
    // -------------------------------------------------------------------------

    private static final class Psm extends GeneratorEngines {
        @Override String engine() { return "psm"; }
        @Override Class<?> modelType() { return PsmModel.class; }
        @Override String filterName() { return "actors"; }
        @Override List<String> filterOf(GeneratorWorkConfig config) { return config.getActors(); }
        @Override List<String> misplacedFilterOf(GeneratorWorkConfig config) { return config.getApplications(); }
        @Override String generalizeName(String name) { return PsmGenerator.generalizeName(name); }

        private static String name(hu.blackbelt.judo.meta.psm.accesspoint.ActorType actor) {
            return PsmUtils.namespaceToString(actor.getNamespace()) + "::" + actor.getName();
        }

        @Override
        Set<String> discriminatorNames(Object model) {
            return PsmModelResourceSupport.psmModelResourceSupportBuilder()
                    .resourceSet(((PsmModel) model).getResourceSet()).build()
                    .getStreamOfPsmAccesspointActorType().map(Psm::name).collect(Collectors.toCollection(LinkedHashSet::new));
        }

        @Override
        List<String> generate(Object model, ModelGeneratorContext context, Set<String> selected, File target, Logger log,
                              Supplier<Map<String, ?>> variables, boolean validateChecksum) throws Exception {
            PsmGeneratorParameter parameter = PsmGeneratorParameter.psmGeneratorParameter()
                    .psmModel((PsmModel) model)
                    .generatorContext(context)
                    .actorTypePredicate(predicate(selected, Psm::name))
                    .actorTypeTargetDirectoryResolver(a -> target)
                    .targetDirectoryResolver(() -> target)
                    .log(log)
                    .extraContextVariables(variables)
                    .validateChecksum(validateChecksum)
                    .build();
            return write(PsmGenerator.mapPsmParameters(parameter), p -> PsmGenerator.execute(parameter));
        }
    }

    // -------------------------------------------------------------------------
    // ESM
    // -------------------------------------------------------------------------

    private static final class Esm extends GeneratorEngines {
        @Override String engine() { return "esm"; }
        @Override Class<?> modelType() { return EsmModel.class; }
        @Override String filterName() { return "actors"; }
        @Override List<String> filterOf(GeneratorWorkConfig config) { return config.getActors(); }
        @Override List<String> misplacedFilterOf(GeneratorWorkConfig config) { return config.getApplications(); }
        @Override String generalizeName(String name) { return EsmGenerator.generalizeName(name); }

        @Override
        Set<String> discriminatorNames(Object model) {
            return EsmModelResourceSupport.esmModelResourceSupportBuilder()
                    .resourceSet(((EsmModel) model).getResourceSet()).build()
                    .getStreamOfEsmAccesspointActorType().map(ActorType::getFQName)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }

        @Override
        List<String> generate(Object model, ModelGeneratorContext context, Set<String> selected, File target, Logger log,
                              Supplier<Map<String, ?>> variables, boolean validateChecksum) throws Exception {
            EsmGeneratorParameter parameter = EsmGeneratorParameter.esmGeneratorParameter()
                    .esmModel((EsmModel) model)
                    .generatorContext(context)
                    .actorTypePredicate(predicate(selected, ActorType::getFQName))
                    .actorTypeTargetDirectoryResolver(a -> target)
                    .targetDirectoryResolver(() -> target)
                    .log(log)
                    .extraContextVariables(variables)
                    .validateChecksum(validateChecksum)
                    .build();
            return write(EsmGenerator.mapEsmParameters(parameter), p -> EsmGenerator.execute(parameter));
        }
    }

    // -------------------------------------------------------------------------
    // UI
    // -------------------------------------------------------------------------

    private static final class Ui extends GeneratorEngines {
        @Override String engine() { return "ui"; }
        @Override Class<?> modelType() { return UiModel.class; }
        @Override String filterName() { return "applications"; }
        @Override List<String> filterOf(GeneratorWorkConfig config) { return config.getApplications(); }
        @Override List<String> misplacedFilterOf(GeneratorWorkConfig config) { return config.getActors(); }
        @Override String generalizeName(String name) { return UiGenerator.generalizeName(name); }
        @Override Supplier<Class<?>> templateMixin() { return () -> UiGeneratorTemplateMixin.class; }

        @Override
        Set<String> discriminatorNames(Object model) {
            return UiModelResourceSupport.uiModelResourceSupportBuilder()
                    .resourceSet(((UiModel) model).getResourceSet()).build()
                    .getStreamOfUiApplication().map(Application::getFQName)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }

        @Override
        List<String> generate(Object model, ModelGeneratorContext context, Set<String> selected, File target, Logger log,
                              Supplier<Map<String, ?>> variables, boolean validateChecksum) throws Exception {
            UiGeneratorParameter parameter = UiGeneratorParameter.uiGeneratorParameter()
                    .uiModel((UiModel) model)
                    .generatorContext(context)
                    .applicationPredicate(predicate(selected, Application::getFQName))
                    .applicationTargetDirectoryResolver(a -> target)
                    .targetDirectoryResolver(() -> target)
                    .log(log)
                    .extraContextVariables(variables)
                    .validateChecksum(validateChecksum)
                    .build();
            // UiGenerator.mapUiParameters is private: the mapping below is the same as the engine's
            // (the checksum file name of an application is its lower-cased, sanitised FQName)
            GeneratorParameter<Application> mapped = GeneratorParameter.<Application>generatorParameter()
                    .generatorContext(context)
                    .discriminatorPredicate(predicate(selected, Application::getFQName))
                    .extraContextVariables(variables)
                    .targetDirectoryResolver(() -> target)
                    .discriminatorTargetDirectoryResolver(a -> target)
                    .discriminatorTargetNameResolver(a -> a.getFQName().replaceAll("[^\\.A-Za-z0-9_]", "_").toLowerCase())
                    .log(log)
                    .performExecutor(p -> UiGenerator.execute(parameter))
                    .validateChecksum(validateChecksum)
                    .build();
            return write(mapped, p -> UiGenerator.execute(parameter));
        }
    }
}
