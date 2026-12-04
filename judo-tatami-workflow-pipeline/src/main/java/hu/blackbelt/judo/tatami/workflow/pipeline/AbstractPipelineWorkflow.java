package hu.blackbelt.judo.tatami.workflow.pipeline;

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
import hu.blackbelt.judo.meta.esm.runtime.EsmModelCache;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.pipeline.GeneratorPlacement;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.pipeline.PipelineStage;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionWork;
import hu.blackbelt.judo.tatami.asm2query.Asm2QueryWork;
import hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakWork;
import hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsWork;
import hu.blackbelt.judo.tatami.asm2script.Asm2ScriptWork;
import hu.blackbelt.judo.tatami.core.workflow.engine.WorkFlowEngine;
import hu.blackbelt.judo.tatami.core.workflow.flow.WorkFlow;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.esm2psm.Esm2PsmWork;
import hu.blackbelt.judo.tatami.esm2ui.Esm2UiWork;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork;
import hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureWork;
import hu.blackbelt.judo.tatami.rdbms2liquibase.Rdbms2LiquibaseWork;
import hu.blackbelt.judo.tatami.script2operation.Script2OperationWork;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowMetricsCollector;
import hu.blackbelt.judo.tatami.workflow.ModelVersions;
import hu.blackbelt.judo.tatami.workflow.WorkflowHelper;
import hu.blackbelt.judo.tatami.workflow.WorkflowMetrics;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorResults;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWorkFactory;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static hu.blackbelt.judo.tatami.core.workflow.engine.WorkFlowEngineBuilder.aNewWorkFlowEngine;
import static hu.blackbelt.judo.tatami.core.workflow.flow.ParallelFlow.Builder.aNewParallelFlow;
import static hu.blackbelt.judo.tatami.core.workflow.flow.SequentialFlow.Builder.aNewSequentialFlow;

/**
 * Abstract base class for pipeline workflows.
 * <p>
 * Handles model loading, stage ordering (sequential/parallel), and parameter management.
 * Work classes read engine-specific parameters from the {@link TransformationContext}, so each
 * concrete pipeline overrides {@link #setupWorkParameters()} to put the right parameter objects
 * into the context before the workflow starts.
 *
 * <p>For Work classes with separate ETL/Zeta implementations (Pattern B — e.g.
 * {@code PsmValidationWork} vs {@code PsmValidationZetaWork}), concrete pipelines override the
 * corresponding abstract factory method.
 *
 * <p>Two implementations exist:
 * <ul>
 *   <li>{@link EpsilonPipelineWorkflow} — ETL transformations + EVL validations</li>
 *   <li>{@link ZetaPipelineWorkflow} — Zeta transformations + Zeta validations</li>
 * </ul>
 */
@Slf4j
public abstract class AbstractPipelineWorkflow {

    @Getter
    protected final TransformationContext transformationContext;

    @Getter
    protected final PipelineParameters parameters;

    @Getter
    protected final WorkflowMetrics metrics;

    /** Explicitly set generator factory; when null, {@link ServiceLoader} finds one. */
    private GeneratorWorkFactory generatorWorkFactory;

    protected AbstractPipelineWorkflow(PipelineParameters parameters) {
        this(parameters, new TransformationContext(null));
    }

    /**
     * Creates a workflow that fills the caller's {@link TransformationContext} instead of an own one, so that the
     * caller (e.g. {@code PipelineFacade}) reads the models the pipeline produced from the context it already holds.
     *
     * @param parameters            the pipeline parameters
     * @param transformationContext the context the workflow loads its models into and the works read from; not null
     * @throws NullPointerException if {@code transformationContext} is null
     */
    protected AbstractPipelineWorkflow(PipelineParameters parameters, TransformationContext transformationContext) {
        this.parameters = parameters;
        this.transformationContext = Objects.requireNonNull(transformationContext, "transformationContext");
        this.metrics = parameters.getEnableMetrics() ? new DefaultWorkflowMetricsCollector() : null;
    }

    // -------------------------------------------------------------------------
    // Model loading helpers (shared)
    // -------------------------------------------------------------------------

