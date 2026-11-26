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

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Template URI resolution (design D4): {@code mvn:} (extracted once per artifact into the template directory),
 * {@code file:}, absolute path (checked before the relative case), relative to the base directory. A URI that does
 * not resolve fails naming the input. See change: yaml-pipeline-generators (TP-17, TP-18).
 */
@DisplayName("TemplateUriResolver")
class TemplateUriResolverTest {

    @TempDir
    Path temp;

    private static final int ENTRIES = 60;

    /** A jar with {@code templates/x.txt}, {@code sub/dir/y.txt} and many filler entries. */
    private File templateJar() throws IOException {
        File jar = temp.resolve("stub-" + System.nanoTime() + ".jar").toFile();
        try (OutputStream out = Files.newOutputStream(jar.toPath()); JarOutputStream jos = new JarOutputStream(out)) {
            put(jos, "templates/x.txt", "x");
            put(jos, "sub/dir/y.txt", "y");
            for (int i = 0; i < ENTRIES; i++) {
                put(jos, "filler/f" + i + ".txt", "filler " + i + " ".repeat(2000));
            }
        }
        return jar;
    }

    private static void put(JarOutputStream jos, String name, String content) throws IOException {
        jos.putNextEntry(new JarEntry(name));
        jos.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        jos.closeEntry();
    }

    private static Path path(URI uri) {
        return Paths.get(uri);
    }

