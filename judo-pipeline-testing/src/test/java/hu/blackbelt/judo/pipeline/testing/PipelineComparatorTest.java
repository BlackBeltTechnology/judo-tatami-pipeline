package hu.blackbelt.judo.pipeline.testing;

/*-
 * #%L
 * Judo :: Pipeline :: Testing
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.pipeline.ComparisonMode;
import hu.blackbelt.judo.pipeline.PipelineConfig;
import hu.blackbelt.judo.pipeline.PipelineStage;
import hu.blackbelt.judo.pipeline.StageConfig;
import hu.blackbelt.judo.pipeline.testing.comparison.ComparisonResult;
import hu.blackbelt.judo.pipeline.testing.comparison.PipelineComparator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PipelineComparator Tests")
class PipelineComparatorTest {

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("Should construct with ComparisonMode only")
        void shouldConstructWithModeOnly() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            assertThat(comparator).isNotNull();
        }

        @Test
        @DisplayName("Should construct with ComparisonMode and memoryProfiling flag")
        void shouldConstructWithModeAndMemory() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRICT, true);
            assertThat(comparator).isNotNull();
        }

        @Test
        @DisplayName("Should construct with LENIENT mode")
        void shouldConstructWithLenientMode() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.LENIENT);
            assertThat(comparator).isNotNull();
        }
    }

    @Nested
    @DisplayName("compare() — no engine available")
    class CompareTests {

        @Test
        @DisplayName("Should return SKIPPED when ETL execution fails (no engine on classpath)")
        void shouldReturnSkippedWhenEtlFails() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            // Include a stage so execution attempts adapter lookup and fails (no adapter on classpath)
            PipelineConfig config = PipelineConfig.builder()
                .stages(List.of(StageConfig.builder().stage(PipelineStage.ESM2PSM).enabled(true).build()))
                .build();

            ComparisonResult result = comparator.compare("test-model", config);

            assertThat(result).isNotNull();
            assertThat(result.getModelName()).isEqualTo("test-model");
            // Without actual ETL or Zeta engines, the comparison is expected to skip
            assertThat(result.isSkipped()).isTrue();
        }

        @Test
        @DisplayName("Should capture model name in result")
        void shouldCaptureModelName() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            ComparisonResult result = comparator.compare("my-specific-model", config);

            assertThat(result.getModelName()).isEqualTo("my-specific-model");
        }

        @Test
        @DisplayName("Should capture comparison mode in result")
        void shouldCaptureMode() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.LENIENT);
            PipelineConfig config = PipelineConfig.builder().build();

            ComparisonResult result = comparator.compare("model", config);

            assertThat(result.getMode()).isEqualTo(ComparisonMode.LENIENT);
        }

        @Test
        @DisplayName("Should have non-null skip reason when skipped")
        void shouldHaveSkipReasonWhenSkipped() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            ComparisonResult result = comparator.compare("model", config);

            if (result.isSkipped()) {
                assertThat(result.getSkipReason()).isNotBlank();
            }
        }
    }

    @Nested
    @DisplayName("compareAll()")
    class CompareAllTests {

        @Test
        @DisplayName("Should return empty list for empty model map")
        void shouldReturnEmptyForEmptyMap() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);

            List<ComparisonResult> results = comparator.compareAll(Map.of());

            assertThat(results).isNotNull();
            assertThat(results).isEmpty();
        }

        @Test
        @DisplayName("Should return one result per model")
        void shouldReturnOneResultPerModel() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            List<ComparisonResult> results = comparator.compareAll(Map.of(
                "model-a", config,
                "model-b", config
            ));

            assertThat(results).hasSize(2);
        }

        @Test
        @DisplayName("Should return unmodifiable list")
        void shouldReturnUnmodifiableList() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);

            List<ComparisonResult> results = comparator.compareAll(Map.of());

            assertThatThrownBy(() -> results.add(null))
                .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("compareEsm2Psm()")
    class CompareEsm2PsmTests {

        @Test
        @DisplayName("Should return result with stage suffix in model name")
        void shouldAppendStageSuffix() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            ComparisonResult result = comparator.compareEsm2Psm("my-model", config);

            assertThat(result.getModelName()).contains("my-model");
            assertThat(result.getModelName()).contains("esm2psm");
        }

        @Test
        @DisplayName("Should return non-null result")
        void shouldReturnNonNull() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            ComparisonResult result = comparator.compareEsm2Psm("model", config);

            assertThat(result).isNotNull();
        }
    }

    @Nested
    @DisplayName("comparePsm2Asm()")
    class ComparePsm2AsmTests {

        @Test
        @DisplayName("Should return result with stage suffix in model name")
        void shouldAppendStageSuffix() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            ComparisonResult result = comparator.comparePsm2Asm("my-model", config);

            assertThat(result.getModelName()).contains("my-model");
            assertThat(result.getModelName()).contains("psm2asm");
        }
    }

    @Nested
    @DisplayName("compareStages()")
    class CompareStagesTests {

        @Test
        @DisplayName("Should return one result per stage")
        void shouldReturnOneResultPerStage() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            List<ComparisonResult> results = comparator.compareStages("model", config,
                List.of("esm2psm", "psm2asm"));

            assertThat(results).hasSize(2);
        }

        @Test
        @DisplayName("Should return empty list for empty stage list")
        void shouldReturnEmptyForNoStages() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            List<ComparisonResult> results = comparator.compareStages("model", config, List.of());

            assertThat(results).isEmpty();
        }

        @Test
        @DisplayName("Should include stage name in result model names")
        void shouldIncludeStageNamesInResults() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            List<ComparisonResult> results = comparator.compareStages("order-model", config,
                List.of("esm2psm", "psm2asm", "asm2rdbms"));

            assertThat(results).hasSize(3);
            assertThat(results.get(0).getModelName()).contains("esm2psm");
            assertThat(results.get(1).getModelName()).contains("psm2asm");
            assertThat(results.get(2).getModelName()).contains("asm2rdbms");
        }

        @Test
        @DisplayName("Should return unmodifiable list")
        void shouldReturnUnmodifiableList() {
            PipelineComparator comparator = new PipelineComparator(ComparisonMode.STRUCTURAL);
            PipelineConfig config = PipelineConfig.builder().build();

            List<ComparisonResult> results = comparator.compareStages("model", config, List.of());

            assertThatThrownBy(() -> results.add(null))
                .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("printSummaryTable() — static method")
    class PrintSummaryTableTests {

        @Test
        @DisplayName("Should not throw for empty list")
        void shouldNotThrowForEmptyList() {
            assertThatCode(() -> PipelineComparator.printSummaryTable(List.of()))
                .doesNotThrowAnyException();
        }
    }
}
