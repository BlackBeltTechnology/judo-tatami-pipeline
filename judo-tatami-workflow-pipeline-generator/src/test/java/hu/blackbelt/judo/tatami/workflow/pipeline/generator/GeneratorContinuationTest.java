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
import hu.blackbelt.judo.pipeline.ErrorCategory;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineError;
import hu.blackbelt.judo.pipeline.PipelineResult;
import hu.blackbelt.judo.pipeline.PipelineStatus;
import hu.blackbelt.judo.pipeline.YamlConfigLoader;
import hu.blackbelt.judo.pipeline.core.PipelineFacade;
import hu.blackbelt.judo.pipeline.core.WorkflowFactory;
import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.config;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.files;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Generators inside the real workflow with the real {@link DefaultGeneratorWorkFactory}: a failing generator does not
 * stop the transformations and the models are still saved (design D1b), and a failing transformation leaves the
 * generators of later phases without a result (the facade reports those as SKIPPED).
 * <p>
 * The same scenarios run through {@link PipelineFacade} assert the facade side: {@code PipelineResult} FAILED,
 * {@code generatorResults} built from the collector, SKIPPED entries for configured but unreached and disabled
 * generators, and every transformation model still in the context for the caller's save.
 * See change: yaml-pipeline-generators (TP-21, TP-22).
 */
@DisplayName("Generators in the pipeline workflow: failures and skips")
class GeneratorContinuationTest {

    @TempDir
    Path temp;

    private PipelineParameters.PipelineParametersBuilder parameters(boolean esm2ui) {
        return PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .modelVersion("1.0.0")
                .validateModels(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true)
                .ignoreEsm2Ui(!esm2ui)
                .runInParallel(true);
    }

    @Test
    @DisplayName("TP-21 a ui generator without a UI model and a broken-template generator: every transformation runs and is saved; two FAILED results")
    void failingGeneratorsDoNotStopTheTransformations() throws Exception {
        GeneratorWorkConfig noUiModel = config("ui-nomodel", "ui", "ui-test", temp.resolve("ui").toFile(), "ui/base").build();
        GeneratorWorkConfig broken = config("broken", "psm", "psm-broken", temp.resolve("broken").toFile(), "psm/base").build();
        TransformationContext context = new TransformationContext(null);
        context.put(GeneratorEnvironment.builder().baseDirectory(temp.toFile()).build());
        ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(
                parameters(false).generator(noUiModel).generator(broken).build(), NorthwindModels.esm(), context);
        workflow.withGeneratorWorkFactory(new DefaultGeneratorWorkFactory());

        WorkReport report = workflow.startPipeline();

        assertThat(report.getStatus()).as("the flow sees COMPLETED generators: the transformations are not stopped")
                .isEqualTo(WorkStatus.COMPLETED);
        GeneratorResults results = context.getByClass(GeneratorResults.class).orElseThrow();
        List<GeneratorResult> all = results.getAll();
        assertThat(all).extracting(GeneratorResult::getGeneratorName).containsExactlyInAnyOrder("ui-nomodel", "broken");
        assertThat(all).extracting(GeneratorResult::getStatus).containsOnly(GeneratorStatus.FAILED);
        assertThat(results.get("ui-nomodel").orElseThrow().getError()).contains("ui model not available");
        assertThat(results.get("broken").orElseThrow().getError()).contains("broken.hbs");

        // ASM, RDBMS and Liquibase were produced after the failing generators' phases and are saved
        File saved = temp.resolve("saved").toFile();
        assertThat(saved.mkdirs()).isTrue();
        DefaultWorkflowSave.saveModels(false, context, saved, List.of("hsqldb"));
        assertThat(files(saved)).anyMatch(f -> f.endsWith("-asm.model"))
                .anyMatch(f -> f.contains("rdbms_hsqldb.model") && !f.contains("asm2rdbms"))
                .anyMatch(f -> f.toLowerCase().contains("liquibase"));
    }

