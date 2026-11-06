package hu.blackbelt.judo.pipeline.testing;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.pipeline.ComparisonMode;
import hu.blackbelt.judo.pipeline.testing.comparison.ComparisonResult;
import hu.blackbelt.judo.pipeline.testing.comparison.ModelDifference;
import hu.blackbelt.judo.pipeline.testing.comparison.PipelineComparator;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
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
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The query artifact in the pipeline order and in the comparison harness (persisted-query-model: TP-51, TP-52).
 *
 * <p>Two parallel Zeta builds of the Northwind ESM are run; their {@code *-query.model} files differ textually (aliases,
 * {@code Target.index}, root order follow the build order of the parallel blocks) while the models are equal.</p>
 */
@DisplayName("Query artifact: stage order and PipelineComparator")
class QueryModelComparisonTest {

    private static final String NAME = "northwind";
    private static final String QUERY = NAME + "-query.model";

    private static byte[] esmBytes;
    private static Build first;
    private static Build second;

    @TempDir
    static Path shared;

    /** One parallel pipeline build with the start/end time of the works of the last parallel block and of the query stage. */
    private static final class Build {
        final Path dir;
        final Map<String, long[]> times;
        final TransformationContext context;

        Build(Path dir, Map<String, long[]> times, TransformationContext context) {
            this.dir = dir;
            this.times = times;
            this.context = context;
        }
    }

    /** The Zeta workflow with the works of interest wrapped by a recorder of their start and end. */
    private static final class TimedZetaWorkflow extends ZetaPipelineWorkflow {
        final Map<String, long[]> times = new ConcurrentHashMap<>();

        TimedZetaWorkflow(PipelineParameters parameters, EsmModel esmModel) {
            super(parameters, esmModel);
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
        protected Work createExpressionValidationWork() {
            return timed("expressionValidation", super.createExpressionValidationWork());
        }

        @Override
        protected Work createRdbms2LiquibaseWork(String dialect) {
            return timed("liquibase", super.createRdbms2LiquibaseWork(dialect));
        }

        @Override
        protected Work createScript2OperationWork() {
            return timed("script2operation", super.createScript2OperationWork());
        }

        @Override
        protected Work createAsm2QueryWork() {
            return timed("query", super.createAsm2QueryWork());
        }
    }

    private static Build build(String name) throws Exception {
        EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
        PipelineParameters parameters = PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .runInParallel(true)
                .validateModels(true)
                .ignoreAsm2Keycloak(true)
                .build();
        TimedZetaWorkflow workflow = new TimedZetaWorkflow(parameters, esm);
        workflow.startPipeline();
        TransformationContext context = workflow.getTransformationContext();
        context.setModelName(NAME);
        Path dir = Files.createDirectories(shared.resolve(name));
        DefaultWorkflowSave.saveModels(false, context, dir.toFile(), parameters.getDialectList());
        return new Build(dir, workflow.times, context);
    }

    @BeforeAll
    static void buildTwice() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NorthwindEsmModel.fullDemo().saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        esmBytes = bytes.toByteArray();
        first = build("first");
        second = build("second");
    }

    /** Directory holding the query artifact and the ASM and expression files it refers to, copied from a build. */
    private static Path queryTree(Path source, Path target) throws IOException {
        Files.createDirectories(target);
        for (String file : List.of(QUERY, NAME + "-asm.model", NAME + "-expression.model")) {
            Files.copy(source.resolve(file), target.resolve(file), StandardCopyOption.REPLACE_EXISTING);
        }
        return target;
    }

    @Test
    @DisplayName("TP-51 parallel mode: the query stage starts after the last parallel block, expression validation included")
    void queryStageRunsAfterTheLastParallelBlock() {
        for (Build build : List.of(first, second)) {
            Map<String, long[]> times = build.times;
            assertThat(times).containsKeys("expressionValidation", "liquibase", "query");
            long queryStart = times.get("query")[0];
            assertThat(queryStart).as("query start after expression validation end")
                    .isGreaterThanOrEqualTo(times.get("expressionValidation")[1]);
            assertThat(queryStart).as("query start after the liquibase end")
                    .isGreaterThanOrEqualTo(times.get("liquibase")[1]);
            assertThat(build.context.getByClass(QueryModel.class)).isPresent();
            assertThat(build.dir.resolve(QUERY)).isRegularFile();
        }
    }

    @Test
    @DisplayName("TP-51 the query artifacts of the two parallel builds are EQUIVALENT in every mode")
    void twoParallelBuildsAreEquivalent() throws IOException {
        Path a = queryTree(first.dir, shared.resolve("cmp-a"));
        Path b = queryTree(second.dir, shared.resolve("cmp-b"));

        for (ComparisonMode mode : ComparisonMode.values()) {
            PipelineComparator comparator = new PipelineComparator(mode);
            assertThat(queryDifferences(comparator.compareOutputDirectories(a, b))).as("mode " + mode).isEmpty();
        }
    }

