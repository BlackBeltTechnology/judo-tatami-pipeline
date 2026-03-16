package hu.blackbelt.judo.pipeline.performance.report;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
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

import hu.blackbelt.judo.pipeline.TransformationEngine;
import hu.blackbelt.judo.pipeline.performance.benchmark.BenchmarkResult;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Generates HTML benchmark reports with bar charts and a detailed results table.
 * <p>
 * The report includes:
 * <ul>
 *   <li>Summary section with overall statistics</li>
 *   <li>Bar chart: ETL vs Zeta execution time by model size</li>
 *   <li>Line chart: Speedup trend across model sizes</li>
 *   <li>Detailed table: all metrics per model/engine combination</li>
 * </ul>
 * <p>
 * Charts are rendered inline using Chart.js (CDN) so no external tools are required.
 */
public class HtmlReportGenerator {

    /**
     * Generates an HTML report from the given benchmark results.
     *
     * @param results    the benchmark results to report
     * @param outputFile the output HTML file
     * @throws IOException if the file cannot be written
     */
    public void generate(List<BenchmarkResult> results, File outputFile) throws IOException {
        outputFile.getParentFile().mkdirs();
        Files.writeString(outputFile.toPath(), buildHtml(results));
    }

    private String buildHtml(List<BenchmarkResult> results) {
        List<BenchmarkResult> etlResults = results.stream()
            .filter(r -> r.getEngine() == TransformationEngine.ETL && !r.isFailed())
            .collect(Collectors.toList());
        List<BenchmarkResult> zetaResults = results.stream()
            .filter(r -> r.getEngine() == TransformationEngine.ZETA && !r.isFailed())
            .collect(Collectors.toList());

        // Compute summary statistics
        DoubleSummaryStatistics etlStats = etlResults.stream()
            .mapToDouble(r -> (double) r.getMedianMs())
            .summaryStatistics();
        DoubleSummaryStatistics zetaStats = zetaResults.stream()
            .mapToDouble(r -> (double) r.getMedianMs())
            .summaryStatistics();

        double avgSpeedup = computeAvgSpeedup(etlResults, zetaResults);

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n");
        sb.append("<meta charset=\"UTF-8\">\n");
        sb.append("<title>JUDO Pipeline Performance Report</title>\n");
        sb.append("<script src=\"https://cdn.jsdelivr.net/npm/chart.js@4\"></script>\n");
        sb.append("<style>\n");
        sb.append("  body { font-family: Arial, sans-serif; margin: 20px; }\n");
        sb.append("  h1, h2 { color: #2c3e50; }\n");
        sb.append("  .summary { background: #ecf0f1; padding: 15px; border-radius: 5px; margin-bottom: 20px; }\n");
        sb.append("  .chart-container { width: 80%; max-width: 900px; margin: 20px auto; }\n");
        sb.append("  table { border-collapse: collapse; width: 100%; margin-top: 20px; }\n");
        sb.append("  th { background: #2c3e50; color: white; padding: 8px 12px; text-align: left; }\n");
        sb.append("  td { padding: 6px 12px; border-bottom: 1px solid #ddd; }\n");
        sb.append("  tr:nth-child(even) { background: #f2f2f2; }\n");
        sb.append("  .etl { color: #e74c3c; } .zeta { color: #27ae60; }\n");
        sb.append("  .speedup-positive { color: #27ae60; font-weight: bold; }\n");
        sb.append("  .speedup-negative { color: #e74c3c; }\n");
        sb.append("  .failed { color: #e74c3c; font-style: italic; }\n");
        sb.append("</style>\n</head>\n<body>\n");

        // Header
        sb.append("<h1>JUDO Pipeline Performance Report</h1>\n");
        sb.append("<p>Generated: ").append(Instant.now()).append("</p>\n");

        // Summary
        sb.append("<div class=\"summary\">\n");
        sb.append("  <h2>Summary</h2>\n");
        sb.append("  <table style=\"width:auto\">\n");
        sb.append("  <tr><td><b>Total runs:</b></td><td>").append(results.size()).append("</td></tr>\n");
        sb.append("  <tr><td><b>ETL avg (ms):</b></td><td>").append(String.format("%.0f", etlStats.getAverage())).append("</td></tr>\n");
        sb.append("  <tr><td><b>Zeta avg (ms):</b></td><td>").append(String.format("%.0f", zetaStats.getAverage())).append("</td></tr>\n");
        sb.append("  <tr><td><b>Avg speedup:</b></td><td>").append(String.format("%.2fx", avgSpeedup)).append("</td></tr>\n");
        sb.append("  </table>\n</div>\n");

        // Chart: execution times
        sb.append("<div class=\"chart-container\">\n");
        sb.append("  <h2>Execution Time Comparison (ETL vs Zeta)</h2>\n");
        sb.append("  <canvas id=\"timeChart\"></canvas>\n</div>\n");

        // Chart: speedup
        sb.append("<div class=\"chart-container\">\n");
        sb.append("  <h2>Speedup Trend (ETL time / Zeta time)</h2>\n");
        sb.append("  <canvas id=\"speedupChart\"></canvas>\n</div>\n");

        // Detailed table
        sb.append("<h2>Detailed Results</h2>\n");
        sb.append("<table>\n");
        sb.append("  <tr><th>Model</th><th>Entities</th><th>Engine</th><th>Median (ms)</th>"
            + "<th>Min (ms)</th><th>Max (ms)</th><th>σ (ms)</th><th>Mem (MB)</th>"
            + "<th>Throughput (/s)</th><th>Iterations</th></tr>\n");

        for (BenchmarkResult r : results) {
            String engineClass = r.getEngine() == TransformationEngine.ETL ? "etl" : "zeta";
            if (r.isFailed()) {
                sb.append("  <tr><td>").append(r.getModelName()).append("</td>");
                sb.append("<td>").append(r.getSizeProfile() != null ? r.getSizeProfile().getEntityCount() : "?").append("</td>");
                sb.append("<td class=\"").append(engineClass).append("\">").append(r.getEngine()).append("</td>");
                sb.append("<td colspan=\"7\" class=\"failed\">FAILED: ").append(r.getErrorMessage()).append("</td></tr>\n");
            } else {
                sb.append("  <tr><td>").append(r.getModelName()).append("</td>");
                sb.append("<td>").append(r.getSizeProfile() != null ? r.getSizeProfile().getEntityCount() : "?").append("</td>");
                sb.append("<td class=\"").append(engineClass).append("\">").append(r.getEngine()).append("</td>");
                sb.append("<td>").append(r.getMedianMs()).append("</td>");
                sb.append("<td>").append(r.getMinMs()).append("</td>");
                sb.append("<td>").append(r.getMaxMs()).append("</td>");
                sb.append("<td>").append(String.format("%.1f", r.getStdDevMs())).append("</td>");
                sb.append("<td>").append(r.getPeakMemoryMb() > 0 ? String.format("%.1f", r.getPeakMemoryMb()) : "N/A").append("</td>");
                sb.append("<td>").append(String.format("%.0f", r.getThroughputPerSecond())).append("</td>");
                sb.append("<td>").append(r.getIterations()).append("</td></tr>\n");
            }
        }
        sb.append("</table>\n");

        // Chart.js scripts
        appendChartScripts(sb, etlResults, zetaResults);

        sb.append("</body>\n</html>\n");
        return sb.toString();
    }

