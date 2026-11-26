package hu.blackbelt.judo.tatami.workflow;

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
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.pipeline.GeneratorPlacement;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorResults;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWorkFactory;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Placement of the generator Works in the pipeline flow (design D3), in the parallel and the sequential layout,
 * and the failure when no {@link GeneratorWorkFactory} is available (D1). A recording factory stands in for the real
 * {@code GeneratorWork}; the transformation Works are wrapped to record when they run.
 * See change: yaml-pipeline-generators (TP-19, TP-20, TP-23).
 */
@DisplayName("Generator scheduling in the pipeline workflow")
class GeneratorSchedulingTest {

    /** Phase of every transformation work in the parallel layout (design.md, Context table). */
    private static final Map<String, Integer> PHASE_OF = Map.ofEntries(
            Map.entry("validateEsm", 1), Map.entry("esm2psm", 2), Map.entry("esm2ui", 2),
            Map.entry("validatePsm", 3), Map.entry("psm2asm", 4), Map.entry("psm2measure", 4),
            Map.entry("validateAsm", 5), Map.entry("asm2expression", 6), Map.entry("asm2keycloak", 6),
            Map.entry("asm2rdbms", 6), Map.entry("expressionValidation", 7), Map.entry("rdbms2liquibase", 7),
            Map.entry("asm2query", 8));

    /** How long a transformation work and a generator hold their phase open, so works of one phase overlap in time. */
    private static final long PARALLEL_HOLD_MS = 400;

    // -------------------------------------------------------------------------
    // Recording
    // -------------------------------------------------------------------------

    /**
     * Records the order of the start and the end of every transformation work and generator in one monotonic
     * sequence. Nothing is sampled at a point in time ("what is running now"): that raced with the sibling work's own
     * {@code started()} call. The phase of a generator is derived from the ordering the flow guarantees (see
     * {@link #possiblePhases}).
     */
    private static final class Recorder {
        private final AtomicInteger sequence = new AtomicInteger();
        final Map<String, Integer> start = new ConcurrentHashMap<>();
        final Map<String, Integer> end = new ConcurrentHashMap<>();
        final List<String> startOrder = Collections.synchronizedList(new ArrayList<>());
        final Set<String> generatorsRun = ConcurrentHashMap.newKeySet();
        final Map<String, Boolean> uiModelAtGeneratorStart = new ConcurrentHashMap<>();

        void started(String label) {
            start.put(label, sequence.incrementAndGet());
            startOrder.add(label);
        }

        void ended(String label) {
            end.put(label, sequence.incrementAndGet());
        }

        /**
         * The phases a generator can have started in, from the barrier of the phase flow: every work of an earlier
         * phase ended before the generator started, every work of a later phase started after the generator started;
         * works of the generator's own phase are unordered against it (they run in parallel). Only the start counts:
         * in the parallel layout a generator of phases 2..7 does not hold its phase open (it may still run while later
         * phases do). A generator that started in phase {@code P} is therefore always consistent with {@code P}; the
         * held transformation works ({@link #PARALLEL_HOLD_MS}) make a neighbouring phase inconsistent in practice.
         */
        Set<Integer> possiblePhases(String generator) {
            int generatorStart = start.get(generator);
            Set<Integer> phases = new TreeSet<>();
            for (int phase = 1; phase <= GeneratorPlacement.FINAL_PHASE; phase++) {
                boolean consistent = true;
                for (Map.Entry<String, Integer> work : PHASE_OF.entrySet()) {
                    if (!start.containsKey(work.getKey())) {
                        continue;
                    }
                    if (work.getValue() < phase && end.get(work.getKey()) > generatorStart) {
                        consistent = false;
                    }
                    if (work.getValue() > phase && start.get(work.getKey()) < generatorStart) {
                        consistent = false;
                    }
                }
                if (consistent) {
                    phases.add(phase);
                }
            }
            return phases;
        }
    }

    /** Zeta workflow whose transformation works are recorded (and held open for the parallel layout). */
    private static final class RecordingWorkflow extends ZetaPipelineWorkflow {
        private final Recorder recorder;
        private final long holdMs;
        /** Label of the transformation work that reports FAILED (after its hold), null = none. */
        private String failingLabel;

