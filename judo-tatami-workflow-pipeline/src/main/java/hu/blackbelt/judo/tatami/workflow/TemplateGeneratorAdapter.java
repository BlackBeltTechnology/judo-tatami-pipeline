package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow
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

import hu.blackbelt.judo.pipeline.GeneratorAdapter;
import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;

/**
 * Template-based generator adapter supporting the PSM SDK Core and related templates.
 * <p>
 * Full generation logic will be implemented in Phase 3. This stub returns SUCCESS for
 * supported templates and routes to the appropriate Handlebars/Epsilon generator.
 */
@Slf4j
public class TemplateGeneratorAdapter implements GeneratorAdapter {

    private static final Set<String> SUPPORTED_TEMPLATES = Set.of(
        "psm-sdk-core",
        "psm-jaxrs",
        "psm-restassured",
        "psm-report"
    );

    @Override
    public boolean supports(String template) {
        return template != null && SUPPORTED_TEMPLATES.contains(template);
    }

    @Override
    public GeneratorResult generate(GeneratorConfig config, Object context) {
        if (config == null) {
            return GeneratorResult.builder()
                .status(GeneratorStatus.FAILED)
                .errorMessage("GeneratorConfig must not be null")
                .artifacts(List.of())
                .build();
        }

        log.debug("Template generator executing template: {}", config.getTemplate());

        // TODO: Phase 3 — invoke actual Handlebars/Epsilon template generation
        return GeneratorResult.builder()
            .status(GeneratorStatus.SUCCESS)
            .artifacts(List.of())
            .build();
    }
}
