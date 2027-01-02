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

import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.config;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.files;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.read;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.run;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link GeneratorWork} with the PSM, ESM and UI engine on the in-memory Northwind models of the context, and layered
 * template URIs. No environment is in the context (defaults), no model file is read.
 * See change: yaml-pipeline-generators (TP-5, TP-6, TP-7, TP-8).
 */
@DisplayName("GeneratorWork: engines and layered templates")
class GeneratorEnginesTest {

    @TempDir
    Path temp;

    @Test
    @DisplayName("JNG-6462: reading the actor names keeps the URI settings of the shared PSM resource set")
    void psmActorNamesKeepTheUriSettings() throws Exception {
        var resourceSet = NorthwindModels.psm().getResourceSet();
        var converter = resourceSet.getURIConverter();

        assertThat(GeneratorEngines.of("psm").discriminatorNames(NorthwindModels.psm())).isNotEmpty();

        assertThat(resourceSet.getURIConverter()).isSameAs(converter);
    }

    @Test
    @DisplayName("TP-5 psm engine: per-model file and one file per actor type from the in-memory PSM, no -psm.model read")
    void psmEngineOnInMemoryModel() throws Exception {
        TransformationContext context = NorthwindModels.context();
        File target = temp.resolve("psm").toFile();
        Set<String> actors = GeneratorEngines.of("psm").discriminatorNames(NorthwindModels.psm());
        assertThat(actors).isNotEmpty();

        GeneratorResult result = run(config("psm", "psm", "psm-test", target, "psm/base").build(), context, null);

        assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(new File(target, "model.txt")).isFile();
        assertThat(read(new File(target, "model.txt"))).contains("BASE MODEL=" + NorthwindModels.psm()
                .getPsmModelResourceSupport().getStreamOfPsmNamespaceModel().findFirst().orElseThrow().getName());
        for (String actor : actors) {
            String simpleName = actor.substring(actor.lastIndexOf("::") + 2);
            File file = new File(target, simpleName + "/actor.txt");
            assertThat(file).as("actor file of " + actor).isFile();
            assertThat(read(file)).contains("ACTOR=" + simpleName);
        }
        assertThat(result.getGeneratedFiles()).as("the result lists the engine's files")
                .extracting(f -> f.getPath()).contains("model.txt", "vars.txt")
                .hasSize(files(target).size());
        assertThat(files(temp.toFile())).as("no model file anywhere").noneMatch(f -> f.endsWith("-psm.model"));
    }

    @Test
    @DisplayName("TP-6 esm engine: the esm test template produces its output from the in-memory ESM")
    void esmEngine() throws Exception {
        TransformationContext context = NorthwindModels.context();
        File target = temp.resolve("esm").toFile();
        Set<String> actors = GeneratorEngines.of("esm").discriminatorNames(context.getByClass(
                hu.blackbelt.judo.meta.esm.runtime.EsmModel.class).orElseThrow());
        assertThat(actors).isNotEmpty();

        GeneratorResult result = run(config("esm", "esm", "esm-test", target, "esm/base").build(), context, null);

        assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(new File(target, "model.txt")).isFile();
        assertThat(read(new File(target, "model.txt"))).startsWith("ESM MODEL=");
        assertThat(files(target)).as("one file per actor type plus the model file").hasSize(actors.size() + 1);
    }

    @Test
    @DisplayName("TP-7 ui engine with applications: output only for the listed application")
    void uiEngineWithApplications() throws Exception {
        TransformationContext context = NorthwindModels.context();
        Set<String> applications = GeneratorEngines.of("ui").discriminatorNames(NorthwindModels.ui());
        assertThat(applications).as("Northwind has more than one application").hasSizeGreaterThan(1);
        String one = applications.iterator().next();

        File all = temp.resolve("ui-all").toFile();
        GeneratorResult everything = run(config("ui-all", "ui", "ui-test", all, "ui/base").build(), context, null);
        assertThat(everything.getStatus()).as(String.valueOf(everything.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(files(all)).hasSize(applications.size());

        File only = temp.resolve("ui-one").toFile();
        GeneratorResult result = run(config("ui-one", "ui", "ui-test", only, "ui/base").applications(List.of(one)).build(),
                context, null);

        assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(files(only)).hasSize(1);
        assertThat(read(new File(only, files(only).get(0)))).contains("FQ=" + one);
    }

    @Test
    @DisplayName("TP-8 layered uris: [base, override] -> override text only for its file; reversed -> base text")
    void layeredUris() throws Exception {
        TransformationContext context = NorthwindModels.context();

        File overridden = temp.resolve("layered").toFile();
        GeneratorResult layered = run(config("layered", "psm", "psm-test", overridden, "psm/base", "psm/override").build(),
                context, null);
        assertThat(layered.getStatus()).as(String.valueOf(layered.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(read(new File(overridden, "model.txt"))).startsWith("OVERRIDE MODEL=");
        assertThat(read(new File(overridden, "vars.txt"))).as("every other file keeps the base text").startsWith("P=");
        assertThat(files(overridden)).anyMatch(f -> f.endsWith("/actor.txt"));

        File reversed = temp.resolve("reversed").toFile();
        GeneratorResult back = run(config("reversed", "psm", "psm-test", reversed, "psm/override", "psm/base").build(),
                context, null);
        assertThat(back.getStatus()).as(String.valueOf(back.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(read(new File(reversed, "model.txt"))).as("reversed order: the base template wins").startsWith("BASE MODEL=");
        assertThat(files(reversed)).isEqualTo(files(overridden));
    }

    @Test
    @DisplayName("the generator result carries name, SUCCESS and the files; a config built with defaults needs no environment")
    void resultShape() throws Exception {
        GeneratorWorkConfig config = config("shape", "psm", "psm-test", temp.resolve("shape").toFile(), "psm/base").build();

        GeneratorResult result = run(config, NorthwindModels.context(), null);

        assertThat(result.getGeneratorName()).isEqualTo("shape");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getError()).isNull();
    }
}
