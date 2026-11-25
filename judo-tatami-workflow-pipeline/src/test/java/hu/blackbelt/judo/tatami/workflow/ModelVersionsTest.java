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


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The model version rules: {@link ModelVersions#normalize(String)} (legacy rule) and the source order of
 * {@link ModelVersions#resolve(String, String, String)}. See change: yaml-pipeline-output-parity (TP-12).
 */
@DisplayName("ModelVersions")
class ModelVersionsTest {

    private static final String SNAPSHOT_PATTERN = "%s\\.\\d{8}_\\d{6}_SNAPSHOT";
    private static final String PROJECT = "1.0.0-SNAPSHOT";

    private static final List<String> BLANKS = Arrays.asList(null, "", "  ");

    @Test
    @DisplayName("normalize keeps a release version")
    void normalizeKeepsRelease() {
        assertThat(ModelVersions.normalize("1.2.3")).isEqualTo("1.2.3");
    }

    @Test
    @DisplayName("normalize turns -SNAPSHOT into a timestamped snapshot")
    void normalizeTimestampsSnapshot() {
        assertThat(ModelVersions.normalize("1.0.0-SNAPSHOT")).matches(String.format(SNAPSHOT_PATTERN, "1\\.0\\.0"));
        assertThat(ModelVersions.normalize("2.5.1-SNAPSHOT")).matches(String.format(SNAPSHOT_PATTERN, "2\\.5\\.1"));
    }

    @Test
    @DisplayName("normalize turns blank or null into 1.0.0.<timestamp>_SNAPSHOT")
    void normalizeBlankOrNull() {
        for (String blank : BLANKS) {
            assertThat(ModelVersions.normalize(blank)).as("[" + blank + "]").matches(String.format(SNAPSHOT_PATTERN, "1\\.0\\.0"));
        }
    }

    @Test
    @DisplayName("the WorkflowHelper instance method delegates to the same rule")
    void helperDelegates() {
        assertThat(new WorkflowHelper(new hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext(null), null).normalizeVersion("1.2.3"))
                .isEqualTo("1.2.3");
    }

    @Test
    @DisplayName("TP-12 resolve: param > YAML > project; blank counts as unset; never normalized")
    void resolveSourceOrder() {
        List<String> values = Arrays.asList("9.9.9", "", null);
        for (String param : values) {
            for (String yaml : Arrays.asList("8.8.8-SNAPSHOT", "", null)) {
                String expected = !isBlank(param) ? param : !isBlank(yaml) ? yaml : PROJECT;
                assertThat(ModelVersions.resolve(param, yaml, PROJECT))
                        .as("param=[" + param + "] yaml=[" + yaml + "]")
                        .isEqualTo(expected);
            }
        }
        assertThat(ModelVersions.resolve(null, null, PROJECT)).as("un-normalized").isEqualTo("1.0.0-SNAPSHOT");
        assertThat(ModelVersions.resolve("  ", "\t", PROJECT)).isEqualTo(PROJECT);
        assertThat(ModelVersions.resolve("3.0.0-SNAPSHOT", "x", PROJECT)).isEqualTo("3.0.0-SNAPSHOT");
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
