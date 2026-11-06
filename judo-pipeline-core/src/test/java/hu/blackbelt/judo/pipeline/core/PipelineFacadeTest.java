package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineFacade Tests")
class PipelineFacadeTest {

    private PipelineConfig defaultConfig;

    @BeforeEach
    void setUp() {
        defaultConfig = PipelineConfig.builder()
                .engine(TransformationEngine.ZETA)
                .parallel(false)
                .stages(List.of(
                        StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()
                ))
                .build();
    }

    // =========================================================================
    // Factory method creates and runs workflow
    // =========================================================================

    @Test
    @DisplayName("withEsm creates facade that delegates to workflow")
    void withEsmCreatesAndRunsWorkflow() {
        List<String> events = new ArrayList<>();
        WorkflowFactory factory = (params, context) -> {
            events.add("workflow-created");
            return () -> {
                events.add("pipeline-started");
                return null;
            };
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(events).containsExactly("workflow-created", "pipeline-started");
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }

    @Test
    @DisplayName("ETL engine config creates facade")
    void etlEngineConfig() {
        PipelineConfig etlConfig = PipelineConfig.builder()
                .engine(TransformationEngine.ETL)
                .stages(List.of(StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()))
                .build();

        List<String> events = new ArrayList<>();
        WorkflowFactory factory = (params, context) -> {
            events.add("etl-workflow-created");
            return () -> { events.add("pipeline-started"); return null; };
        };

        PipelineFacade facade = PipelineFacade.withEsm(etlConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(events).containsExactly("etl-workflow-created", "pipeline-started");
        assertThat(result.getStatus()).isEqualTo(PipelineStatus.SUCCESS);
    }

    // =========================================================================
    // Null validation
    // =========================================================================

    @Test
    @DisplayName("null workflow factory throws IllegalArgumentException")
    void nullFactoryThrows() {
        assertThatThrownBy(() -> PipelineFacade.withEsm(defaultConfig, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("factory");
    }

    @Test
    @DisplayName("null config throws IllegalArgumentException")
    void nullConfigThrows() {
        WorkflowFactory factory = (params, context) -> () -> null;
        assertThatThrownBy(() -> PipelineFacade.withEsm(null, factory))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("config");
    }

    // =========================================================================
    // Workflow failure handling
    // =========================================================================

    @Test
    @DisplayName("workflow failure returns FAILED result with error")
    void workflowFailureReturnsFailed() {
        WorkflowFactory factory = (params, context) -> () -> {
            throw new IllegalStateException("Transformation failed");
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getMessage()).contains("Transformation failed");
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
    }

    // =========================================================================
    // TransformationContext exposure
    // =========================================================================

    @Test
    @DisplayName("getTransformationContext() returns non-null after successful execution")
    void contextAvailableAfterSuccess() {
        WorkflowFactory factory = (params, context) -> () -> null;

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        facade.execute();

        assertThat(facade.getTransformationContext()).isNotNull();
        assertThat(facade.getTransformationContext()).isInstanceOf(TransformationContext.class);
    }

    @Test
    @DisplayName("getTransformationContext() returns context after failed execution")
    void contextAvailableAfterFailure() {
        WorkflowFactory factory = (params, context) -> () -> {
            throw new IllegalStateException("Pipeline failed");
        };

        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);
        facade.execute();

        assertThat(facade.getTransformationContext()).isNotNull();
    }

    @Test
    @DisplayName("getTransformationContext() returns null before execute()")
    void contextNullBeforeExecute() {
        WorkflowFactory factory = (params, context) -> () -> null;
        PipelineFacade facade = PipelineFacade.withEsm(defaultConfig, factory);

        assertThat(facade.getTransformationContext()).isNull();
    }
}
