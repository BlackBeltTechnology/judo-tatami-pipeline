
package hu.blackbelt.judo.pipeline.testing;

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.tatami.asm.validation.AsmValidationEtlEngine;
import hu.blackbelt.judo.tatami.core.etl.EtlEngineRegistry;
import hu.blackbelt.judo.tatami.expression.asm.validation.ExpressionValidationOnAsmEtlEngine;
import hu.blackbelt.judo.tatami.psm.validation.PsmValidationEtlEngine;
import hu.blackbelt.judo.tatami.workflow.pipeline.EpsilonPipelineWorkflow;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link EpsilonPipelineWorkflow} with {@code validateModels(true)} runs the EVL validations through the
 * {@code -validation-etl} add-ons (pulled in by {@code judo-tatami-workflow-pipeline-etl}), not the Zeta
 * validators that the validation Works default to since split-etl-artifacts. The real add-on engines are wrapped
 * in counting decorators registered via {@link EtlEngineRegistry#register}, which takes precedence over
 * ServiceLoader discovery.
 */
class EpsilonPipelineEtlValidationTest {

    private final AtomicInteger psmCalls = new AtomicInteger();
    private final AtomicInteger asmCalls = new AtomicInteger();
    private final AtomicInteger exprCalls = new AtomicInteger();

    private PsmValidationEtlEngine psmEngine;
    private AsmValidationEtlEngine asmEngine;
    private ExpressionValidationOnAsmEtlEngine exprEngine;

    @AfterEach
    void unregister() {
        EtlEngineRegistry.unregister(PsmValidationEtlEngine.class, psmEngine);
        EtlEngineRegistry.unregister(AsmValidationEtlEngine.class, asmEngine);
        EtlEngineRegistry.unregister(ExpressionValidationOnAsmEtlEngine.class, exprEngine);
    }

    private void registerCountingEngines() {
        PsmValidationEtlEngine psm = EtlEngineRegistry.require(PsmValidationEtlEngine.class,
                PsmValidationEtlEngine.ARTIFACT_COORDINATES);
        AsmValidationEtlEngine asm = EtlEngineRegistry.require(AsmValidationEtlEngine.class,
                AsmValidationEtlEngine.ARTIFACT_COORDINATES);
        ExpressionValidationOnAsmEtlEngine expr = EtlEngineRegistry.require(ExpressionValidationOnAsmEtlEngine.class,
                ExpressionValidationOnAsmEtlEngine.ARTIFACT_COORDINATES);

        psmEngine = (PsmModel m, Logger l) -> { psmCalls.incrementAndGet(); psm.validate(m, l); };
        asmEngine = (AsmModel m, Logger l) -> { asmCalls.incrementAndGet(); asm.validate(m, l); };
        exprEngine = (ExpressionModel e, MeasureModel me, AsmModel a, Logger l) -> {
            exprCalls.incrementAndGet();
            expr.validate(e, me, a, l);
        };
        EtlEngineRegistry.register(PsmValidationEtlEngine.class, psmEngine);
        EtlEngineRegistry.register(AsmValidationEtlEngine.class, asmEngine);
        EtlEngineRegistry.register(ExpressionValidationOnAsmEtlEngine.class, exprEngine);
    }

    private static PipelineParameters validatingParams() {
        return PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .validateModels(true)
                .runInParallel(false)
                .build();
    }

    @Test
    void etlPipelineValidatesWithEvlAddOns() throws Exception {
        registerCountingEngines();
        new EpsilonPipelineWorkflow(validatingParams(), NorthwindEsmModel.fullDemo()).startPipeline();

        assertEquals(1, psmCalls.get(), "PSM EVL validation calls");
        assertEquals(1, asmCalls.get(), "ASM EVL validation calls");
        assertEquals(1, exprCalls.get(), "Expression-on-ASM EVL validation calls");
    }

    @Test
    void zetaPipelineValidatesWithoutEvl() throws Exception {
        registerCountingEngines();
        new ZetaPipelineWorkflow(validatingParams(), NorthwindEsmModel.fullDemo()).startPipeline();

        assertEquals(0, psmCalls.get() + asmCalls.get() + exprCalls.get(), "EVL engines must not run in ZETA");
    }
}
