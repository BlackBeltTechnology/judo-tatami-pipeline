package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineResult;
import hu.blackbelt.judo.pipeline.PipelineStatus;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.WorkflowHelper;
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
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The Zeta YAML pipeline over the Northwind ESM saves the UI model next to the core files and puts the model
 * version, not the placeholder, into every output. See change: yaml-pipeline-output-parity (TP-3, TP-4, TP-5, TP-6).
 */
@DisplayName("YAML pipeline output parity: UI model save and model version")
class YamlPipelineOutputParityTest {

    private static final List<String> DIALECTS = List.of("hsqldb", "postgresql");
    private static final String TIMESTAMPED = "1\\.0\\.0\\.\\d{8}_\\d{6}_SNAPSHOT";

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

    private static String rootVersion(EsmModel esm) {
        return esm.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel().findFirst().orElseThrow().getVersion();
    }

    /** A fresh Northwind ESM, carrying the version placeholder. */
    private static EsmModel esm() throws Exception {
        return EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
    }

    private static PipelineConfig load(String yaml) {
        return YamlConfigLoader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)),
                Map.of("project.build.directory", "target"));
    }

    /** Transformations-only YAML, dialects {@code hsqldb} and {@code postgresql}, optional esm2ui and modelVersion line. */
    private static String yaml(boolean esm2ui, String modelVersionLine) {
        return "engine: ZETA\nparallel: false\n"
                + (modelVersionLine == null ? "" : modelVersionLine + "\n")
                + "stages:\n"
                + "  esm2psm:\n    enabled: true\n"
                + "  psm2asm:\n    enabled: true\n"
                + "  psm2measure:\n    enabled: true\n"
                + "  asm2expression:\n    enabled: true\n"
                + "  asm2rdbms:\n    enabled: true\n    dialects:\n"
                + "      - name: hsqldb\n        enabled: true\n"
                + "      - name: postgresql\n        enabled: true\n"
                + "  rdbms2liquibase:\n    enabled: true\n"
                + (esm2ui ? "  esm2ui:\n    enabled: true\n" : "")
                + "validation:\n  enabled: true\n";
    }

    private static List<String> fileNames(File dir) {
        String[] names = dir.list();
        return names == null ? List.of() : Stream.of(names).sorted().collect(Collectors.toList());
    }

    private File save(PipelineConfig config, TransformationContext context, String dirName) throws Exception {
        File dir = Files.createDirectories(tempDir.resolve(dirName)).toFile();
        DefaultWorkflowSave.saveModels(false, context, dir, ConfigTranslator.toPipelineParameters(config).getDialectList());
        return dir;
    }

    private static String read(File dir, String file) throws Exception {
        return Files.readString(new File(dir, file).toPath(), StandardCharsets.UTF_8);
    }

    // -------------------------------------------------------------------------
    // TP-3 / TP-4
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-3 a Zeta facade run with esm2ui enabled saves <name>-ui.model and <name>-ui.json next to the core files")
    void zetaFacadeSavesUiModel() throws Exception {
        PipelineConfig config = load(yaml(true, null));
        PipelineFacade facade = PipelineFacade.withEsm(config, PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm()));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as(result.getErrors().toString()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(facade.getTransformationContext().getByClass(UiModel.class)).isPresent();
        File dir = save(config, facade.getTransformationContext(), "ui");
        assertThat(fileNames(dir)).contains(modelName + "-esm.model", modelName + "-psm.model", modelName + "-asm.model",
                modelName + "-ui.model", modelName + "-ui.json");
        assertThat(new File(dir, modelName + "-ui.model")).isNotEmpty();
        assertThat(new File(dir, modelName + "-ui.json")).isNotEmpty();
    }

    @Test
    @DisplayName("TP-4 with esm2ui disabled no -ui.* file is saved")
    void noUiFilesWhenEsm2UiIsDisabled() throws Exception {
        PipelineConfig config = load(yaml(false, null));
        PipelineFacade facade = PipelineFacade.withEsm(config, PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm()));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as(result.getErrors().toString()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(facade.getTransformationContext().getByClass(UiModel.class)).isEmpty();
        File dir = save(config, facade.getTransformationContext(), "no-ui");
        assertThat(fileNames(dir)).contains(modelName + "-esm.model", modelName + "-asm.model");
        assertThat(fileNames(dir)).noneMatch(name -> name.contains("-ui."));
    }

    // -------------------------------------------------------------------------
    // TP-5
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("TP-5 a run reported FAILED after esm2ui still has its UI model in the context, and it is saved")
    void partialSaveKeepsUiModelOnFailure() throws Exception {
        PipelineConfig config = load(yaml(true, null));
        WorkflowFactory delegate = PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm());
        WorkflowFactory failingAfterRun = (params, context) -> {
            WorkflowRunner runner = delegate.create(params, context);
            return () -> {
                runner.run();
                return new DefaultWorkReport(WorkStatus.FAILED, new IllegalStateException("late failure"));
            };
        };
        PipelineFacade facade = PipelineFacade.withEsm(config, failingAfterRun);

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        File dir = save(config, facade.getTransformationContext(), "partial");
        assertThat(new File(dir, modelName + "-ui.model")).isFile().isNotEmpty();
        assertThat(new File(dir, modelName + "-ui.json")).isFile().isNotEmpty();
    }

    // -------------------------------------------------------------------------
    // TP-6
    // -------------------------------------------------------------------------

    private void assertVersionInEveryOutput(String modelVersionLine, String expectedExact, String expectedPattern, String dirName) throws Exception {
        PipelineConfig config = load(yaml(true, modelVersionLine));
        PipelineFacade facade = PipelineFacade.withEsm(config, PipelineWorkflowFactories.forEngine(TransformationEngine.ZETA, esm()));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as(result.getErrors().toString()).isEqualTo(PipelineStatus.SUCCESS);
        String version = rootVersion(facade.getTransformationContext().getByClass(EsmModel.class).orElseThrow());
        if (expectedExact != null) {
            assertThat(version).isEqualTo(expectedExact);
        } else {
            assertThat(version).matches(expectedPattern);
        }
        File dir = save(config, facade.getTransformationContext(), dirName);

        List<String> files = new ArrayList<>(fileNames(dir));
        assertThat(files).contains(modelName + "-esm.model", modelName + "-asm.model", modelName + "-ui.model");
        for (String file : files) {
            assertThat(read(dir, file)).as(file + " carries no placeholder").doesNotContain(WorkflowHelper.MODEL_VERSION_PLACEHOLDER);
        }
        assertThat(read(dir, modelName + "-esm.model")).contains("version=\"" + version + "\"");
        assertThat(read(dir, modelName + "-asm.model")).contains("value=\"" + version + "\"");
        for (String dialect : DIALECTS) {
            assertThat(read(dir, modelName + "-rdbms_" + dialect + ".model")).contains("version=\"" + version + "\"");
            assertThat(read(dir, modelName + "-liquibase_" + dialect + ".changelog.xml"))
                    .contains("context=\"full and " + version + "\"")
                    .contains("context=\"" + version + "\"");
        }
    }

    @Test
    @DisplayName("TP-6 placeholder replaced in every output, decision table over modelVersion")
    void placeholderReplacedInEveryOutput() throws Exception {
        // set, release
        assertVersionInEveryOutput("modelVersion: \"1.2.3\"", "1.2.3", null, "v-release");
        // set, -SNAPSHOT: timestamped; one identical string per run
        assertVersionInEveryOutput("modelVersion: \"1.0.0-SNAPSHOT\"", null, TIMESTAMPED, "v-snapshot");
        // blank
        assertVersionInEveryOutput("modelVersion: \"\"", null, TIMESTAMPED, "v-blank");
        // null (key not configured)
        assertVersionInEveryOutput(null, null, TIMESTAMPED, "v-null");
    }
}
