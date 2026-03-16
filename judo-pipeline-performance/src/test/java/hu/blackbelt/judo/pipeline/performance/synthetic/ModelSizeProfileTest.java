package hu.blackbelt.judo.pipeline.performance.synthetic;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.*;

@DisplayName("ModelSizeProfile Tests")
class ModelSizeProfileTest {

    @Nested
    @DisplayName("Predefined constants")
    class PredefinedConstantsTests {

        @Test
        @DisplayName("SMALL should have 10 entities")
        void smallShouldHave10Entities() {
            assertThat(ModelSizeProfile.SMALL.getEntityCount()).isEqualTo(10);
        }

        @Test
        @DisplayName("MEDIUM should have 100 entities")
        void mediumShouldHave100Entities() {
            assertThat(ModelSizeProfile.MEDIUM.getEntityCount()).isEqualTo(100);
        }

        @Test
        @DisplayName("LARGE should have 500 entities")
        void largeShouldHave500Entities() {
            assertThat(ModelSizeProfile.LARGE.getEntityCount()).isEqualTo(500);
        }

        @Test
        @DisplayName("XLARGE should have 1000 entities")
        void xlargeShouldHave1000Entities() {
            assertThat(ModelSizeProfile.XLARGE.getEntityCount()).isEqualTo(1000);
        }

        @Test
        @DisplayName("SMALL should have positive attributes")
        void smallShouldHavePositiveAttributes() {
            assertThat(ModelSizeProfile.SMALL.getAttributesPerEntity()).isGreaterThan(0);
        }

        @Test
        @DisplayName("MEDIUM should have more attributes than SMALL")
        void mediumShouldHaveMoreAttributesThanSmall() {
            assertThat(ModelSizeProfile.MEDIUM.getAttributesPerEntity())
                .isGreaterThanOrEqualTo(ModelSizeProfile.SMALL.getAttributesPerEntity());
        }
    }

    @Nested
    @DisplayName("Constructor validation")
    class ConstructorValidationTests {

        @Test
        @DisplayName("Should throw when entityCount is zero")
        void shouldThrowWhenEntityCountIsZero() {
            assertThatThrownBy(() -> new ModelSizeProfile(0, 5, 2, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entityCount");
        }

        @Test
        @DisplayName("Should throw when entityCount is negative")
        void shouldThrowWhenEntityCountIsNegative() {
            assertThatThrownBy(() -> new ModelSizeProfile(-1, 5, 2, 1))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Should throw when attributesPerEntity is negative")
        void shouldThrowWhenAttributesNegative() {
            assertThatThrownBy(() -> new ModelSizeProfile(10, -1, 2, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("attributesPerEntity");
        }

        @Test
        @DisplayName("Should throw when relationsPerEntity is negative")
        void shouldThrowWhenRelationsNegative() {
            assertThatThrownBy(() -> new ModelSizeProfile(10, 5, -1, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("relationsPerEntity");
        }

        @Test
        @DisplayName("Should throw when inheritanceDepth is negative")
        void shouldThrowWhenDepthNegative() {
            assertThatThrownBy(() -> new ModelSizeProfile(10, 5, 2, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("inheritanceDepth");
        }

        @Test
        @DisplayName("Should accept zero attributes per entity")
        void shouldAcceptZeroAttributes() {
            ModelSizeProfile profile = new ModelSizeProfile(10, 0, 0, 0);
            assertThat(profile.getEntityCount()).isEqualTo(10);
            assertThat(profile.getAttributesPerEntity()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("getLabel() method")
    class GetLabelTests {

        @Test
        @DisplayName("Should produce label with entity count")
        void shouldProduceLabelWithEntityCount() {
            ModelSizeProfile profile = new ModelSizeProfile(10, 5, 2, 1);
            assertThat(profile.getLabel()).contains("e10");
        }

        @Test
        @DisplayName("Should produce label with attribute count")
        void shouldProduceLabelWithAttributeCount() {
            ModelSizeProfile profile = new ModelSizeProfile(10, 5, 2, 1);
            assertThat(profile.getLabel()).contains("a5");
        }

        @Test
        @DisplayName("Should produce label with relation count")
        void shouldProduceLabelWithRelationCount() {
            ModelSizeProfile profile = new ModelSizeProfile(10, 5, 2, 1);
            assertThat(profile.getLabel()).contains("r2");
        }

        @Test
        @DisplayName("Should produce label with depth")
        void shouldProduceLabelWithDepth() {
            ModelSizeProfile profile = new ModelSizeProfile(10, 5, 2, 1);
            assertThat(profile.getLabel()).contains("d1");
        }

        @Test
        @DisplayName("SMALL label format should be correct")
        void smallLabelFormat() {
            assertThat(ModelSizeProfile.SMALL.getLabel()).isEqualTo("e10_a5_r2_d1");
        }
    }

    @Nested
    @DisplayName("forEntityCount() factory method")
    class ForEntityCountTests {

        @ParameterizedTest
        @ValueSource(ints = {1, 5, 10, 50, 100, 500, 1000, 2000})
        @DisplayName("Should always produce a valid profile for positive entity counts")
        void shouldProduceValidProfile(int entityCount) {
            ModelSizeProfile profile = ModelSizeProfile.forEntityCount(entityCount);
            assertThat(profile.getEntityCount()).isEqualTo(entityCount);
            assertThat(profile.getAttributesPerEntity()).isGreaterThan(0);
            assertThat(profile.getRelationsPerEntity()).isGreaterThan(0);
            assertThat(profile.getInheritanceDepth()).isGreaterThan(0);
        }

        @Test
        @DisplayName("Small entity count should have depth 1")
        void smallEntityCountHasDepth1() {
            assertThat(ModelSizeProfile.forEntityCount(10).getInheritanceDepth()).isEqualTo(1);
        }

        @Test
        @DisplayName("Medium entity count should have depth 2")
        void mediumEntityCountHasDepth2() {
            assertThat(ModelSizeProfile.forEntityCount(100).getInheritanceDepth()).isEqualTo(2);
        }

        @Test
        @DisplayName("Attributes should be bounded to a max of 20")
        void attributesShouldBeBoundedToMax20() {
            // Very large entity count should not exceed 20 attributes
            assertThat(ModelSizeProfile.forEntityCount(10000).getAttributesPerEntity()).isLessThanOrEqualTo(20);
        }

        @Test
        @DisplayName("Attributes should be at least 3 for any entity count")
        void attributesShouldBeAtLeast3() {
            assertThat(ModelSizeProfile.forEntityCount(1).getAttributesPerEntity()).isGreaterThanOrEqualTo(3);
        }
    }

    @Nested
    @DisplayName("toString() method")
    class ToStringTests {

        @Test
        @DisplayName("Should include entity count")
        void shouldIncludeEntityCount() {
            assertThat(ModelSizeProfile.SMALL.toString()).contains("10");
        }

        @Test
        @DisplayName("Should be non-null and non-empty")
        void shouldBeNonEmpty() {
            assertThat(ModelSizeProfile.MEDIUM.toString()).isNotBlank();
        }
    }
}