    protected void loadEsmModel(EsmModel esmModel, URI esmModelSourceURI) {
        EsmModel loaded = esmModel;
        if (loaded == null && esmModelSourceURI != null) {
            try {
                loaded = EsmModel.loadEsmModel(
                        EsmModel.LoadArguments.esmLoadArgumentsBuilder()
                                .inputStream(esmModelSourceURI.toURL().openStream())
                                .build());
            } catch (Exception e) {
                throw new IllegalStateException("Cannot load ESM model from " + esmModelSourceURI, e);
            }
        }
        if (loaded != null) {
            transformationContext.put(loaded);
            // the context names its files after the root model (<modelName>-esm.model, ...), as WorkflowHelper does
            loaded.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst()
                    .ifPresent(root -> {
                        transformationContext.setModelName(root.getName());
                        // Placeholder -> concrete version: the only normalize call of a run, so every output carries one
                        // identical (timestamped) version. A concrete or null root version is kept as is.
                        if (WorkflowHelper.MODEL_VERSION_PLACEHOLDER.equals(root.getVersion())) {
                            root.setVersion(ModelVersions.normalize(parameters.getModelVersion()));
                        }
                    });
        }
    }

    protected void loadPsmModel(PsmModel psmModel, URI psmModelSourceURI) {
        PsmModel loaded = psmModel;
        if (loaded == null && psmModelSourceURI != null) {
            try {
                loaded = PsmModel.loadPsmModel(
                        PsmModel.LoadArguments.psmLoadArgumentsBuilder()
                                .inputStream(psmModelSourceURI.toURL().openStream())
                                .build());
            } catch (Exception e) {
                throw new IllegalStateException("Cannot load PSM model from " + psmModelSourceURI, e);
            }
        }
        if (loaded != null) {
            transformationContext.put(loaded);
            loaded.getPsmModelResourceSupport().getStreamOfPsmNamespaceModel().findFirst()
                    .ifPresent(root -> transformationContext.setModelName(root.getName()));
        }
    }

    // -------------------------------------------------------------------------
    // Abstract methods — implemented by concrete pipelines
    // -------------------------------------------------------------------------

    /**
     * Put engine-specific work parameter objects into {@link #transformationContext}.
     * Work classes (Esm2PsmWork, Psm2AsmWork, etc.) read their parameters from the context.
     */
    protected abstract void setupWorkParameters();

    /** Pattern B: PSM validation has separate EVL and Zeta classes. */
    protected abstract Work createPsmValidationWork();

    /** Pattern B: ASM validation has separate EVL and Zeta classes. */
    protected abstract Work createAsmValidationWork();

    /** Pattern B: Expression-on-ASM validation has separate EVL and Zeta classes. */
    protected abstract Work createExpressionValidationWork();

    /** Pattern A: ESM validation reads its ValidationMode from context (set by {@link #setupWorkParameters()}). */
    protected abstract Work createEsmValidationWork();

    // -------------------------------------------------------------------------
    // Shared factory methods — parameters are read from context by Work classes
    // -------------------------------------------------------------------------

