package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import static org.assertj.core.api.Assertions.*;

@DisplayName("UiDiscriminatorContext Tests")
class UiDiscriminatorContextTest {

    @Nested
    @DisplayName("Create context")
    class CreateContext {

        @Test
        @DisplayName("Should create context with actorType, application, and model")
        void shouldCreateContextWithAllVariables() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            Object application = new TestApplication("AdminApp");
            Object model = new TestModel("ui-model");

            // When
            UiDiscriminatorContext context = new UiDiscriminatorContext(actorType, application, model);

            // Then
            assertThat(context.getVariables()).containsKeys("actorType", "application", "model");
            assertThat(context.getVariable("actorType")).isSameAs(actorType);
            assertThat(context.getVariable("application")).isSameAs(application);
            assertThat(context.getVariable("model")).isSameAs(model);
        }

        @Test
        @DisplayName("Should allow null values")
        void shouldAllowNullValues() {
            // When
            UiDiscriminatorContext context = new UiDiscriminatorContext(null, null, null);

            // Then
            assertThat(context.getVariable("actorType")).isNull();
            assertThat(context.getVariable("application")).isNull();
            assertThat(context.getVariable("model")).isNull();
        }
    }

    @Nested
    @DisplayName("Evaluate discriminators")
    class EvaluateDiscriminators {

        @Test
        @DisplayName("Should evaluate application discriminator")
        void shouldEvaluateApplicationDiscriminator() {
            // Given
            Object application = new TestApplication("MobileApp");
            UiDiscriminatorContext context = new UiDiscriminatorContext(null, application, null);
            String expression = "#application.name == 'MobileApp'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate compound discriminator with all variables")
        void shouldEvaluateCompoundDiscriminator() {
            // Given
            Object actorType = new TestActorType("RestActorType");
            Object application = new TestApplication("AdminApp");
            Object model = new TestModel("production");
            UiDiscriminatorContext context = new UiDiscriminatorContext(actorType, application, model);
            String expression = "#actorType.name == 'RestActorType' && #application.name == 'AdminApp'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate application type check")
        void shouldEvaluateApplicationTypeCheck() {
            // Given
            Object application = new TestApplication("ReactApp");
            UiDiscriminatorContext context = new UiDiscriminatorContext(null, application, null);
            String expression = "#application.name.endsWith('App')";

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

    static class TestApplication {
        private final String name;

        TestApplication(String name) {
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
