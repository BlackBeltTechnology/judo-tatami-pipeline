package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow Pipeline
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.PipelineStage;
import hu.blackbelt.judo.pipeline.TransformationEngine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JavaTransformationAdapter Tests")
class JavaAdapterTest {

    @Test
    @DisplayName("getEngine() should return JAVA")
    void getEngineShouldReturnJava() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.getEngine()).isEqualTo(TransformationEngine.JAVA);
    }

    @Test
    @DisplayName("supports() should return true for ASM2EXPRESSION")
    void shouldSupportAsm2Expression() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.supports(PipelineStage.ASM2EXPRESSION)).isTrue();
    }

    @Test
    @DisplayName("supports() should return false for ESM2PSM")
    void shouldNotSupportEsm2Psm() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.supports(PipelineStage.ESM2PSM)).isFalse();
    }

    @Test
    @DisplayName("supports() should return false for PSM2ASM")
    void shouldNotSupportPsm2Asm() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.supports(PipelineStage.PSM2ASM)).isFalse();
    }

    @Test
    @DisplayName("supports() should return false for ASM2RDBMS")
    void shouldNotSupportAsm2Rdbms() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.supports(PipelineStage.ASM2RDBMS)).isFalse();
    }

    @Test
    @DisplayName("supports() should return false for PSM2MEASURE")
    void shouldNotSupportPsm2Measure() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.supports(PipelineStage.PSM2MEASURE)).isFalse();
    }

    @Test
    @DisplayName("supports() should return false for RDBMS2LIQUIBASE")
    void shouldNotSupportRdbms2Liquibase() {
        JavaTransformationAdapter adapter = new JavaTransformationAdapter();
        assertThat(adapter.supports(PipelineStage.RDBMS2LIQUIBASE)).isFalse();
    }
}
