package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.runtime.core.dao.rdbms.hsqldb.HsqldbDialect;
import hu.blackbelt.judo.runtime.core.guice.JudoModelLoader;
import hu.blackbelt.judo.runtime.core.query.QueryFactory;
import hu.blackbelt.judo.runtime.core.query.QueryModelLoadOrBuild;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/**
 * TP-60: the output of the Zeta pipeline run with the shipped {@code pipeline-full.yaml} boots the runtime's Guice
 * {@link JudoModelLoader}, and the persisted query model restores against the loaded models with no unresolved
 * reference.
 */
@DisplayName("pipeline-full.yaml output boots the runtime with the persisted query model")
class PersistedQueryBootTest {

    private static final String NAME = "northwind";
    private static final Path FULL_CONFIG = Path.of("..", "judo-pipeline-examples", "configs", "pipeline-full.yaml");

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("TP-60 pipeline-full.yaml output loads with JudoModelLoader (loadKeycloak=false) and restores the query file")
    void exampleConfigOutputBootsTheRuntime() throws Exception {
        // 1. the Zeta pipeline with the shipped example config on the Northwind ESM
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NorthwindEsmModel.fullDemo().saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        PipelineConfig config = YamlConfigLoader.load(FULL_CONFIG, ExampleConfigSupport.properties(tempDir.toString()));
        PipelineParameters parameters = ConfigTranslator.toPipelineParameters(config);
        assertThat(parameters.getIgnoreAsm2Query()).isFalse();

        EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(bytes.toByteArray())));
        ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(parameters, esm);
        workflow.withGeneratorWorkFactory(ExampleConfigSupport.NO_OP_GENERATORS);
        workflow.startPipeline();
        TransformationContext context = workflow.getTransformationContext();
        context.setModelName(NAME);
        File dir = Files.createDirectories(tempDir.resolve("model")).toFile();
        DefaultWorkflowSave.saveModels(false, context, dir, parameters.getDialectList());

        File queryFile = new File(dir, NAME + QueryModelPersistence.QUERY_SUFFIX);
        assertThat(queryFile).as("-query.model").isFile();

        // 2. the runtime's model loader succeeds on the pipeline output (its Keycloak branch is not under test)
        JudoModelLoader loader = JudoModelLoader.loadFromDirectory(NAME, dir, new HsqldbDialect(), false);
        assertThat(loader.getAsmModel().getName()).isEqualTo(NAME);
        assertThat(loader.getAsmDigest()).isNotBlank();
        assertThat(loader.getExpressionDigest()).isNotBlank();
        assertThat(loader.getMeasureDigest()).isNotBlank();
        assertThat(loader.getPersistedQueryModel()).as("the loader locates the query file").isNotNull();

        // 3. the query file restores against the loaded ASM and expression models: no unresolved reference, stamps match
        QueryModelPersistence.LoadResult loaded;
        try (InputStream in = loader.getPersistedQueryModel().openStream()) {
            loaded = QueryModelPersistence.load(NAME, in,
                    loader.getAsmModel().getResource(), loader.getExpressionModel().getResource());
        }
        assertThat(loaded.getUnresolvedProxyCount()).as("unresolved references " + loaded.getUnresolvedProxySamples()).isZero();
        assertThat(loaded.getInfo().getEntityTypeExpressions()).isNotEmpty();
        assertThat(QueryModelPersistence.checkStamps(loaded.getInfo(), NAME, loader.getAsmDigest(),
                loader.getMeasureDigest(), loader.getExpressionDigest())).isEmpty();

        // 4. the runtime decision restores it (mode LOAD fails when the artifact is unusable) instead of building
        MeasureModel measure = loader.getMeasureModel();
        QueryFactory queryFactory = QueryModelLoadOrBuild.queryModelLoadOrBuild()
                .asmModel(loader.getAsmModel())
                .asmDigest(loader.getAsmDigest())
                .measureModel(measure)
                .measureDigest(loader.getMeasureDigest())
                .expressionModel(loader.getExpressionModel())
                .expressionDigest(loader.getExpressionDigest())
                .persistedQueryModel(loader.getPersistedQueryModel())
                .mode(QueryModelLoadOrBuild.Mode.LOAD)
                .buildQueryFactory(() -> fail("the query model has to be restored, not built"))
                .build()
                .get();
        assertThat(queryFactory.isRestored()).isTrue();
    }
}
