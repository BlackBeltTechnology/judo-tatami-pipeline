package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow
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

import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;

import java.io.File;
import java.net.URI;
import java.util.List;

@Builder(builderMethodName = "defaultWorkflowSetupParameters")
@Getter
public class DefaultWorkflowSetupParameters {

    /**
     * When psmModel is defined psmModelSourceURI is ignored.
     */
    private PsmModel psmModel;

    private URI psmModelSourceURI;

    /**
     * When esmModel is defined esmModelSourceURI is ignored.
     */
    private EsmModel esmModel;

    private URI esmModelSourceURI;

    @Builder.Default
    private Integer stringMaxLength = 65536;

    @NonNull
    private List<String> dialectList;

    @Builder.Default
    private Boolean createSdkJar = true;

    @Builder.Default
    private Boolean compileSdk = true;

    @Builder.Default
    private File sdkOutputDirectory = null;

    @Builder.Default
    private String sdkPackagePrefix = null;

    @Builder.Default
    private Boolean sdkAddSourceToJar = true;

    @Builder.Default
    private Boolean generateSdk = true;

    @Builder.Default
    private Boolean generateSdkInternal = true;

    @Builder.Default
    private Boolean generateSdkGuice = false;

    @Builder.Default
    private Boolean generateSdkSpring = false;

    @Builder.Default
    private Boolean runInParallel = true;

    @Builder.Default
    private Boolean enableMetrics = true;

    @Builder.Default
    private Boolean ignoreEsm2Psm = false;

    @Builder.Default
    private Boolean ignoreEsm2PsmTrace = false;

    @Builder.Default
    private Boolean ignorePsm2Asm = false;

    @Builder.Default
    private Boolean ignorePsm2AsmTrace = false;

    @Builder.Default
    private Boolean ignorePsm2Measure = false;

    @Builder.Default
    private Boolean ignorePsm2MeasureTrace = false;

    @Builder.Default
    private Boolean ignoreAsm2Rdbms = false;

    @Builder.Default
    private Boolean ignoreAsm2RdbmsTrace = false;

    @Builder.Default
    private Boolean ignoreAsm2Keycloak = false;

    @Builder.Default
    private Boolean ignoreAsm2KeycloakTrace = false;

    @Builder.Default
    private Boolean ignoreRdbms2Liquibase = false;

    @Builder.Default
    private Boolean ignoreAsm2Expression = false;

    @Builder.Default
    private Boolean ignoreAsm2Query = false;

    @Builder.Default
    private Boolean ignoreAsm2Script = false;

    @Builder.Default
    private Boolean ignoreScript2Operation = false;

    @Builder.Default
    private Boolean validateModels = false;

    @Builder.Default
    private Boolean generateSdkPayloadValidator = false;

    @Builder.Default
    private Boolean useCache = true;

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

    @Builder.Default
    boolean generateActors = true;

    @Builder.Default
    boolean generateOperations = true;

    @Builder.Default
    boolean generateBehaviours = true;

    @Builder.Default
    boolean generateTransferObjectTypes = true;

    @Builder.Default
    boolean generateDefaultTransferObjectTypes = true;

}
