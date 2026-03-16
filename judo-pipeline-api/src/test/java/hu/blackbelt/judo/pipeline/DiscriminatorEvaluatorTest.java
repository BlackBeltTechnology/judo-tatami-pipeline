package hu.blackbelt.judo.pipeline;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("DiscriminatorEvaluator Tests")
class DiscriminatorEvaluatorTest {

    @Nested
    @DisplayName("Evaluate equality expressions")
    class EvaluateEqualityExpressions {

        @Test
        @DisplayName("Should evaluate string equality (==)")
        void shouldEvaluateStringEquality() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("actorType", new TestActorType("RestActorType"))
            );
            String expression = "#actorType.name == 'RestActorType'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate string inequality (!=)")
        void shouldEvaluateStringInequality() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("actorType", new TestActorType("RestActorType"))
            );
            String expression = "#actorType.name != 'GraphqlActorType'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for non-matching equality")
        void shouldReturnFalseForNonMatchingEquality() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("actorType", new TestActorType("RestActorType"))
            );
            String expression = "#actorType.name == 'GraphqlActorType'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("Evaluate compound expressions")
    class EvaluateCompoundExpressions {

        @Test
        @DisplayName("Should evaluate AND expression (&&)")
        void shouldEvaluateAndExpression() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of(
                    "actorType", new TestActorType("RestActorType"),
                    "enabled", true
                )
            );
            String expression = "#actorType.name == 'RestActorType' && #enabled == true";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate OR expression (||)")
        void shouldEvaluateOrExpression() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("actorType", new TestActorType("RestActorType"))
            );
            String expression = "#actorType.name == 'RestActorType' || #actorType.name == 'GraphqlActorType'";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate complex compound expression")
        void shouldEvaluateComplexCompoundExpression() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of(
                    "actorType", new TestActorType("RestActorType"),
                    "model", new TestModel("test-model"),
                    "enabled", true
                )
            );
            String expression = "(#actorType.name == 'RestActorType' || #actorType.name == 'GraphqlActorType') && #enabled == true";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false when AND condition fails")
        void shouldReturnFalseWhenAndFails() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of(
                    "actorType", new TestActorType("RestActorType"),
                    "enabled", false
                )
            );
            String expression = "#actorType.name == 'RestActorType' && #enabled == true";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("Evaluate method calls")
    class EvaluateMethodCalls {

        @Test
        @DisplayName("Should evaluate startsWith method")
        void shouldEvaluateStartsWithMethod() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("name", "RestActorType")
            );
            String expression = "#name.startsWith('Rest')";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate endsWith method")
        void shouldEvaluateEndsWithMethod() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("name", "RestActorType")
            );
            String expression = "#name.endsWith('ActorType')";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate contains method")
        void shouldEvaluateContainsMethod() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("name", "RestActorType")
            );
            String expression = "#name.contains('Actor')";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should return false for non-matching method call")
        void shouldReturnFalseForNonMatchingMethodCall() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("name", "RestActorType")
            );
            String expression = "#name.startsWith('Graphql')";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("Evaluate null checks")
    class EvaluateNullChecks {

        @Test
        @DisplayName("Should evaluate null check with == null")
        void shouldEvaluateNullCheckEquals() {
            // Given
            Map<String, Object> vars = new HashMap<>();
            vars.put("actorType", null);
            DiscriminatorContext context = new TestDiscriminatorContext(vars);
            String expression = "#actorType == null";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate non-null check with != null")
        void shouldEvaluateNonNullCheckNotEquals() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("actorType", new TestActorType("RestActorType"))
            );
            String expression = "#actorType != null";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should handle safe navigation operator")
        void shouldHandleSafeNavigationOperator() {
            // Given
            Map<String, Object> vars = new HashMap<>();
            vars.put("actorType", null);
            DiscriminatorContext context = new TestDiscriminatorContext(vars);
            String expression = "#actorType?.name == null";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }
    }

    @Nested
    @DisplayName("Error handling")
    class ErrorHandling {

        @Test
        @DisplayName("Should throw DiscriminatorException for invalid expression")
        void shouldThrowForInvalidExpression() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(Map.of());
            String expression = "invalid expression !!!";

            // When/Then
            assertThatThrownBy(() -> DiscriminatorEvaluator.evaluate(expression, context))
                .isInstanceOf(DiscriminatorException.class);
        }

        @Test
        @DisplayName("Should throw DiscriminatorException for missing context variable")
        void shouldThrowForMissingContextVariable() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(Map.of());
            String expression = "#actorType.name == 'RestActorType'";

            // When/Then
            assertThatThrownBy(() -> DiscriminatorEvaluator.evaluate(expression, context))
                .isInstanceOf(DiscriminatorException.class)
                .hasMessageContaining("actorType");
        }

        @Test
        @DisplayName("Should throw DiscriminatorException for null expression")
        void shouldThrowForNullExpression() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(Map.of());

            // When/Then
            assertThatThrownBy(() -> DiscriminatorEvaluator.evaluate(null, context))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Should throw DiscriminatorException for null context")
        void shouldThrowForNullContext() {
            // When/Then
            assertThatThrownBy(() -> DiscriminatorEvaluator.evaluate("#actorType == null", null))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Evaluate numeric comparisons")
    class EvaluateNumericComparisons {

        @Test
        @DisplayName("Should evaluate greater than (>)")
        void shouldEvaluateGreaterThan() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("count", 10)
            );
            String expression = "#count > 5";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate less than (<)")
        void shouldEvaluateLessThan() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("count", 3)
            );
            String expression = "#count < 5";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate greater than or equal (>=)")
        void shouldEvaluateGreaterThanOrEqual() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("count", 5)
            );
            String expression = "#count >= 5";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("Should evaluate less than or equal (<=)")
        void shouldEvaluateLessThanOrEqual() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("count", 5)
            );
            String expression = "#count <= 5";

            // When
            boolean result = DiscriminatorEvaluator.evaluate(expression, context);

            // Then
            assertThat(result).isTrue();
        }
    }

    @Nested
    @DisplayName("Evaluate ternary expressions")
    class EvaluateTernaryExpressions {

        @Test
        @DisplayName("Should evaluate ternary expression")
        void shouldEvaluateTernaryExpression() {
            // Given
            DiscriminatorContext context = new TestDiscriminatorContext(
                Map.of("enabled", true)
            );
            String expression = "#enabled ? 'yes' : 'no'";

            // When
            Object result = DiscriminatorEvaluator.evaluateExpression(expression, context);

            // Then
            assertThat(result).isEqualTo("yes");
        }
    }

    // Test helper classes

    static class TestDiscriminatorContext implements DiscriminatorContext {
        private final Map<String, Object> variables;

        TestDiscriminatorContext(Map<String, Object> variables) {
            this.variables = variables;
        }

        @Override
        public Map<String, Object> getVariables() {
            return variables;
        }

        @Override
        public Object getVariable(String name) {
            return variables.get(name);
        }
    }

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
