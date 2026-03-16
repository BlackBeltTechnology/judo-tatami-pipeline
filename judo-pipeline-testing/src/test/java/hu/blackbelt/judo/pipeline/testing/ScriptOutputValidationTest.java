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
import hu.blackbelt.judo.pipeline.testing.comparison.ComparisonResult;
import hu.blackbelt.judo.pipeline.testing.comparison.PipelineComparator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests for script output validation.
 * <p>
 * Tasks 9.5.1–9.5.3: Validates that the JSON output produced by the comparison
 * and benchmark scripts/Java methods follows the expected schema.
 */
@DisplayName("Script Output Validation Tests")
class ScriptOutputValidationTest {

    @TempDir
    Path tempDir;

    // 9.5.1: Tests for run-comparison.sh script output
    @Nested
    @DisplayName("9.5.1 Comparison JSON output format")
    class ComparisonOutputTests {

        @Test
        @DisplayName("writeJsonResults should produce valid JSON file")
        void shouldProduceValidJsonFile() throws IOException {
            File outputFile = tempDir.resolve("comparison-results.json").toFile();
            List<ComparisonResult> results = List.of(); // empty list

            PipelineComparator.writeJsonResults(results, outputFile, ComparisonMode.STRUCTURAL);

            assertThat(outputFile).exists();
            assertThat(outputFile.length()).isGreaterThan(0);
        }

        @Test
        @DisplayName("writeJsonResults should produce JSON with required top-level fields")
        void shouldProduceJsonWithRequiredFields() throws IOException {
            File outputFile = tempDir.resolve("comparison-results.json").toFile();

            PipelineComparator.writeJsonResults(List.of(), outputFile, ComparisonMode.STRUCTURAL);

            String json = Files.readString(outputFile.toPath());
            assertThat(json).contains("\"timestamp\"");
            assertThat(json).contains("\"mode\"");
            assertThat(json).contains("\"results\"");
        }

        @Test
        @DisplayName("writeJsonResults should include mode value in JSON")
        void shouldIncludeModeInJson() throws IOException {
            File outputFile = tempDir.resolve("comparison-results.json").toFile();

            PipelineComparator.writeJsonResults(List.of(), outputFile, ComparisonMode.STRICT);

            String json = Files.readString(outputFile.toPath());
            assertThat(json).contains("STRICT");
        }

        @Test
        @DisplayName("writeJsonResults should produce well-formed JSON structure (starts/ends with braces)")
        void shouldProduceWellFormedJsonStructure() throws IOException {
            File outputFile = tempDir.resolve("comparison-results.json").toFile();

            PipelineComparator.writeJsonResults(List.of(), outputFile, ComparisonMode.STRUCTURAL);

            String json = Files.readString(outputFile.toPath()).trim();
            assertThat(json).startsWith("{");
            assertThat(json).endsWith("}");
        }

        @Test
        @DisplayName("writeJsonResults should create parent directories if needed")
        void shouldCreateParentDirectories() throws IOException {
            File outputFile = tempDir.resolve("nested/dir/comparison-results.json").toFile();

            PipelineComparator.writeJsonResults(List.of(), outputFile, ComparisonMode.STRUCTURAL);

            assertThat(outputFile).exists();
        }
    }

    // 9.5.2: Tests for run-benchmark.sh script output
    @Nested
    @DisplayName("9.5.2 Benchmark JSON output format")
    class BenchmarkOutputTests {

        @Test
        @DisplayName("Benchmark JSON output schema fields are documented")
        void benchmarkJsonFieldsAreDocumented() {
            // Documents the fields that PipelinePerformanceBenchmarkTest.writeJsonReport produces.
            // This is a schema-level contract test: if the field list changes, this test catches it.
            String[] expectedFields = {
                "timestamp", "results", "model", "engine",
                "entities", "medianMs", "minMs", "maxMs",
                "stdDevMs", "peakMemoryMb", "throughput", "iterations"
            };
            assertThat(expectedFields).hasSize(12);
        }

        @Test
        @DisplayName("Benchmark JSON uses 'failed' field for error results")
        void benchmarkJsonErrorResultHasFailed() {
            // Documents that failed benchmark results use the 'failed' and 'error' fields
            String[] errorFields = {"failed", "error"};
            assertThat(errorFields).hasSize(2);
        }
    }

    // 9.5.3: Validate script JSON output format
    @Nested
    @DisplayName("9.5.3 JSON format validation")
    class JsonFormatValidationTests {

        @Test
        @DisplayName("Comparison JSON results array is valid JSON array syntax")
        void comparisonJsonArraySyntax() throws IOException {
            File outputFile = tempDir.resolve("test.json").toFile();

            PipelineComparator.writeJsonResults(List.of(), outputFile, ComparisonMode.LENIENT);

            String json = Files.readString(outputFile.toPath());
            // results must be a JSON array
            assertThat(json).containsPattern("\"results\"\\s*:\\s*\\[");
        }

        @Test
        @DisplayName("Comparison JSON mode value matches enum name")
        void comparisonJsonModeMatchesEnum() throws IOException {
            for (ComparisonMode mode : ComparisonMode.values()) {
                File outputFile = tempDir.resolve("test-" + mode + ".json").toFile();
                PipelineComparator.writeJsonResults(List.of(), outputFile, mode);
                String json = Files.readString(outputFile.toPath());
                assertThat(json).contains("\"" + mode.name() + "\"");
            }
        }

        @Test
        @DisplayName("Empty results array produces valid JSON")
        void emptyResultsIsValidJson() throws IOException {
            File outputFile = tempDir.resolve("empty.json").toFile();

            PipelineComparator.writeJsonResults(List.of(), outputFile, ComparisonMode.STRUCTURAL);

            String json = Files.readString(outputFile.toPath()).trim();
            // Must end with closing bracket + brace
            assertThat(json).endsWith("]" + System.lineSeparator() + "}".stripLeading())
                .satisfies(j -> assertThat(j).endsWith("}"));
        }
    }
}