    @Test
    @DisplayName("TP-22 validatePsm fails: the phase-2 generator has a result, the phase-4 and the disabled generator have none")
    void generatorsOfUnreachedPhasesHaveNoResult() throws Exception {
        GeneratorWorkConfig phase2 = config("esm-gen", "esm", "esm-test", temp.resolve("esm").toFile(), "esm/base").build();
        GeneratorWorkConfig phase4 = config("psm-gen", "psm", "psm-test", temp.resolve("psm").toFile(), "psm/base").build();
        GeneratorWorkConfig off = config("off", "psm", "psm-test", temp.resolve("off").toFile(), "psm/base").enabled(false).build();
        TransformationContext context = new TransformationContext(null);
        context.put(GeneratorEnvironment.builder().baseDirectory(temp.toFile()).build());
        ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(
                parameters(true).generator(phase2).generator(phase4).generator(off).build(), NorthwindModels.esm(), context) {
            @Override
            protected Work createPsmValidationWork() {
                return new Work() {
                    @Override
                    public String getName() {
                        return "failing validatePsm";
                    }

                    @Override
                    public WorkReport call() {
                        return new DefaultWorkReport(WorkStatus.FAILED, new IllegalStateException("injected PSM validation failure"));
                    }
                };
            }
        };
        workflow.withGeneratorWorkFactory(new DefaultGeneratorWorkFactory());

        assertThatThrownBy(workflow::startPipeline).as("failed by the validation, not by a generator")
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("Pipeline failed");
        GeneratorResults results = context.getByClass(GeneratorResults.class).orElseThrow();
        assertThat(results.get("esm-gen")).as("phase 2 ran before the failing validation").isPresent();
        assertThat(results.get("esm-gen").orElseThrow().getStatus()).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(files(temp.resolve("esm").toFile())).isNotEmpty();
        assertThat(results.get("psm-gen")).as("phase 4 was never reached").isEmpty();
        assertThat(results.get("off")).as("a disabled generator is never created").isEmpty();
        assertThat(files(temp.resolve("psm").toFile())).isEmpty();
        assertThat(Arrays.asList(temp.toFile().list())).doesNotContain("off");
    }

    // -------------------------------------------------------------------------
    // Facade level
    // -------------------------------------------------------------------------

    private static String generatorYaml(String name, String engine, String type, String fixture, File target, boolean enabled) {
        return "  - name: " + name + "\n    engine: " + engine + "\n    type: " + type + "\n    enabled: " + enabled
                + "\n    uris:\n      - \"" + GeneratorTestSupport.fixture(fixture) + "\"\n    targetDirectory: \""
                + target.getPath() + "\"\n";
    }

