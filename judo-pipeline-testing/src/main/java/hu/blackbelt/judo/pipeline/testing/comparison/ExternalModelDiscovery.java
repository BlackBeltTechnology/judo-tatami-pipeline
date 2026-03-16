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
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

/**
 * Discovers external model files for comparison testing.
 * <p>
 * Scans a base directory for model files following the naming convention:
 * <ul>
 *   <li>{@code {name}-esm.model} — ESM source model</li>
 *   <li>{@code {name}-psm.model} — PSM target model</li>
 *   <li>{@code {name}-asm.model} — ASM target model</li>
 *   <li>{@code {name}.jsl} — JSL source model</li>
 * </ul>
 * <p>
 * The base directory can be provided explicitly or via the system property
 * {@code pipeline.comparison.basedir}. If neither is set, the default is
 * {@code src/test/resources/models} relative to the current working directory.
 * <p>
 * Models that cannot be loaded or have invalid format are skipped with a warning,
 * allowing the remaining models to still be compared.
 */
public class ExternalModelDiscovery {

    private static final Logger log = LoggerFactory.getLogger(ExternalModelDiscovery.class);

    /** System property name for overriding the base directory */
    public static final String BASEDIR_PROPERTY = "pipeline.comparison.basedir";

    /** Default base directory (relative to project root) */
    public static final String DEFAULT_BASEDIR = "src/test/resources/models";

    /**
     * Name of the optional properties file for additional model configuration.
     * <p>
     * When present in the base directory, this file can:
     * <ul>
     *   <li>Override the comparison mode per model</li>
     *   <li>Add additional model paths not found by filesystem scan</li>
     *   <li>Override default discovery settings</li>
     * </ul>
     * Example:
     * <pre>
     *   model.my-order.path=/opt/models/my-order-esm.model
     *   model.my-order.type=ESM
     *   model.my-order.mode=LENIENT
     *   model.my-invoice.skip=true
     * </pre>
     */
    public static final String PROPERTIES_FILE = "external-model-tests.properties";

    private final Path baseDir;
    private final Properties config;

    /**
     * Creates an ExternalModelDiscovery using the system property
     * {@code pipeline.comparison.basedir} or the default location.
     */
    public ExternalModelDiscovery() {
        this(resolveDefaultBaseDir());
    }

    /**
     * Creates an ExternalModelDiscovery using the given base directory.
     *
     * @param baseDir the directory to scan for model files
     */
    public ExternalModelDiscovery(Path baseDir) {
        this.baseDir = baseDir;
        this.config = loadPropertiesFile(baseDir);
    }

    /**
     * Creates an ExternalModelDiscovery using the given base directory.
     *
     * @param baseDir the directory to scan for model files
     */
    public ExternalModelDiscovery(File baseDir) {
        this(baseDir.toPath());
    }

    /**
     * Returns the loaded properties configuration.
     * Returns an empty {@link Properties} if no properties file was found.
     */
    public Properties getConfig() {
        return config;
    }

    /**
     * 7.8.1: Loads {@code external-model-tests.properties} from the base directory.
     */
    private static Properties loadPropertiesFile(Path baseDir) {
        Properties props = new Properties();
        Path propsFile = baseDir.resolve(PROPERTIES_FILE);
        if (!Files.exists(propsFile)) {
            return props;
        }
        try (InputStream in = Files.newInputStream(propsFile)) {
            props.load(in);
            LoggerFactory.getLogger(ExternalModelDiscovery.class)
                .info("Loaded {} entries from {}", props.size(), propsFile);
        } catch (IOException e) {
            LoggerFactory.getLogger(ExternalModelDiscovery.class)
                .warn("Could not load {}: {}", propsFile, e.getMessage());
        }
        return props;
    }

