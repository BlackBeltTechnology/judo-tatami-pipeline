package hu.blackbelt.judo.pipeline.testing.comparison;

/*-
 * #%L
 * Judo :: Pipeline :: Testing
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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Discovers external model files for comparison testing.
 * <p>
 * Scans multiple base directories recursively for {@code .model} files.
 * When a directory contains {@code .model} files, scanning stops (does not descend deeper).
 * When a directory has no {@code .model} files, its subdirectories are scanned.
 * <p>
 * Missing directories are silently skipped (fault-tolerant).
 */
public class ExternalModelDiscovery {

    private static final Logger log = LoggerFactory.getLogger(ExternalModelDiscovery.class);

    /** System property for additional base directories (comma-separated) */
    public static final String BASEDIR_PROPERTY = "pipeline.comparison.basedir";

    private final List<Path> baseDirs;

    /**
     * Creates discovery from explicit list of base directories.
     * Missing directories are silently ignored.
     */
    public ExternalModelDiscovery(List<Path> baseDirs) {
        this.baseDirs = baseDirs;
    }

    /**
     * Creates discovery from a single base directory.
     */
    public ExternalModelDiscovery(Path baseDir) {
        this(List.of(baseDir));
    }

    /**
     * Creates discovery from a single base directory.
     */
    public ExternalModelDiscovery(File baseDir) {
        this(baseDir.toPath());
    }

    /**
     * Discovers all ESM model files across all configured base directories.
     * <p>
     * Discovery strategy per directory:
     * <ul>
     *   <li>If the directory contains {@code .model} files directly, collect them and stop</li>
     *   <li>If no {@code .model} files, recurse into subdirectories</li>
     *   <li>Missing or unreadable directories are skipped with a warning</li>
     * </ul>
     *
     * @return list of discovered models, never null
     */
    public List<DiscoveredModel> discover() {
        LinkedHashMap<String, DiscoveredModel> byName = new LinkedHashMap<>();

        for (Path baseDir : baseDirs) {
            if (!Files.exists(baseDir) || !Files.isDirectory(baseDir)) {
                log.info("Skipping non-existent directory: {}", baseDir);
                continue;
            }

            log.info("Discovering models in: {}", baseDir.toAbsolutePath());
            List<DiscoveredModel> found = discoverRecursive(baseDir);
            for (DiscoveredModel model : found) {
                if (byName.containsKey(model.getName())) {
                    log.debug("Skipping duplicate model '{}' from {}", model.getName(), model.getPath());
                } else {
                    byName.put(model.getName(), model);
                }
            }
        }

        // Check system property for additional directories
        String extraDirs = System.getProperty(BASEDIR_PROPERTY);
        if (extraDirs != null && !extraDirs.isBlank()) {
            for (String dir : extraDirs.split(",")) {
                Path path = Path.of(dir.trim());
                if (!Files.exists(path) || !Files.isDirectory(path)) {
                    log.info("Skipping non-existent basedir property path: {}", path);
                    continue;
                }
                log.info("Discovering models from -D{}: {}", BASEDIR_PROPERTY, path.toAbsolutePath());
                for (DiscoveredModel model : discoverRecursive(path)) {
                    byName.putIfAbsent(model.getName(), model);
                }
            }
        }

        if (byName.isEmpty()) {
            log.info("No model files discovered");
        } else {
            log.info("Discovered {} model file(s) for comparison testing", byName.size());
        }

        return Collections.unmodifiableList(new ArrayList<>(byName.values()));
    }

    /** Directories to skip during recursive discovery. */
    private static final java.util.Set<String> SKIP_DIRS = java.util.Set.of(
            "target", "application", "node_modules", ".git", ".mvn"
    );

    /**
     * Recursively discovers models: if a directory contains .model files, collect them
     * and stop. Otherwise recurse into subdirectories (skipping known non-model dirs).
     */
    private List<DiscoveredModel> discoverRecursive(Path dir) {
        List<DiscoveredModel> models = new ArrayList<>();

        // Check if this directory directly contains .model files
        List<Path> modelFiles = listModelFiles(dir);
        if (!modelFiles.isEmpty()) {
            for (Path modelFile : modelFiles) {
                DiscoveredModel model = buildDiscoveredModel(modelFile);
                if (model != null) {
                    models.add(model);
                }
            }
            return models;
        }

        // No model files here — recurse into subdirectories
        try (Stream<Path> children = Files.list(dir)) {
            children.filter(Files::isDirectory)
                    .filter(d -> !SKIP_DIRS.contains(d.getFileName().toString()))
                    .sorted()
                    .forEach(subdir -> {
                        try {
                            models.addAll(discoverRecursive(subdir));
                        } catch (Exception e) {
                            log.warn("Error scanning '{}': {}", subdir, e.getMessage());
                        }
                    });
        } catch (IOException e) {
            log.warn("Error listing directory '{}': {}", dir, e.getMessage());
        }

        return models;
    }

    private List<Path> listModelFiles(Path dir) {
        try (Stream<Path> files = Files.list(dir)) {
            return files
                    .filter(p -> !Files.isDirectory(p))
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".model"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            log.warn("Error listing files in '{}': {}", dir, e.getMessage());
            return List.of();
        }
    }

    private DiscoveredModel buildDiscoveredModel(Path modelFile) {
        String filename = modelFile.getFileName().toString();
        String name = deriveModelName(filename);

        if (!Files.isReadable(modelFile)) {
            log.warn("Model file is not readable: {}", modelFile);
            return null;
        }

        try {
            if (Files.size(modelFile) == 0) {
                log.warn("Skipping empty model file: {}", modelFile);
                return null;
            }
        } catch (IOException e) {
            log.warn("Cannot read model file size for {}: {}", modelFile, e.getMessage());
            return null;
        }

        return DiscoveredModel.builder()
                .name(name)
                .path(modelFile)
                .filename(filename)
                .build();
    }

    private String deriveModelName(String filename) {
        int dotIdx = filename.lastIndexOf('.');
        String base = dotIdx > 0 ? filename.substring(0, dotIdx) : filename;

        for (String suffix : new String[]{"-esm", "-psm", "-asm", "-jsl"}) {
            if (base.toLowerCase().endsWith(suffix)) {
                base = base.substring(0, base.length() - suffix.length());
            }
        }
        return base;
    }

    /**
     * Represents a discovered model file ready for comparison testing.
     */
    public static final class DiscoveredModel {

        private final String name;
        private final Path path;
        private final String filename;

        private DiscoveredModel(Builder builder) {
            this.name = builder.name;
            this.path = builder.path;
            this.filename = builder.filename;
        }

        public String getName() { return name; }
        public Path getPath() { return path; }
        public String getFilename() { return filename; }

        @Override
        public String toString() {
            return "DiscoveredModel{name='" + name + "', path=" + path + "}";
        }

        public static Builder builder() { return new Builder(); }

        public static final class Builder {
            private String name;
            private Path path;
            private String filename;

            public Builder name(String name) { this.name = name; return this; }
            public Builder path(Path path) { this.path = path; return this; }
            public Builder filename(String filename) { this.filename = filename; return this; }

            public DiscoveredModel build() {
                return new DiscoveredModel(this);
            }
        }
    }
}
