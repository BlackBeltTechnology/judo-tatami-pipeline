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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The lines the {@code validate} and {@code execute} goals print about generators.
 * See change: yaml-pipeline-generators.
 */
@DisplayName("Generator report lines")
class GeneratorReportTest {

    @Test
    @DisplayName("validate line: engine, type, URI count, effective after and phase")
    void describeShowsEngineTypeUrisAfterAndPhase() {
        GeneratorWorkConfig explicit = GeneratorWorkConfig.builder().name("sdk").engine("psm").type("sdk-core")
                .uris(List.of("mvn:g:a:1", "src/override")).after("asm2rdbms").build();
        GeneratorWorkConfig defaults = GeneratorWorkConfig.builder().name("ui").engine("ui").type("react")
                .uris(List.of("mvn:g:ui:1")).build();

        assertThat(GeneratorReport.describe(explicit))
                .isEqualTo("sdk: engine=psm, type=sdk-core, uris=2, after=asm2rdbms, phase=7");
        assertThat(GeneratorReport.describe(defaults))
                .startsWith("ui: engine=ui, type=react, uris=1, after=").contains(", phase=");
        assertThat(GeneratorReport.describe(defaults)).doesNotContain("after=null").doesNotContain("disabled");
    }

    @Test
    @DisplayName("a disabled generator and an invalid after are still described")
    void describeToleratesDisabledAndInvalid() {
        GeneratorWorkConfig off = GeneratorWorkConfig.builder().name("off").engine("psm").type("t")
                .uris(List.of("a")).enabled(false).build();
        GeneratorWorkConfig bad = GeneratorWorkConfig.builder().name("bad").engine("psm").type("t")
                .uris(List.of("a")).after("nonsense").build();

        assertThat(GeneratorReport.describe(off)).endsWith(", disabled");
        assertThat(GeneratorReport.describe(bad)).contains("after=nonsense").contains("phase=?");
    }

    @Test
    @DisplayName("result lines and the failed names")
    void resultLines() {
        GeneratorResult ok = GeneratorResult.builder().generatorName("a").status(GeneratorStatus.SUCCESS).build();
        GeneratorResult failed = GeneratorResult.builder().generatorName("b").status(GeneratorStatus.FAILED)
                .error("template x.hbs: boom").build();
        GeneratorResult skipped = GeneratorResult.builder().generatorName("c").status(GeneratorStatus.SKIPPED).build();

        assertThat(GeneratorReport.line(ok)).isEqualTo("[OK] a");
        assertThat(GeneratorReport.line(failed)).isEqualTo("[FAILED] b - template x.hbs: boom");
        assertThat(GeneratorReport.line(skipped)).isEqualTo("[SKIPPED] c");
        assertThat(GeneratorReport.failedNames(List.of(ok, failed, skipped))).containsExactly("b");
    }
}
