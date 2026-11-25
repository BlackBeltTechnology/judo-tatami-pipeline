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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Resolves the template URIs of a generator to directory URIs (design D4). The order per entry:
 * <ol>
 *   <li>{@code mvn:g:a:v[!sub]} - the artifact is resolved with the environment's artifact resolver and its archive
 *       is extracted <b>once per artifact per run</b> into {@code <templateDirectory>/<g>/<a>/<v>/} (extracted into
 *       a temporary sibling directory and moved into place atomically; concurrent generators wait for the same
 *       extraction through a shared future); {@code !sub} selects a sub-directory of the extracted archive;</li>
 *   <li>{@code file:} - the URI as is;</li>
 *   <li>an absolute path ({@code new File(s).isAbsolute()}, checked before the relative case, so {@code C:\...}
 *       works on Windows) - as is;</li>
 *   <li>anything else - relative to the base directory of the environment.</li>
 * </ol>
 * A URI that does not resolve, does not exist or is not a directory fails with a message naming the input.
 * See change: yaml-pipeline-generators.
 */
public final class TemplateUriResolver {

    /** Prefix of Maven artifact URIs. */
    public static final String MVN_PREFIX = "mvn:";

    private final GeneratorEnvironment environment;

    public TemplateUriResolver(GeneratorEnvironment environment) {
        this.environment = environment;
    }

    /**
     * Tells whether a template URI is a Maven artifact URI.
     *
     * @param uri the URI text
     * @return true for {@code mvn:...}
     */
    public static boolean isMvn(String uri) {
        return uri != null && uri.trim().startsWith(MVN_PREFIX);
    }

    /**
     * The Maven coordinate of a {@code mvn:} URI: the text between {@code mvn:} and {@code !}.
     *
     * @param mvnUri the URI text
     * @return the coordinate, e.g. {@code g:a:v}
     */
    public static String coordinate(String mvnUri) {
        String s = mvnUri.trim().substring(MVN_PREFIX.length());
        int bang = s.indexOf('!');
        return (bang >= 0 ? s.substring(0, bang) : s).trim();
    }

    /**
     * The sub path of a {@code mvn:} URI ({@code !sub}), without a leading slash; empty when there is none.
     *
     * @param mvnUri the URI text
     * @return the sub path
     */
    public static String subPath(String mvnUri) {
        String s = mvnUri.trim();
        int bang = s.indexOf('!');
        if (bang < 0) {
            return "";
        }
        String sub = s.substring(bang + 1).trim();
        while (sub.startsWith("/")) {
            sub = sub.substring(1);
        }
        return sub;
    }

    /**
     * Resolves all URIs of a generator, keeping their order (a later URI overrides an earlier one in the engine).
     *
     * @param uris the configured URIs
     * @return the directory URIs keyed by the configured text, in order
     */
    public LinkedHashMap<String, URI> resolveAll(List<String> uris) {
        LinkedHashMap<String, URI> resolved = new LinkedHashMap<>();
        for (String uri : uris) {
            resolved.put(uri, resolve(uri));
        }
        return resolved;
    }

