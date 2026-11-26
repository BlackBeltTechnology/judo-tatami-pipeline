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
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.config;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.files;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The logic of the {@code generate} goal (design D7): model file discovery, filter by name, sequential run,
 * {@code failOnError}. See change: yaml-pipeline-generators (TP-28).
 */
@DisplayName("GeneratorRunner (generate goal logic)")
class GeneratorRunnerTest {

    @TempDir
    Path temp;

    private final GeneratorRunner runner = new GeneratorRunner(GeneratorEnvironment.builder().baseDirectory(new File(".")).build());

    /** A destination holding {@code northwind-esm.model}, {@code -psm.model} and {@code -ui.model}. */
    private File destination(String name) throws Exception {
        File dir = Files.createDirectories(temp.resolve(name)).toFile();
        DefaultWorkflowSave.saveModels(false, NorthwindModels.context(), dir, List.of("hsqldb"));
        assertThat(new File(dir, "northwind-psm.model")).isFile();
        assertThat(new File(dir, "northwind-ui.model")).isFile();
        assertThat(new File(dir, "northwind-esm.model")).isFile();
        return dir;
    }

    private GeneratorWorkConfig psm(String name, String type, String... fixtures) {
        return config(name, "psm", type, temp.resolve("out-" + name).toFile(), fixtures).build();
    }

    private GeneratorWorkConfig ui(String name) {
        return config(name, "ui", "ui-test", temp.resolve("out-" + name).toFile(), "ui/base").build();
    }

    @Test
    @DisplayName("loads the models of the destination and runs every enabled generator sequentially (disabled ones are not run)")
    void runsEnabledGenerators() throws Exception {
        File destination = destination("ok");
        GeneratorWorkConfig off = config("off", "psm", "psm-test", temp.resolve("out-off").toFile(), "psm/base").enabled(false).build();

        GeneratorRunner.Outcome outcome = runner.run(List.of(psm("sdk", "psm-test", "psm/base"), ui("react"), off),
                destination, null, null, true, null);

        assertThat(outcome.getResults()).extracting(GeneratorResult::getGeneratorName).containsExactly("sdk", "react");
        assertThat(outcome.getResults()).extracting(GeneratorResult::getStatus).containsOnly(GeneratorStatus.SUCCESS);
        assertThat(outcome.getWarnings()).isEmpty();
        assertThat(files(temp.resolve("out-sdk").toFile())).contains("model.txt");
        assertThat(files(temp.resolve("out-react").toFile())).isNotEmpty();
        assertThat(temp.resolve("out-off")).doesNotExist();
    }

