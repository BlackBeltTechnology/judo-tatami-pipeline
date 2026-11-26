package hu.blackbelt.judo.pipeline.generators;

/*-
 * #%L
 * Judo :: Pipeline :: Generators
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

import hu.blackbelt.judo.pipeline.PipelineException;

import java.io.File;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves template locations by name for generator engines.
 * <p>
 * Templates are located either on the classpath (bundled template JARs) or
 * at an explicit filesystem path configured via {@code config.templateUri} in
 * the generator config.
 * <p>
 * Template JAR conventions:
 * <ul>
 *   <li>Templates are bundled as Maven dependencies on the classpath</li>
 *   <li>Each template JAR exposes a root {@code template.yaml} or {@code descriptor.yaml}</li>
 *   <li>The template name matches the Maven artifact ID
 *       (e.g., {@code judo-esm-fullstack-project-template})</li>
 * </ul>
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public class TemplateLoader {

    /** Config key for providing a custom template URI in GeneratorConfig.config */
    public static final String CONFIG_KEY_TEMPLATE_URI = "templateUri";

    /** Config key for providing a template directory path */
    public static final String CONFIG_KEY_TEMPLATE_DIR = "templateDir";

    private final ClassLoader classLoader;

    /** Cache of resolved template URIs by name */
    private final Map<String, URI> cache = new HashMap<>();

    public TemplateLoader() {
        this(Thread.currentThread().getContextClassLoader());
    }

    public TemplateLoader(ClassLoader classLoader) {
        this.classLoader = classLoader;
    }

    /**
     * Resolves the URI for the named template.
     * <p>
     * Resolution order:
     * <ol>
     *   <li>Explicit {@code templateUri} in generator config (if provided)</li>
     *   <li>Explicit {@code templateDir} directory path (if provided)</li>
     *   <li>Classpath lookup at {@code /{templateName}/template.yaml}</li>
     *   <li>Classpath lookup at {@code /{templateName}/descriptor.yaml}</li>
     * </ol>
     *
     * @param templateName the template name (e.g., {@code "judo-esm-fullstack-project-template"})
     * @param configMap    the generator config map for custom overrides (may be null)
     * @return the resolved template URI
     * @throws PipelineException if the template cannot be found
     */
    public URI resolve(String templateName, Map<String, Object> configMap) {
        if (cache.containsKey(templateName)) {
            return cache.get(templateName);
        }

        URI uri = tryResolveFromConfig(templateName, configMap)
            .or(() -> tryResolveFromClasspath(templateName, "template.yaml"))
            .or(() -> tryResolveFromClasspath(templateName, "descriptor.yaml"))
            .or(() -> tryResolveFromClasspath(templateName, ""))
            .orElseThrow(() -> new PipelineException(
                "Template not found: '" + templateName + "'. "
                + "Ensure the template JAR is on the classpath or provide 'templateUri' in generator config."));

        cache.put(templateName, uri);
        return uri;
    }

    /**
     * Resolves the URI from generator config overrides.
     */
    private Optional<URI> tryResolveFromConfig(String templateName, Map<String, Object> configMap) {
        if (configMap == null) {
            return Optional.empty();
        }

        // Try explicit templateUri first
        Object uriValue = configMap.get(CONFIG_KEY_TEMPLATE_URI);
        if (uriValue != null) {
            String uriStr = uriValue.toString();
            try {
                URI uri = new URI(uriStr);
                if (!uri.isAbsolute()) {
                    uri = new File(uriStr).toURI();
                }
                validateUri(uri, "templateUri: " + uriStr);
                return Optional.of(uri);
            } catch (URISyntaxException e) {
                throw new PipelineException("Invalid templateUri '" + uriStr + "': " + e.getMessage(), e);
            }
        }

        // Try explicit templateDir next
        Object dirValue = configMap.get(CONFIG_KEY_TEMPLATE_DIR);
        if (dirValue != null) {
            File dir = new File(dirValue.toString());
            if (!dir.exists() || !dir.isDirectory()) {
                throw new PipelineException(
                    "Template directory does not exist or is not a directory: " + dir.getAbsolutePath());
            }
            return Optional.of(dir.toURI());
        }

        return Optional.empty();
    }

    /**
     * Tries to locate the template on the classpath.
     *
     * @param templateName the template name used as root path prefix
     * @param descriptor   descriptor file to look for (e.g., "template.yaml"), or empty for the root
     * @return Optional URI if found
     */
    private Optional<URI> tryResolveFromClasspath(String templateName, String descriptor) {
        String resourcePath = descriptor.isEmpty()
            ? templateName + "/"
            : templateName + "/" + descriptor;

        URL url = classLoader.getResource(resourcePath);
        if (url != null) {
            try {
                URI uri = url.toURI();
                // If descriptor file found, resolve to parent directory
                if (!descriptor.isEmpty()) {
                    uri = uri.resolve(".");
                }
                return Optional.of(uri);
            } catch (URISyntaxException e) {
                return Optional.empty();
            }
        }

        // Also try without templateName prefix (template jars may put content at root)
        if (!descriptor.isEmpty()) {
            url = classLoader.getResource(descriptor);
            if (url != null) {
                try {
                    return Optional.of(url.toURI().resolve("."));
                } catch (URISyntaxException e) {
                    return Optional.empty();
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Validates that the URI is reachable.
     */
    private void validateUri(URI uri, String context) {
        try {
            if ("file".equals(uri.getScheme())) {
                Path p = Paths.get(uri);
                if (!Files.exists(p)) {
                    throw new PipelineException(
                        "Template path does not exist (" + context + "): " + p);
                }
            }
        } catch (IllegalArgumentException e) {
            throw new PipelineException("Cannot validate URI (" + context + "): " + uri, e);
        }
    }
}