    private static PipelineConfig yamlConfig(boolean esm2ui, String generators) {
        String yaml = "engine: ZETA\nparallel: true\nstages:\n"
                + "  esm2psm:\n    enabled: true\n"
                + "  psm2asm:\n    enabled: true\n"
                + "  asm2rdbms:\n    enabled: true\n    dialects:\n      - name: hsqldb\n        enabled: true\n"
                + "  rdbms2liquibase:\n    enabled: true\n"
                + (esm2ui ? "  esm2ui:\n    enabled: true\n" : "")
                + "validation:\n  enabled: true\n"
                + "generators:\n" + generators;
        return YamlConfigLoader.load(new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8)),
                Map.of("project.build.directory", "target"));
    }

    /** The real Zeta workflow with the real generator factory; {@code validatePsm} fails when asked to. */
    private WorkflowFactory workflowFactory(boolean failValidatePsm) throws Exception {
        EsmModel esm = NorthwindModels.esm();
        return (params, context) -> {
            context.put(GeneratorEnvironment.builder().baseDirectory(temp.toFile()).build());
            ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(params, esm, context) {
                @Override
                protected Work createPsmValidationWork() {
                    if (!failValidatePsm) {
                        return super.createPsmValidationWork();
                    }
                    return new Work() {
                        @Override
                        public String getName() {
                            return "failing validatePsm";
                        }

                        @Override
                        public WorkReport call() {
                            return new DefaultWorkReport(WorkStatus.FAILED, new IllegalStateException("injected PSM validation failure"));
                        }
                    };
                }
            };
            workflow.withGeneratorWorkFactory(new DefaultGeneratorWorkFactory());
            return workflow::startPipeline;
        };
    }

    @Test
    @DisplayName("TP-21 facade: two failing generators make the result FAILED, both are FAILED results, every transformation model is saved")
    void facadeReportsFailedGeneratorsAndSavesAllModels() throws Exception {
        PipelineConfig config = yamlConfig(false,
                generatorYaml("ui-nomodel", "ui", "ui-test", "ui/base", temp.resolve("ui").toFile(), true)
                        + generatorYaml("broken", "psm", "psm-broken", "psm/base", temp.resolve("broken").toFile(), true));
        PipelineFacade facade = PipelineFacade.withEsm(config, workflowFactory(false));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as("every transformation succeeded, the failed generators fail the result")
                .isEqualTo(PipelineStatus.FAILED);
        assertThat(result.getGeneratorResults()).extracting(GeneratorResult::getGeneratorName)
                .containsExactly("ui-nomodel", "broken");
        assertThat(result.getGeneratorResults()).extracting(GeneratorResult::getStatus).containsOnly(GeneratorStatus.FAILED);
        assertThat(result.getGeneratorResults().get(0).getError()).contains("ui model not available");
        assertThat(result.getGeneratorResults().get(1).getError()).contains("broken.hbs");
        assertThat(result.getErrors()).extracting(PipelineError::getCategory).containsOnly(ErrorCategory.GENERATOR);
        assertThat(result.getErrors()).extracting(PipelineError::getLocation).containsExactly("ui-nomodel", "broken");

        File saved = temp.resolve("saved").toFile();
        assertThat(saved.mkdirs()).isTrue();
        DefaultWorkflowSave.saveModels(false, facade.getTransformationContext(), saved, List.of("hsqldb"));
        assertThat(files(saved)).anyMatch(f -> f.endsWith("-asm.model"))
                .anyMatch(f -> f.contains("rdbms_hsqldb.model") && !f.contains("asm2rdbms"))
                .anyMatch(f -> f.toLowerCase().contains("liquibase"));
    }

    @Test
    @DisplayName("TP-22 facade: validatePsm fails; phase 2 has its result, the phase-4 and the disabled generator are SKIPPED, FAILED comes from the validation")
    void facadeReportsSkippedGenerators() throws Exception {
        PipelineConfig config = yamlConfig(true,
                generatorYaml("esm-gen", "esm", "esm-test", "esm/base", temp.resolve("esm").toFile(), true)
                        + generatorYaml("psm-gen", "psm", "psm-test", "psm/base", temp.resolve("psm").toFile(), true)
                        + generatorYaml("disabled-gen", "psm", "psm-test", "psm/base", temp.resolve("disabled").toFile(), false));
        PipelineFacade facade = PipelineFacade.withEsm(config, workflowFactory(true));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).isEqualTo(PipelineStatus.FAILED);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0).getCategory()).isEqualTo(ErrorCategory.TRANSFORMATION);
        assertThat(result.getErrors().get(0).getMessage()).contains("Pipeline failed");
        assertThat(result.getGeneratorResults()).extracting(GeneratorResult::getGeneratorName)
                .containsExactly("esm-gen", "psm-gen", "disabled-gen");
        assertThat(result.getGeneratorResults()).extracting(GeneratorResult::getStatus)
                .containsExactly(GeneratorStatus.SUCCESS, GeneratorStatus.SKIPPED, GeneratorStatus.SKIPPED);
        assertThat(files(temp.resolve("esm").toFile())).isNotEmpty();
        assertThat(files(temp.resolve("psm").toFile())).isEmpty();
        assertThat(Arrays.asList(temp.toFile().list())).doesNotContain("disabled");
    }

    @Test
    @DisplayName("without generators the facade result has no generator results and stays SUCCESS")
    void facadeWithoutGenerators() throws Exception {
        PipelineFacade facade = PipelineFacade.withEsm(yamlConfig(false, "  []\n"), workflowFactory(false));

        PipelineResult result = facade.execute();

        assertThat(result.getStatus()).as(result.getErrors().toString()).isEqualTo(PipelineStatus.SUCCESS);
        assertThat(result.getGeneratorResults()).isEmpty();
    }
}
