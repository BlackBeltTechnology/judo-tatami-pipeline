package hu.blackbelt.judo.tatami.workflow.pipeline.generator;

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
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.GeneratorResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Thread-safe collector of the outcome of every generator of a run (one entry per generator name).
 * <p>
 * Generators run in parallel phases, so recording is synchronized. {@code AbstractPipelineWorkflow} creates the
 * collector in the {@code TransformationContext} (keyed by this class); the generator Works record into it and
 * {@code PipelineFacade} reads it after the workflow. A configured generator without an entry never ran (its phase
 * was not reached) and is reported as {@code SKIPPED}.
 * See change: yaml-pipeline-generators.
 */
public class GeneratorResults {

    private final Map<String, GeneratorResult> results = new LinkedHashMap<>();

    /**
     * Records the outcome of a generator; a second record of the same generator replaces the first.
     *
     * @param result the result; its {@code generatorName} must not be null
     * @throws NullPointerException if the result or its name is null
     */
    public synchronized void record(GeneratorResult result) {
        if (result == null || result.getGeneratorName() == null) {
            throw new NullPointerException("result and its generatorName must not be null");
        }
        results.put(result.getGeneratorName(), result);
    }

    /**
     * Gets the result of one generator.
     *
     * @param generatorName the generator name
     * @return the result, or empty when the generator did not record one
     */
    public synchronized Optional<GeneratorResult> get(String generatorName) {
        return Optional.ofNullable(results.get(generatorName));
    }

    /**
     * Gets a snapshot of all recorded results, in recording order.
     *
     * @return a new list
     */
    public synchronized List<GeneratorResult> getAll() {
        return new ArrayList<>(results.values());
    }

    /**
     * Number of recorded results.
     *
     * @return the count
     */
    public synchronized int size() {
        return results.size();
    }
}
