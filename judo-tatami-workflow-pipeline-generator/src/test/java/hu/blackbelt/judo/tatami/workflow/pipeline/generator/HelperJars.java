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
import org.springframework.expression.spel.support.StandardEvaluationContext;

import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Test support: builds the helper jars of the tests from {@code src/test/helper-src/<variant>} with {@code javax.tools}
 * and {@code JarOutputStream} (no Maven plugin execution needed). Each variant jar holds one {@code @TemplateHelper}
 * and one {@code @ContextAccessor} class ({@code fixture.a.HelperA/AccessorA}, {@code fixture.b.HelperB/AccessorB}).
 * The compile class path is the code source of the commons annotations and of Spring's expression context, so it
 * does not depend on how surefire builds {@code java.class.path}. See change: yaml-pipeline-generators.
 */
final class HelperJars {

    private static final File OUTPUT = new File("target/test-helper-jars");

    private HelperJars() {
    }

    /** Builds (once per build directory) and returns {@code helper-<variant>.jar}; the variant is {@code a} or {@code b}. */
    static synchronized File jar(String variant) {
        File jar = new File(OUTPUT, "helper-" + variant + ".jar").getAbsoluteFile();
        if (jar.isFile()) {
            return jar;
        }
        try {
            Files.createDirectories(OUTPUT.toPath());
            Path classes = Files.createTempDirectory(OUTPUT.toPath(), "classes-" + variant + "-");
            compile(new File("src/test/helper-src/" + variant), classes);
            File tmp = new File(OUTPUT, "helper-" + variant + "-" + System.nanoTime() + ".tmp").getAbsoluteFile();
            pack(classes, tmp);
            Files.move(tmp.toPath(), jar.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return jar;
        } catch (IOException e) {
            throw new IllegalStateException("cannot build the helper jar " + jar, e);
        }
    }

    private static void compile(File sources, Path out) throws IOException {
        List<File> files;
        try (Stream<Path> walk = Files.walk(sources.toPath())) {
            files = walk.filter(p -> p.toString().endsWith(".java")).map(Path::toFile).collect(Collectors.toList());
        }
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("no system Java compiler (tests need a JDK)");
        }
        String classpath = String.join(File.pathSeparator,
                location(ContextAccessor.class), location(StandardEvaluationContext.class));
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(null, null, null)) {
            List<String> options = List.of("-d", out.toString(), "-classpath", classpath, "--release", "21");
            Boolean ok = compiler.getTask(null, manager, null, options, null, manager.getJavaFileObjectsFromFiles(files)).call();
            if (!Boolean.TRUE.equals(ok)) {
                throw new IllegalStateException("helper sources do not compile: " + sources);
            }
        }
    }

    private static String location(Class<?> type) {
        try {
            return new File(type.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void pack(Path classes, File jar) throws IOException {
        List<Path> all;
        try (Stream<Path> walk = Files.walk(classes)) {
            all = walk.filter(Files::isRegularFile).collect(Collectors.toCollection(ArrayList::new));
        }
        try (OutputStream out = Files.newOutputStream(jar.toPath()); JarOutputStream jos = new JarOutputStream(out)) {
            for (Path file : all) {
                jos.putNextEntry(new JarEntry(classes.relativize(file).toString().replace(File.separatorChar, '/')));
                Files.copy(file, jos);
                jos.closeEntry();
            }
        }
    }
}
