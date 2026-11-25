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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The generator support runs on an Epsilon-free class path (design D1a): the enforcer {@code bannedDependencies}
 * rule of this module (validate phase, compile/runtime scope, transitive) keeps Epsilon, ETL and the Northwind models
 * out of the shipped dependency tree, and the test class path of this module - on which the engine tests
 * ({@link GeneratorEnginesTest}) pass - carries no Epsilon class either (the Northwind model is test scope and is
 * only loaded, not validated with Epsilon). The commons logger replaces Epsilon's {@code BufferedSlf4jLogger}.
 * See change: yaml-pipeline-generators (TP-24).
 */
@DisplayName("Epsilon-free class path")
class EpsilonFreeClassPathTest {

    private static final List<String> EPSILON_CLASSES = List.of(
            "hu.blackbelt.epsilon.runtime.execution.impl.BufferedSlf4jLogger",
            "hu.blackbelt.epsilon.runtime.execution.ExecutionContext",
            "org.eclipse.epsilon.eol.EolModule",
            "org.eclipse.epsilon.etl.EtlModule",
            "org.eclipse.epsilon.evl.EvlModule");

    @Test
    @DisplayName("TP-24 no Epsilon / ETL class is on the test class path of the generator support")
    void noEpsilonClass() {
        for (String className : EPSILON_CLASSES) {
            assertThatThrownBy(() -> Class.forName(className)).as(className).isInstanceOf(ClassNotFoundException.class);
        }
    }

    @Test
    @DisplayName("TP-24 the logger the engines use is the commons one")
    void commonsLoggerIsAvailable() throws Exception {
        assertThat(Class.forName("hu.blackbelt.judo.generator.commons.BufferedSlf4jLogger")).isNotNull();
    }
}
