package hu.blackbelt.judo.pipeline.core;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.tatami.asm2query.Asm2QueryWork;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.pipeline.AbstractPipelineWorkflow;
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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The query stage driven by a pipeline YAML over the Northwind ESM: YAML -> {@link YamlConfigLoader} ->
 * {@link ConfigTranslator} -> {@link ZetaPipelineWorkflow} -> {@link DefaultWorkflowSave}
 * (persisted-query-model: TP-3, TP-4, TP-5, TP-56).
 */
@DisplayName("Query stage of the Zeta pipeline, driven by YAML")
class QueryStagePipelineTest {

    private static final String NAME = "northwind";
    private static final Path FULL_CONFIG = Path.of("..", "judo-pipeline-examples", "configs", "pipeline-full.yaml");

    private static byte[] esmBytes;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void esmBytes() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NorthwindEsmModel.fullDemo().saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        esmBytes = bytes.toByteArray();
    }

    /** Result of one pipeline run: the parameters it ran with, its context and the directory it saved to. */
    private static final class Run {
        final PipelineParameters parameters;
        final TransformationContext context;
        final File dir;

        Run(PipelineParameters parameters, TransformationContext context, File dir) {
            this.parameters = parameters;
            this.context = context;
            this.dir = dir;
        }

        boolean has(String suffix) {
            return new File(dir, NAME + suffix).isFile();
        }
    }

    private static PipelineConfig load(String yaml) {
        return YamlConfigLoader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)),
                ExampleConfigSupport.properties("target"));
    }

    private Run run(String yaml, String dirName) throws Exception {
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml));
        EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
        ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(parameters, esm);
        workflow.withGeneratorWorkFactory(ExampleConfigSupport.NO_OP_GENERATORS);
        workflow.startPipeline();
        TransformationContext context = workflow.getTransformationContext();
        context.setModelName(NAME);
        File dir = Files.createDirectories(tempDir.resolve(dirName)).toFile();
        DefaultWorkflowSave.saveModels(false, context, dir, parameters.getDialectList());
        return new Run(parameters, context, dir);
    }

    private static String yaml(String parallel, String... stages) {
        StringBuilder sb = new StringBuilder("engine: ZETA\nparallel: " + parallel + "\nstages:\n");
        for (String stage : stages) {
            sb.append("  ").append(stage).append(":\n    enabled: true\n");
            if (stage.equals("asm2rdbms")) {
                sb.append("    dialects:\n      - name: hsqldb\n        enabled: true\n");
            }
        }
        return sb.toString();
    }

    /** Warnings of {@link Asm2QueryWork} logged while {@code body} runs. */
    private static List<String> queryWarnings(ThrowingRunnable body) throws Exception {
        return warnings(Asm2QueryWork.class, body);
    }

    /** Warnings logged by {@code source} while {@code body} runs. */
    private static List<String> warnings(Class<?> source, ThrowingRunnable body) throws Exception {
        Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(source);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            body.run();
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
        return appender.list.stream()
                .filter(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.toList());
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    @Test
    @DisplayName("TP-3 a YAML listing PSM2ASM, PSM2MEASURE, ASM2EXPRESSION and ASM2QUERY writes the query file (both modes)")
    void yamlListingTheQueryStageWritesTheQueryFile() throws Exception {
        for (String parallel : List.of("false", "true")) {
            String yaml = yaml(parallel, "esm2psm", "psm2asm", "psm2measure", "asm2expression", "asm2query", "asm2rdbms");
            PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml));
            assertThat(parameters.getIgnoreAsm2Query()).as("ignoreAsm2Query, parallel=" + parallel).isFalse();
            assertThat(parameters.getIgnoreAsm2Expression()).isFalse();
            assertThat(parameters.getIgnorePsm2Asm()).isFalse();

            Run run = run(yaml, "tp3-" + parallel);

            assertThat(run.context.getByClass(QueryModel.class)).as("QueryModel in context").isPresent();
            assertThat(run.has("-query.model")).as("query file").isTrue();
            assertThat(run.has("-asm.model")).isTrue();
            assertThat(run.has("-expression.model")).isTrue();
            assertThat(run.has("-measure.model")).isTrue();
        }
    }

    @Test
    @DisplayName("TP-4 a YAML like pipeline-full.yaml without asm2query ignores the stage and writes no query file")
    void yamlWithoutTheQueryStageWritesNoQueryFile() throws Exception {
        String full = Files.readString(FULL_CONFIG);
        String withoutQuery = full.replace("  # builds <name>-query.model from the ASM and the expression model of this run (needs asm2expression)\n", "")
                .replace("  asm2query:\n    enabled: true\n", "");
        assertThat(full).contains("asm2query:");
        assertThat(withoutQuery).doesNotContain("asm2query");
        assertThat(withoutQuery).contains("asm2expression:");

        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(withoutQuery));
        assertThat(parameters.getIgnoreAsm2Query()).isTrue();
        assertThat(parameters.getIgnoreAsm2Expression()).isFalse();

        Run run = run(withoutQuery, "tp4");

        assertThat(run.context.getByClass(QueryModel.class)).isEmpty();
        assertThat(run.has("-asm.model")).isTrue();
        assertThat(run.has("-expression.model")).isTrue();
        assertThat(queryFiles(run.dir)).isEmpty();
    }

    @Test
    @DisplayName("TP-5 ASM2QUERY listed without PSM2ASM: the run succeeds, the stage is skipped, no query artifact")
    void queryStageWithoutPsm2AsmIsSkipped() throws Exception {
        String yaml = yaml("false", "esm2psm", "asm2query");
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml));
        assertThat(parameters.getIgnoreAsm2Query()).isFalse();
        assertThat(parameters.getIgnorePsm2Asm()).isTrue();

        Run[] runs = new Run[1];
        List<String> warnings = warnings(AbstractPipelineWorkflow.class, () -> runs[0] = run(yaml, "tp5"));
        Run run = runs[0];

        assertThat(warnings).as("WARN about the ignored psm2asm").anyMatch(m -> m.contains("psm2asm") && m.contains("ignored"));
        assertThat(run.context.getByClass(QueryModel.class)).isEmpty();
        assertThat(run.has("-psm.model")).as("the run saved what it produced").isTrue();
        assertThat(run.has("-asm.model")).isFalse();
        assertThat(queryFiles(run.dir)).isEmpty();
    }

    @Test
    @DisplayName("TP-56 ASM2QUERY without ASM2EXPRESSION: the run succeeds, the stage is skipped with a WARN, no query file (both modes)")
    void queryStageWithoutExpressionStageIsSkippedWithWarning() throws Exception {
        for (String parallel : List.of("false", "true")) {
            String yaml = yaml(parallel, "esm2psm", "psm2asm", "psm2measure", "asm2query");
            PipelineParameters parameters = ConfigTranslator.toPipelineParameters(load(yaml));
            assertThat(parameters.getIgnoreAsm2Query()).isFalse();
            assertThat(parameters.getIgnoreAsm2Expression()).isTrue();

            Run[] run = new Run[1];
            List<String> warnings = queryWarnings(() -> run[0] = run(yaml, "tp56-" + parallel));

            assertThat(warnings).as("WARN, parallel=" + parallel).anyMatch(m -> m.contains("expression model not found"));
            assertThat(run[0].context.getByClass(ExpressionModel.class)).isEmpty();
            assertThat(run[0].context.getByClass(QueryModel.class)).isEmpty();
            assertThat(run[0].has("-asm.model")).isTrue();
            assertThat(queryFiles(run[0].dir)).isEmpty();
        }
    }

    private static List<String> queryFiles(File dir) throws IOException {
        try (var stream = Files.list(dir.toPath())) {
            return stream.map(p -> p.getFileName().toString()).filter(n -> n.endsWith("-query.model")).collect(Collectors.toList());
        }
    }
}