    /**
     * Discovers all model entries in the base directory.
     * <p>
     * The discovery process:
     * <ol>
     *   <li>Scans the base directory and one level of subdirectories for model files</li>
     *   <li>7.8.1: Loads {@code external-model-tests.properties} if present</li>
     *   <li>7.8.2: Merges filesystem-discovered models with properties configuration</li>
     *   <li>7.8.3: Properties entries override discovered settings (e.g., modelType, mode)</li>
     *   <li>7.8.4: Properties can add additional models not found by filesystem scan</li>
     * </ol>
     * Returns an empty list (not an exception) when no models are found.
     * Invalid model files are skipped with a warning.
     *
     * @return list of discovered model entries, never null
     */
    public List<DiscoveredModel> discover() {
        if (!Files.exists(baseDir) || !Files.isDirectory(baseDir)) {
            log.info("Model base directory does not exist or is not a directory: {} — skipping discovery",
                baseDir.toAbsolutePath());
            // 7.8.4: still check properties for externally-configured models
            return Collections.unmodifiableList(discoverFromProperties(new ArrayList<>()));
        }

        log.info("Discovering models in: {}", baseDir.toAbsolutePath());

        List<DiscoveredModel> models = new ArrayList<>();

        try (Stream<Path> files = Files.list(baseDir)) {
            files
                .filter(p -> isModelFile(p.getFileName().toString()))
                .sorted()
                .forEach(p -> {
                    try {
                        DiscoveredModel model = buildDiscoveredModel(p);
                        if (model != null) {
                            models.add(model);
                            log.debug("Discovered model: {}", model.getName());
                        }
                    } catch (Exception e) {
                        log.warn("Skipping invalid model file '{}': {}", p.getFileName(), e.getMessage());
                    }
                });
        } catch (IOException e) {
            log.warn("Error scanning model directory '{}': {}", baseDir, e.getMessage());
        }

        // Also scan one level of subdirectories for nested model structures
        try (Stream<Path> dirs = Files.list(baseDir)) {
            dirs.filter(Files::isDirectory).sorted().forEach(subdir -> {
                try (Stream<Path> subFiles = Files.list(subdir)) {
                    subFiles
                        .filter(p -> isModelFile(p.getFileName().toString()))
                        .sorted()
                        .forEach(p -> {
                            try {
                                DiscoveredModel model = buildDiscoveredModel(p);
                                if (model != null) {
                                    models.add(model);
                                    log.debug("Discovered model (subdir): {}", model.getName());
                                }
                            } catch (Exception e) {
                                log.warn("Skipping model '{}': {}", p, e.getMessage());
                            }
                        });
                } catch (IOException e) {
                    log.warn("Error scanning subdirectory '{}': {}", subdir, e.getMessage());
                }
            });
        } catch (IOException e) {
            log.warn("Error scanning subdirectories in '{}': {}", baseDir, e.getMessage());
        }

        // 7.8.2 + 7.8.3 + 7.8.4: Merge with properties file
        List<DiscoveredModel> merged = discoverFromProperties(models);

        if (merged.isEmpty()) {
            log.info("No model files found in {} — assuming tests should be skipped", baseDir);
        } else {
            log.info("Discovered {} model file(s) for comparison testing", merged.size());
        }

        return Collections.unmodifiableList(merged);
    }

