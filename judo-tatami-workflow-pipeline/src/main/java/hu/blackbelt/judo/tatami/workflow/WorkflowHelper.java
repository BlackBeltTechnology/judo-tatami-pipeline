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

import com.pivovarit.function.ThrowingSupplier;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel;
import hu.blackbelt.judo.meta.rdbms.support.RdbmsModelResourceSupport;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakTransformationTrace;
import hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsTransformationTrace;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReportPredicate;
import hu.blackbelt.judo.tatami.psm.validation.PsmValidationWork;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmWork;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionWork;
import hu.blackbelt.judo.tatami.asm2query.Asm2QueryWork;
import hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakWork;
import hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsWork;
import hu.blackbelt.judo.tatami.asm2script.Asm2ScriptWork;
import hu.blackbelt.judo.tatami.core.workflow.work.NoOpWork;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.esm.validation.EsmValidationWork;
import hu.blackbelt.judo.tatami.esm2psm.Esm2PsmWork;
import hu.blackbelt.judo.tatami.expression.asm.validation.ExpressionValidationOnAsmWork;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmTransformationTrace;
import hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureTransformationTrace;
import hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureWork;
import hu.blackbelt.judo.tatami.rdbms2liquibase.Rdbms2LiquibaseWork;
import hu.blackbelt.judo.tatami.script2operation.Script2OperationWork;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.resource.ResourceSet;

import java.io.InputStream;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.LoadArguments.expressionLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.LoadArguments.keycloakLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel.LoadArguments.liquibaseLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.LoadArguments.measureLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.LoadArguments.psmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.LoadArguments.rdbmsLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbmsDataTypes.support.RdbmsDataTypesModelResourceSupport.registerRdbmsDataTypesMetamodel;
import static hu.blackbelt.judo.meta.rdbmsNameMapping.support.RdbmsNameMappingModelResourceSupport.registerRdbmsNameMappingMetamodel;
import static hu.blackbelt.judo.meta.rdbmsRules.support.RdbmsTableMappingRulesModelResourceSupport.registerRdbmsTableMappingRulesMetamodel;
import static hu.blackbelt.judo.meta.script.runtime.ScriptModel.LoadArguments.scriptLoadArgumentsBuilder;
import static hu.blackbelt.judo.tatami.core.workflow.flow.ConditionalFlow.Builder.aNewConditionalFlow;
import static hu.blackbelt.judo.tatami.core.workflow.flow.SequentialFlow.Builder.aNewSequentialFlow;
import static hu.blackbelt.judo.tatami.script2operation.Script2OperationWork.putOperationStream;
import static java.util.Optional.of;
import static java.util.Optional.ofNullable;

public class WorkflowHelper {
    public static final String MODEL_VERSION_PLACEHOLDER = "$MODEL_VERSION_PLACEHOLDER$";

    final private TransformationContext transformationContext;
    final private WorkflowMetrics workflowMetrics;

    public WorkflowHelper(AbstractTatamiPipelineWorkflow workflow) {
        this.transformationContext = workflow.getTransformationContext();
        this.workflowMetrics = workflow.getMetrics();
    }

    public WorkflowHelper(TransformationContext transformationContext, WorkflowMetrics workflowMetrics) {
        this.transformationContext = transformationContext;
        this.workflowMetrics = workflowMetrics;
    }


    public Model getEsmRoot() {
        EsmModel esmModelWork = transformationContext.getByClass(EsmModel.class)
                .orElseThrow(() -> new IllegalStateException("Cannot find ESM Model in context"));

        return esmModelWork.getEsmModelResourceSupport().getStreamOfEsmNamespaceModel()
                .findFirst().orElseThrow(() -> new IllegalStateException("Cannot find ESM Model element"));
    }

    public hu.blackbelt.judo.meta.psm.namespace.Model getPsmRoot() {
        PsmModel psmModelWork = transformationContext.getByClass(PsmModel.class)
                .orElseThrow(() -> new IllegalStateException("Cannot find PSM Model in context"));

        return psmModelWork.getPsmModelResourceSupport().getStreamOfPsmNamespaceModel()
                .findFirst().orElseThrow(() -> new IllegalStateException("Cannot find PSM Model element"));
    }