    protected Work createEsm2PsmWork() {
        return new Esm2PsmWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createPsm2AsmWork() {
        return new Psm2AsmWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createPsm2MeasureWork() {
        return new Psm2MeasureWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createAsm2ExpressionWork() {
        return new Asm2ExpressionWork(transformationContext).withMetricsCollector(metrics);
    }

    /**
     * The query stage. {@link Asm2QueryWork} builds the query model from the expression model {@code Asm2ExpressionWork}
     * created in this run, and skips with a WARN (nothing put into the context) when there is none.
     */
    protected Work createAsm2QueryWork() {
        return new Asm2QueryWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createAsm2ScriptWork() {
        return new Asm2ScriptWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createAsm2KeycloakWork() {
        return new Asm2KeycloakWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createAsm2RdbmsWork(String dialect) {
        return new Asm2RdbmsWork(transformationContext, dialect).withMetricsCollector(metrics);
    }

    protected Work createRdbms2LiquibaseWork(String dialect) {
        return new Rdbms2LiquibaseWork(transformationContext, dialect).withMetricsCollector(metrics);
    }

    protected Work createScript2OperationWork() {
        return new Script2OperationWork(transformationContext).withMetricsCollector(metrics);
    }

    protected Work createEsm2UiWork() {
        return new Esm2UiWork(transformationContext).withMetricsCollector(metrics);
    }

    // -------------------------------------------------------------------------
    // Generators
    // -------------------------------------------------------------------------

    /** Message of the failure when generators are configured but no {@link GeneratorWorkFactory} is available. */
    public static final String NO_GENERATOR_FACTORY_MESSAGE =
            "Generators are configured but generator support 'judo-tatami-workflow-pipeline-generator' "
                    + "is not on the class path (no GeneratorWorkFactory found via ServiceLoader)";

    /**
     * Sets the factory that creates the Works of the configured generators, instead of finding one with
     * {@link ServiceLoader} (used by tests and by callers that wrap the workflow).
     *
     * @param generatorWorkFactory the factory, null = use {@link ServiceLoader}
     * @return this workflow
     */
    public AbstractPipelineWorkflow withGeneratorWorkFactory(GeneratorWorkFactory generatorWorkFactory) {
        this.generatorWorkFactory = generatorWorkFactory;
        return this;
    }

    /**
     * Finds the generator factory: the explicitly set one, else the first {@link GeneratorWorkFactory} registered
     * in {@code META-INF/services} (looked up in this bundle's class loader, then in the thread context loader).
     *
     * @return the factory
     * @throws IllegalStateException when none is available
     */
    protected GeneratorWorkFactory findGeneratorWorkFactory() {
        if (generatorWorkFactory != null) {
            return generatorWorkFactory;
        }
        for (ClassLoader loader : new ClassLoader[] {GeneratorWorkFactory.class.getClassLoader(),
                Thread.currentThread().getContextClassLoader()}) {
            if (loader == null) {
                continue;
            }
            for (GeneratorWorkFactory factory : ServiceLoader.load(GeneratorWorkFactory.class, loader)) {
                return factory;
            }
        }
        throw new IllegalStateException(NO_GENERATOR_FACTORY_MESSAGE);
    }

    /**
     * Creates the generator Works for the enabled entries of {@code parameters.getGenerators()}, in configuration
     * order, with the placement phase (parallel layout) of each. Creates the {@link GeneratorResults} collector in
     * the context. Fails before any stage runs when a factory is needed and not available.
     */
    private List<PlacedGenerator> createGeneratorWorks() {
        List<GeneratorWorkConfig> enabled = new ArrayList<>();
        if (parameters.getGenerators() != null) {
            for (GeneratorWorkConfig generator : parameters.getGenerators()) {
                if (generator.isEnabled()) {
                    enabled.add(generator);
                }
            }
        }
        if (enabled.isEmpty()) {
            return new ArrayList<>();
        }
        GeneratorWorkFactory factory = findGeneratorWorkFactory();
        if (!transformationContext.getByClass(GeneratorResults.class).isPresent()) {
            transformationContext.put(new GeneratorResults());
        }
        List<PlacedGenerator> placed = new ArrayList<>();
        for (GeneratorWorkConfig generator : enabled) {
            PlacedGenerator placedGenerator;
            try {
                placedGenerator = new PlacedGenerator(generator);
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("Generator '" + generator.getName() + "': " + e.getMessage(), e);
            }
            placedGenerator.work = factory.create(generator, transformationContext, metrics);
            placed.add(placedGenerator);
        }
        return placed;
    }

    /** A generator Work together with its parallel phase and sequential slot (design D3). */
    private static final class PlacedGenerator {
        private final GeneratorWorkConfig config;
        private final int parallelPhase;
        private final String sequentialSlot;
        private Work work;

        private PlacedGenerator(GeneratorWorkConfig config) {
            this.config = config;
            this.parallelPhase = GeneratorPlacement.parallelPhase(config.getEngine(), config.getAfter());
            this.sequentialSlot = sequentialSlot(config);
        }
    }

    /** The fixed stage order of the sequential layout; a generator slot is "right after" one of these. */
    private static final List<String> SEQUENTIAL_SLOTS = List.of(
            "load", "validateEsm", "esm2psm", "esm2ui", "validatePsm", "psm2asm", "psm2measure", "validateAsm",
            "asm2expression", "expressionValidation", "asm2keycloak", "asm2script", "script2operation",
            "asm2rdbms", "rdbms2liquibase", "asm2query");

    /**
     * The sequential slot of a generator: right after the work of its {@code after} stage (after the last dialect
     * work for the dialect stages), but not before the validation that makes the engine's model usable:
     * {@code esm} after validateEsm, {@code ui} after esm2ui, {@code psm} after validatePsm. A disabled
     * {@code after} stage keeps its slot.
     */
    private static String sequentialSlot(GeneratorWorkConfig config) {
        String after = config.getAfter() != null ? config.getAfter() : GeneratorPlacement.defaultAfter(config.getEngine());
        String afterSlot;
        if (GeneratorPlacement.LOAD.equalsIgnoreCase(after.trim())) {
            afterSlot = "load";
        } else {
            PipelineStage stage = GeneratorPlacement.parseStage(after).orElseThrow(
                    () -> new IllegalArgumentException("Unknown 'after' value '" + config.getAfter() + "'"));
            // throws IllegalArgumentException for jsl2psm / jsl2ui
            GeneratorPlacement.stagePhase(stage);
            afterSlot = SEQUENTIAL_SLOTS.stream().filter(slot -> slot.equalsIgnoreCase(stage.name())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Stage " + stage + " has no slot"));
        }
        String minimumSlot;
        switch (config.getEngine()) {
            case "esm":
                minimumSlot = "validateEsm";
                break;
            case "ui":
                minimumSlot = "esm2ui";
                break;
            default:
                minimumSlot = "validatePsm";
                break;
        }
        return SEQUENTIAL_SLOTS.indexOf(afterSlot) >= SEQUENTIAL_SLOTS.indexOf(minimumSlot) ? afterSlot : minimumSlot;
    }

    /** One parallel phase: the transformation works plus the generators placed in that phase. */
    /**
     * One parallel phase: the transformation works plus the generators placed in that phase. With a {@code lane}
     * the generators are launched into it (they start with the phase but do not hold it open); without one they are
     * members of the phase.
     */
    private static Optional<Work> parallelPhase(PipelineTimeline timeline, GeneratorLane lane, String name, int number,
                                                List<PlacedGenerator> generators, Stream<Optional<Work>> works) {
        String label = "phase " + number;
        Stream<Optional<Work>> generatorWorks = generators.stream()
                .filter(g -> g.parallelPhase == number)
                .map(g -> {
                    Work timed = timeline.wrap(g.work, label);
                    return Optional.of(lane != null ? lane.launcher(timed) : timed);
                });
        return Optional.of(timeline.wrap(aNewParallelFlow()
                .named(name)
                .execute(Stream.concat(works.map(w -> w.map(work -> timeline.wrap(work, label))), generatorWorks))
                .build(), label + " (wall)"));
    }

    // -------------------------------------------------------------------------
    // Pipeline execution
    // -------------------------------------------------------------------------

    public WorkReport startPipeline() {
        // generators are resolved first: no factory on the class path fails the run before any stage
        List<PlacedGenerator> generators = createGeneratorWorks();

        setupWorkParameters();

        PipelineParameters p = parameters;

        if (p.getRunInParallel()) {
            // JNG-6461: install the EsmModelCache content adapter single-threaded, before parallel works read the ESM
            transformationContext.getByClass(EsmModel.class).ifPresent(esm -> EsmModelCache.getCache(esm.getResourceSet()));
        }

        Optional<Work> validateEsmWork = p.getValidateModels()
                ? Optional.of(createEsmValidationWork())
                : Optional.empty();

        Optional<Work> validatePsmWork = p.getValidateModels()
                ? Optional.of(createPsmValidationWork())
                : Optional.empty();

        Optional<Work> validateAsmWork = p.getValidateModels()
                ? Optional.of(createAsmValidationWork())
                : Optional.empty();

        Optional<Work> esm2PsmWork = p.getIgnoreEsm2Psm()
                ? Optional.empty()
                : Optional.of(createEsm2PsmWork());

        Optional<Work> psm2AsmWork = p.getIgnorePsm2Asm()
                ? Optional.empty()
                : Optional.of(createPsm2AsmWork());

        Optional<Work> psm2MeasureWork = p.getIgnorePsm2Measure()
                ? Optional.empty()
                : Optional.of(createPsm2MeasureWork());

        Optional<Work> asm2ExpressionWork = p.getIgnoreAsm2Expression()
                ? Optional.empty()
                : Optional.of(createAsm2ExpressionWork());

        Optional<Work> expressionValidationWork = (p.getValidateModels() && !p.getIgnoreAsm2Expression())
                ? Optional.of(createExpressionValidationWork())
                : Optional.empty();

        // requires the ASM (psm2asm) of this run; without an expression model of this run the work itself skips with a WARN
        if (!p.getIgnoreAsm2Query() && p.getIgnorePsm2Asm()) {
            log.warn("Query model is not built: the {} stage is enabled but {} is ignored, there is no ASM model of this run",
                    "asm2query", "psm2asm");
        }
        Optional<Work> asm2QueryWork = (p.getIgnoreAsm2Query() || p.getIgnorePsm2Asm())
                ? Optional.empty()
                : Optional.of(createAsm2QueryWork());

        Optional<Work> asm2ScriptWork = p.getIgnoreAsm2Script()
                ? Optional.empty()
                : Optional.of(createAsm2ScriptWork());

        Optional<Work> asm2KeycloakWork = p.getIgnoreAsm2Keycloak()
                ? Optional.empty()
                : Optional.of(createAsm2KeycloakWork());

        Optional<Work> script2OperationWork = (p.getIgnoreAsm2Script() || p.getIgnoreScript2Operation())
                ? Optional.empty()
                : Optional.of(createScript2OperationWork());

        Optional<Work> esm2UiWork = p.getIgnoreEsm2Ui()
                ? Optional.empty() : Optional.of(createEsm2UiWork());

        Stream<Optional<Work>> rdbmsWorks = p.getIgnoreAsm2Rdbms()
                ? Stream.empty()
                : p.getDialectList().stream().map(dialect -> Optional.of(createAsm2RdbmsWork(dialect)));

        Stream<Optional<Work>> liquibaseWorks = (p.getIgnoreAsm2Rdbms() || p.getIgnoreRdbms2Liquibase())
                ? Stream.empty()
                : p.getDialectList().stream().map(dialect -> Optional.of(createRdbms2LiquibaseWork(dialect)));

        WorkFlow workflow;

        PipelineTimeline timeline = new PipelineTimeline();
        // generators of phases 2..7 run off the phase barriers (see GeneratorLane); the FINAL_PHASE ones stay inline
        long laneGenerators = generators.stream().filter(g -> g.parallelPhase != GeneratorPlacement.FINAL_PHASE).count();
        GeneratorLane lane = p.getRunInParallel() && laneGenerators > 0 ? new GeneratorLane((int) laneGenerators) : null;

        if (p.getRunInParallel()) {
            List<Optional<Work>> phases = new ArrayList<>();
            phases.add(parallelPhase(timeline, lane, "Source Validations", 1, generators, Stream.of(validateEsmWork)));
            phases.add(parallelPhase(timeline, lane, "ESM Transformations", 2, generators, Stream.of(esm2PsmWork, esm2UiWork)));
            // PSM validation needs the PSM produced by esm2psm (or the loaded source PSM when
            // esm2psm is ignored); it used to run before esm2psm and failed for ESM input.
            phases.add(parallelPhase(timeline, lane, "PSM Validations", 3, generators, Stream.of(validatePsmWork)));
            phases.add(parallelPhase(timeline, lane, "PSM Transformations", 4, generators, Stream.of(psm2AsmWork, psm2MeasureWork)));
            phases.add(parallelPhase(timeline, lane, "ASM Validations", 5, generators, Stream.of(validateAsmWork)));
            phases.add(parallelPhase(timeline, lane, "ASM Transformations", 6, generators, Stream.concat(
                    Stream.of(asm2ExpressionWork, asm2KeycloakWork, asm2ScriptWork),
                    rdbmsWorks)));
            phases.add(parallelPhase(timeline, lane, "Expression Validation and RDBMS/Script post-processing", 7, generators,
                    Stream.concat(Stream.of(expressionValidationWork, script2OperationWork), liquibaseWorks)));
            // after the last parallel block: never concurrent with work over the ASM or expression ResourceSet
            phases.add(asm2QueryWork.map(work -> timeline.wrap(work, "phase 8")));
            // generators placed behind the transformations (after phase 7 or asm2query)
            if (generators.stream().anyMatch(g -> g.parallelPhase == GeneratorPlacement.FINAL_PHASE)) {
                phases.add(parallelPhase(timeline, null, "Generators", GeneratorPlacement.FINAL_PHASE, generators, Stream.empty()));
            }
            if (lane != null) {
                phases.add(Optional.of(timeline.wrap(lane.joinWork(), "end")));
            }
            workflow = aNewSequentialFlow()
                    .named("Full Pipeline (parallel stages)")
                    .execute(phases.stream()).build();
        } else {
            // fixed stage order; every entry is a slot, generators are inserted right after their slot
            Map<String, Stream<Optional<Work>>> slots = new LinkedHashMap<>();
            slots.put("load", Stream.empty());
            slots.put("validateEsm", Stream.of(validateEsmWork));
            slots.put("esm2psm", Stream.of(esm2PsmWork));
            slots.put("esm2ui", Stream.of(esm2UiWork));
            slots.put("validatePsm", Stream.of(validatePsmWork));
            slots.put("psm2asm", Stream.of(psm2AsmWork));
            slots.put("psm2measure", Stream.of(psm2MeasureWork));
            slots.put("validateAsm", Stream.of(validateAsmWork));
            slots.put("asm2expression", Stream.of(asm2ExpressionWork));
            slots.put("expressionValidation", Stream.of(expressionValidationWork));
            slots.put("asm2keycloak", Stream.of(asm2KeycloakWork));
            slots.put("asm2script", Stream.of(asm2ScriptWork));
            slots.put("script2operation", Stream.of(script2OperationWork));
            slots.put("asm2rdbms", rdbmsWorks);
            slots.put("rdbms2liquibase", liquibaseWorks);
            slots.put("asm2query", Stream.of(asm2QueryWork));
            if (!new ArrayList<>(slots.keySet()).equals(SEQUENTIAL_SLOTS)) {
                throw new IllegalStateException("Sequential slot table out of sync");
            }
            List<Optional<Work>> ordered = new ArrayList<>();
            slots.forEach((slot, works) -> {
                works.forEach(w -> ordered.add(w.map(work -> timeline.wrap(work, slot))));
                generators.stream()
                        .filter(g -> g.sequentialSlot.equals(slot))
                        .forEach(g -> ordered.add(Optional.of(timeline.wrap(g.work, slot))));
            });
            workflow = aNewSequentialFlow()
                    .named("Full Pipeline (sequential)")
                    .execute(ordered.stream()).build();
        }

        WorkFlowEngine engine = aNewWorkFlowEngine().build();
        WorkReport report;
        try {
            report = engine.run(workflow);
        } finally {
            if (lane != null) {
                // a failed transformation skips the join: still no generator may write after the pipeline returned
                lane.close();
            }
            // also on failure: shows how far the run got and what it spent the time on
            log.info("{}", timeline.summary());
        }

        if (report.getStatus() == WorkStatus.FAILED) {
            throw new IllegalStateException("Pipeline failed", report.getError());
        }

        if (p.getEnableMetrics() && metrics != null) {
            int maxWidth = metrics.getExecutionTimes().keySet().stream()
                    .mapToInt(String::length).max().orElse(0);
            log.info("Pipeline summary: {}", metrics.getExecutionTimes().entrySet().stream()
                    .map(e -> "\n  - " + e.getKey()
                            + " ".repeat(maxWidth - e.getKey().length())
                            + " " + ((double) e.getValue()) / 1000.0 + " s")
                    .collect(Collectors.joining()));
        }

        return report;
    }
}