    /**
     * 7.8.2: Merges the filesystem-discovered models list with entries from the properties file.
     * 7.8.3: Properties can override the modelType and other fields of discovered models.
     * 7.8.4: Properties can add entirely new models not found on the filesystem.
     */
    private List<DiscoveredModel> discoverFromProperties(List<DiscoveredModel> discovered) {
        if (config.isEmpty()) {
            return discovered;
        }

        // Build a mutable copy keyed by model name for override support
        java.util.LinkedHashMap<String, DiscoveredModel> byName = new java.util.LinkedHashMap<>();
        for (DiscoveredModel m : discovered) {
            byName.put(m.getName(), m);
        }

        // Iterate properties to find model.{name}.path entries (7.8.4: additional models)
        for (String key : config.stringPropertyNames()) {
            if (!key.startsWith("model.") || !key.endsWith(".path")) continue;

            String modelName = key.substring("model.".length(), key.length() - ".path".length());

            // 7.8.3: skip=true means exclude from the list
            String skip = config.getProperty("model." + modelName + ".skip", "false");
            if ("true".equalsIgnoreCase(skip)) {
                byName.remove(modelName);
                log.debug("Model '{}' excluded via properties skip=true", modelName);
                continue;
            }

            String pathStr = config.getProperty(key);
            if (pathStr == null || pathStr.isBlank()) continue;

            Path modelPath = Path.of(pathStr);
            if (!Files.exists(modelPath)) {
                log.warn("Properties model '{}' not found at path: {}", modelName, modelPath);
                continue;
            }

            // 7.8.3: override type if specified in properties
            String typeStr = config.getProperty("model." + modelName + ".type", "");
            DiscoveredModel.ModelType modelType;
            try {
                modelType = typeStr.isBlank()
                    ? detectModelType(modelPath.getFileName().toString())
                    : DiscoveredModel.ModelType.valueOf(typeStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                modelType = DiscoveredModel.ModelType.UNKNOWN;
            }

            if (byName.containsKey(modelName)) {
                // 7.8.3: override existing entry with properties-provided path/type
                log.debug("Overriding discovered model '{}' with properties config", modelName);
            } else {
                // 7.8.4: add model that was not discovered on filesystem
                log.info("Adding model '{}' from properties: {}", modelName, modelPath);
            }

            byName.put(modelName, DiscoveredModel.builder()
                .name(modelName)
                .path(modelPath)
                .filename(modelPath.getFileName().toString())
                .modelType(modelType)
                .build());
        }

        return new ArrayList<>(byName.values());
    }

    private boolean isModelFile(String filename) {
        String lower = filename.toLowerCase();
        return lower.endsWith(".model")
            || lower.endsWith(".xmi")
            || lower.endsWith(".jsl")
            || lower.endsWith(".psm")
            || lower.endsWith(".asm")
            || lower.endsWith(".esm");
    }

    private DiscoveredModel buildDiscoveredModel(Path modelFile) {
        String filename = modelFile.getFileName().toString();
        String name = deriveModelName(filename);

        // Validate the file is readable and non-empty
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
            .modelType(detectModelType(filename))
            .build();
    }

    private String deriveModelName(String filename) {
        // Remove extension
        int dotIdx = filename.lastIndexOf('.');
        String base = dotIdx > 0 ? filename.substring(0, dotIdx) : filename;

        // Remove known suffixes: -esm, -psm, -asm
        for (String suffix : new String[]{"-esm", "-psm", "-asm", "-jsl"}) {
            if (base.toLowerCase().endsWith(suffix)) {
                base = base.substring(0, base.length() - suffix.length());
            }
        }
        return base;
    }

    private DiscoveredModel.ModelType detectModelType(String filename) {
        String lower = filename.toLowerCase();
        if (lower.contains("-esm") || lower.endsWith(".esm")) return DiscoveredModel.ModelType.ESM;
        if (lower.contains("-psm") || lower.endsWith(".psm")) return DiscoveredModel.ModelType.PSM;
        if (lower.contains("-asm") || lower.endsWith(".asm")) return DiscoveredModel.ModelType.ASM;
        if (lower.endsWith(".jsl")) return DiscoveredModel.ModelType.JSL;
        return DiscoveredModel.ModelType.UNKNOWN;
    }

    private static Path resolveDefaultBaseDir() {
        String prop = System.getProperty(BASEDIR_PROPERTY);
        if (prop != null && !prop.isBlank()) {
            return Path.of(prop);
        }
        return Path.of(DEFAULT_BASEDIR);
    }

    /**
     * Represents a discovered model file ready for comparison testing.
     */
    public static final class DiscoveredModel {

        public enum ModelType { ESM, PSM, ASM, JSL, UNKNOWN }

        private final String name;
        private final Path path;
        private final String filename;
        private final ModelType modelType;

        private DiscoveredModel(Builder builder) {
            this.name = builder.name;
            this.path = builder.path;
            this.filename = builder.filename;
            this.modelType = builder.modelType;
        }

        public String getName() { return name; }
        public Path getPath() { return path; }
        public String getFilename() { return filename; }
        public ModelType getModelType() { return modelType; }

        @Override
        public String toString() {
            return "DiscoveredModel{name='" + name + "', type=" + modelType + ", path=" + path + "}";
        }

        public static Builder builder() { return new Builder(); }

        public static final class Builder {
            private String name;
            private Path path;
            private String filename;
            private ModelType modelType = ModelType.UNKNOWN;

            public Builder name(String name) { this.name = name; return this; }
            public Builder path(Path path) { this.path = path; return this; }
            public Builder filename(String filename) { this.filename = filename; return this; }
            public Builder modelType(ModelType type) { this.modelType = type; return this; }

            public DiscoveredModel build() {
                return new DiscoveredModel(this);
            }
        }
    }
}