    public EPackage getAsmRoot() {
        AsmModel asmModelWork = transformationContext.getByClass(AsmModel.class)
                .orElseThrow(() -> new IllegalStateException("Cannot find ASM Model in context"));

        return new AsmUtils(asmModelWork.getAsmModelResourceSupport().getResourceSet()).getModel()
                .orElseThrow(() -> new IllegalStateException("Could not find ASM root package"));
    }

    public hu.blackbelt.judo.meta.rdbms.RdbmsModel getRdbmsRoot(String dialect) {
        RdbmsModel rdbmsModelWork = transformationContext.get(RdbmsModel.class, "rdbms:" + dialect)
                .orElseThrow(() -> new IllegalStateException("Cannot find RDBMS Model in context"));

        return rdbmsModelWork.getRdbmsModelResourceSupport().getStreamOfRdbmsRdbmsModel().findFirst()
                .orElseThrow(() -> new IllegalStateException("Could not find RDBMS model element"));
    }

    public void loadEsmModel(final EsmModel esmModel,
                             final URI esmModelSourceURI, final String modelVersion) {

        if (esmModel == null && esmModelSourceURI == null) {
            return;
        }

        transformationContext.put(ofNullable(esmModel).orElseGet(
                ThrowingSupplier.sneaky(() -> EsmModel.loadEsmModel(esmLoadArgumentsBuilder()
                        .inputStream(
                                of(esmModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("esmModel or esmModelSourceUri have to be defined"))
                                        .toURL().openStream())))));
        Model model = getEsmRoot();
        transformationContext.setModelName(model.getName());
        if (model.getVersion().equals(MODEL_VERSION_PLACEHOLDER)) {
            model.setVersion(normalizeVersion(modelVersion));
        }
    }

    public void loadPsmModel(final PsmModel psmModel,
                             final URI psmModelSourceURI, final String modelVersion) {

        if (psmModel == null && psmModelSourceURI == null) {
            return;
        }
        transformationContext.put(ofNullable(psmModel).orElseGet(
                ThrowingSupplier.sneaky(() -> PsmModel.loadPsmModel(psmLoadArgumentsBuilder()
                        .inputStream(
                                of(psmModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("psmModel or psmModelSourceUri have to be defined"))
                                        .toURL().openStream())))));
        hu.blackbelt.judo.meta.psm.namespace.Model model = getPsmRoot();
        transformationContext.setModelName(model.getName());
        if (model.getVersion().equals(MODEL_VERSION_PLACEHOLDER)) {
            model.setVersion(normalizeVersion(modelVersion));
        }
    }

    public void loadScriptModel(final String modelName,
                             final ScriptModel scriptModel,
                             final URI scriptModelSourceURI) {

        if (scriptModel == null && scriptModelSourceURI == null) {
            return;
        }
        transformationContext.put(ofNullable(scriptModel).orElseGet(
                ThrowingSupplier.sneaky(() -> ScriptModel.loadScriptModel(scriptLoadArgumentsBuilder()
                        .inputStream(
                                of(scriptModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("scriptModel or scriptModelSourceURI have to be defined"))
                                        .toURL().openStream())
                        .name(modelName)))));
    }

    public void loadAsmModel(final String modelName,
                             final AsmModel asmModel,
                             final URI asmModelSourceURI,
                             final Psm2AsmTransformationTrace psm2AsmTransformationTrace,
                             final URI psm2AsmTransformationTraceSourceURI) {

        if (asmModel == null && asmModelSourceURI == null) {
            return;
        }

        transformationContext.put(ofNullable(asmModel).orElseGet(
                ThrowingSupplier.sneaky(() -> AsmModel.loadAsmModel(asmLoadArgumentsBuilder()
                        .inputStream(
                                of(asmModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("asmModel or asmModelSourceUri have to be defined"))
                                        .toURL().openStream())))));

        Optional<PsmModel> psmModelFromContext = transformationContext.getByClass(PsmModel.class);

        AsmModel asmModelFromContext = transformationContext.getByClass(AsmModel.class).get();

        transformationContext.put(ofNullable(psm2AsmTransformationTrace).orElseGet(
                ThrowingSupplier.sneaky(() -> Psm2AsmTransformationTrace.fromModelsAndTrace(
                                        modelName,
                                        psmModelFromContext.orElseThrow(() ->
                                                new IllegalArgumentException("psmModel have to be defined")),
                                        asmModelFromContext,
                                        of(psm2AsmTransformationTraceSourceURI).orElseThrow(() ->
                                                new IllegalArgumentException("psm2AsmTransformationTrace or psm2AsmTransformationTraceSourceURI have to be defined"))
                                                .toURL().openStream()))));
    }

