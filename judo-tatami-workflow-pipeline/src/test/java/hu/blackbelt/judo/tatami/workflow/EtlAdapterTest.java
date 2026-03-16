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

@DisplayName("EtlTransformationAdapter Tests")
class EtlAdapterTest {

    @Test
    @DisplayName("getEngine() should return ETL")
    void getEngineShouldReturnEtl() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.getEngine()).isEqualTo(TransformationEngine.ETL);
    }

    @Test
    @DisplayName("supports() should return true for ESM2PSM")
    void shouldSupportEsm2Psm() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.ESM2PSM)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for PSM2ASM")
    void shouldSupportPsm2Asm() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.PSM2ASM)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for PSM2MEASURE")
    void shouldSupportPsm2Measure() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.PSM2MEASURE)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for ASM2KEYCLOAK")
    void shouldSupportAsm2Keycloak() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.ASM2KEYCLOAK)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for ASM2SCRIPT")
    void shouldSupportAsm2Script() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.ASM2SCRIPT)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for ASM2RDBMS")
    void shouldSupportAsm2Rdbms() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.ASM2RDBMS)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for RDBMS2LIQUIBASE")
    void shouldSupportRdbms2Liquibase() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.RDBMS2LIQUIBASE)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for SCRIPT2OPERATION")
    void shouldSupportScript2Operation() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.SCRIPT2OPERATION)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for ESM2UI")
    void shouldSupportEsm2Ui() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.ESM2UI)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for JSL2PSM")
    void shouldSupportJsl2Psm() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.JSL2PSM)).isTrue();
    }

    @Test
    @DisplayName("supports() should return true for JSL2UI")
    void shouldSupportJsl2Ui() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.JSL2UI)).isTrue();
    }

    @Test
    @DisplayName("supports() should return false for ASM2EXPRESSION (no ETL file exists)")
    void shouldNotSupportAsm2Expression() {
        EtlTransformationAdapter adapter = new EtlTransformationAdapter((hu.blackbelt.judo.meta.esm.runtime.EsmModel) null);
        assertThat(adapter.supports(PipelineStage.ASM2EXPRESSION)).isFalse();
    }
}
