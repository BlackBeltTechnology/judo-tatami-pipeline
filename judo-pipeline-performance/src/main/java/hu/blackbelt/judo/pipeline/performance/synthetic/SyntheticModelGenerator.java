package hu.blackbelt.judo.pipeline.performance.synthetic;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates synthetic model files for pipeline performance benchmarking.
 * <p>
 * Produces minimal but valid model files that can be processed by the pipeline.
 * The generated models use a simple XMI format compatible with the JUDO metamodels.
 * Actual model validity (ETL/Zeta compatibility) depends on the registered validators;
 * for benchmarks the models are structurally valid but may skip semantic rules.
 * <p>
 * Usage:
 * <pre>{@code
 * SyntheticModelGenerator generator = SyntheticModelGenerator.builder()
 *     .profile(ModelSizeProfile.MEDIUM)
 *     .outputDirectory(Path.of("target/synthetic-models"))
 *     .build();
 *
 * Path esmModel = generator.generateEsmModel("benchmark-model");
 * }</pre>
 */
public class SyntheticModelGenerator {

    private static final Logger log = LoggerFactory.getLogger(SyntheticModelGenerator.class);

    private static final String ESM_NS = "http://blackbelt.hu/judo/meta/ESM";
    private static final String XMI_NS = "http://www.omg.org/XMI";

    private final ModelSizeProfile profile;
    private final Path outputDirectory;

    private SyntheticModelGenerator(Builder builder) {
        this.profile = builder.profile;
        this.outputDirectory = builder.outputDirectory;
    }

    /**
     * Generates a synthetic ESM model file.
     *
     * @param modelName the name of the model (used in the XMI content and filename)
     * @return the path to the generated model file
     * @throws IOException if the file cannot be written
     */
    public Path generateEsmModel(String modelName) throws IOException {
        Files.createDirectories(outputDirectory);
        Path output = outputDirectory.resolve(modelName + "-esm.model");

        String xmi = buildEsmXmi(modelName);
        Files.writeString(output, xmi);

        log.info("Generated ESM model '{}' with {} entities → {}", modelName,
            profile.getEntityCount(), output);
        return output;
    }

    /**
     * Generates a synthetic PSM model file.
     *
     * @param modelName the name of the model
     * @return the path to the generated model file
     * @throws IOException if the file cannot be written
     */
    public Path generatePsmModel(String modelName) throws IOException {
        Files.createDirectories(outputDirectory);
        Path output = outputDirectory.resolve(modelName + "-psm.model");

        String xmi = buildPsmXmi(modelName);
        Files.writeString(output, xmi);

        log.info("Generated PSM model '{}' with {} mapped classes → {}", modelName,
            profile.getEntityCount(), output);
        return output;
    }

    /**
     * Generates both ESM and PSM models for the given name.
     *
     * @param modelName the model name
     * @return list containing [esmPath, psmPath]
     * @throws IOException if files cannot be written
     */
    public List<Path> generateAll(String modelName) throws IOException {
        List<Path> paths = new ArrayList<>();
        paths.add(generateEsmModel(modelName));
        paths.add(generatePsmModel(modelName));
        return paths;
    }

    // -----------------------------------------------------------------------
    // XMI builders
    // -----------------------------------------------------------------------

    private String buildEsmXmi(String modelName) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<namespace:Model xmi:version=\"2.0\"\n");
        sb.append("    xmlns:xmi=\"").append(XMI_NS).append("\"\n");
        sb.append("    xmlns:namespace=\"").append(ESM_NS).append("/namespace\"\n");
        sb.append("    xmlns:type=\"").append(ESM_NS).append("/type\"\n");
        sb.append("    xmlns:structure=\"").append(ESM_NS).append("/structure\"\n");
        sb.append("    name=\"").append(escapeXml(modelName)).append("\">\n");

        int depth = profile.getInheritanceDepth();
        int entitiesPerPackage = Math.max(1, profile.getEntityCount() / Math.max(1, depth));

        for (int pkg = 0; pkg < Math.max(1, depth); pkg++) {
            sb.append("  <packages name=\"pkg").append(pkg).append("\">\n");
            int count = (pkg == depth - 1)
                ? profile.getEntityCount() - (pkg * entitiesPerPackage)
                : entitiesPerPackage;
            for (int i = 0; i < count; i++) {
                int entityIdx = pkg * entitiesPerPackage + i;
                sb.append("    <entityTypes name=\"Entity").append(entityIdx).append("\"");
                if (depth > 1 && i > 0) {
                    sb.append(" superEntityType=\"//packages.").append(pkg).append("/entityTypes.")
                        .append(i - 1).append("\"");
                }
                sb.append(">\n");

                for (int a = 0; a < profile.getAttributesPerEntity(); a++) {
                    sb.append("      <attributes name=\"attr").append(a)
                        .append("\" dataType=\"//types/String\"/>\n");
                }
                for (int r = 0; r < profile.getRelationsPerEntity(); r++) {
                    int targetIdx = (entityIdx + r + 1) % profile.getEntityCount();
                    sb.append("      <relations name=\"rel").append(r)
                        .append("\" target=\"//packages.0/entityTypes.").append(targetIdx)
                        .append("\" lower=\"0\" upper=\"-1\"/>\n");
                }
                sb.append("    </entityTypes>\n");
            }
            sb.append("  </packages>\n");
        }

        sb.append("  <types name=\"String\"/>\n");
        sb.append("  <types name=\"Integer\"/>\n");
        sb.append("  <types name=\"Boolean\"/>\n");
        sb.append("</namespace:Model>\n");
        return sb.toString();
    }

    private String buildPsmXmi(String modelName) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<namespace:Model xmi:version=\"2.0\"\n");
        sb.append("    xmlns:xmi=\"").append(XMI_NS).append("\"\n");
        sb.append("    xmlns:namespace=\"http://blackbelt.hu/judo/meta/PSM/namespace\"\n");
        sb.append("    xmlns:type=\"http://blackbelt.hu/judo/meta/PSM/type\"\n");
        sb.append("    name=\"").append(escapeXml(modelName)).append("\">\n");

        sb.append("  <packages name=\"").append(escapeXml(modelName)).append("\">\n");

        for (int i = 0; i < profile.getEntityCount(); i++) {
            sb.append("    <mappedTransferObjectTypes name=\"MTO").append(i).append("\">\n");
            for (int a = 0; a < profile.getAttributesPerEntity(); a++) {
                sb.append("      <attributes name=\"attr").append(a)
                    .append("\" dataType=\"//types/String\"/>\n");
            }
            sb.append("    </mappedTransferObjectTypes>\n");
        }

        sb.append("  </packages>\n");
        sb.append("  <types name=\"String\"/>\n");
        sb.append("  <types name=\"Integer\"/>\n");
        sb.append("</namespace:Model>\n");
        return sb.toString();
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;");
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private ModelSizeProfile profile = ModelSizeProfile.SMALL;
        private Path outputDirectory = Path.of("target/synthetic-models");

        public Builder profile(ModelSizeProfile profile) { this.profile = profile; return this; }
        public Builder outputDirectory(Path dir) { this.outputDirectory = dir; return this; }

        public SyntheticModelGenerator build() {
            return new SyntheticModelGenerator(this);
        }
    }
}