    public void loadMeasureModel(final String modelName,
                                 final MeasureModel measureModel,
                                 final URI measureModelSourceURI,
                                 final Psm2MeasureTransformationTrace psm2MeasureTransformationTrace,
                                 final URI psm2MeasureTransformationTraceSourceURI) {

        if (measureModel == null && measureModelSourceURI == null) {
            return;
        }

        transformationContext.put(ofNullable(measureModel).orElseGet(
                ThrowingSupplier.sneaky(() -> MeasureModel.loadMeasureModel(measureLoadArgumentsBuilder()
                        .inputStream(
                                of(measureModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("measureModel or measureModelSourceURI have to be defined"))
                                        .toURL().openStream())
                        .name(modelName)))));

        Optional<PsmModel> psmModelFromContext = transformationContext.getByClass(PsmModel.class);

        MeasureModel measureModelFromContext = transformationContext.getByClass(MeasureModel.class).get();

        transformationContext.put(ofNullable(psm2MeasureTransformationTrace).orElseGet(
                ThrowingSupplier.sneaky(() -> Psm2MeasureTransformationTrace.fromModelsAndTrace(
                        modelName,
                        psmModelFromContext.orElseThrow(() ->
                                new IllegalArgumentException("psmModel have to be defined")),
                        measureModelFromContext,
                        of(psm2MeasureTransformationTraceSourceURI).orElseThrow(() ->
                                new IllegalArgumentException("psm2MeasureTransformationTrace or psm2MeasureTransformationTraceSourceURI have to be defined"))
                                .toURL().openStream()))));
    }

    public void loadExpressionModel(final String modelName,
                                    final ExpressionModel expressionModel,
                                    final URI expressionModelSourceURI) {

        if (expressionModel == null && expressionModelSourceURI == null) {
            return;
        }
        transformationContext.put(ofNullable(expressionModel).orElseGet(
                ThrowingSupplier.sneaky(() -> ExpressionModel.loadExpressionModel(expressionLoadArgumentsBuilder()
                        .inputStream(
                                of(expressionModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("expressionModel or expressionModelSourceUri have to be defined"))
                                        .toURL().openStream())
                        .name(modelName)))));
    }

    public void loadKeycloakModel(final String modelName,
                                  final KeycloakModel keycloakModel,
                                  final URI keycloakModelSourceURI,
                                  final Asm2KeycloakTransformationTrace asm2KeycloakTransformationTrace,
                                  final URI asm2KeycloakTransformationTraceSourceURI) {

        if (keycloakModel == null && keycloakModelSourceURI == null) {
            return;
        }

        transformationContext.put(ofNullable(keycloakModel).orElseGet(
                ThrowingSupplier.sneaky(() -> KeycloakModel.loadKeycloakModel(keycloakLoadArgumentsBuilder()
                        .inputStream(
                                of(keycloakModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("keycloakModel or keycloakModelSourceURI have to be defined"))
                                        .toURL().openStream())
                        .name(modelName)))));

        Optional<AsmModel> asmModelFromContext = transformationContext.getByClass(AsmModel.class);

        KeycloakModel keycloakModelFromContext = transformationContext.getByClass(KeycloakModel.class).get();

        transformationContext.put(ofNullable(asm2KeycloakTransformationTrace).orElseGet(
                ThrowingSupplier.sneaky(() -> Asm2KeycloakTransformationTrace.fromModelsAndTrace(
                        modelName,
                        asmModelFromContext.orElseThrow(() ->
                                new IllegalArgumentException("psmModel have to be defined")),
                        keycloakModelFromContext,
                        of(asm2KeycloakTransformationTraceSourceURI).orElseThrow(() ->
                                new IllegalArgumentException("asm2KeycloakTransformationTrace or asm2KeycloakTransformationTraceSourceURI have to be defined"))
                                .toURL().openStream()))));
    }

