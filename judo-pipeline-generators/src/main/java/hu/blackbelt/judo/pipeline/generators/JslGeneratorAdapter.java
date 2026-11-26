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

import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.PipelineException;

import java.util.Map;
import java.util.Set;

/**
 * Generator adapter for JSL-originated code generation.
 * <p>
 * JSL (Judo Scripting Language) models are transformed to either PSM or UI models
 * before code generation — there is no standalone JSL generator engine. This adapter
 * acts as a router: it delegates to {@link PsmGeneratorAdapter} when the template is
 * PSM-based and to {@link UiGeneratorAdapter} when the template is UI-based.
 * <p>
 * The JSL discriminator context uses {@code #element} (the JSL model element)
 * and {@code #model} (the full JSL model) as SpEL variables, which are mapped to
 * the resolved PSM/UI model's discriminator context when delegating.
 * <p>
 * <b>Supported template names:</b>
 * <ul>
 *   <li>All templates supported by {@link PsmGeneratorAdapter}</li>
 *   <li>All templates supported by {@link UiGeneratorAdapter}</li>
 *   <li>Names explicitly containing {@code "jsl"}</li>
 * </ul>
 * <p>
 * <b>Context map keys used:</b>
 * <ul>
 *   <li>{@code "psmModel"} — the PSM model (for PSM-based templates)</li>
 *   <li>{@code "uiModel"} — the UI model (for UI-based templates)</li>
 * </ul>
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public class JslGeneratorAdapter implements GeneratorEngineAdapter<Object> {

    private static final Set<String> JSL_EXPLICIT_TEMPLATES = Set.of(
        "judo-jsl-fullstack-project-template",
        "judo-jsl-springboot-template"
    );

    private final PsmGeneratorAdapter psmAdapter;
    private final UiGeneratorAdapter uiAdapter;

    public JslGeneratorAdapter() {
        TemplateLoader loader = new TemplateLoader();
        this.psmAdapter = new PsmGeneratorAdapter(loader);
        this.uiAdapter = new UiGeneratorAdapter(loader);
    }

    public JslGeneratorAdapter(PsmGeneratorAdapter psmAdapter, UiGeneratorAdapter uiAdapter) {
        this.psmAdapter = psmAdapter;
        this.uiAdapter = uiAdapter;
    }

    @Override
    public boolean supports(String template) {
        if (template == null) return false;
        if (JSL_EXPLICIT_TEMPLATES.contains(template)) return true;
        if (template.toLowerCase().contains("jsl")) return true;
        return false;
    }

    @Override
    public GeneratorResult generate(GeneratorConfig config, Object context) {
        String templateName = config.getTemplate();

        // Route based on available models in context
        if (context instanceof Map<?, ?> map) {
            boolean hasPsmModel = map.containsKey("psmModel");
            boolean hasUiModel = map.containsKey("uiModel");

            // Prefer UI model for UI-bearing templates
            if (hasUiModel && isUiTemplate(templateName)) {
                return uiAdapter.generate(config, context);
            }

            // Delegate to PSM generator if PSM model available
            if (hasPsmModel) {
                return psmAdapter.generate(config, context);
            }

            // Fall back to UI if no PSM model
            if (hasUiModel) {
                return uiAdapter.generate(config, context);
            }
        }

        return GeneratorResult.builder()
            .status(GeneratorStatus.FAILED)
            .errorMessage(
                "No PSM or UI model available in pipeline context for JSL template '" + templateName + "'. "
                + "Ensure the JSL transformation pipeline (jsl2psm or jsl2ui) has run before generation.")
            .build();
    }

    private boolean isUiTemplate(String templateName) {
        if (templateName == null) return false;
        String lower = templateName.toLowerCase();
        return lower.contains("ui") || lower.contains("react") || lower.contains("typescript")
            || lower.contains("flutter");
    }
}