    @Test
    @DisplayName("TP-28 unknown filter name: error naming the unknown name and the configured generators")
    void unknownFilter() throws Exception {
        File destination = destination("unknown-filter");

        assertThatThrownBy(() -> runner.run(List.of(psm("sdk", "psm-test", "psm/base")), destination, null, "sdk,nope", true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("nope").hasMessageContaining("pipeline.generator").hasMessageContaining("[sdk]");
        assertThat(temp.resolve("out-sdk")).as("nothing ran").doesNotExist();
    }

    @Test
    @DisplayName("TP-28 a needed -ui.model absent from the destination: error naming the file pattern and the directory")
    void missingUiModel() throws Exception {
        File destination = destination("no-ui");
        Files.delete(new File(destination, "northwind-ui.model").toPath());

        assertThatThrownBy(() -> runner.run(List.of(ui("react")), destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("-ui.model").hasMessageContaining(destination.getAbsolutePath());

        assertThatThrownBy(() -> runner.run(List.of(ui("react")), destination, "northwind", null, true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining(new File(destination, "northwind-ui.model").getAbsolutePath());
    }

    @Test
    @DisplayName("TP-28 two *-psm.model in the destination and no modelName: error listing both files; with modelName it runs")
    void twoPsmModels() throws Exception {
        File destination = destination("two-psm");
        Files.copy(new File(destination, "northwind-psm.model").toPath(), new File(destination, "other-psm.model").toPath(),
                StandardCopyOption.REPLACE_EXISTING);
        List<GeneratorWorkConfig> generators = List.of(psm("sdk", "psm-test", "psm/base"));

        assertThatThrownBy(() -> runner.run(generators, destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("northwind-psm.model").hasMessageContaining("other-psm.model")
                .hasMessageContaining("pipeline.modelName");

        GeneratorRunner.Outcome outcome = runner.run(generators, destination, "northwind", null, true, null);
        assertThat(outcome.getResults()).extracting(GeneratorResult::getStatus).containsExactly(GeneratorStatus.SUCCESS);
    }

    @Test
    @DisplayName("TP-28 several kinds needed, extra *-psm.model next to the matching one, no modelName: error (no silent pick)")
    void twoPsmModelsWithSeveralKinds() throws Exception {
        File destination = destination("two-psm-multi");
        Files.copy(new File(destination, "northwind-psm.model").toPath(), new File(destination, "other-psm.model").toPath(),
                StandardCopyOption.REPLACE_EXISTING);
        // ui is needed first, so the model name is detected from the single *-ui.model before psm is looked up
        List<GeneratorWorkConfig> generators = List.of(ui("react"), psm("sdk", "psm-test", "psm/base"));

        assertThatThrownBy(() -> runner.run(generators, destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("northwind-psm.model").hasMessageContaining("other-psm.model")
                .hasMessageContaining("pipeline.modelName");
        assertThat(temp.resolve("out-react")).doesNotExist();
    }

    @Test
    @DisplayName("TP-28 single files of two different models per kind, no modelName: error naming both models")
    void differentModelsPerKind() throws Exception {
        File destination = destination("mixed");
        Files.move(new File(destination, "northwind-psm.model").toPath(), new File(destination, "other-psm.model").toPath());
        List<GeneratorWorkConfig> generators = List.of(ui("react"), psm("sdk", "psm-test", "psm/base"));

        assertThatThrownBy(() -> runner.run(generators, destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("northwind").hasMessageContaining("other").hasMessageContaining("pipeline.modelName");
    }

    @Test
    @DisplayName("TP-28 pipeline.discriminator set: error pointing to actors / applications; nothing runs")
    void discriminatorIsRemoved() throws Exception {
        File destination = destination("discriminator");

        assertThatThrownBy(() -> runner.run(List.of(psm("sdk", "psm-test", "psm/base")), destination, null, null, true, "ns::Actor"))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("pipeline.discriminator").hasMessageContaining("actors").hasMessageContaining("applications");
        assertThat(temp.resolve("out-sdk")).doesNotExist();
    }

    @Test
    @DisplayName("TP-28 a failing generator: failOnError=true -> error naming it, after the others ran; failOnError=false -> warning only")
    void failOnError() throws Exception {
        File destination = destination("fail");
        List<GeneratorWorkConfig> generators = List.of(
                psm("broken", "psm-broken", "psm/base"), psm("sdk", "psm-test", "psm/base"));

        assertThatThrownBy(() -> runner.run(generators, destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class)
                .hasMessageContaining("1 generator(s) failed").hasMessageContaining("generator 'broken'")
                .hasMessageContaining("failOnError");
        assertThat(files(temp.resolve("out-sdk").toFile())).as("the generator after the failing one ran too").contains("model.txt");

        GeneratorRunner.Outcome outcome = runner.run(generators, destination, null, null, false, null);

        assertThat(outcome.getResults()).extracting(GeneratorResult::getStatus)
                .containsExactly(GeneratorStatus.FAILED, GeneratorStatus.SUCCESS);
        assertThat(outcome.getWarnings()).hasSize(1);
        assertThat(outcome.getWarnings().get(0)).contains("failOnError=false").contains("generator 'broken'");
    }

    @Test
    @DisplayName("a filter naming a disabled generator: that generator is SKIPPED with a warning, the others run")
    void disabledGeneratorInFilter() throws Exception {
        File destination = destination("disabled");
        GeneratorWorkConfig off = config("off", "psm", "psm-test", temp.resolve("out-off").toFile(), "psm/base").enabled(false).build();

        GeneratorRunner.Outcome outcome = runner.run(List.of(psm("sdk", "psm-test", "psm/base"), off), destination, null,
                "sdk, off", true, null);

        assertThat(outcome.getResults()).extracting(GeneratorResult::getGeneratorName, GeneratorResult::getStatus)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("sdk", GeneratorStatus.SUCCESS),
                        org.assertj.core.groups.Tuple.tuple("off", GeneratorStatus.SKIPPED));
        assertThat(outcome.getWarnings()).hasSize(1);
        assertThat(outcome.getWarnings().get(0)).contains("off").contains("disabled");
    }

    @Test
    @DisplayName("only disabled generators selected: error, nothing to run")
    void nothingToRun() throws Exception {
        File destination = destination("nothing");
        GeneratorWorkConfig off = config("off", "psm", "psm-test", temp.resolve("out-off").toFile(), "psm/base").enabled(false).build();

        assertThatThrownBy(() -> runner.run(List.of(off), destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class).hasMessageContaining("no enabled generator");
    }

    @Test
    @DisplayName("an unsupported engine is an error before any model is loaded")
    void unsupportedEngine() throws Exception {
        File destination = destination("engine");
        GeneratorWorkConfig jsl = GeneratorWorkConfig.builder().name("jsl").engine("jsl").type("t").uris(List.of("x"))
                .targetDirectory("t").build();

        assertThatThrownBy(() -> runner.run(List.of(jsl), destination, null, null, true, null))
                .isInstanceOf(GeneratorRunException.class).hasMessageContaining("jsl").hasMessageContaining("not supported");
    }
}
