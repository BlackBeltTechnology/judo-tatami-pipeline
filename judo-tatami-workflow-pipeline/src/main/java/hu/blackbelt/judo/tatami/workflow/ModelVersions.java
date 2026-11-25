package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow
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

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Model version rules shared by the pipeline workflows and the Maven plugin.
 * <p>
 * {@link #normalize(String)} is the legacy rule of {@code WorkflowHelper#normalizeVersion}: blank becomes
 * {@code 1.0.0.<yyyyMMdd_HHmmss>_SNAPSHOT}, a {@code -SNAPSHOT} suffix becomes {@code .<yyyyMMdd_HHmmss>_SNAPSHOT},
 * anything else is kept. It must be called once per run (where the ESM placeholder is replaced), so every output of
 * the run carries the same timestamp.
 * <p>
 * {@link #resolve(String, String, String)} picks the configured version source; it never normalizes.
 */
public final class ModelVersions {

    private ModelVersions() {
    }

    /**
     * Legacy version normalization (timestamped snapshot).
     *
     * @param version configured version, may be {@code null} or blank
     * @return the version to be written into the models
     */
    public static String normalize(String version) {
        String calculatedModelVersion = version;
        // All snapshot replaced to timestamped version
        if (calculatedModelVersion == null || calculatedModelVersion.trim().isEmpty()) {
            calculatedModelVersion = "1.0.0." + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + "_SNAPSHOT";
        } else if (calculatedModelVersion.endsWith("-SNAPSHOT")) {
            calculatedModelVersion = calculatedModelVersion.replace("-SNAPSHOT", "."
                    + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + "_SNAPSHOT");
        }
        return calculatedModelVersion;
    }

    /**
     * Source order of the configured model version: explicit parameter, then the YAML {@code modelVersion}, then the
     * project version. A blank value counts as unset. The result is NOT normalized.
     *
     * @param param          {@code -Dpipeline.modelVersion} / {@code <modelVersion>}, may be {@code null}/blank
     * @param yaml           YAML {@code modelVersion}, may be {@code null}/blank
     * @param projectVersion Maven project version, may be {@code null}/blank
     * @return the first non-blank value, or {@code projectVersion} as is when all are blank
     */
    public static String resolve(String param, String yaml, String projectVersion) {
        if (!isBlank(param)) {
            return param;
        }
        if (!isBlank(yaml)) {
            return yaml;
        }
        return projectVersion;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