        RecordingWorkflow(PipelineParameters parameters, EsmModel esm, TransformationContext context,
                          Recorder recorder, long holdMs) {
            super(parameters, esm, context);
            this.recorder = recorder;
            this.holdMs = holdMs;
        }

        RecordingWorkflow failing(String label) {
            this.failingLabel = label;
            return this;
        }

        private Work record(String label, Work delegate) {
            return new Work() {
                @Override
                public String getName() {
                    return delegate.getName();
                }

                @Override
                public WorkReport call() {
                    recorder.started(label);
                    try {
                        if (holdMs > 0) {
                            Thread.sleep(holdMs);
                        }
                        if (label.equals(failingLabel)) {
                            return new DefaultWorkReport(WorkStatus.FAILED, new IllegalStateException(label + " failed"));
                        }
                        return delegate.call();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return new DefaultWorkReport(WorkStatus.FAILED, e);
                    } finally {
                        recorder.ended(label);
                    }
                }
            };
        }

        @Override protected Work createEsmValidationWork() { return record("validateEsm", super.createEsmValidationWork()); }
        @Override protected Work createPsmValidationWork() { return record("validatePsm", super.createPsmValidationWork()); }
        @Override protected Work createAsmValidationWork() { return record("validateAsm", super.createAsmValidationWork()); }
        @Override protected Work createExpressionValidationWork() { return record("expressionValidation", super.createExpressionValidationWork()); }
        @Override protected Work createEsm2PsmWork() { return record("esm2psm", super.createEsm2PsmWork()); }
        @Override protected Work createEsm2UiWork() { return record("esm2ui", super.createEsm2UiWork()); }
        @Override protected Work createPsm2AsmWork() { return record("psm2asm", super.createPsm2AsmWork()); }
        @Override protected Work createPsm2MeasureWork() { return record("psm2measure", super.createPsm2MeasureWork()); }
        @Override protected Work createAsm2ExpressionWork() { return record("asm2expression", super.createAsm2ExpressionWork()); }
        @Override protected Work createAsm2KeycloakWork() { return record("asm2keycloak", super.createAsm2KeycloakWork()); }
        @Override protected Work createAsm2RdbmsWork(String dialect) { return record("asm2rdbms", super.createAsm2RdbmsWork(dialect)); }
        @Override protected Work createRdbms2LiquibaseWork(String dialect) { return record("rdbms2liquibase", super.createRdbms2LiquibaseWork(dialect)); }
        @Override protected Work createAsm2QueryWork() { return record("asm2query", super.createAsm2QueryWork()); }
    }

    /** The recording stand-in for GeneratorWork: reports COMPLETED, without holding. */
    private static GeneratorWorkFactory recordingFactory(Recorder recorder) {
        return recordingFactory(recorder, 0);
    }

