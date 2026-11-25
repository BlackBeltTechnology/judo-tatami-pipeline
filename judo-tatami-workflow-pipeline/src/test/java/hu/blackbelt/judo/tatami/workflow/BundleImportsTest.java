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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.Manifest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The bundle stays engine-free: the generator hook ({@code GeneratorWorkFactory}) must not pull any generator
 * engine, Handlebars, ClassGraph or Epsilon package into {@code Import-Package}. Reads the manifest the bundle plugin
 * writes in {@code process-classes}. See change: yaml-pipeline-generators (TP-25).
 */
@DisplayName("Bundle Import-Package is engine-free")
class BundleImportsTest {

    private static final Path MANIFEST = Path.of("target", "classes", "META-INF", "MANIFEST.MF");

    /** Package names of Import-Package; the commas inside version ranges and attribute values are not separators. */
    private static List<String> importedPackages() throws IOException {
        assertThat(MANIFEST).as("built manifest (bundle plugin manifest goal, process-classes)").isRegularFile();
        String value;
        try (InputStream in = Files.newInputStream(MANIFEST)) {
            value = new Manifest(in).getMainAttributes().getValue("Import-Package");
        }
        assertThat(value).as("Import-Package").isNotBlank();

        List<String> packages = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        boolean bracketed = false;
        for (char c : value.toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
            } else if (!quoted && (c == '[' || c == '(')) {
                bracketed = true;
            } else if (!quoted && (c == ']' || c == ')')) {
                bracketed = false;
            }
            if (c == ',' && !quoted && !bracketed) {
                packages.add(packageName(current));
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        packages.add(packageName(current));
        return packages;
    }

    private static String packageName(CharSequence clause) {
        String text = clause.toString().trim();
        int semicolon = text.indexOf(';');
        return semicolon < 0 ? text : text.substring(0, semicolon);
    }

    @Test
    @DisplayName("TP-25 Import-Package has no generator engine, handlebars, classgraph or epsilon package")
    void importsAreEngineFree() throws IOException {
        List<String> packages = importedPackages();

        assertThat(packages).as("the bundle imports something (parser sanity)").contains("org.slf4j");
        assertThat(packages).as("engine packages")
                .noneMatch(p -> p.startsWith("hu.blackbelt.judo.meta.") && p.contains(".generator.engine"));
        assertThat(packages).noneMatch(p -> p.startsWith("com.github.jknack.handlebars"));
        assertThat(packages).noneMatch(p -> p.startsWith("io.github.classgraph"));
        assertThat(packages).noneMatch(p -> p.startsWith("hu.blackbelt.epsilon"));
        assertThat(packages).noneMatch(p -> p.startsWith("org.eclipse.epsilon"));
    }

    @Test
    @DisplayName("TP-25 the generator hook package is exported by the bundle")
    void generatorHookIsExported() throws IOException {
        String exports;
        try (InputStream in = Files.newInputStream(MANIFEST)) {
            exports = new Manifest(in).getMainAttributes().getValue("Export-Package");
        }
        assertThat(exports).contains("hu.blackbelt.judo.tatami.workflow.pipeline.generator");
    }
}
