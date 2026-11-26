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

import hu.blackbelt.judo.pipeline.GeneratorPlacement;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The text the Maven goals print about generators, kept out of the mojos so that it is unit-testable: the
 * {@code validate} line of a configured generator ({@link #describe(GeneratorWorkConfig)}: engine, type, number of
 * template URIs, {@code after}, phase) and the {@code execute} line of a generator result
 * ({@link #line(GeneratorResult)}).
 * See change: yaml-pipeline-generators.
 */
public final class GeneratorReport {

    private GeneratorReport() {
    }

    /**
     * One line describing a configured generator: {@code <name>: engine=<e>, type=<t>, uris=<n>, after=<a>, phase=<p>}
     * (plus {@code , disabled} for an {@code enabled: false} entry). {@code after} is the effective value (the
     * engine default when not configured); {@code phase} is the parallel phase the generator is placed in.
     *
     * @param config the generator configuration
     * @return the line
     */
    public static String describe(GeneratorWorkConfig config) {
        String after;
        String phase;
        try {
            after = config.getAfter() != null ? config.getAfter().trim() : GeneratorPlacement.defaultAfter(config.getEngine());
            phase = String.valueOf(GeneratorPlacement.parallelPhase(config.getEngine(), config.getAfter()));
        } catch (IllegalArgumentException e) {
            // an invalid engine / after is reported by the config validation; do not hide the entry here
            after = config.getAfter() != null ? config.getAfter() : "?";
            phase = "?";
        }
        int uris = config.getUris() != null ? config.getUris().size() : 0;
        return config.getName() + ": engine=" + config.getEngine() + ", type=" + config.getType() + ", uris=" + uris
                + ", after=" + after + ", phase=" + phase + (config.isEnabled() ? "" : ", disabled");
    }

    /**
     * One line for a generator result: {@code [OK|FAILED|SKIPPED] <name>[ - <error>]}.
     *
     * @param result the result
     * @return the line
     */
    public static String line(GeneratorResult result) {
        GeneratorStatus status = result.getStatus();
        String tag = status == GeneratorStatus.SUCCESS ? "OK" : String.valueOf(status);
        String error = result.getError() != null ? result.getError() : result.getErrorMessage();
        return "[" + tag + "] " + result.getGeneratorName()
                + (status == GeneratorStatus.FAILED && error != null ? " - " + error : "");
    }

    /**
     * Names of the FAILED generators, in result order.
     *
     * @param results the generator results
     * @return the names, empty when none failed
     */
    public static List<String> failedNames(List<GeneratorResult> results) {
        return results.stream().filter(r -> r.getStatus() == GeneratorStatus.FAILED)
                .map(GeneratorResult::getGeneratorName).collect(Collectors.toList());
    }
}