    /**
     * The recording stand-in for GeneratorWork: records its start and end, holds its phase open for {@code holdMs}
     * like the transformation works do, and reports COMPLETED.
     */
    private static GeneratorWorkFactory recordingFactory(Recorder recorder, long holdMs) {
        return (config, context, metrics) -> new Work() {
            @Override
            public String getName() {
                return "generator " + config.getName();
            }

            @Override
            public WorkReport call() {
                String name = config.getName();
                recorder.generatorsRun.add(name);
                recorder.uiModelAtGeneratorStart.put(name, context.getByClass(UiModel.class).isPresent());
                recorder.started(name);
                try {
                    if (holdMs > 0) {
                        Thread.sleep(holdMs);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return new DefaultWorkReport(WorkStatus.FAILED, e);
                } finally {
                    context.getByClass(GeneratorResults.class).ifPresent(results -> results.record(GeneratorResult.builder()
                            .generatorName(name).status(GeneratorStatus.SUCCESS).build()));
                    recorder.ended(name);
                }
                return new DefaultWorkReport(WorkStatus.COMPLETED);
            }
        };
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------

    private static GeneratorWorkConfig generator(String name, String engine, String after) {
        return GeneratorWorkConfig.builder().name(name).engine(engine).type(engine + "-type").after(after)
                .uris(List.of("mvn:g:a:1")).targetDirectory("target/" + name).build();
    }

    /** The five generators of the placement tests, in configuration order. */
    private static List<GeneratorWorkConfig> fiveGenerators() {
        return List.of(
                generator("psm-default", "psm", null),
                generator("ui-default", "ui", null),
                generator("esm-default", "esm", null),
                generator("psm-after-psm2asm", "psm", "psm2asm"),
                generator("psm-after-liquibase", "psm", "rdbms2liquibase"));
    }

    private static PipelineParameters parameters(boolean parallel, boolean esm2ui, List<GeneratorWorkConfig> generators) {
        PipelineParameters.PipelineParametersBuilder builder = PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .validateModels(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true)
                .ignoreEsm2Ui(!esm2ui)
                .runInParallel(parallel);
        generators.forEach(builder::generator);
        return builder.build();
    }

    // -------------------------------------------------------------------------
    // TP-19, TP-20, TP-23
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-19 parallel layout: five generators run in phases 4, 3, 2, 5 and the final Generators phase")
    void parallelPlacement() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(true, true, fiveGenerators());
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, PARALLEL_HOLD_MS);
        workflow.withGeneratorWorkFactory(recordingFactory(recorder, PARALLEL_HOLD_MS));

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        assertThat(recorder.possiblePhases("psm-default")).as("psm default: after PSM validation").contains(4);
        assertThat(recorder.possiblePhases("ui-default")).as("ui default").contains(3);
        assertThat(recorder.possiblePhases("esm-default")).as("esm default").contains(2);
        assertThat(recorder.possiblePhases("psm-after-psm2asm")).as("after psm2asm (phase 4) -> phase 5").contains(5);
        assertThat(recorder.possiblePhases("psm-after-liquibase")).as("after phase 7 -> final phase")
                .contains(GeneratorPlacement.FINAL_PHASE);

        // the default psm generator starts after validatePsm ended and before the ASM validation (phase 5) starts
        assertThat(recorder.start.get("psm-default")).isGreaterThan(recorder.end.get("validatePsm"));
        assertThat(recorder.start.get("psm-default")).isLessThan(recorder.start.get("validateAsm"));
        // every generator ended before the pipeline returned
        assertThat(recorder.end.keySet()).containsAll(recorder.generatorsRun);
        // the final generator starts after asm2query ended
        assertThat(recorder.start.get("psm-after-liquibase")).isGreaterThan(recorder.end.get("asm2query"));
        // the generator after psm2asm starts only after psm2asm ended
        assertThat(recorder.start.get("psm-after-psm2asm")).isGreaterThan(recorder.end.get("psm2asm"));
        // the collector exists in the context and every generator recorded into it
        assertThat(workflow.getTransformationContext().getByClass(GeneratorResults.class)).isPresent();
        assertThat(workflow.getTransformationContext().getByClass(GeneratorResults.class).get().size()).isEqualTo(5);
    }

