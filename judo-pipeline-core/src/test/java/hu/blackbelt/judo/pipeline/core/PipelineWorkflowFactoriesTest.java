package hu.blackbelt.judo.pipeline.core;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineResult;
import hu.blackbelt.judo.pipeline.PipelineStatus;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.tatami.core.workflow.flow.ParallelFlow;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The production {@link PipelineWorkflowFactories#forEngine} over the Northwind ESM: the pipeline fills the facade's
 * context (so its models are saved under the model's name), the context hook for a wrapping factory, the null-context
 * guard, the save of an empty context and the PSM-validation order of the YAML pipeline.
 * See change: yaml-pipeline-adoption-blockers (TP-17, TP-18, TP-22, TP-23, TP-24); yaml-pipeline-generators (TP-29).
 */
@DisplayName("PipelineWorkflowFactories and the context-injecting workflow")
class PipelineWorkflowFactoriesTest {

    private static final List<String> DIALECTS = List.of("hsqldb", "postgresql");

    private static byte[] esmBytes;
    private static String modelName;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void esmBytes() throws Exception {
        EsmModel northwind = NorthwindEsmModel.fullDemo();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        northwind.saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        esmBytes = bytes.toByteArray();
        modelName = rootName(northwind);
    }

    private static String rootName(EsmModel esm) {
        return esm.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst().orElseThrow().getName();
    }

    private static EsmModel esm() throws Exception {
        return EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
    }

    private static PipelineConfig load(String yaml) {
        return YamlConfigLoader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)),
                Map.of("project.build.directory", "target"));
    }

    /** Transformations-only YAML with validation on, dialects {@code hsqldb} and {@code postgresql}. */
    private static String yaml(boolean parallel) {
        return "engine: ZETA\nparallel: " + parallel + "\n"
                + "stages:\n"
                + "  esm2psm:\n    enabled: true\n"
                + "  psm2asm:\n    enabled: true\n"
                + "  psm2measure:\n    enabled: true\n"
                + "  asm2expression:\n    enabled: true\n"
                + "  asm2rdbms:\n    enabled: true\n    dialects:\n"
                + "      - name: hsqldb\n        enabled: true\n"
                + "      - name: postgresql\n        enabled: true\n"
                + "  rdbms2liquibase:\n    enabled: true\n"
                + "validation:\n  enabled: true\n";
    }

    private static List<String> fileNames(File dir) {
        String[] names = dir.list();
        return names == null ? List.of() : Stream.of(names).sorted().collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // TP-29 (yaml-pipeline-generators): transformations-only regression
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-29 a transformations-only YAML (no generators, no generator support on the class path) is SUCCESS with empty generatorResults and the same saved files in both layouts")
    void transformationsOnlyRegression() throws Exception {
        List<List<String>> saved = new ArrayList<>();
        for (boolean parallel : new boolean[] {false, true}) {
            PipelineConfig config = load(yaml(parallel));
            PipelineFacade facade = PipelineFacade.withEsm(config, PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm()));

            PipelineResult result = facade.execute();

            assertThat(result.getStatus()).as("parallel=" + parallel + " " + result.getErrors()).isEqualTo(PipelineStatus.SUCCESS);
            assertThat(result.getGeneratorResults()).as("parallel=" + parallel).isEmpty();
            assertThat(result.getErrors()).isEmpty();
            File dir = Files.createDirectories(tempDir.resolve("tp29-" + parallel)).toFile();
            DefaultWorkflowSave.saveModels(false, facade.getTransformationContext(), dir,
                    ConfigTranslator.toPipelineParameters(config).getDialectList());
            saved.add(fileNames(dir));
        }
        assertThat(saved.get(0)).contains(modelName + "-asm.model", modelName + "-rdbms_hsqldb.model");
        assertThat(saved.get(1)).as("parallel and sequential layouts save the same files").isEqualTo(saved.get(0));
    }

    // -------------------------------------------------------------------------
    // TP-17
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-17 a facade over the production factory saves every model of its context under the model name")
    void facadeWithProductionFactorySavesModels() throws Exception {
        PipelineConfig config = load(yaml(false));
        PipelineFacade facade = PipelineFacade.withEsm(config, PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm()));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as(result.getErrors().toString()).isEqualTo(PipelineStatus.SUCCESS);
        TransformationContext context = facade.getTransformationContext();
        assertThat(context.getModelName()).isEqualTo(modelName);
        File dir = Files.createDirectories(tempDir.resolve("saved")).toFile();
        DefaultWorkflowSave.saveModels(false, context, dir, ConfigTranslator.toPipelineParameters(config).getDialectList());

        List<String> expected = new ArrayList<>(List.of(
                modelName + "-esm.model", modelName + "-psm.model", modelName + "-asm.model",
                modelName + "-measure.model", modelName + "-expression.model"));
        for (String dialect : DIALECTS) {
            expected.add(modelName + "-rdbms_" + dialect + ".model");
            expected.add(modelName + "-liquibase_" + dialect + ".changelog.xml");
        }
        assertThat(fileNames(dir)).as("saved files").containsAll(expected);
        assertThat(fileNames(dir)).as("no file saved under an unnamed model").noneMatch(name -> name.startsWith("null-"));
    }

    // -------------------------------------------------------------------------
    // TP-18
    // -------------------------------------------------------------------------

    /** Stands for a resolver registered into the context by a wrapping factory before the run. */
    private static final class Marker {
    }

    @Test
    @DisplayName("TP-18 the factory fills the passed context and a wrapping factory's pre-run object is in it during the run")
    void factoryFillsPassedContextAndWrapperHookSeesTheContext() throws Exception {
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml(false)));
        TransformationContext ctx = new TransformationContext(null);

        PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm()).create(parameters, ctx).run();

        assertThat(ctx.getByClass(EsmModel.class)).isPresent();
        assertThat(ctx.getByClass(PsmModel.class)).isPresent();
        assertThat(ctx.getByClass(AsmModel.class)).isPresent();
        assertThat(ctx.getModelName()).isEqualTo(modelName);

        // the wrapping factory (as the mojo's resolver registration): put into the context, then delegate
        AtomicReference<Object> markerDuringRun = new AtomicReference<>();
        Marker marker = new Marker();
        WorkflowFactory delegate = PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm());
        WorkflowFactory wrapping = (params, context) -> {
            context.put(marker);
            WorkflowRunner runner = delegate.create(params, context);
            return () -> {
                markerDuringRun.set(context.getByClass(Marker.class).orElse(null));
                return runner.run();
            };
        };
        PipelineFacade facade = PipelineFacade.withEsm(load(yaml(false)), wrapping);

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as(result.getErrors().toString()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(markerDuringRun.get()).isSameAs(marker);
        assertThat(facade.getTransformationContext().getByClass(Marker.class)).containsSame(marker);
        assertThat(facade.getTransformationContext().getByClass(AsmModel.class)).isPresent();
    }

    // -------------------------------------------------------------------------
    // TP-22
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-22 a null context is rejected; the two-argument constructor still creates its own context")
    void nullContextIsRejected() throws Exception {
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml(false)));

        assertThatThrownBy(() -> new ZetaPipelineWorkflow(parameters, esm(), null)).isInstanceOf(NullPointerException.class);

        ZetaPipelineWorkflow own = new ZetaPipelineWorkflow(parameters, esm());
        assertThat(own.getTransformationContext()).isNotNull();
        assertThat(own.getTransformationContext().getByClass(EsmModel.class)).isPresent();
        assertThat(own.getTransformationContext().getModelName()).isEqualTo(modelName);

        TransformationContext given = new TransformationContext(null);
        assertThat(new ZetaPipelineWorkflow(parameters, esm(), given).getTransformationContext()).isSameAs(given);
    }

    // -------------------------------------------------------------------------
    // TP-23
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-23 saving a context without an ESM model warns, throws nothing and writes no file")
    void savingAnEmptyContextWarns() throws Exception {
        File dir = Files.createDirectories(tempDir.resolve("empty")).toFile();
        TransformationContext empty = new TransformationContext("empty");
        Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(DefaultWorkflowSave.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            DefaultWorkflowSave.saveModels(true, empty, dir, List.of("hsqldb"));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }

        assertThat(appender.list).filteredOn(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .extracting(ILoggingEvent::getFormattedMessage)
                .anyMatch(message -> message.contains("no ESM model"));
        assertThat(fileNames(dir)).isEmpty();
    }

    // -------------------------------------------------------------------------
    // TP-24
    // -------------------------------------------------------------------------

    /** Zeta workflow recording the start and end of the works of interest. */
    private static final class TimedZetaWorkflow extends ZetaPipelineWorkflow {
        final Map<String, long[]> times = new ConcurrentHashMap<>();

        TimedZetaWorkflow(PipelineParameters parameters, EsmModel esm) {
            super(parameters, esm, new TransformationContext(null));
        }

        private Work timed(String key, Work work) {
            return new Work() {
                @Override
                public String getName() {
                    return work.getName();
                }

                @Override
                public WorkReport call() {
                    long start = System.nanoTime();
                    try {
                        return work.call();
                    } finally {
                        times.put(key, new long[]{start, System.nanoTime()});
                    }
                }
            };
        }

        @Override
        protected Work createEsm2PsmWork() {
            return timed("esm2psm", super.createEsm2PsmWork());
        }

        @Override
        protected Work createPsmValidationWork() {
            return timed("psmValidation", super.createPsmValidationWork());
        }

        @Override
        protected Work createPsm2AsmWork() {
            return timed("psm2asm", super.createPsm2AsmWork());
        }
    }

    @Test
    @DisplayName("TP-24 the YAML pipeline validates the PSM after esm2psm and before psm2asm, in both modes")
    void yamlPipelineValidatesPsmAfterEsm2PsmAndBeforePsm2Asm() throws Exception {
        for (boolean parallel : new boolean[]{false, true}) {
            PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml(parallel)));
            assertThat(parameters.getValidateModels()).isTrue();
            TimedZetaWorkflow workflow = new TimedZetaWorkflow(parameters, esm());

            List<String> phases = new ArrayList<>();
            WorkReport report;
            Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(ParallelFlow.class);
            Level original = logger.getLevel();
            ListAppender<ILoggingEvent> appender = new ListAppender<>();
            appender.start();
            logger.setLevel(Level.DEBUG);
            logger.addAppender(appender);
            try {
                report = workflow.startPipeline();
            } finally {
                logger.detachAppender(appender);
                logger.setLevel(original);
                appender.stop();
            }
            appender.list.forEach(e -> phases.add(e.getFormattedMessage()));

            assertThat(report.getStatus()).as("parallel=" + parallel).isEqualTo(WorkStatus.COMPLETED);
            Map<String, long[]> times = workflow.times;
            assertThat(times).containsKeys("esm2psm", "psmValidation", "psm2asm");
            assertThat(times.get("psmValidation")[0]).as("psm validation start after esm2psm end, parallel=" + parallel)
                    .isGreaterThanOrEqualTo(times.get("esm2psm")[1]);
            assertThat(times.get("psm2asm")[0]).as("psm2asm start after psm validation end, parallel=" + parallel)
                    .isGreaterThanOrEqualTo(times.get("psmValidation")[1]);

            if (parallel) {
                int esmTransformations = indexOf(phases, "Call work 'ESM Transformations'");
                int psmValidations = indexOf(phases, "Call work 'PSM Validations'");
                int psmTransformations = indexOf(phases, "Call work 'PSM Transformations'");
                assertThat(esmTransformations).as(phases.toString()).isGreaterThan(-1);
                assertThat(psmValidations).isGreaterThan(esmTransformations);
                assertThat(psmTransformations).isGreaterThan(psmValidations);
            }
        }
    }

    private static int indexOf(List<String> messages, String fragment) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).contains(fragment)) {
                return i;
            }
        }
        return -1;
    }
}
