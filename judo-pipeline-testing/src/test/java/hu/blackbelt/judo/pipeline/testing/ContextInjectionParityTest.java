package hu.blackbelt.judo.pipeline.testing;

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.pipeline.ComparisonMode;
import hu.blackbelt.judo.pipeline.testing.comparison.ModelDifference;
import hu.blackbelt.judo.pipeline.testing.comparison.PipelineComparator;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSetupParameters;
import hu.blackbelt.judo.tatami.workflow.EsmDefaultWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The context-injecting pipeline workflows over the Northwind ESM: the Epsilon (ETL) workflow fills the passed
 * context like the Zeta one (TP-19), and the YAML pipeline saves the same core model files as the forked legacy
 * workflow (TP-31). See change: yaml-pipeline-adoption-blockers.
 */
@DisplayName("Context-injecting pipeline workflows: ETL parity and legacy parity")
class ContextInjectionParityTest {

    private static final String DIALECT = "hsqldb";
    private static final Pattern GENERATED_REFERENCE = Pattern.compile("=\"_[A-Za-z0-9_-]{22}\"");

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
        modelName = northwind.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst().orElseThrow().getName();
    }

    /**
     * The Northwind ESM with a fixed version: the legacy workflow stamps a timestamp version on a model that carries
     * the version placeholder and the YAML pipeline does not, which is no structural difference between the outputs.
     */
    private static EsmModel esm() throws Exception {
        EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
        esm.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst().orElseThrow().setVersion("1.0.0");
        return esm;
    }

    private static PipelineParameters parameters() {
        return PipelineParameters.pipelineParameters()
                .dialect(DIALECT)
                .validateModels(true)
                .runInParallel(false)
                .build();
    }

    /** The saved core kinds: esm, psm, asm, measure, expression, rdbms and liquibase per dialect. */
    private static boolean isCore(String fileName) {
        return List.of("-esm.model", "-psm.model", "-asm.model", "-measure.model", "-expression.model",
                "-rdbms_" + DIALECT + ".model", "-liquibase_" + DIALECT + ".changelog.xml")
                .stream().anyMatch(suffix -> fileName.equals(modelName + suffix));
    }

    private static List<String> coreFileNames(File dir) {
        return Stream.of(dir.list()).filter(ContextInjectionParityTest::isCore).sorted().collect(Collectors.toList());
    }

    private File save(TransformationContext context, String dirName, List<String> dialects) throws IOException {
        File dir = Files.createDirectories(tempDir.resolve(dirName)).toFile();
        DefaultWorkflowSave.saveModels(false, context, dir, dialects);
        return dir;
    }

    @Test
    @DisplayName("TP-19 the Epsilon workflow fills the passed context; its saved core files are those of the Zeta workflow")
    void epsilonWorkflowFillsThePassedContext() throws Exception {
        TransformationContext etlContext = new TransformationContext(null);
        new EpsilonPipelineWorkflow(parameters(), esm(), etlContext).startPipeline();
        TransformationContext zetaContext = new TransformationContext(null);
        new ZetaPipelineWorkflow(parameters(), esm(), zetaContext).startPipeline();

        assertThat(etlContext.getByClass(EsmModel.class)).isPresent();
        assertThat(etlContext.getByClass(PsmModel.class)).isPresent();
        assertThat(etlContext.getByClass(AsmModel.class)).isPresent();
        assertThat(etlContext.getModelName()).isEqualTo(modelName);

        File etlDir = save(etlContext, "etl", List.of(DIALECT));
        File zetaDir = save(zetaContext, "zeta", List.of(DIALECT));
        assertThat(coreFileNames(etlDir)).hasSize(7).isEqualTo(coreFileNames(zetaDir));
    }

    @Test
    @DisplayName("TP-31 the forked legacy workflow and the YAML pipeline save the same core files, STRUCTURAL compare: no difference")
    void legacyForkAndYamlPipelineOutputsAreEquivalent() throws Exception {
        EsmDefaultWorkflow legacy = new EsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .esmModel(esm())
                .dialectList(List.of(DIALECT))
                .validateModels(true)
                .runInParallel(false));
        legacy.startDefaultWorkflow();
        File legacyDir = save(legacy.getTransformationContext(), "legacy", List.of(DIALECT));

        TransformationContext yamlContext = new TransformationContext(null);
        new ZetaPipelineWorkflow(parameters(), esm(), yamlContext).startPipeline();
        File yamlDir = save(yamlContext, "yaml", List.of(DIALECT));

        assertThat(coreFileNames(legacyDir)).hasSize(7).isEqualTo(coreFileNames(yamlDir));

        // the core files only: the two workflows differ in what else they write (traces, keycloak, script, ui, ...)
        Path legacyCore = coreOnly(legacyDir, "legacy-core");
        Path yamlCore = coreOnly(yamlDir, "yaml-core");
        List<ModelDifference> differences = new PipelineComparator(ComparisonMode.STRUCTURAL)
                .compareOutputDirectories(legacyCore, yamlCore);
        assertThat(differences).as(differences.toString()).isEmpty();
    }

    /**
     * The core files of {@code source} copied to a new directory. The expression model refers to its elements (variables,
     * instances, type names, expressions) by generated UUIDs, new on every run in any workflow: they are replaced by a
     * constant in the copy.
     */
    private Path coreOnly(File source, String name) throws IOException {
        Path target = Files.createDirectories(tempDir.resolve(name));
        for (String file : coreFileNames(source)) {
            String content = Files.readString(source.toPath().resolve(file), StandardCharsets.UTF_8);
            if (file.endsWith("-expression.model")) {
                content = GENERATED_REFERENCE.matcher(content).replaceAll("=\"_GENERATED\"");
            }
            Files.writeString(target.resolve(file), content, StandardCharsets.UTF_8);
        }
        return target;
    }
}
