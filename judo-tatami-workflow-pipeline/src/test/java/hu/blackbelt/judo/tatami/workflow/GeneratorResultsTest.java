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

import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorResults;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The thread-safe generator outcome collector. See change: yaml-pipeline-generators.
 */
@DisplayName("GeneratorResults")
class GeneratorResultsTest {

    private static GeneratorResult result(String name, GeneratorStatus status) {
        return GeneratorResult.builder().generatorName(name).status(status).build();
    }

    @Test
    @DisplayName("records one entry per generator name, in recording order; a second record replaces the first")
    void recordsPerName() {
        GeneratorResults results = new GeneratorResults();
        results.record(result("b", GeneratorStatus.SUCCESS));
        results.record(result("a", GeneratorStatus.FAILED));
        results.record(result("b", GeneratorStatus.FAILED));

        assertThat(results.size()).isEqualTo(2);
        assertThat(results.getAll()).extracting(GeneratorResult::getGeneratorName).containsExactly("b", "a");
        assertThat(results.get("b")).get().extracting(GeneratorResult::getStatus).isEqualTo(GeneratorStatus.FAILED);
        assertThat(results.get("missing")).isEmpty();
    }

    @Test
    @DisplayName("getAll is a snapshot")
    void snapshot() {
        GeneratorResults results = new GeneratorResults();
        results.record(result("a", GeneratorStatus.SUCCESS));
        List<GeneratorResult> snapshot = results.getAll();
        results.record(result("b", GeneratorStatus.SUCCESS));

        assertThat(snapshot).hasSize(1);
        assertThat(results.getAll()).hasSize(2);
    }

    @Test
    @DisplayName("a result without generator name is rejected")
    void nameIsRequired() {
        GeneratorResults results = new GeneratorResults();
        assertThatThrownBy(() -> results.record(GeneratorResult.builder().status(GeneratorStatus.SUCCESS).build()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> results.record(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("concurrent recording loses no entry")
    void concurrentRecording() throws Exception {
        GeneratorResults results = new GeneratorResults();
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Void>> tasks = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                String name = "generator-" + i;
                tasks.add(() -> {
                    results.record(result(name, GeneratorStatus.SUCCESS));
                    return null;
                });
            }
            for (Future<Void> future : executor.invokeAll(tasks)) {
                future.get();
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(results.size()).isEqualTo(200);
        assertThat(results.getAll()).extracting(GeneratorResult::getGeneratorName).doesNotHaveDuplicates();
    }
}
