package hu.blackbelt.judo.tatami.workflow.pipeline;

/*-
 * #%L
 * Judo :: Tatami :: Workflow Pipeline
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
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;
import lombok.Singular;

import java.util.List;

/**
 * Configuration parameters for both EpsilonPipelineWorkflow and ZetaPipelineWorkflow.
 * Source model fields (esmModel, esmModelSourceURI) are on the concrete pipeline classes.
 */
@Builder(builderMethodName = "pipelineParameters")
@Getter
public class PipelineParameters {

    // --- Stage ignore flags ---

    @Builder.Default
    private Boolean validateModels = false;

    @Builder.Default
    private Boolean ignoreEsm2Psm = false;

    @Builder.Default
    private Boolean ignorePsm2Asm = false;

    @Builder.Default
    private Boolean ignorePsm2Measure = false;

    @Builder.Default
    private Boolean ignoreAsm2Rdbms = false;

    @Builder.Default
    private Boolean ignoreAsm2Keycloak = false;

    @Builder.Default
    private Boolean ignoreRdbms2Liquibase = false;

    @Builder.Default
    private Boolean ignoreAsm2Expression = false;

    /** The query stage ({@code asm2query}); needs the expression model created in the same run. */
    @Builder.Default
    private Boolean ignoreAsm2Query = false;

    @Builder.Default
    private Boolean ignoreAsm2Script = false;

    @Builder.Default
    private Boolean ignoreScript2Operation = false;

    @Builder.Default
    private Boolean ignoreEsm2Ui = false;

    // --- Model version ---

    /**
     * Raw (un-normalized) configured model version; {@code null} or blank means unset. It replaces the ESM
     * placeholder version through {@code ModelVersions.normalize} (see {@code AbstractPipelineWorkflow}).
     */
    private String modelVersion;

    // --- RDBMS dialects ---

    @NonNull
    @Singular("dialect")
    private List<String> dialectList;

    // --- ESM2PSM generation options ---

    @Builder.Default
    private Integer stringMaxLength = 65536;

    @Builder.Default
    private boolean generateActors = true;

    @Builder.Default
    private boolean generateOperations = true;

    @Builder.Default
    private boolean generateBehaviours = true;

    @Builder.Default
    private boolean generateTransferObjectTypes = true;

    @Builder.Default
    private boolean generateDefaultTransferObjectTypes = true;

    // --- RDBMS naming config ---

    @Builder.Default
    private Boolean rdbmsCreateSimpleName = false;

    @Builder.Default
    private Integer rdbmsNameSize = -1;

    @Builder.Default
    private Integer rdbmsShortNameSize = -1;

    @Builder.Default
    private Integer rdbmsTableNameMaxSize = -1;

    @Builder.Default
    private Integer rdbmsColumnMaxNameSize = -1;

    @Builder.Default
    private String rdbmsTablePrefix = "T_";

    @Builder.Default
    private String rdbmsColumnPrefix = "C_";

    @Builder.Default
    private String rdbmsForeignKeyPrefix = "FK_";

    @Builder.Default
    private String rdbmsInverseForeignKeyPrefix = "FK_INV_";

    @Builder.Default
    private String rdbmsJunctionTablePrefix = "J_";

    // --- Execution options ---

    @Builder.Default
    private Boolean enableMetrics = true;

    @Builder.Default
    private Boolean runInParallel = true;

    @Builder.Default
    private Boolean useCache = true;

    // --- Generator Work configurations ---

    @Singular("generator")
    private List<GeneratorWorkConfig> generators;

}