    private void appendChartScripts(StringBuilder sb,
            List<BenchmarkResult> etlResults, List<BenchmarkResult> zetaResults) {

        // Collect labels (model names)
        List<String> labels = etlResults.stream().map(BenchmarkResult::getModelName).collect(Collectors.toList());
        List<Long> etlTimes = etlResults.stream().map(BenchmarkResult::getMedianMs).collect(Collectors.toList());
        List<Long> zetaTimes = new java.util.ArrayList<>();
        List<String> speedups = new java.util.ArrayList<>();

        for (BenchmarkResult etl : etlResults) {
            BenchmarkResult zeta = zetaResults.stream()
                .filter(z -> z.getModelName().equals(etl.getModelName()))
                .findFirst().orElse(null);
            if (zeta != null) {
                zetaTimes.add(zeta.getMedianMs());
                speedups.add(zeta.getMedianMs() > 0
                    ? String.format("%.2f", (double) etl.getMedianMs() / zeta.getMedianMs())
                    : "0");
            } else {
                zetaTimes.add(0L);
                speedups.add("0");
            }
        }

        sb.append("\n<script>\n");

        // Time comparison chart
        sb.append("const ctx1 = document.getElementById('timeChart').getContext('2d');\n");
        sb.append("new Chart(ctx1, {\n  type: 'bar',\n  data: {\n");
        sb.append("    labels: ").append(toJsonArray(labels)).append(",\n");
        sb.append("    datasets: [\n");
        sb.append("      { label: 'ETL (ms)', data: ").append(etlTimes).append(", backgroundColor: 'rgba(231,76,60,0.7)' },\n");
        sb.append("      { label: 'Zeta (ms)', data: ").append(zetaTimes).append(", backgroundColor: 'rgba(39,174,96,0.7)' }\n");
        sb.append("    ]\n  },\n");
        sb.append("  options: { responsive: true, scales: { y: { title: { display: true, text: 'Time (ms)' } } } }\n});\n\n");

        // Speedup chart
        sb.append("const ctx2 = document.getElementById('speedupChart').getContext('2d');\n");
        sb.append("new Chart(ctx2, {\n  type: 'line',\n  data: {\n");
        sb.append("    labels: ").append(toJsonArray(labels)).append(",\n");
        sb.append("    datasets: [{\n");
        sb.append("      label: 'Speedup (ETL/Zeta)',\n");
        sb.append("      data: ").append(speedups).append(",\n");
        sb.append("      borderColor: 'rgba(52,152,219,1)', fill: false\n");
        sb.append("    }]\n  },\n");
        sb.append("  options: { responsive: true, scales: { y: { title: { display: true, text: 'Speedup (x)' } } } }\n});\n");

        sb.append("</script>\n");
    }

    private String toJsonArray(List<String> list) {
        return "[" + list.stream().map(s -> "\"" + s + "\"").collect(Collectors.joining(",")) + "]";
    }

    private double computeAvgSpeedup(List<BenchmarkResult> etlResults, List<BenchmarkResult> zetaResults) {
        if (etlResults.isEmpty() || zetaResults.isEmpty()) return 0;
        double total = 0;
        int count = 0;
        for (BenchmarkResult etl : etlResults) {
            BenchmarkResult zeta = zetaResults.stream()
                .filter(z -> z.getModelName().equals(etl.getModelName()))
                .findFirst().orElse(null);
            if (zeta != null && zeta.getMedianMs() > 0) {
                total += (double) etl.getMedianMs() / zeta.getMedianMs();
                count++;
            }
        }
        return count > 0 ? total / count : 0;
    }
}
