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

import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ScanResult;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Guards the plugin realm against template classes (design D4). The helper scan of a generator
 * ({@code TemplateHelperFinder}, ClassGraph with {@code overrideClassLoaders}) also scans the parent class loaders of
 * the generator's own loader, so the realm that is the parent must not carry template classes: a
 * {@code @ContextAccessor} class there would be found by every generator (and by the "multiple instance" check).
 * <p>
 * {@code @TemplateHelper} classes of {@code judo-generator-commons} are expected in the realm and stay visible to
 * every generator, as in the legacy plugins; only {@code @ContextAccessor} classes are rejected.
 * See change: yaml-pipeline-generators.
 */
public final class PluginRealmGuard {

    private PluginRealmGuard() {
    }

    /**
     * Fails when the realm contains a {@code @ContextAccessor} class.
     *
     * @param realm the class loader of the plugin realm (the parent of every generator class loader)
     * @throws IllegalStateException naming the class and its jar
     */
    public static void check(ClassLoader realm) {
        List<String> found = findContextAccessors(realm);
        if (!found.isEmpty()) {
            throw new IllegalStateException("The plugin class path contains @ContextAccessor class(es): "
                    + String.join(", ", found) + ". Template artifacts must be listed in the generator's "
                    + "`uris` / `classpath:`, not as plugin dependencies (list them in `uris` / `classpath:`).");
        }
    }

    /**
     * Finds the {@code @ContextAccessor} classes of a realm.
     *
     * @param realm the class loader to scan (with its parents)
     * @return {@code <class> (<jar or directory>)} per class, empty when there is none
     */
    public static List<String> findContextAccessors(ClassLoader realm) {
        List<String> found = new ArrayList<>();
        try (ScanResult scan = new ClassGraph().enableAnnotationInfo().overrideClassLoaders(realm).scan()) {
            for (ClassInfo classInfo : scan.getClassesWithAnnotation(ContextAccessor.class.getName())) {
                File location = classInfo.getClasspathElementFile();
                found.add(classInfo.getName() + " (" + (location != null ? location.getAbsolutePath() : "unknown location") + ")");
            }
        }
        return found;
    }
}
