package hu.blackbelt.judo.pipeline.testing.comparison;

/*-
 * #%L
 * Judo :: Pipeline :: Testing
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

import java.util.Objects;

/**
 * Describes a single difference found between ETL and Zeta model outputs.
 */
public final class ModelDifference {

    /**
     * The kind of difference detected.
     */
    public enum DifferenceKind {
        /** An element exists in the ETL output but is missing from the Zeta output. */
        MISSING_IN_ZETA,
        /** An element exists in the Zeta output but was not in the ETL output. */
        EXTRA_IN_ZETA,
        /** An attribute value differs between ETL and Zeta outputs. */
        ATTRIBUTE_VALUE_DIFFERENT,
        /** A reference target differs between ETL and Zeta outputs. */
        REFERENCE_DIFFERENT
    }

    private final DifferenceKind kind;
    private final String elementPath;
    private final String attributeName;
    private final String etlValue;
    private final String zetaValue;

    private ModelDifference(Builder builder) {
        this.kind = builder.kind;
        this.elementPath = builder.elementPath;
        this.attributeName = builder.attributeName;
        this.etlValue = builder.etlValue;
        this.zetaValue = builder.zetaValue;
    }

    public DifferenceKind getKind() { return kind; }
    public String getElementPath() { return elementPath; }
    public String getAttributeName() { return attributeName; }
    public String getEtlValue() { return etlValue; }
    public String getZetaValue() { return zetaValue; }

    @Override
    public String toString() {
        return switch (kind) {
            case MISSING_IN_ZETA -> "MISSING_IN_ZETA: " + elementPath;
            case EXTRA_IN_ZETA -> "EXTRA_IN_ZETA: " + elementPath;
            case ATTRIBUTE_VALUE_DIFFERENT ->
                "ATTRIBUTE_DIFF: " + elementPath + "." + attributeName
                + " (ETL=" + etlValue + ", ZETA=" + zetaValue + ")";
            case REFERENCE_DIFFERENT ->
                "REF_DIFF: " + elementPath + "." + attributeName
                + " (ETL=" + etlValue + ", ZETA=" + zetaValue + ")";
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ModelDifference that)) return false;
        return kind == that.kind
            && Objects.equals(elementPath, that.elementPath)
            && Objects.equals(attributeName, that.attributeName)
            && Objects.equals(etlValue, that.etlValue)
            && Objects.equals(zetaValue, that.zetaValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, elementPath, attributeName, etlValue, zetaValue);
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private DifferenceKind kind;
        private String elementPath;
        private String attributeName;
        private String etlValue;
        private String zetaValue;

        public Builder kind(DifferenceKind kind) { this.kind = kind; return this; }
        public Builder elementPath(String path) { this.elementPath = path; return this; }
        public Builder attributeName(String name) { this.attributeName = name; return this; }
        public Builder etlValue(String value) { this.etlValue = value; return this; }
        public Builder zetaValue(String value) { this.zetaValue = value; return this; }

        public ModelDifference missingInZeta(String elementPath) {
            this.kind = DifferenceKind.MISSING_IN_ZETA;
            this.elementPath = elementPath;
            return build();
        }

        public ModelDifference extraInZeta(String elementPath) {
            this.kind = DifferenceKind.EXTRA_IN_ZETA;
            this.elementPath = elementPath;
            return build();
        }

        public ModelDifference attributeDiff(String elementPath, String attr, String etl, String zeta) {
            this.kind = DifferenceKind.ATTRIBUTE_VALUE_DIFFERENT;
            this.elementPath = elementPath;
            this.attributeName = attr;
            this.etlValue = etl;
            this.zetaValue = zeta;
            return build();
        }

        public ModelDifference build() {
            Objects.requireNonNull(kind, "DifferenceKind is required");
            return new ModelDifference(this);
        }
    }
}
