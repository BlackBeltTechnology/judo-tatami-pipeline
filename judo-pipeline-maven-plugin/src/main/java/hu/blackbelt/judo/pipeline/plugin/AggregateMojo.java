package hu.blackbelt.judo.pipeline.plugin;

/*-
 * #%L
 * Judo :: Pipeline :: Maven :: Plugin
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

import org.apache.maven.execution.MavenSession;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregates per-module pipeline results from a multi-module build into a single summary.
 * <p>
 * Reads {@code target/pipeline-result.json} from every reactor module (written by the
 * {@code execute} goal) and produces a combined report at
 * {@code ${project.build.directory}/pipeline-results-aggregate.json}.
 * <p>
 * Typical usage in a parent POM:
 * <pre>
 *   &lt;execution&gt;
 *     &lt;id&gt;aggregate-results&lt;/id&gt;
 *     &lt;goals&gt;&lt;goal&gt;aggregate&lt;/goal&gt;&lt;/goals&gt;
 *     &lt;phase&gt;verify&lt;/phase&gt;
 *     &lt;inherited&gt;false&lt;/inherited&gt;
 *   &lt;/execution&gt;
 * </pre>
 */
@Mojo(
    name = "aggregate",
    defaultPhase = LifecyclePhase.VERIFY,
    aggregator = true,
    threadSafe = true
)
public class AggregateMojo extends AbstractMojo {

    /**
     * The Maven project (typically the reactor root).
     */
    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    /**
     * The current Maven session, used to iterate reactor projects.
     */
    @Parameter(defaultValue = "${session}", readonly = true, required = true)
    private MavenSession session;

    /**
     * Output path for the aggregated JSON result.
     * Defaults to {@code ${project.build.directory}/pipeline-results-aggregate.json}.
     */
    @Parameter(
        property = "pipeline.aggregateOutput",
        defaultValue = "${project.build.directory}/pipeline-results-aggregate.json"
    )
    private File aggregateOutput;

    /**
     * Fail the build when any module reported a FAILED status.
     * Defaults to {@code false} — aggregate goal is informational by default.
     */
    @Parameter(property = "pipeline.failOnError", defaultValue = "false")
    private boolean failOnError;

    /**
     * Skip plugin execution.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline aggregate skipped (pipeline.skip=true)");
            return;
        }

        List<ModuleResult> moduleResults = collectModuleResults();

        if (moduleResults.isEmpty()) {
            getLog().info("No pipeline-result.json files found in reactor modules.");
            return;
        }

        long succeeded = moduleResults.stream().filter(r -> "SUCCESS".equals(r.status)).count();
        long failed = moduleResults.stream().filter(r -> "FAILED".equals(r.status) || "PARTIAL".equals(r.status)).count();

        getLog().info("Pipeline aggregate: " + moduleResults.size() + " module(s) — "
            + succeeded + " succeeded, " + failed + " failed/partial");

        writeAggregateResult(moduleResults, succeeded, failed);

        if (failed > 0 && failOnError) {
            List<String> failedModules = new ArrayList<>();
            for (ModuleResult mr : moduleResults) {
                if (!"SUCCESS".equals(mr.status)) {
                    failedModules.add(mr.artifactId + " [" + mr.status + "]");
                }
            }
            throw new MojoFailureException("Pipeline failed in module(s): " + failedModules);
        }
    }

    /**
     * Reads {@code target/pipeline-result.json} from every reactor module that has one.
     */
    private List<ModuleResult> collectModuleResults() {
        List<ModuleResult> results = new ArrayList<>();

        List<MavenProject> reactorProjects = session.getProjects();
        for (MavenProject reactorProject : reactorProjects) {
            File resultFile = new File(reactorProject.getBuild().getDirectory(), "pipeline-result.json");
            if (!resultFile.exists()) {
                getLog().debug("No result file for module: " + reactorProject.getArtifactId());
                continue;
            }

            try {
                String json = new String(Files.readAllBytes(resultFile.toPath()), StandardCharsets.UTF_8);
                ModuleResult mr = parseModuleResult(reactorProject.getArtifactId(), json);
                results.add(mr);
                getLog().info("  [" + mr.status + "] " + mr.artifactId
                    + " — stages=" + mr.stagesExecuted
                    + ", generators=" + mr.generatorsRun
                    + ", errors=" + mr.errorCount);
            } catch (IOException e) {
                getLog().warn("Could not read result file for " + reactorProject.getArtifactId()
                    + ": " + e.getMessage());
            }
        }
        return results;
    }

    /**
     * Minimal JSON field extraction (avoids pulling in a JSON library dependency).
     */
    private ModuleResult parseModuleResult(String fallbackArtifactId, String json) {
        ModuleResult mr = new ModuleResult();
        mr.artifactId = extractJsonString(json, "artifactId", fallbackArtifactId);
        mr.status = extractJsonString(json, "status", "UNKNOWN");
        mr.stagesExecuted = extractJsonInt(json, "stagesExecuted", 0);
        mr.generatorsRun = extractJsonInt(json, "generatorsRun", 0);
        mr.errorCount = extractJsonInt(json, "errorCount", 0);
        return mr;
    }

    private String extractJsonString(String json, String key, String defaultValue) {
        String search = "\"" + key + "\":";
        int idx = json.indexOf(search);
        if (idx < 0) return defaultValue;
        int start = json.indexOf('"', idx + search.length());
        if (start < 0) return defaultValue;
        int end = json.indexOf('"', start + 1);
        if (end < 0) return defaultValue;
        return json.substring(start + 1, end);
    }

    private int extractJsonInt(String json, String key, int defaultValue) {
        String search = "\"" + key + "\": ";
        int idx = json.indexOf(search);
        if (idx < 0) {
            search = "\"" + key + "\":";
            idx = json.indexOf(search);
        }
        if (idx < 0) return defaultValue;
        int start = idx + search.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        if (start == end) return defaultValue;
        try {
            return Integer.parseInt(json.substring(start, end).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private void writeAggregateResult(List<ModuleResult> results, long succeeded, long failed) {
        if (aggregateOutput == null) return;

        aggregateOutput.getParentFile().mkdirs();

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"totalModules\": ").append(results.size()).append(",\n");
        sb.append("  \"succeeded\": ").append(succeeded).append(",\n");
        sb.append("  \"failed\": ").append(failed).append(",\n");
        sb.append("  \"overallStatus\": \"").append(failed == 0 ? "SUCCESS" : "FAILED").append("\",\n");
        sb.append("  \"modules\": [\n");
        for (int i = 0; i < results.size(); i++) {
            ModuleResult mr = results.get(i);
            sb.append("    {\n");
            sb.append("      \"artifactId\": \"").append(escapeJson(mr.artifactId)).append("\",\n");
            sb.append("      \"status\": \"").append(mr.status).append("\",\n");
            sb.append("      \"stagesExecuted\": ").append(mr.stagesExecuted).append(",\n");
            sb.append("      \"generatorsRun\": ").append(mr.generatorsRun).append(",\n");
            sb.append("      \"errorCount\": ").append(mr.errorCount).append("\n");
            sb.append("    }");
            if (i < results.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n}");

        try {
            Files.write(aggregateOutput.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            getLog().info("Aggregate results written to: " + aggregateOutput.getAbsolutePath());
        } catch (IOException e) {
            getLog().warn("Could not write aggregate result file: " + e.getMessage());
        }
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Parsed representation of one module's pipeline-result.json. */
    private static class ModuleResult {
        String artifactId;
        String status;
        int stagesExecuted;
        int generatorsRun;
        int errorCount;
    }
}
