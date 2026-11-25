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

import hu.blackbelt.judo.pipeline.GeneratorWorkConfig;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorEnvironment;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.PluginRealmGuard;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.project.MavenProject;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The thin Maven wiring shared by the {@code execute} and {@code generate} goals: builds the
 * {@link GeneratorEnvironment} of the current module (base directory, project properties, an artifact resolver backed
 * by {@link MavenArtifactResolver} that also resolves the transitive compile/runtime dependencies, the plugin realm)
 * and guards the plugin realm against template classes. The logic itself lives in
 * {@code judo-tatami-workflow-pipeline-generator} (this module has no test tree).
 * See change: yaml-pipeline-generators (design D4).
 */
final class GeneratorSupport {

    private GeneratorSupport() {
    }

    /** Whether at least one of the generators is enabled (the realm guard and the environment are only needed then). */
    static boolean hasEnabledGenerators(List<GeneratorWorkConfig> generators) {
        return generators != null && generators.stream().anyMatch(GeneratorWorkConfig::isEnabled);
    }

    /**
     * Fails when the plugin realm carries a {@code @ContextAccessor} class (template artifacts listed as plugin
     * dependencies); the message names the class and its jar.
     *
     * @param realm the plugin realm
     * @throws MojoExecutionException when the realm is not clean
     */
    static void checkRealm(ClassLoader realm) throws MojoExecutionException {
        try {
            PluginRealmGuard.check(realm);
        } catch (IllegalStateException e) {
            throw new MojoExecutionException(e.getMessage(), e);
        }
    }

    /**
     * The environment of the current module.
     *
     * @param project  the Maven project (base directory and properties)
     * @param resolver the artifact resolver of the build
     * @param realm    the plugin realm; the parent of every generator class loader
     * @return the environment
     */
    static GeneratorEnvironment environment(MavenProject project, MavenArtifactResolver resolver, ClassLoader realm) {
        return GeneratorEnvironment.builder()
                .baseDirectory(project != null && project.getBasedir() != null ? project.getBasedir() : new File("."))
                .projectProperties(projectProperties(project))
                .artifactResolver(coordinate -> {
                    try {
                        return resolver.resolveCoordinate(coordinate);
                    } catch (IOException e) {
                        throw new IllegalStateException(e.getMessage(), e);
                    }
                })
                .dependencyResolver(coordinate -> {
                    try {
                        return resolver.resolveWithDependencies(coordinate);
                    } catch (IOException e) {
                        throw new IllegalStateException(e.getMessage(), e);
                    }
                })
                .parentClassLoader(realm)
                .build();
    }

    /** {@code project.*} keys plus the project's own properties (the project properties win over a clashing key). */
    private static Map<String, String> projectProperties(MavenProject project) {
        Map<String, String> props = new HashMap<>();
        if (project != null) {
            if (project.getBasedir() != null) {
                props.put("project.basedir", project.getBasedir().getAbsolutePath());
            }
            props.put("project.build.directory", project.getBuild().getDirectory());
            props.put("project.version", project.getVersion());
            props.put("project.artifactId", project.getArtifactId());
            props.put("project.groupId", project.getGroupId());
            if (project.getProperties() != null) {
                for (Map.Entry<Object, Object> entry : project.getProperties().entrySet()) {
                    props.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }
        return props;
    }
}
