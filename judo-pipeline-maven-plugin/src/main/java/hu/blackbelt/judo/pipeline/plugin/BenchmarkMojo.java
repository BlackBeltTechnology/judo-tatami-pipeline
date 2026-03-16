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

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;

import java.io.File;

/**
 * Runs performance benchmarks for the JUDO transformation pipeline.
 * <p>
 * Measures execution time and memory usage for pipeline stages in ETL and/or Zeta mode.
 * Supports synthetic models (generated at specified sizes) and real models from the project.
 * <p>
 * Benchmark modes:
 * <ul>
 *   <li>{@code synthetic} — uses auto-generated models of specified sizes</li>
 *   <li>{@code real} — uses the project's actual model files</li>
 *   <li>{@code both} — runs both synthetic and real benchmarks</li>
 * </ul>
 * <p>
 * Results are written to a JSON file and optionally an HTML report.
 */
@Mojo(
    name = "benchmark",
    defaultPhase = LifecyclePhase.VERIFY,
    requiresDependencyResolution = ResolutionScope.COMPILE,
    threadSafe = false
)
public class BenchmarkMojo extends AbstractMojo {

    /**
     * The Maven project.
     */
    @Parameter(defaultValue = "${project}", readonly = true, required = true)
    private MavenProject project;

    /**
     * Path to the pipeline configuration YAML file.
     */
    @Parameter(property = "pipeline.config", defaultValue = "${project.basedir}/pipeline.yaml")
    private File config;

    /**
     * Benchmark mode: {@code synthetic}, {@code real}, or {@code both}.
     * Defaults to {@code synthetic}.
     */
    @Parameter(property = "pipeline.benchmarkMode", defaultValue = "synthetic")
    private String benchmarkMode;

    /**
     * Model sizes to benchmark (number of entities), comma-separated or as a list.
     * Defaults to {@code 10,100,500,1000}.
     */
    @Parameter(property = "pipeline.benchmarkSizes")
    private int[] benchmarkSizes = {10, 100, 500, 1000};

    /**
     * Number of iterations to run for each benchmark.
     * Defaults to {@code 3}.
     */
    @Parameter(property = "pipeline.benchmarkIterations", defaultValue = "3")
    private int benchmarkIterations;

    /**
     * Enable memory profiling during benchmarks.
     * Defaults to {@code false}.
     */
    @Parameter(property = "pipeline.memoryProfiling", defaultValue = "false")
    private boolean memoryProfiling;

    /**
     * Path to write the HTML benchmark report.
     * If not set, no HTML report is generated.
     */
    @Parameter(property = "pipeline.htmlReport")
    private File htmlReport;

    /**
     * Path to write the JSON benchmark results.
     * Defaults to {@code ${project.build.directory}/pipeline-benchmark.json}.
     */
    @Parameter(property = "pipeline.benchmarkOutput",
               defaultValue = "${project.build.directory}/pipeline-benchmark.json")
    private File benchmarkOutput;

    /**
     * Skip plugin execution.
     */
    @Parameter(property = "pipeline.skip", defaultValue = "false")
    private boolean skip;

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            getLog().info("Pipeline benchmark skipped (pipeline.skip=true)");
            return;
        }

        // Validate benchmark mode
        if (!benchmarkMode.equals("synthetic") && !benchmarkMode.equals("real") && !benchmarkMode.equals("both")) {
            throw new MojoExecutionException(
                "Invalid benchmark mode: '" + benchmarkMode + "'. Valid values: synthetic, real, both");
        }

        getLog().info("Pipeline benchmark mode: " + benchmarkMode);
        getLog().info("Iterations per size: " + benchmarkIterations);
        getLog().info("Memory profiling: " + memoryProfiling);

        if (benchmarkSizes != null && benchmarkSizes.length > 0) {
            StringBuilder sizes = new StringBuilder();
            for (int i = 0; i < benchmarkSizes.length; i++) {
                if (i > 0) sizes.append(", ");
                sizes.append(benchmarkSizes[i]);
            }
            getLog().info("Sizes: " + sizes);
        }

        // TODO: Implement full benchmarking when pipeline execution is complete.
        // This requires:
        // 1. Generate or load models for each size
        // 2. Execute each stage N times, measuring elapsed time and memory delta
        // 3. Aggregate results (min, max, avg, stddev)
        // 4. Write JSON results to benchmarkOutput
        // 5. Optionally generate HTML report with charts

        getLog().warn("Pipeline benchmarking is not yet fully implemented. "
            + "Benchmark infrastructure is registered and parameters are wired.");
        getLog().info("Results would be written to: "
            + (benchmarkOutput != null ? benchmarkOutput.getAbsolutePath() : "target/pipeline-benchmark.json"));
    }
}