    @Test
    @DisplayName("TP-52 (a) builds that differ in aliases, Target.index and root order are EQUIVALENT, also in STRICT")
    void buildsDifferingOnlyInBuildOrderArtifactsAreEquivalent() throws IOException {
        // the same ASM and expression files on both sides: only the query artifact differs
        Path a = queryTree(first.dir, shared.resolve("equiv-a"));
        Path b = queryTree(first.dir, shared.resolve("equiv-b"));

        // a different alias, a different Target.index and a different root order, as a parallel build produces them
        String text = Files.readString(a.resolve(QUERY), StandardCharsets.UTF_8);
        String altered = reorderRoots(text).replaceAll("alias=\"t(\\d+)\"", "alias=\"x$1\"").replaceAll("index=\"(\\d+)\"", "index=\"9$1\"");
        assertThat(altered).isNotEqualTo(text);
        Files.writeString(b.resolve(QUERY), altered, StandardCharsets.UTF_8);

        // the textual difference is real: STRICT would report it for any other model file
        assertThat(Files.readAllBytes(a.resolve(QUERY))).isNotEqualTo(Files.readAllBytes(b.resolve(QUERY)));
        for (ComparisonMode mode : ComparisonMode.values()) {
            PipelineComparator comparator = new PipelineComparator(mode);
            assertThat(queryDifferences(comparator.compareOutputDirectories(a, b))).as("mode " + mode).isEmpty();
            assertThat(comparator.compareOutputs(NAME, a, b).getStatus()).as("mode " + mode)
                    .isEqualTo(ComparisonResult.ComparisonStatus.EQUIVALENT);
        }
    }

    @Test
    @DisplayName("TP-52 (b) a build lacking a dataQueries entry is DIFFERENT and the difference names the key")
    void missingDataQueryIsDifferent() throws IOException {
        Path a = queryTree(first.dir, shared.resolve("diff-a"));
        Path b = queryTree(first.dir, shared.resolve("diff-b"));

        String text = Files.readString(b.resolve(QUERY), StandardCharsets.UTF_8);
        Matcher entry = Pattern.compile("    <dataQueries [^>]*>\\R.*?</dataQueries>\\R", Pattern.DOTALL).matcher(text);
        assertThat(entry.find()).as("the Northwind query artifact has dataQueries entries").isTrue();
        Files.writeString(b.resolve(QUERY), entry.replaceFirst(""), StandardCharsets.UTF_8);

        for (ComparisonMode mode : ComparisonMode.values()) {
            PipelineComparator comparator = new PipelineComparator(mode);
            ComparisonResult result = comparator.compareOutputs(NAME, a, b);
            assertThat(result.getStatus()).as("mode " + mode).isEqualTo(ComparisonResult.ComparisonStatus.DIFFERENT);

            List<ModelDifference> differences = queryDifferences(comparator.compareOutputDirectories(a, b));
            // the key of the removed entry is in the first build only
            assertThat(differences).anyMatch(d -> d.getKind() == ModelDifference.DifferenceKind.MISSING_IN_ZETA
                    && d.getElementPath().startsWith(QUERY + "#dataQuery "));
        }
    }

    @Test
    @DisplayName("TP-52 an output tree with the query artifact against one without it reports the file as missing / extra")
    void artifactInOneTreeOnly() throws IOException {
        Path a = queryTree(first.dir, shared.resolve("only-a"));
        Path b = queryTree(second.dir, shared.resolve("only-b"));
        Files.delete(b.resolve(QUERY));

        List<ModelDifference> missing = queryDifferences(new PipelineComparator(ComparisonMode.STRUCTURAL).compareOutputDirectories(a, b));
        assertThat(missing).extracting(ModelDifference::getKind).containsExactly(ModelDifference.DifferenceKind.MISSING_IN_ZETA);
        assertThat(missing.get(0).getElementPath()).isEqualTo(QUERY);

        List<ModelDifference> extra = queryDifferences(new PipelineComparator(ComparisonMode.STRUCTURAL).compareOutputDirectories(b, a));
        assertThat(extra).extracting(ModelDifference::getKind).containsExactly(ModelDifference.DifferenceKind.EXTRA_IN_ZETA);
    }

    /** The differences reported for the query artifact. */
    private static List<ModelDifference> queryDifferences(List<ModelDifference> differences) {
        return differences.stream().filter(d -> d.getElementPath().startsWith(QUERY)).collect(Collectors.toList());
    }

    /** Moves the first root element behind the last one (a different root order). */
    private static String reorderRoots(String xml) {
        int start = xml.indexOf("  <query:");
        int end = xml.indexOf("\n  <query:", start + 1);
        int last = xml.lastIndexOf("</xmi:XMI>");
        if (start < 0 || end < 0 || last < 0) {
            return xml;
        }
        String firstRoot = xml.substring(start, end + 1);
        return xml.substring(0, start) + xml.substring(end + 1, last) + firstRoot + xml.substring(last);
    }
}
