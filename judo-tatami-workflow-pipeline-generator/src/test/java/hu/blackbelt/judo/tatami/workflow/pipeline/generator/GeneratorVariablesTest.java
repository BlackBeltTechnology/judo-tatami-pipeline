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
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.config;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.read;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.run;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Template variable precedence (design D2): the variable {@code p} comes from five sources (project property
 * {@code a}, {@code templateParameters} {@code b}, parameter file {@code c}, environment source {@code d}, system
 * property {@code e}); the {@code variablePrecedence} list decides which one wins (later wins). Keys go through the
 * engine's {@code generalizeName}. See change: yaml-pipeline-generators (TP-9).
 */
@DisplayName("GeneratorWork: template variable precedence")
class GeneratorVariablesTest {

    @TempDir
    Path temp;

    static Stream<Arguments> precedences() {
        return Stream.of(
                // default list = projectProperties, templateVariables, propertiesFiles, environmentVariables: env last
                Arguments.of(List.of(), "d"),
                Arguments.of(List.of("projectProperties", "templateVariables", "propertiesFiles", "environmentVariables",
                        "systemProperties"), "e"),
                Arguments.of(List.of("projectProperties", "propertiesFiles", "environmentVariables", "templateVariables"), "b"),
                // single sources
                Arguments.of(List.of("projectProperties"), "a"),
                Arguments.of(List.of("propertiesFiles"), "c"),
                Arguments.of(List.of("systemVariables"), "d"),  // alias of environmentVariables, as in the legacy plugins
                // systemProperties is not part of the default list: with it removed the value is not e
                Arguments.of(List.of("systemProperties", "projectProperties"), "a"));
    }

    @ParameterizedTest(name = "TP-9 precedence {0} -> p = {1}")
    @MethodSource("precedences")
    @DisplayName("TP-9 p from five sources: the order of variablePrecedence decides")
    void variablePrecedence(List<String> precedence, String expected) throws Exception {
        Files.writeString(temp.resolve("params.properties"), "p=c\n");
        GeneratorEnvironment environment = GeneratorEnvironment.builder()
                .baseDirectory(temp.toFile())
                .projectProperties(Map.of("p", "a"))
                .environmentVariables(() -> Map.of("p", "d", "MY_KEY", "from-env"))
                .build();
        File target = temp.resolve("out").toFile();
        String previous = System.getProperty("p");
        System.setProperty("p", "e");
        try {
            GeneratorResult result = run(config("vars", "psm", "psm-test", target, "psm/base")
                    .templateParameters(Map.of("p", "b"))
                    .parameterFiles(List.of("params.properties"))
                    .variablePrecedence(precedence)
                    .build(), NorthwindModels.context(), environment);

            assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
            assertThat(read(new File(target, "vars.txt"))).startsWith("P=" + expected + "\n");
        } finally {
            if (previous == null) {
                System.clearProperty("p");
            } else {
                System.setProperty("p", previous);
            }
        }
    }

    @Test
    @DisplayName("TP-9 keys are normalised through the engine's generalizeName: MY_KEY is available as myKey")
    void keysAreNormalised() throws Exception {
        GeneratorEnvironment environment = GeneratorEnvironment.builder()
                .baseDirectory(temp.toFile())
                .environmentVariables(() -> Map.of("MY_KEY", "from-env"))
                .build();
        File target = temp.resolve("keys").toFile();
        TransformationContext context = NorthwindModels.context();

        GeneratorResult result = run(config("keys", "psm", "psm-test", target, "psm/base").build(), context, environment);

        assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(read(new File(target, "vars.txt"))).contains("K=from-env");
    }

    @Test
    @DisplayName("an unknown variablePrecedence source fails the generator naming it")
    void unknownSourceFails() throws Exception {
        File target = temp.resolve("unknown").toFile();

        GeneratorResult result = run(config("unknown", "psm", "psm-test", target, "psm/base")
                .variablePrecedence(List.of("projectProperties", "bogus")).build(), NorthwindModels.context(), null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).contains("bogus");
    }
}