    public void loadRdbmsModel(final String modelName,
                               final String dialect,
                               final RdbmsModel rdbmsModel,
                               final URI rdbmsModelSourceURI,
                               final Asm2RdbmsTransformationTrace asm2RdbmsTransformationTrace,
                               final URI asm2RdbmsTransformationTraceSourceURI) {

        if (rdbmsModel == null && rdbmsModelSourceURI == null) {
            return;
        }

        ResourceSet resourceSet = RdbmsModelResourceSupport.createRdbmsResourceSet();
        registerRdbmsNameMappingMetamodel(resourceSet);
        registerRdbmsDataTypesMetamodel(resourceSet);
        registerRdbmsTableMappingRulesMetamodel(resourceSet);
        transformationContext.put("rdbms:" + dialect, ofNullable(rdbmsModel).orElseGet(
                ThrowingSupplier.sneaky(() -> RdbmsModel.loadRdbmsModel(rdbmsLoadArgumentsBuilder()
                        .resourceSet(resourceSet)
                        .inputStream(
                                of(rdbmsModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("asmModel or asmModelSourceUri have to be defined"))
                                        .toURL().openStream())))));

        Optional<AsmModel> asmModelFromContext = transformationContext.getByClass(AsmModel.class);

        RdbmsModel rdbmsModelFromContext = transformationContext.get(RdbmsModel.class, "rdbms:" + dialect).get();

        transformationContext.put("asm2rdbmstrace:" + dialect, ofNullable(asm2RdbmsTransformationTrace).orElseGet(
                ThrowingSupplier.sneaky(() -> Asm2RdbmsTransformationTrace.fromModelsAndTrace(
                        modelName,
                        asmModelFromContext.orElseThrow(() ->
                                new IllegalArgumentException("asmModel have to be defined")),
                        rdbmsModelFromContext,
                        of(asm2RdbmsTransformationTraceSourceURI).orElseThrow(() ->
                                new IllegalArgumentException("asm2RdbmsTransformationTrace or asm2RdbmsTransformationTraceSourceURI have to be defined"))
                                .toURL().openStream()))));
    }

    public void loadLiquibaseModel(final String modelName,
                                   final String dialect,
                                   final LiquibaseModel liquibaseModel,
                                   final URI liquibaseModelSourceURI) {

        if (liquibaseModel == null && liquibaseModelSourceURI == null) {
            return;
        }
        transformationContext.put("liquibase:" + dialect, ofNullable(liquibaseModel).orElseGet(
                ThrowingSupplier.sneaky(() -> LiquibaseModel.loadLiquibaseModel(liquibaseLoadArgumentsBuilder()
                        .inputStream(
                                of(liquibaseModelSourceURI).orElseThrow(() ->
                                        new IllegalArgumentException("liquibaseModel or liquibaseModelSourceURI have to be defined"))
                                        .toURL().openStream())
                        .name(modelName)))));
    }

    public void loadScriptOperation(final InputStream scriptOperation,
                             final URI scriptOperationSourceURI) {

        if (scriptOperation == null && scriptOperationSourceURI == null) {
            return;
        }

        putOperationStream(transformationContext, ofNullable(scriptOperation).orElseGet(
                ThrowingSupplier.sneaky(() -> of(scriptOperationSourceURI).orElseThrow(() ->
                        new IllegalArgumentException("scriptOperation or scriptOperationSourceURI have to be defined"))
                        .toURL().openStream())));
    }


