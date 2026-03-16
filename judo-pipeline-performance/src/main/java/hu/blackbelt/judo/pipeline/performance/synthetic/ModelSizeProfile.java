package hu.blackbelt.judo.pipeline.performance.synthetic;

/*-
 * #%L
 * Judo :: Pipeline :: Performance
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

/**
 * Configuration profile for synthetic model generation.
 * <p>
 * Controls the size and complexity of generated models for benchmarking.
 */
public final class ModelSizeProfile {

    /** Small model — 10 entities, 5 attributes, 2 relations */
    public static final ModelSizeProfile SMALL = new ModelSizeProfile(10, 5, 2, 1);

    /** Medium model — 100 entities, 10 attributes, 5 relations */
    public static final ModelSizeProfile MEDIUM = new ModelSizeProfile(100, 10, 5, 2);

    /** Large model — 500 entities, 15 attributes, 8 relations */
    public static final ModelSizeProfile LARGE = new ModelSizeProfile(500, 15, 8, 3);

    /** Extra-large model — 1000 entities, 20 attributes, 10 relations */
    public static final ModelSizeProfile XLARGE = new ModelSizeProfile(1000, 20, 10, 4);

    private final int entityCount;
    private final int attributesPerEntity;
    private final int relationsPerEntity;
    private final int inheritanceDepth;

    public ModelSizeProfile(int entityCount, int attributesPerEntity,
                            int relationsPerEntity, int inheritanceDepth) {
        if (entityCount <= 0) throw new IllegalArgumentException("entityCount must be > 0");
        if (attributesPerEntity < 0) throw new IllegalArgumentException("attributesPerEntity must be >= 0");
        if (relationsPerEntity < 0) throw new IllegalArgumentException("relationsPerEntity must be >= 0");
        if (inheritanceDepth < 0) throw new IllegalArgumentException("inheritanceDepth must be >= 0");

        this.entityCount = entityCount;
        this.attributesPerEntity = attributesPerEntity;
        this.relationsPerEntity = relationsPerEntity;
        this.inheritanceDepth = inheritanceDepth;
    }

    public int getEntityCount() { return entityCount; }
    public int getAttributesPerEntity() { return attributesPerEntity; }
    public int getRelationsPerEntity() { return relationsPerEntity; }
    public int getInheritanceDepth() { return inheritanceDepth; }

    /**
     * Returns a label for this profile suitable for use in reports and test names.
     */
    public String getLabel() {
        return "e" + entityCount + "_a" + attributesPerEntity
            + "_r" + relationsPerEntity + "_d" + inheritanceDepth;
    }

    /**
     * Builds a profile for a given entity count using reasonable defaults.
     */
    public static ModelSizeProfile forEntityCount(int entityCount) {
        int attrs = Math.min(20, Math.max(3, entityCount / 10));
        int rels = Math.min(10, Math.max(1, entityCount / 20));
        int depth = entityCount <= 10 ? 1 : entityCount <= 100 ? 2 : entityCount <= 500 ? 3 : 4;
        return new ModelSizeProfile(entityCount, attrs, rels, depth);
    }

    @Override
    public String toString() {
        return "ModelSizeProfile{entities=" + entityCount + ", attributes=" + attributesPerEntity
            + ", relations=" + relationsPerEntity + ", depth=" + inheritanceDepth + "}";
    }
}
