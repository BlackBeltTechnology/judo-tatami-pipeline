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
import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test support for the {@link GeneratorWork} tests: fixture locations, config builders, a run helper and file readers.
 * See change: yaml-pipeline-generators.
 */
final class GeneratorTestSupport {

    private GeneratorTestSupport() {
    }

    /** Absolute path of a template fixture directory under {@code src/test/resources/generator-templates}. */
    static String fixture(String relative) {
        File dir = new File("target/test-classes/generator-templates/" + relative).getAbsoluteFile();
        assertThat(dir).as("fixture " + relative).isDirectory();
        return dir.getPath();
    }

    /** A config for a fixture descriptor: {@code engine}, descriptor {@code type}, fixture dirs as {@code uris}. */
    static GeneratorWorkConfig.Builder config(String name, String engine, String type, File target, String... fixtures) {
        return GeneratorWorkConfig.builder()
                .name(name)
                .engine(engine)
                .type(type)
                .uris(Arrays.stream(fixtures).map(GeneratorTestSupport::fixture).collect(Collectors.toList()))
                .targetDirectory(target.getPath());
    }

    /** Runs the generator Work; the flow always sees COMPLETED; returns the recorded result. */
    static GeneratorResult run(GeneratorWorkConfig config, TransformationContext context, GeneratorEnvironment environment) {
        if (environment != null) {
            context.put(environment);
        }
        WorkReport report = new GeneratorWork(config, context, null).call();
        assertThat(report.getStatus()).as("the Work reports COMPLETED whatever the generator did")
                .isEqualTo(WorkStatus.COMPLETED);
        return context.getByClass(GeneratorResults.class).orElseThrow().get(config.getName()).orElseThrow();
    }

    static String read(File file) {
        try {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** All regular files under a directory, relative and '/'-separated, sorted; checksum files excluded. */
    static List<String> files(File dir) {
        if (!dir.isDirectory()) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(dir.toPath())) {
            return walk.filter(Files::isRegularFile)
                    .map(p -> dir.toPath().relativize(p).toString().replace(File.separatorChar, '/'))
                    .filter(p -> !p.contains(".generated-files"))
                    .sorted().collect(Collectors.toList());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** An artifact resolver over a fixed coordinate to file map. */
    static Function<String, File> resolver(Map<String, File> artifacts) {
        return coordinate -> artifacts.get(coordinate);
    }
}
