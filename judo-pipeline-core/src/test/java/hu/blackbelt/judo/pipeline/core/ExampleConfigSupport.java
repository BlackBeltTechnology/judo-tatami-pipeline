package hu.blackbelt.judo.pipeline.core;

import hu.blackbelt.judo.tatami.core.workflow.work.NoOpWork;
import hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWorkFactory;

import java.util.Map;

/**
 * Glue for tests that run the shipped {@code judo-pipeline-examples/configs} files through the workflow: the
 * properties the files reference, and a generator factory that creates no-op Works (these tests are about the
 * transformation stages; the example generators need template artifacts and are covered by the generator module).
 * See change: yaml-pipeline-generators.
 */
final class ExampleConfigSupport {

    /** Generator factory whose Works do nothing. */
    static final GeneratorWorkFactory NO_OP_GENERATORS = (config, context, metrics) -> new NoOpWork();

    private ExampleConfigSupport() {
    }

    /** The properties an example config references (build directory and template versions). */
    static Map<String, String> properties(String buildDirectory) {
        return Map.of(
                "project.build.directory", buildDirectory,
                "judo-psm-generator-sdk-core-version", "1.0.0",
                "judo-psm-generator-jaxrs-version", "1.0.0",
                "judo-psm-generator-restassured-version", "1.0.0",
                "judo-ui-react-template-version", "1.0.0");
    }
}
