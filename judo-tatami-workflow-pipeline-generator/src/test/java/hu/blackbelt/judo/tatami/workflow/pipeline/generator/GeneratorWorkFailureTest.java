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

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.config;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.files;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.run;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Failing generators are non-blocking: the Work always reports COMPLETED to the flow (checked by the {@code run}
 * helper) and the result carries the failure (design D1, D1b, D2). See change: yaml-pipeline-generators
 * (TP-10, TP-11, TP-12, TP-13).
 */
@DisplayName("GeneratorWork: failures are recorded, not thrown")
class GeneratorWorkFailureTest {

    @TempDir
    Path temp;

    @Test
    @DisplayName("TP-10 a missing parameter file fails the generator and names the absolute path")
    void missingParameterFile() throws Exception {
        GeneratorEnvironment environment = GeneratorEnvironment.builder().baseDirectory(temp.toFile()).build();
        File target = temp.resolve("out").toFile();

        GeneratorResult result = run(config("params", "psm", "psm-test", target, "psm/base")
                .parameterFiles(List.of("missing.properties")).build(), NorthwindModels.context(), environment);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).contains(new File(temp.toFile(), "missing.properties").getAbsolutePath());
        assertThat(files(target)).as("nothing generated").isEmpty();
    }

    @Test
    @DisplayName("TP-11 an unknown application / actor fails the generator naming it; zero files are written")
    void unknownApplicationAndActor() throws Exception {
        File uiTarget = temp.resolve("ui").toFile();
        GeneratorResult ui = run(config("ui-unknown", "ui", "ui-test", uiTarget, "ui/base")
                .applications(List.of("does::not::Exist")).build(), NorthwindModels.context(), null);

        assertThat(ui.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(ui.getError()).contains("does::not::Exist").contains("applications");
        assertThat(files(uiTarget)).isEmpty();

        File psmTarget = temp.resolve("psm").toFile();
        GeneratorResult psm = run(config("psm-unknown", "psm", "psm-test", psmTarget, "psm/base")
                .actors(List.of("nope::Actor")).build(), NorthwindModels.context(), null);

        assertThat(psm.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(psm.getError()).contains("nope::Actor").contains("actors");
        assertThat(files(psmTarget)).isEmpty();
    }

    @Test
    @DisplayName("a filter of the other engine (applications on psm) fails instead of being ignored")
    void misplacedFilter() throws Exception {
        File target = temp.resolve("misplaced").toFile();

        GeneratorResult result = run(config("misplaced", "psm", "psm-test", target, "psm/base")
                .applications(List.of("x::Y")).build(), NorthwindModels.context(), null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).contains("psm").contains("actors").contains("x::Y");
        assertThat(files(target)).isEmpty();
    }

    @Test
    @DisplayName("TP-12 no UiModel in the context: FAILED 'ui model not available', the Work still reports COMPLETED")
    void missingModelIsNonBlocking() throws Exception {
        TransformationContext context = new TransformationContext("northwind");
        context.put(NorthwindModels.context().getByClass(EsmModel.class).orElseThrow());
        File target = temp.resolve("ui").toFile();

        GeneratorResult result = run(config("ui-nomodel", "ui", "ui-test", target, "ui/base").build(), context, null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).contains("generator 'ui-nomodel'").contains("ui model not available")
                .contains("esm2ui");
        assertThat(files(target)).isEmpty();
    }

    @Test
    @DisplayName("TP-13 a Handlebars syntax error fails the generator with the template name; the Work still reports COMPLETED")
    void templateErrorIsNonBlocking() throws Exception {
        File target = temp.resolve("broken").toFile();

        GeneratorResult result = run(config("broken", "psm", "psm-broken", target, "psm/base").build(),
                NorthwindModels.context(), null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).startsWith("generator 'broken': ").contains("broken.hbs");
    }

    @Test
    @DisplayName("a missing template URI fails the generator naming the URI")
    void missingTemplateUri() throws Exception {
        File target = temp.resolve("nouri").toFile();
        File missing = temp.resolve("no-such-template-dir").toFile();

        GeneratorResult result = run(config("nouri", "psm", "psm-test", target).uris(List.of(missing.getPath())).build(),
                NorthwindModels.context(), null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).contains(missing.getPath());
    }

    @Test
    @DisplayName("an mvn: URI without an artifact resolver in the environment fails with a clear message")
    void mvnWithoutResolver() throws Exception {
        File target = temp.resolve("mvn").toFile();

        GeneratorResult result = run(config("mvn", "psm", "psm-test", target).uris(List.of("mvn:g:a:1")).build(),
                NorthwindModels.context(), null);

        assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
        assertThat(result.getError()).contains("mvn:g:a:1").contains("no artifact resolver");
    }
}