    public Work createEsmValidateWork() {
        return aNewConditionalFlow()
                .named("Conditional when Esm model exists then Execute EsmValidation")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(EsmModel.class), "Verify ESM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        new EsmValidationWork(transformationContext).withMetricsCollector(workflowMetrics))
                .otherwise(new NoOpWork())
                .build();
    }

    public Work createPsmValidateWork() {
        return aNewConditionalFlow()
                .named("Conditional when Psm model exists then Execute PsmValidation")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(PsmModel.class), "Verify PSM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        new PsmValidationWork(transformationContext).withMetricsCollector(workflowMetrics))
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> esm2PsmOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(PsmModel.class);
    }

    public Work createEsm2PsmWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Esm model exists then Execute Esm2Psm")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(EsmModel.class), "Verify ESM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Esm2Psm")
                                .execute(
                                        new Esm2PsmWork(transformationContext).withMetricsCollector(workflowMetrics),
                                        new CheckWork(esm2PsmOutputPredicate(), "Verify ESM2PSM output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> psm2MeasureOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(MeasureModel.class) &&
                transformationContext.transformationContextVerifier.verifyClassPresent(Psm2MeasureTransformationTrace.class);
    }

    public Work createPsm2MeasureWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Psm model exists then Execute Psm2Measure")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(PsmModel.class), "Verify PSM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Psm2Measure")
                                .execute(
                                        new Psm2MeasureWork(transformationContext).withMetricsCollector(workflowMetrics),
                                        new CheckWork(psm2MeasureOutputPredicate(), "Verify PSM2Measure output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> psm2AsmOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(AsmModel.class) &&
                transformationContext.transformationContextVerifier.verifyClassPresent(Psm2AsmTransformationTrace.class);
    }

    public Work createPsm2AsmWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Psm model exists then Execute Psm2Asm")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(PsmModel.class), "Verify PSM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Psm2Asm")
                                .execute(
                                        new Psm2AsmWork(transformationContext).withMetricsCollector(workflowMetrics),
                                        new CheckWork(psm2AsmOutputPredicate(), "Verify PSM2ASM output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> asm2ExpressionOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(ExpressionModel.class);
    }

    public Work createAsm2ExpressionWork(boolean validateExpression) {
        return     aNewConditionalFlow()
                .named("Conditional when Asm model exists then Execute Asm2Expression")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(AsmModel.class), "Verify ASM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Asm2Expression")
                                .execute(
                                        aNewSequentialFlow().named("").execute(
                                                Stream.of(
                                                        Optional.of(new Asm2ExpressionWork(transformationContext).withMetricsCollector(workflowMetrics)),
                                                        validateExpression ? Optional.of(new ExpressionValidationOnAsmWork(transformationContext).withMetricsCollector(workflowMetrics)) : Optional.empty()
                                                ).filter(Optional::isPresent).map(Optional::get).toArray(Work[]::new)
                                        ).build(),
                                        new CheckWork(asm2ExpressionOutputPredicate(), "Verify ASM2Expression output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    /**
     * True when a {@link QueryModel} is already in the context (preloaded or built): the query stage is skipped.
     */
    public Supplier<Boolean> asm2QueryOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(QueryModel.class);
    }

    /**
     * The query stage. It builds the {@link QueryModel} from the expression model {@code Asm2ExpressionWork} created in
     * this run. Without such an expression model {@link Asm2QueryWork} skips with a WARN and puts nothing into the
     * context, so there is no output check here.
     */
    public Work createAsm2QueryWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Asm model exists then Execute Asm2Query")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(AsmModel.class), "Verify ASM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(new Asm2QueryWork(transformationContext).withMetricsCollector(workflowMetrics))
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> asm2ScriptOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(ScriptModel.class);
    }
    public Work createAsm2ScriptWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Asm model exists then Execute Asm2Script")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(AsmModel.class), "Verify ASM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Asm2Script")
                                .execute(
                                        new Asm2ScriptWork(transformationContext).withMetricsCollector(workflowMetrics),
                                        new CheckWork(asm2ScriptOutputPredicate(), "Verify ASM2Script output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> asm2KeycloakOutputPredicate() {
        return () -> transformationContext.transformationContextVerifier.verifyClassPresent(KeycloakModel.class) &&
                transformationContext.transformationContextVerifier.verifyClassPresent(Asm2KeycloakTransformationTrace.class);
    }

    public Work createAsm2KeycloakWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Asm model exists then Execute Asm2Keycloak")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(AsmModel.class), "Verify ASM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Asm2Keycloak")
                                .execute(
                                        new Asm2KeycloakWork(transformationContext).withMetricsCollector(workflowMetrics),
                                        new CheckWork(asm2KeycloakOutputPredicate(), "Verify ASM2Keycloak output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> script2OperationOutputPredicate() {
        return () -> Script2OperationWork.verifyOperationStream(transformationContext);
    }

    public Work createScript2OperationWork() {
        return     aNewConditionalFlow()
                .named("Conditional when Script model exists then Execute Script2Operation")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(ScriptModel.class), "Verify Script model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Script2Operation")
                                .execute(
                                        new Script2OperationWork(transformationContext).withMetricsCollector(workflowMetrics),
                                        new CheckWork(script2OperationOutputPredicate(), "Verify Script2Operation output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> asm2RdbmsOutputPredicate(String dialect) {
        return () -> transformationContext.transformationContextVerifier.verifyKeyPresent(RdbmsModel.class, "rdbms:" + dialect) &&
                transformationContext.transformationContextVerifier.verifyKeyPresent(Asm2RdbmsTransformationTrace.class, "asm2rdbmstrace:" + dialect);
    }

    public Work createAsm2RdbmsWork(String dialect, boolean ignoreLiquibase) {
        return     aNewConditionalFlow()
                .named("Conditional when Asm model exists then Execute Asm2Rdbms")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyClassPresent(AsmModel.class), "Verify ASM model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Asm2Rdbms")
                                .execute(
                                        new Asm2RdbmsWork(transformationContext, dialect).withMetricsCollector(workflowMetrics),
                                        new CheckWork(asm2RdbmsOutputPredicate(dialect), "Verify ASM2Rdbms output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public Supplier<Boolean> rdbms2LiquibaseOutputPredicate(String dialect) {
        return () -> transformationContext.transformationContextVerifier.verifyKeyPresent(LiquibaseModel.class, "liquibase:" + dialect);
    }

    public Work createRdbms2LiquibaseWork(String dialect) {
        return     aNewConditionalFlow()
                .named("Conditional when Rdbms model exists then Execute Rdbms2Liquibase")
                .execute(new CheckWork(() -> transformationContext.transformationContextVerifier.verifyKeyPresent(RdbmsModel.class, "rdbms:" + dialect), "Verify RDBMS model is presented"))
                .when(WorkReportPredicate.COMPLETED)
                .then(
                        aNewSequentialFlow()
                                .named("Execute Rdbms2Liquibase")
                                .execute(
                                        new Rdbms2LiquibaseWork(transformationContext, dialect).withMetricsCollector(workflowMetrics),
                                        new CheckWork(rdbms2LiquibaseOutputPredicate(dialect), "Verify RDBMS2Liquibase output is presented")
                                )
                                .build()
                )
                .otherwise(new NoOpWork())
                .build();
    }

    public <T> Stream<T> getStreamOf(ResourceSet resourceSet, final Class<T> clazz) {
        final Iterable<Notifier> contents = resourceSet::getAllContents;
        return StreamSupport.stream(contents.spliterator(), false)
                .filter(e -> clazz.isAssignableFrom(e.getClass())).map(e -> (T) e);
    }

    public String normalizeVersion(String version) {
        String calculatedModelVersion = version;
        // All snapshot replaced to timestamped version
        if (calculatedModelVersion == null || calculatedModelVersion.trim().equals("")) {
            calculatedModelVersion = "1.0.0." + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + "_SNAPSHOT";
        } else if (calculatedModelVersion.endsWith("-SNAPSHOT")) {
            calculatedModelVersion = calculatedModelVersion.replace("-SNAPSHOT", "." +
                    new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + "_SNAPSHOT");
        }
        return calculatedModelVersion;
    }

}
