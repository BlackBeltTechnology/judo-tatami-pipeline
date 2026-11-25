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

import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates the class loader of one generator (design D4): a {@link URLClassLoader} over the generator's {@code mvn:}
 * template artifacts <b>with their transitive compile/runtime dependencies</b> (the environment's dependency
 * resolver) plus the artifacts of the optional {@code classpath:} list, with the environment's parent class loader
 * as parent (parent-first delegation, so engines, Handlebars and the EMF models come from the plugin realm).
 * <p>
 * The helper scan, the {@code @ContextAccessor} scan, the {@code helpers} / {@code contextAccessor} class loading and
 * the Handlebars loading of one generator use this loader, so the helpers of one generator never leak into another
 * one running in the same phase. See change: yaml-pipeline-generators.
 */
final class GeneratorClassLoaders {

    private GeneratorClassLoaders() {
    }

    /**
     * Builds the class loader of a generator. The caller closes it after the run.
     *
     * @param environment the run environment
     * @param config      the generator configuration
     * @return the class loader
     * @throws IllegalArgumentException when a {@code classpath:} entry is not a {@code mvn:} URI or an artifact
     *                                  cannot be resolved
     */
    static URLClassLoader create(GeneratorEnvironment environment, GeneratorWorkConfig config) {
        List<String> coordinates = new ArrayList<>();
        for (String uri : config.getUris()) {
            if (TemplateUriResolver.isMvn(uri)) {
                coordinates.add(TemplateUriResolver.coordinate(uri));
            }
        }
        for (String entry : config.getClasspath()) {
            if (!TemplateUriResolver.isMvn(entry)) {
                throw new IllegalArgumentException("classpath entry '" + entry + "' is not a mvn:<g>:<a>:<v> artifact");
            }
            coordinates.add(TemplateUriResolver.coordinate(entry));
        }
        // de-duplicated by canonical file, in order: a template artifact first, then its dependencies
        Map<String, File> files = new LinkedHashMap<>();
        for (String coordinate : coordinates) {
            for (File file : environment.resolveClasspath(coordinate)) {
                files.putIfAbsent(file.getAbsoluteFile().toPath().normalize().toString(), file);
            }
        }
        List<URL> urls = new ArrayList<>();
        for (File file : files.values()) {
            try {
                urls.add(file.toURI().toURL());
            } catch (MalformedURLException e) {
                throw new IllegalArgumentException("invalid class path entry " + file, e);
            }
        }
        return new URLClassLoader(urls.toArray(new URL[0]), environment.getParentClassLoader());
    }

    /** The class path of a generator class loader as text, for error messages. */
    static String describe(URLClassLoader loader) {
        URL[] urls = loader.getURLs();
        if (urls.length == 0) {
            return "(empty)";
        }
        StringBuilder sb = new StringBuilder();
        for (URL url : urls) {
            if (sb.length() > 0) {
                sb.append(File.pathSeparator);
            }
            sb.append(url.getPath());
        }
        return sb.toString();
    }
}
