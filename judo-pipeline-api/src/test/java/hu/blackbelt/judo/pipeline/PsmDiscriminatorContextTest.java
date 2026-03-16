package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PsmDiscriminatorContext Tests")
class PsmDiscriminatorContextTest {

    @Nested
    @DisplayName("Create context")
    class CreateContext {

        @Test
        @DisplayName("Should create context with actorType, model, and entityType")
        void shouldCreateContextWithAllVariables() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            Object model = new TestModel("test-model");
            Object entityType = new TestEntityType("User");

            // When
            PsmDiscriminatorContext context = new PsmDiscriminatorContext(actorType, model, entityType);

            // Then
            assertThat(context.getVariables()).containsKeys("actorType", "model", "entityType");
            assertThat(context.getVariable("actorType")).isSameAs(actorType);
            assertThat(context.getVariable("model")).isSameAs(model);
            assertThat(context.getVariable("entityType")).isSameAs(entityType);
        }

        @Test
        @DisplayName("Should allow null values")
        void shouldAllowNullValues() {
            // When
            PsmDiscriminatorContext context = new PsmDiscriminatorContext(null, null, null);

            // Then
            assertThat(context.getVariable("actorType")).isNull();
            assertThat(context.getVariable("model")).isNull();
            assertThat(context.getVariable("entityType")).isNull();
        }
    }

    @Nested
    @DisplayName("Evaluate discriminators")
    class EvaluateDiscriminators {

        @Test
        @DisplayName("Should evaluate with all variables")
        void shouldEvaluateWithAllVariables() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            Object model = new TestModel("production");
            Object entityType = new TestEntityType("User");
            PsmDiscriminatorContext context = new PsmDiscriminatorContext(actorType, model, entityType);
            String expression = "#actorType.name == 'RestActorType' && #entityType.name == 'User'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate entityType discriminator")
        void shouldEvaluateEntityTypeDiscriminator() {
            // Given
            Object entityType = new TestEntityType("Order");
            PsmDiscriminatorContext context = new PsmDiscriminatorContext(null, null, entityType);
            String expression = "#entityType.name == 'Order'";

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

    static class TestEntityType {
        private final String name;

        TestEntityType(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }
    }
}
