package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JslDiscriminatorContext Tests")
class JslDiscriminatorContextTest {

    @Nested
    @DisplayName("Create context")
    class CreateContext {

        @Test
        @DisplayName("Should create context with element and model")
        void shouldCreateContextWithElementAndModel() {
            // Given
            Object element = new TestElement("Operation");
            Object model = new TestModel("test-model");

            // When
            JslDiscriminatorContext context = new JslDiscriminatorContext(element, model);

            // Then
            assertThat(context.getVariables()).containsKeys("element", "model");
            assertThat(context.getVariable("element")).isSameAs(element);
            assertThat(context.getVariable("model")).isSameAs(model);
        }

        @Test
        @DisplayName("Should allow null values")
        void shouldAllowNullValues() {
            // When
            JslDiscriminatorContext context = new JslDiscriminatorContext(null, null);

            // Then
            assertThat(context.getVariable("element")).isNull();
            assertThat(context.getVariable("model")).isNull();
        }
    }

    @Nested
    @DisplayName("Evaluate discriminators")
    class EvaluateDiscriminators {

        @Test
        @DisplayName("Should evaluate element discriminator")
        void shouldEvaluateElementDiscriminator() {
            // Given
            Object element = new TestElement("CreateUser");
            JslDiscriminatorContext context = new JslDiscriminatorContext(element, null);
            String expression = "#element.name == 'CreateUser'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate compound discriminator")
        void shouldEvaluateCompoundDiscriminator() {
            // Given
            Object element = new TestElement("DeleteUser");
            Object model = new TestModel("admin-model");
            JslDiscriminatorContext context = new JslDiscriminatorContext(element, model);
            String expression = "#element.name.startsWith('Delete') && #model.name == 'admin-model'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }
    }

    // Test helper classes
    static class TestElement {
        private final String name;

        TestElement(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }

    static class TestModel {
        private final String name;

        TestModel(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }
}
