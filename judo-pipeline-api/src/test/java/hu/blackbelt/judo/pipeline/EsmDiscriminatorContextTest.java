package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.assertj.core.api.Assertions.*;

@DisplayName("EsmDiscriminatorContext Tests")
class EsmDiscriminatorContextTest {

    @Nested
    @DisplayName("Create context")
    class CreateContext {

        @Test
        @DisplayName("Should create context with actorType and model")
        void shouldCreateContextWithActorTypeAndModel() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            Object model = new TestModel("test-model");

            // When
            EsmDiscriminatorContext context = new EsmDiscriminatorContext(actorType, model);

            // Then
            assertThat(context.getVariables()).containsKeys("actorType", "model");
            assertThat(context.getVariable("actorType")).isSameAs(actorType);
            assertThat(context.getVariable("model")).isSameAs(model);
        }

        @Test
        @DisplayName("Should allow null actorType")
        void shouldAllowNullActorType() {
            // Given
            Object model = new TestModel("test-model");

            // When
            EsmDiscriminatorContext context = new EsmDiscriminatorContext(null, model);

            // Then
            assertThat(context.hasVariable("actorType")).isTrue();
            assertThat(context.getVariable("actorType")).isNull();
        }

        @Test
        @DisplayName("Should allow null model")
        void shouldAllowNullModel() {
            // Given
            Object actorType = new TestActorType("RestActorType");

            // When
            EsmDiscriminatorContext context = new EsmDiscriminatorContext(actorType, null);

            // Then
            assertThat(context.hasVariable("model")).isTrue();
            assertThat(context.getVariable("model")).isNull();
        }
    }

    @Nested
    @DisplayName("Evaluate discriminators")
    class EvaluateDiscriminators {

        @Test
        @DisplayName("Should evaluate actorType discriminator")
        void shouldEvaluateActorTypeDiscriminator() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            EsmDiscriminatorContext context = new EsmDiscriminatorContext(actorType, null);
            String expression = "#actorType.name == 'RestActorType'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate model discriminator")
        void shouldEvaluateModelDiscriminator() {
            // Given
            Object model = new TestModel("my-model");
            EsmDiscriminatorContext context = new EsmDiscriminatorContext(null, model);
            String expression = "#model.name == 'my-model'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate compound discriminator with both variables")
        void shouldEvaluateCompoundDiscriminator() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            Object model = new TestModel("production");
            EsmDiscriminatorContext context = new EsmDiscriminatorContext(actorType, model);
            String expression = "#actorType.name == 'RestActorType' && #model.name == 'production'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }
    }

    // Test helper classes
    static class TestActorType {
        private final String name;

        TestActorType(String name) {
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