    @Test
    @DisplayName("TP-17 the URI forms: file:, absolute, relative to baseDirectory, mvn:, mvn:!sub; non-existent -> error naming the input")
    void uriForms() throws Exception {
        File absolute = Files.createDirectories(temp.resolve("abs-dir")).toFile();
        File base = Files.createDirectories(temp.resolve("base")).toFile();
        Files.createDirectories(base.toPath().resolve("rel/dir"));
        File jar = templateJar();
        AtomicInteger calls = new AtomicInteger();
        GeneratorEnvironment environment = GeneratorEnvironment.builder()
                .baseDirectory(base)
                .artifactResolver(coordinate -> {
                    calls.incrementAndGet();
                    return "g:a:1".equals(coordinate) ? jar : null;
                })
                .build();
        TemplateUriResolver resolver = new TemplateUriResolver(environment);

        assertThat(path(resolver.resolve(absolute.toURI().toString()))).as("file:/abs/dir").isEqualTo(absolute.toPath());
        assertThat(path(resolver.resolve(absolute.getPath()))).as("absolute path").isEqualTo(absolute.toPath());
        assertThat(path(resolver.resolve("rel/dir"))).as("relative: joined to baseDirectory")
                .isEqualTo(base.toPath().resolve("rel/dir"));
        assertThat(resolver.resolve(absolute.getPath()).toString()).as("a directory URI ends with a slash").endsWith("/");

        File extracted = new File(environment.getTemplateDirectory(), "g/a/1");
        assertThat(path(resolver.resolve("mvn:g:a:1"))).as("mvn: -> <templateDirectory>/g/a/1").isEqualTo(extracted.toPath());
        assertThat(new File(extracted, "templates/x.txt")).isFile();
        assertThat(path(resolver.resolve("mvn:g:a:1!sub/dir"))).as("mvn:!sub -> sub directory of the extracted archive")
                .isEqualTo(extracted.toPath().resolve("sub/dir"));
        assertThat(new File(extracted, "sub/dir/y.txt")).isFile();
        assertThat(path(resolver.resolve("mvn:g:a:1!/sub"))).as("a leading slash of !sub is ignored")
                .isEqualTo(extracted.toPath().resolve("sub"));
        assertThat(calls.get()).as("the artifact is resolved once per run").isEqualTo(1);

        String missing = temp.resolve("does-not-exist").toString();
        assertThatThrownBy(() -> resolver.resolve(missing)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(missing).hasMessageContaining("does not exist");
        assertThatThrownBy(() -> resolver.resolve("relative/missing")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("relative/missing");
        assertThatThrownBy(() -> resolver.resolve("mvn:g:a:1!no/such")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mvn:g:a:1!no/such");
        assertThatThrownBy(() -> resolver.resolve("mvn:g:unknown:1")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("mvn:g:unknown:1").hasMessageContaining("could not be resolved");
        assertThatThrownBy(() -> resolver.resolve("mvn:g:a:1!../../escape")).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("leaves the artifact");
        assertThatThrownBy(() -> resolver.resolve("  ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("TP-17 a Windows style absolute path is absolute (checked before the relative case); assumption-guarded")
    void windowsAbsolutePath() throws Exception {
        Assumptions.assumeTrue(System.getProperty("os.name").toLowerCase().contains("win"), "Windows only");
        File dir = Files.createDirectories(temp.resolve("win")).toFile();
        TemplateUriResolver resolver = new TemplateUriResolver(GeneratorEnvironment.builder()
                .baseDirectory(new File("C:\\other")).build());

        assertThat(path(resolver.resolve(dir.getAbsolutePath()))).isEqualTo(dir.toPath());
    }

    @Test
    @DisplayName("TP-17 an absolute path is not joined to the base directory even when it also exists relative to it")
    void absoluteIsCheckedBeforeRelative() throws Exception {
        File base = Files.createDirectories(temp.resolve("base2")).toFile();
        File absolute = Files.createDirectories(temp.resolve("abs2")).toFile();
        TemplateUriResolver resolver = new TemplateUriResolver(GeneratorEnvironment.builder().baseDirectory(base).build());

        assertThat(path(resolver.resolve(absolute.getPath()))).isEqualTo(absolute.toPath());
    }

    @Test
    @DisplayName("resolveAll keeps the configured order")
    void resolveAllKeepsOrder() throws Exception {
        File one = Files.createDirectories(temp.resolve("one")).toFile();
        File two = Files.createDirectories(temp.resolve("two")).toFile();
        TemplateUriResolver resolver = new TemplateUriResolver(GeneratorEnvironment.defaults());

        assertThat(new ArrayList<>(resolver.resolveAll(List.of(two.getPath(), one.getPath())).keySet()))
                .containsExactly(two.getPath(), one.getPath());
    }

    @Test
    @DisplayName("TP-18 eight threads resolve the same mvn: stub jar at once: one extraction, the same complete directory, no partial file")
    void concurrentExtraction() throws Exception {
        File jar = templateJar();
        AtomicInteger calls = new AtomicInteger();
        GeneratorEnvironment environment = GeneratorEnvironment.builder()
                .baseDirectory(temp.toFile())
                .artifactResolver(coordinate -> {
                    calls.incrementAndGet();
                    try {
                        Thread.sleep(200); // widen the race window
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return jar;
                })
                .build();
        TemplateUriResolver resolver = new TemplateUriResolver(environment);
        int threads = 8;
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<URI>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                Callable<URI> task = () -> {
                    go.await();
                    URI uri = resolver.resolve("mvn:g:concurrent:1");
                    // complete as soon as it is returned: every entry is present
                    assertThat(countFiles(path(uri))).as("a complete directory, never a partial one").isEqualTo(ENTRIES + 2);
                    return uri;
                };
                futures.add(pool.submit(task));
            }
            go.countDown();
            List<URI> uris = new ArrayList<>();
            for (Future<URI> future : futures) {
                uris.add(future.get(60, TimeUnit.SECONDS));
            }

            assertThat(uris).as("all threads got the same directory").containsOnly(uris.get(0));
            assertThat(calls.get()).as("the stub artifact resolver was called once").isEqualTo(1);
            File parent = new File(environment.getTemplateDirectory(), "g/concurrent");
            assertThat(parent.list()).as("no temporary extraction directory is left").containsExactly("1");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("a failed extraction is not cached: the next call resolves again")
    void failedExtractionIsRetried() throws Exception {
        File jar = templateJar();
        AtomicInteger calls = new AtomicInteger();
        GeneratorEnvironment environment = GeneratorEnvironment.builder()
                .baseDirectory(temp.toFile())
                .artifactResolver(coordinate -> calls.incrementAndGet() == 1 ? null : jar)
                .build();
        TemplateUriResolver resolver = new TemplateUriResolver(environment);

        assertThatThrownBy(() -> resolver.resolve("mvn:g:retry:1")).isInstanceOf(IllegalArgumentException.class);
        assertThat(path(resolver.resolve("mvn:g:retry:1"))).isEqualTo(new File(environment.getTemplateDirectory(), "g/retry/1").toPath());
        assertThat(calls.get()).isEqualTo(2);
    }

    private static long countFiles(Path directory) throws IOException {
        try (Stream<Path> walk = Files.walk(directory)) {
            return walk.filter(Files::isRegularFile).count();
        }
    }
}
