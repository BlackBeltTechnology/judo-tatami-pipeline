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

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The plugin realm must not carry template classes (design D4): a {@code @ContextAccessor} class in the realm is an
 * error naming the jar; the {@code @TemplateHelper} classes of {@code judo-generator-commons} are expected there.
 * See change: yaml-pipeline-generators (TP-16).
 */
@DisplayName("PluginRealmGuard")
class PluginRealmGuardTest {

    @Test
    @DisplayName("TP-16 a realm with a @ContextAccessor jar: error naming the jar and the uris / classpath: hint; then commons only: no error")
    void guard() throws Exception {
        File jar = HelperJars.jar("a");
        try (URLClassLoader realm = new URLClassLoader(new URL[] {jar.toURI().toURL()}, getClass().getClassLoader())) {
            assertThatThrownBy(() -> PluginRealmGuard.check(realm))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("fixture.a.AccessorA")
                    .hasMessageContaining(jar.getAbsolutePath())
                    .hasMessageContaining("list them in `uris` / `classpath:`");
            assertThat(PluginRealmGuard.findContextAccessors(realm)).hasSize(1);
        }

        // the test class path carries judo-generator-commons (its @TemplateHelper classes) but no @ContextAccessor
        ClassLoader commonsOnly = getClass().getClassLoader();
        assertThatCode(() -> PluginRealmGuard.check(commonsOnly)).doesNotThrowAnyException();
        assertThat(PluginRealmGuard.findContextAccessors(commonsOnly)).isEmpty();
    }
}
