package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineAggregatorImpl Tests (deprecated — tests retained for backward compatibility)")
@SuppressWarnings("deprecation")
class PipelineAggregatorImplTest {

    // Minimal stub adapter for testing wiring
    static class StubAdapter implements TransformationAdapter {
        private final TransformationEngine engine;
        private final Set<PipelineStage> supportedStages;
        PipelineStage lastExecuted;

        StubAdapter(TransformationEngine engine, PipelineStage... stages) {
            this.engine = engine;
            this.supportedStages = Set.of(stages);
        }

        @Override
        public TransformationEngine getEngine() { return engine; }

        @Override
        public boolean supports(PipelineStage stage) { return supportedStages.contains(stage); }

        @Override
        public ExecutionResult execute(PipelineStage stage, StageConfig config) {
            this.lastExecuted = stage;
            return ExecutionResult.builder()
                .stage(stage).engine(engine).status(PipelineStatus.SUCCESS)
                .metrics(ExecutionMetrics.builder().executionTimeMs(1).build())
                .build();
        }
    }

    private PipelineConfig configWithSingleStage(PipelineStage stage, TransformationEngine engine) {
        StageConfig stageConfig = StageConfig.builder()
            .stage(stage).enabled(true).engine(engine).build();
        return PipelineConfig.builder()
            .engine(engine).stages(List.of(stageConfig)).build();
    }

    @Test
    @DisplayName("executeStageInternal should select Zeta adapter for ZETA engine stage")
    void shouldSelectZetaAdapterForZetaEngine() {
        StubAdapter zetaAdapter = new StubAdapter(TransformationEngine.ZETA, PipelineStage.ESM2PSM);
        StubAdapter etlAdapter = new StubAdapter(TransformationEngine.ETL, PipelineStage.ESM2PSM);

        PipelineConfig config = configWithSingleStage(PipelineStage.ESM2PSM, TransformationEngine.ZETA);
        PipelineAggregatorImpl aggregator = new PipelineAggregatorImpl(config,
            List.of(etlAdapter, zetaAdapter));

        PipelineResult result = aggregator.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(zetaAdapter.lastExecuted).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(etlAdapter.lastExecuted).isNull();
    }

    @Test
    @DisplayName("executeStageInternal should select ETL adapter for ETL engine stage")
    void shouldSelectEtlAdapterForEtlEngine() {
        StubAdapter zetaAdapter = new StubAdapter(TransformationEngine.ZETA, PipelineStage.ESM2PSM);
        StubAdapter etlAdapter = new StubAdapter(TransformationEngine.ETL, PipelineStage.ESM2PSM);

        PipelineConfig config = configWithSingleStage(PipelineStage.ESM2PSM, TransformationEngine.ETL);
        PipelineAggregatorImpl aggregator = new PipelineAggregatorImpl(config,
            List.of(etlAdapter, zetaAdapter));

        PipelineResult result = aggregator.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(etlAdapter.lastExecuted).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(zetaAdapter.lastExecuted).isNull();
    }

    @Test
    @DisplayName("stage-level engine override should be respected over pipeline engine")
    void shouldRespectStageLevelEngineOverride() {
        StubAdapter zetaAdapter = new StubAdapter(TransformationEngine.ZETA, PipelineStage.ESM2PSM);
        StubAdapter etlAdapter = new StubAdapter(TransformationEngine.ETL, PipelineStage.ESM2PSM);

        // Pipeline-level engine is ZETA, but stage overrides to ETL
        StageConfig stageConfig = StageConfig.builder()
            .stage(PipelineStage.ESM2PSM).enabled(true).engine(TransformationEngine.ETL).build();
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA).stages(List.of(stageConfig)).build();

        PipelineAggregatorImpl aggregator = new PipelineAggregatorImpl(config,
            List.of(etlAdapter, zetaAdapter));

        aggregator.execute();

        assertThat(etlAdapter.lastExecuted).isEqualTo(PipelineStage.ESM2PSM);
        assertThat(zetaAdapter.lastExecuted).isNull();
    }

    @Test
    @DisplayName("should throw UnsupportedOperationException when no adapter supports stage+engine")
    void shouldThrowWhenNoAdapterMatchesStageAndEngine() {
        // Adapter only supports ZETA, but config uses ETL
        StubAdapter zetaOnly = new StubAdapter(TransformationEngine.ZETA, PipelineStage.ESM2PSM);

        PipelineConfig config = configWithSingleStage(PipelineStage.ESM2PSM, TransformationEngine.ETL);
        PipelineAggregatorImpl aggregator = new PipelineAggregatorImpl(config, List.of(zetaOnly));

        assertThatThrownBy(aggregator::execute)
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @DisplayName("execute() should run all enabled stages and collect results")
    void shouldRunAllEnabledStages() {
        StubAdapter adapter = new StubAdapter(TransformationEngine.ZETA,
            PipelineStage.ESM2PSM, PipelineStage.PSM2ASM);

        List<StageConfig> stages = List.of(
            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
            StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(true).build()
        );
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA).stages(stages).build();

        PipelineAggregatorImpl aggregator = new PipelineAggregatorImpl(config, List.of(adapter));
        PipelineResult result = aggregator.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(result.getExecutionResults()).hasSize(2);
    }

    @Test
    @DisplayName("execute() should skip disabled stages")
    void shouldSkipDisabledStages() {
        StubAdapter adapter = new StubAdapter(TransformationEngine.ZETA,
            PipelineStage.ESM2PSM, PipelineStage.PSM2ASM);

        List<StageConfig> stages = List.of(
            StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build(),
            StageConfig.builder().stage(PipelineStage.PSM2ASM).enabled(false).build()
        );
        PipelineConfig config = PipelineConfig.builder()
            .engine(TransformationEngine.ZETA).stages(stages).build();

        PipelineAggregatorImpl aggregator = new PipelineAggregatorImpl(config, List.of(adapter));
        PipelineResult result = aggregator.execute();

        assertThat(result.getExecutionResults()).hasSize(1);
        assertThat(result.getExecutionResults().get(0).getStage()).isEqualTo(PipelineStage.ESM2PSM);
    }
}
