package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.pipeline.*;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionWork;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Adapter that executes ASM2EXPRESSION via the Java {@link Asm2ExpressionWork} WorkClass directly.
 * <p>
 * ASM2EXPRESSION has no ETL file and no Zeta class — it is executed via Java code only.
 * This adapter wraps the work item behind the {@link TransformationAdapter} interface.
 */
@Slf4j
public class JavaTransformationAdapter implements TransformationAdapter {

    private static final Set<PipelineStage> SUPPORTED_STAGES = Set.of(
        PipelineStage.ASM2EXPRESSION
    );

    private final AsmModel asmModel;
    private final MeasureModel measureModel;

    public JavaTransformationAdapter(AsmModel asmModel, MeasureModel measureModel) {
        this.asmModel = asmModel;
        this.measureModel = measureModel;
    }

    public JavaTransformationAdapter(AsmModel asmModel) {
        this.asmModel = asmModel;
        this.measureModel = null;
    }

    public JavaTransformationAdapter() {
        this.asmModel = null;
        this.measureModel = null;
    }

    @Override
    public TransformationEngine getEngine() {
        return TransformationEngine.JAVA;
    }

    @Override
    public boolean supports(PipelineStage stage) {
        return SUPPORTED_STAGES.contains(stage);
    }

    @Override
    public ExecutionResult execute(PipelineStage stage, StageConfig config) {
        log.debug("Java adapter executing stage: {}", stage);

        long startTime = System.currentTimeMillis();
        List<PipelineError> errors = new ArrayList<>();

        try {
            TransformationContext context = new TransformationContext("model");
            if (asmModel != null) context.put(asmModel);
            if (measureModel != null) context.put(measureModel);

            new Asm2ExpressionWork(context).execute();

            long executionTimeMs = System.currentTimeMillis() - startTime;
            return ExecutionResult.builder()
                .stage(stage)
                .engine(TransformationEngine.JAVA)
                .status(PipelineStatus.SUCCESS)
                .metrics(ExecutionMetrics.builder().executionTimeMs(executionTimeMs).build())
                .build();

        } catch (Exception e) {
            long executionTimeMs = System.currentTimeMillis() - startTime;
            log.error("Java adapter failed for stage {}: {}", stage, e.getMessage(), e);
            errors.add(PipelineError.builder()
                .category(ErrorCategory.TRANSFORMATION)
                .message("Java execution exception: " + e.getMessage())
                .location(stage.name())
                .build());

            return ExecutionResult.builder()
                .stage(stage)
                .engine(TransformationEngine.JAVA)
                .status(PipelineStatus.FAILED)
                .metrics(ExecutionMetrics.builder().executionTimeMs(executionTimeMs).build())
                .errors(errors)
                .build();
        }
    }
}