    /**
     * Resolves one template URI to a directory URI.
     *
     * @param uri the configured text
     * @return the directory URI (ends with a slash)
     * @throws IllegalArgumentException when it does not resolve to an existing directory
     */
    public URI resolve(String uri) {
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("template URI is empty");
        }
        String s = uri.trim();
        if (isMvn(s)) {
            return resolveMvn(s);
        }
        File file;
        if (s.startsWith("file:")) {
            try {
                file = new File(new URI(s));
            } catch (URISyntaxException | IllegalArgumentException e) {
                throw new IllegalArgumentException("template URI '" + uri + "' is not a valid file: URI", e);
            }
        } else {
            file = new File(s);
            if (!file.isAbsolute()) {
                file = new File(environment.getBaseDirectory(), s);
            }
        }
        return directoryUri(uri, file);
    }

    private static URI directoryUri(String input, File file) {
        if (!file.exists()) {
            throw new IllegalArgumentException("template URI '" + input + "' does not exist: " + file.getAbsolutePath());
        }
        if (!file.isDirectory()) {
            throw new IllegalArgumentException("template URI '" + input + "' is not a directory: " + file.getAbsolutePath());
        }
        return file.toPath().toAbsolutePath().normalize().toFile().toURI();
    }

    private URI resolveMvn(String uri) {
        String coordinate = coordinate(uri);
        String sub = subPath(uri);
        File root;
        try {
            root = extractedArchive(coordinate);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("template URI '" + uri + "' could not be resolved: " + e.getMessage(), e);
        }
        File directory = sub.isEmpty() ? root : new File(root, sub);
        if (!sub.isEmpty() && !directory.toPath().normalize().startsWith(root.toPath().normalize())) {
            throw new IllegalArgumentException("template URI '" + uri + "' leaves the artifact: " + sub);
        }
        return directoryUri(uri, directory);
    }

    // -------------------------------------------------------------------------
    // Extract once
    // -------------------------------------------------------------------------

    /** The extracted directory of an artifact, extracting on the first call of the run (shared future). */
    private File extractedArchive(String coordinate) {
        ConcurrentMap<String, CompletableFuture<File>> registry = environment.extractions();
        CompletableFuture<File> mine = new CompletableFuture<>();
        CompletableFuture<File> existing = registry.putIfAbsent(coordinate, mine);
        if (existing != null) {
            try {
                return existing.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while waiting for the extraction of mvn:" + coordinate, e);
            } catch (ExecutionException e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                throw new IllegalStateException(cause.getMessage(), cause);
            }
        }
        try {
            File directory = extract(coordinate);
            mine.complete(directory);
            return directory;
        } catch (RuntimeException | Error e) {
            registry.remove(coordinate, mine);
            mine.completeExceptionally(e);
            throw e;
        }
    }

    private File extract(String coordinate) {
        File artifact = environment.resolveArtifact(coordinate);
        if (artifact.isDirectory()) {
            // e.g. a reactor module resolved to target/classes: nothing to extract
            return artifact;
        }
        File target = new File(environment.getTemplateDirectory(), pathOf(coordinate));
        Path parent = target.toPath().toAbsolutePath().getParent();
        Path temp = null;
        try {
            Files.createDirectories(parent);
            temp = Files.createTempDirectory(parent, ".extract-");
            unzip(artifact, temp);
            moveIntoPlace(temp, target.toPath().toAbsolutePath());
            temp = null;
            return target;
        } catch (IOException e) {
            throw new UncheckedIOException("could not extract " + artifact.getAbsolutePath() + " into "
                    + target.getAbsolutePath() + ": " + e.getMessage(), e);
        } finally {
            if (temp != null) {
                deleteQuietly(temp);
            }
        }
    }

    /** {@code <g>/<a>/<v>} (a classifier is appended to the version directory). */
    private static String pathOf(String coordinate) {
        String[] parts = coordinate.split(":");
        if (parts.length < 3) {
            throw new IllegalArgumentException("invalid Maven coordinate '" + coordinate + "', expected g:a:v");
        }
        String version = parts[parts.length - 1];
        if (parts.length >= 5) {
            version = version + "-" + parts[3];
        }
        return safe(parts[0]) + "/" + safe(parts[1]) + "/" + safe(version);
    }

    private static String safe(String segment) {
        String cleaned = segment.replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.isEmpty() || cleaned.equals(".") || cleaned.equals("..") ? "_" : cleaned;
    }

    private static void unzip(File archive, Path destination) throws IOException {
        Path root = destination.toAbsolutePath().normalize();
        try (ZipFile zip = new ZipFile(archive)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                Path out = root.resolve(entry.getName()).normalize();
                if (!out.startsWith(root)) {
                    throw new IOException("archive entry leaves the target directory: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    try (InputStream in = zip.getInputStream(entry)) {
                        Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (java.util.zip.ZipException e) {
            throw new IOException(archive.getAbsolutePath() + " is not a readable jar/zip archive: " + e.getMessage(), e);
        }
    }

    /** Replaces the target by the complete temporary directory with one atomic move. */
    private static void moveIntoPlace(Path temp, Path target) throws IOException {
        if (Files.exists(target)) {
            // a stale extraction of an earlier run (a SNAPSHOT may have changed): replace it
            deleteRecursively(target);
        }
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, target);
        } catch (FileAlreadyExistsException e) {
            // another process extracted the same archive in the meantime: its directory is complete
            deleteQuietly(temp);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        try (Stream<Path> walk = Files.walk(path)) {
            for (Path p : (Iterable<Path>) walk.sorted(Comparator.reverseOrder())::iterator) {
                Files.delete(p);
            }
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            if (Files.exists(path)) {
                deleteRecursively(path);
            }
        } catch (IOException ignored) {
            // best effort clean-up of a temporary directory
        }
    }
}
