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
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.judo.tatami.workflow.pipeline.PipelineParameters;
import hu.blackbelt.judo.tatami.workflow.pipeline.ZetaPipelineWorkflow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.config;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.files;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.read;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.resolver;
import static hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorTestSupport.run;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Template helpers and the context accessor come from the generator's own class loader (design D4): a helper jar in
 * {@code classpath:} is scanned, the thread context class loader is restored, and two generators of one phase with
 * different {@code @ContextAccessor} jars do not see each other. See change: yaml-pipeline-generators (TP-14, TP-15).
 */
@DisplayName("GeneratorWork: helpers, context accessor and class loader isolation")
class GeneratorHelpersTest {

    @TempDir
    Path temp;

    private GeneratorEnvironment environment() {
        return GeneratorEnvironment.builder()
                .baseDirectory(temp.toFile())
                .artifactResolver(resolver(Map.of(
                        "fixture:a:1", HelperJars.jar("a"),
                        "fixture:b:1", HelperJars.jar("b"))))
                .build();
    }

    private static GeneratorWorkConfig.Builder helperGenerator(String name, File target, String variant) {
        return config(name, "psm", "psm-helper", target, "psm/base").classpath(List.of("mvn:fixture:" + variant + ":1"));
    }

    @Test
    @DisplayName("the helper classes are not on the test class path; they are only reachable through the generator's loader")
    void helperClassesAreNotOnTheTestClassPath() {
        assertThatThrownBy(() -> Class.forName("fixture.a.HelperA")).isInstanceOf(ClassNotFoundException.class);
        assertThat(HelperJars.jar("a")).isFile();
        assertThat(HelperJars.jar("b")).isFile();
    }

    @Test
    @DisplayName("TP-14 helper jar in classpath: the output shows the @TemplateHelper and the @ContextAccessor value; TCCL unchanged")
    void helperAndContextAccessor() throws Exception {
        File target = temp.resolve("helper").toFile();
        ClassLoader before = new URLClassLoader(new URL[0], getClass().getClassLoader());
        Thread.currentThread().setContextClassLoader(before);
        try {
            GeneratorResult result = run(helperGenerator("helper", target, "a").build(), NorthwindModels.context(), environment());

            assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
            assertThat(files(target)).containsExactly("helper-A.txt");
            assertThat(read(new File(target, "helper-A.txt"))).startsWith("HELPER=helper-A:");
            assertThat(Thread.currentThread().getContextClassLoader()).as("TCCL restored after the run").isSameAs(before);
        } finally {
            Thread.currentThread().setContextClassLoader(getClass().getClassLoader());
        }
    }

    @Test
    @DisplayName("TP-14 the TCCL is restored after a failing run too")
    void tcclRestoredAfterFailure() throws Exception {
        ClassLoader before = new URLClassLoader(new URL[0], getClass().getClassLoader());
        Thread.currentThread().setContextClassLoader(before);
        try {
            GeneratorResult result = run(helperGenerator("failing", temp.resolve("f").toFile(), "a")
                    .contextAccessor("does.not.Exist").build(), NorthwindModels.context(), environment());

            assertThat(result.getStatus()).isEqualTo(GeneratorStatus.FAILED);
            assertThat(result.getError()).contains("does.not.Exist");
            assertThat(Thread.currentThread().getContextClassLoader()).isSameAs(before);
        } finally {
            Thread.currentThread().setContextClassLoader(getClass().getClassLoader());
        }
    }

    @Test
    @DisplayName("an explicit contextAccessor wins over the scan")
    void explicitContextAccessor() throws Exception {
        File target = temp.resolve("explicit").toFile();

        GeneratorResult result = run(helperGenerator("explicit", target, "b").contextAccessor("fixture.b.AccessorB").build(),
                NorthwindModels.context(), environment());

        assertThat(result.getStatus()).as(String.valueOf(result.getError())).isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(read(new File(target, "helper-B.txt"))).startsWith("HELPER=helper-B:");
    }

    @Test
    @DisplayName("TP-15 two generators in one parallel phase with different @ContextAccessor jars: both SUCCESS, each sees only its own")
    void classLoaderIsolationInOnePhase() throws Exception {
        File targetA = temp.resolve("iso-a").toFile();
        File targetB = temp.resolve("iso-b").toFile();
        PipelineParameters.PipelineParametersBuilder builder = PipelineParameters.pipelineParameters()
                .dialect("hsqldb")
                .modelVersion("1.0.0")
                .ignorePsm2Asm(true)
                .ignorePsm2Measure(true)
                .ignoreAsm2Rdbms(true)
                .ignoreAsm2Keycloak(true)
                .ignoreRdbms2Liquibase(true)
                .ignoreAsm2Expression(true)
                .ignoreAsm2Query(true)
                .ignoreAsm2Script(true)
                .ignoreScript2Operation(true)
                .runInParallel(true)
                .generator(helperGenerator("iso-a", targetA, "a").build())
                .generator(helperGenerator("iso-b", targetB, "b").build());
        TransformationContext context = new TransformationContext(null);
        context.put(environment());
        ZetaPipelineWorkflow workflow = new ZetaPipelineWorkflow(builder.build(), NorthwindModels.esm(), context);
        workflow.withGeneratorWorkFactory(new DefaultGeneratorWorkFactory());

        assertThat(workflow.startPipeline().getStatus()).isEqualTo(WorkStatus.COMPLETED);

        GeneratorResults results = context.getByClass(GeneratorResults.class).orElseThrow();
        assertThat(results.get("iso-a").orElseThrow().getStatus()).as(results.get("iso-a").orElseThrow().getError())
                .isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(results.get("iso-b").orElseThrow().getStatus()).as(results.get("iso-b").orElseThrow().getError())
                .isEqualTo(GeneratorStatus.SUCCESS);
        assertThat(files(targetA)).containsExactly("helper-A.txt");
        assertThat(files(targetB)).containsExactly("helper-B.txt");
        assertThat(read(new File(targetA, "helper-A.txt"))).contains("helper-A:");
        assertThat(read(new File(targetB, "helper-B.txt"))).contains("helper-B:");
    }
}