    @Test
    @DisplayName("parallel layout: a slow generator does not hold its phase, the pipeline waits for it at the end")
    void slowGeneratorRunsOffThePhaseBarrier() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(true, true, List.of(generator("psm-slow", "psm", null)));
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, 50);
        // far longer than every later phase together (phases 4..8 hold 50 ms each)
        workflow.withGeneratorWorkFactory(recordingFactory(recorder, 3_000));

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        assertThat(recorder.possiblePhases("psm-slow")).as("still starts in phase 4").contains(4);
        assertThat(recorder.start.get("psm-slow")).isGreaterThan(recorder.end.get("validatePsm"));
        // the later phases ran while the generator was still generating
        assertThat(recorder.start.get("validateAsm")).as("phase 5 did not wait for the generator")
                .isLessThan(recorder.end.get("psm-slow"));
        assertThat(recorder.start.get("asm2query")).as("phase 8 did not wait for the generator")
                .isLessThan(recorder.end.get("psm-slow"));
        // ... and the pipeline returned only after the generator ended
        assertThat(recorder.end).containsKey("psm-slow");
        assertThat(recorder.end.get("psm-slow")).isGreaterThan(recorder.end.get("asm2query"));
    }

    @Test
    @DisplayName("parallel layout: a generator that fails the work fails the pipeline at the join")
    void failedGeneratorFailsThePipeline() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(true, true, List.of(generator("psm-broken", "psm", null)));
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, 0);
        workflow.withGeneratorWorkFactory((config, context, metrics) -> new Work() {
            @Override
            public String getName() {
                return "generator " + config.getName();
            }

            @Override
            public WorkReport call() {
                throw new IllegalStateException("engine crashed");
            }
        });

        assertThatThrownBy(workflow::startPipeline)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Pipeline failed")
                .hasRootCauseMessage("engine crashed");
        assertThat(recorder.end).as("the transformations still ran to the end").containsKey("asm2query");
    }

    @Test
    @DisplayName("parallel layout: a failed transformation still waits for the running generators")
    void failedTransformationWaitsForGenerators() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(true, true, List.of(generator("psm-slow", "psm", null)));
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, 50).failing("validateAsm");
        workflow.withGeneratorWorkFactory(recordingFactory(recorder, 1_500));

        assertThatThrownBy(workflow::startPipeline).isInstanceOf(IllegalStateException.class);

        // validateAsm (phase 5) failed while the generator ran; no generator may write after the pipeline returned
        assertThat(recorder.end.get("validateAsm")).isLessThan(recorder.end.get("psm-slow"));
        assertThat(recorder.end).containsKey("psm-slow");
        assertThat(recorder.start).as("no phase after the failed one").doesNotContainKey("asm2query");
    }

    @Test
    @DisplayName("TP-20 sequential layout: D3 order, the slot of the disabled esm2ui is kept, the ui generator has no UI model")
    void sequentialPlacement() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(false, false, fiveGenerators());
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, 0);
        workflow.withGeneratorWorkFactory(recordingFactory(recorder));

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        assertThat(recorder.startOrder).containsExactly(
                "validateEsm",
                "esm-default",            // esm: not before validateEsm
                "esm2psm",
                "ui-default",             // ui: slot of the (disabled) esm2ui, right after esm2psm
                "validatePsm",
                "psm-default",            // psm: not before validatePsm
                "psm2asm",
                "psm-after-psm2asm",
                "psm2measure",
                "validateAsm",
                "asm2expression",
                "expressionValidation",
                "asm2keycloak",
                "asm2rdbms",
                "rdbms2liquibase",
                "psm-after-liquibase",    // right after the last dialect rdbms2liquibase work
                "asm2query");
        assertThat(recorder.uiModelAtGeneratorStart.get("ui-default")).as("esm2ui disabled: no UiModel for the ui generator").isFalse();
        assertThat(workflow.getTransformationContext().getByClass(UiModel.class)).isEmpty();
    }

    @Test
    @DisplayName("TP-20 sequential layout: a generator after a stage runs right after that stage's work")
    void sequentialAfterSlot() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(false, true, List.of(
                generator("after-asm2rdbms", "psm", "asm2rdbms"),
                generator("after-load", "esm", "load"),
                generator("after-query", "psm", "asm2query")));
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, 0);
        workflow.withGeneratorWorkFactory(recordingFactory(recorder));

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        List<String> order = recorder.startOrder;
        assertThat(order.indexOf("after-asm2rdbms")).isEqualTo(order.indexOf("asm2rdbms") + 1);
        assertThat(order.indexOf("rdbms2liquibase")).isEqualTo(order.indexOf("after-asm2rdbms") + 1);
        assertThat(order.indexOf("after-load")).as("esm after load: right after validateEsm")
                .isEqualTo(order.indexOf("validateEsm") + 1);
        assertThat(order.get(order.size() - 1)).as("after asm2query: last").isEqualTo("after-query");
    }

    @Test
    @DisplayName("a disabled generator is not created or run")
    void disabledGeneratorIsNotRun() throws Exception {
        Recorder recorder = new Recorder();
        GeneratorWorkConfig off = GeneratorWorkConfig.builder().name("off").engine("psm").type("t")
                .uris(List.of("mvn:g:a:1")).enabled(false).build();
        PipelineParameters parameters = parameters(true, true, List.of(generator("on", "psm", null), off));
        List<String> created = new ArrayList<>();
        GeneratorWorkFactory factory = (config, context, metrics) -> {
            created.add(config.getName());
            return recordingFactory(recorder).create(config, context, metrics);
        };
        ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(parameters, NorthwindEsmModel.fullDemo());
        workflow.withGeneratorWorkFactory(factory);

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        assertThat(created).containsExactly("on");
        assertThat(recorder.generatorsRun).containsOnly("on");
    }

    @Test
    @DisplayName("TP-23 generators configured, no GeneratorWorkFactory on the class path: fails before any stage with the D1 message")
    void noFactoryFailsBeforeAnyStage() throws Exception {
        Recorder recorder = new Recorder();
        PipelineParameters parameters = parameters(true, true, List.of(generator("psm-default", "psm", null)));
        RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                new TransformationContext(null), recorder, 0);

        assertThatThrownBy(workflow::startPipeline)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("judo-tatami-workflow-pipeline-generator")
                .hasMessageContaining("is not on the class path");

        assertThat(recorder.startOrder).as("no stage ran").isEmpty();
        assertThat(workflow.getTransformationContext().getByClass(PsmModel.class)).as("esm2psm did not run").isEmpty();
    }

    /** Registered through META-INF/services in the ServiceLoader test; public with a public no-arg constructor. */
    public static final class ServiceLoadedFactory implements GeneratorWorkFactory {
        static final List<String> CREATED = Collections.synchronizedList(new ArrayList<>());

        @Override
        public Work create(GeneratorWorkConfig config, TransformationContext context,
                           hu.blackbelt.judo.tatami.core.workflow.work.MetricsCollector metrics) {
            CREATED.add(config.getName());
            return new hu.blackbelt.judo.tatami.core.workflow.work.NoOpWork();
        }
    }

    @Test
    @DisplayName("the factory is found with ServiceLoader (context class loader) when none is set explicitly")
    void factoryFoundWithServiceLoader(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path services = java.nio.file.Files.createDirectories(dir.resolve("META-INF").resolve("services"));
        java.nio.file.Files.writeString(services.resolve(GeneratorWorkFactory.class.getName()),
                ServiceLoadedFactory.class.getName() + "\n");
        ServiceLoadedFactory.CREATED.clear();

        ClassLoader previous = Thread.currentThread().getContextClassLoader();
        try (java.net.URLClassLoader loader = new java.net.URLClassLoader(
                new java.net.URL[] {dir.toUri().toURL()}, getClass().getClassLoader())) {
            Thread.currentThread().setContextClassLoader(loader);
            PipelineParameters parameters = parameters(true, true, List.of(generator("found", "psm", null)));
            ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(parameters, NorthwindEsmModel.fullDemo());

            assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);
        } finally {
            Thread.currentThread().setContextClassLoader(previous);
        }

        assertThat(ServiceLoadedFactory.CREATED).containsExactly("found");
    }

    @Test
    @DisplayName("TP-23 without enabled generators no factory is needed and the pipeline is unchanged")
    void noGeneratorsNeedNoFactory() throws Exception {
        Recorder recorder = new Recorder();
        GeneratorWorkConfig off = GeneratorWorkConfig.builder().name("off").engine("psm").type("t")
                .uris(List.of("mvn:g:a:1")).enabled(false).build();
        for (List<GeneratorWorkConfig> generators : List.of(List.<GeneratorWorkConfig>of(), List.of(off))) {
            PipelineParameters parameters = parameters(true, true, generators);
            RecordingWorkflow workflow = new RecordingWorkflow(parameters, NorthwindEsmModel.fullDemo(),
                    new TransformationContext(null), recorder, 0);

            assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

            assertThat(workflow.getTransformationContext().getByClass(PsmModel.class)).isPresent();
            assertThat(workflow.getTransformationContext().getByClass(GeneratorResults.class))
                    .as("no collector without enabled generators").isEmpty();
        }
    }
}
