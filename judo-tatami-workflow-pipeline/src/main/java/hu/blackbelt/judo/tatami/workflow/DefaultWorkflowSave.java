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

import com.pivovarit.function.ThrowingConsumer;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.keycloak.Realm;
import hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel;
import hu.blackbelt.judo.meta.keycloak.runtime.exporter.KeycloakConfigurationExporter;
import hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.psm.runtime.PsmModel;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.meta.script.runtime.ScriptModel;
import hu.blackbelt.judo.meta.ui.runtime.UiModel;
import hu.blackbelt.judo.tatami.asm2keycloak.Asm2KeycloakTransformationTrace;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import hu.blackbelt.judo.tatami.client.workflow.DefaultClientWorkflowSave;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.esm2psm.Esm2PsmTransformationTrace;
import hu.blackbelt.judo.tatami.psm2asm.Psm2AsmTransformationTrace;
import hu.blackbelt.judo.tatami.psm2measure.Psm2MeasureTransformationTrace;
import hu.blackbelt.judo.tatami.script2operation.Script2OperationWork;

import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.SaveArguments.asmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.SaveArguments.expressionSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.keycloak.runtime.KeycloakModel.SaveArguments.keycloakSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseModel.SaveArguments.liquibaseSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.liquibase.runtime.LiquibaseNamespaceFixUriHandler.fixUriOutputStream;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.SaveArguments.measureSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.psm.runtime.PsmModel.SaveArguments.psmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.rdbms.runtime.RdbmsModel.SaveArguments.rdbmsSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.script.runtime.ScriptModel.SaveArguments.scriptSaveArgumentsBuilder;
import static hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsWork.getAsm2RdbmsTrace;
import static hu.blackbelt.judo.tatami.asm2rdbms.Asm2RdbmsWork.getRdbmsModel;
import static hu.blackbelt.judo.tatami.rdbms2liquibase.Rdbms2LiquibaseWork.getLiquibaseModel;
import static hu.blackbelt.judo.tatami.workflow.ThrowingCosumerWrapper.executeWrapper;

@Slf4j
public class DefaultWorkflowSave {

    private static final boolean VALIDATE_MODELS_ON_SAVE = false; // do not validate models on save

    public static void saveModels(TransformationContext transformationContext, File dest, List<String> dialectList) {
        saveModels(true, transformationContext, dest, dialectList);
    }

    public static void saveModels(boolean catchError, TransformationContext transformationContext, File dest, List<String> dialectList) {

        if (!dest.exists()) {
            throw new IllegalArgumentException("Destination doesn't exist!");
        }
        if (!dest.isDirectory()) {
            throw new IllegalArgumentException("Destination is not a directory!");
        }

        if (transformationContext.getByClass(EsmModel.class).isEmpty()) {
            log.warn("Saving models: no ESM model in transformation context (the pipeline did not load one into it); "
                    + "the model files are named '{}-*'", transformationContext.getModelName());
        }

        transformationContext.getByClass(EsmModel.class).ifPresent(executeWrapper(catchError, (m) ->
                m.saveEsmModel(esmSaveArgumentsBuilder()
                        .validateModel(VALIDATE_MODELS_ON_SAVE)
                        .file(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-esm.model"))))));

        saveUiModel(transformationContext, dest);

        transformationContext.getByClass(PsmModel.class).ifPresent(executeWrapper(catchError, (m) ->
                m.savePsmModel(psmSaveArgumentsBuilder()
                        .validateModel(VALIDATE_MODELS_ON_SAVE)
                        .file(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-psm.model"))))));

        // Digests of the files written in this call: the query model artifact stamps them (see below).
        final AtomicReference<String> asmDigest = new AtomicReference<>();
        final AtomicReference<String> measureDigest = new AtomicReference<>();
        final AtomicReference<String> expressionDigest = new AtomicReference<>();
        final File queryFile = new File(dest, transformationContext.getModelName() + QueryModelPersistence.QUERY_SUFFIX);
        final boolean asmPresent = transformationContext.getByClass(AsmModel.class).isPresent();

        transformationContext.getByClass(AsmModel.class).ifPresent(executeWrapper(catchError, (m) -> {
            final File file = deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-asm.model"));
            m.saveAsmModel(asmSaveArgumentsBuilder()
                    .validateModel(VALIDATE_MODELS_ON_SAVE)
                    .file(file));
            asmDigest.set(digest(file));
        }));

        transformationContext.getByClass(MeasureModel.class).ifPresent(executeWrapper(catchError, (m) -> {
            final File file = deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-measure.model"));
            m.saveMeasureModel(measureSaveArgumentsBuilder()
                    .validateModel(VALIDATE_MODELS_ON_SAVE)
                    .file(file));
            measureDigest.set(digest(file));
        }));

        dialectList.forEach(dialect -> getRdbmsModel(transformationContext, dialect)
                .ifPresent(executeWrapper(catchError, (m) -> m.saveRdbmsModel(rdbmsSaveArgumentsBuilder().validateModel(VALIDATE_MODELS_ON_SAVE)
                        .file(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "rdbms_" + dialect + ".model")))))));

        transformationContext.getByClass(ExpressionModel.class).ifPresent(executeWrapper(catchError, (m) -> {
            final File file = deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-expression.model"));
            m.saveExpressionModel(expressionSaveArgumentsBuilder()
                    .validateModel(VALIDATE_MODELS_ON_SAVE)
                    .file(file));
            expressionDigest.set(digest(file));
        }));

        transformationContext.getByClass(ScriptModel.class).ifPresent(executeWrapper(catchError, (m) ->
                m.saveScriptModel(scriptSaveArgumentsBuilder()
                        .validateModel(VALIDATE_MODELS_ON_SAVE)
                        .file(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-script.model"))))));

        transformationContext.getByClass(KeycloakModel.class).ifPresent(executeWrapper(catchError, (m) ->
                m.saveKeycloakModel(keycloakSaveArgumentsBuilder()
                        .validateModel(VALIDATE_MODELS_ON_SAVE)
                        .file(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-keycloak.model"))))));

        transformationContext.getByClass(KeycloakModel.class)
                .ifPresent(executeWrapper(catchError, (m) -> m.getResourceSet().getResource(m.getUri(), false).getContents().stream()
                        .forEach(realm ->
                            new KeycloakConfigurationExporter((Realm) realm)
                                    .writeConfigurationToFile(deleteFileIfExists(
                                            new File(dest, transformationContext.getModelName() + "-" + ((Realm) realm).getRealm() + "-keycloak.json"))))));

        dialectList.forEach(dialect -> getLiquibaseModel(transformationContext, dialect)
                .ifPresent(executeWrapper(catchError,
                        (m) -> saveFixedLiquibaseModel(m, new FileOutputStream(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "liquibase_" + dialect + ".changelog.xml")))))));

        transformationContext.getByClass(Esm2PsmTransformationTrace.class).ifPresent(executeWrapper(catchError, (m) ->
                m.save(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "esm2psm.model")))));

        transformationContext.getByClass(Psm2AsmTransformationTrace.class).ifPresent(executeWrapper(catchError, (m) ->
            m.save(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "psm2asm.model")))));

        transformationContext.getByClass(Psm2MeasureTransformationTrace.class).ifPresent(executeWrapper(catchError, (m) ->
            m.save(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "psm2measure.model")))));

        dialectList.forEach(dialect -> getAsm2RdbmsTrace(transformationContext, dialect)
                .ifPresent(executeWrapper(catchError, (m) -> m.save(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "asm2rdbms_" + dialect + ".model"))))));

        transformationContext.getByClass(Asm2KeycloakTransformationTrace.class).ifPresent(executeWrapper(catchError, (m) ->
                m.save(deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "asm2keycloak.model")))));

        Script2OperationWork.getOperationStream(transformationContext).ifPresent(executeWrapper(catchError, (m) -> {
            Files.copy(m, deleteFileIfExists(new File(dest, transformationContext.getModelName() + "-" + "script2operation.jar")).toPath());
            m.close();
        }));

        // The query model is saved LAST: it stamps the digests of the ASM, measure and expression files written above,
        // and refers to the ASM and expression files by name. It is written only next to an expression file saved in this
        // call. A run that rewrites the ASM without writing the query model removes the artifact left by an earlier run,
        // because it would describe the replaced ASM. A run that writes no ASM leaves it alone.
        if (asmPresent) {
            saveQueryModel(catchError, transformationContext, queryFile, asmDigest.get(), measureDigest.get(), expressionDigest.get());
        }
    }

    private static void saveQueryModel(boolean catchError, TransformationContext transformationContext, File queryFile,
                                       String asmDigest, String measureDigest, String expressionDigest) {
        final java.util.Optional<QueryModel> queryModel = transformationContext.getByClass(QueryModel.class);
        final boolean measureUnsaved = transformationContext.getByClass(MeasureModel.class).isPresent() && measureDigest == null;
        // the artifact refers to <name>-asm.model / <name>-expression.model by the query model's name: it has to be the files' name
        final boolean nameMismatch = queryModel.isPresent() && !queryModel.get().getName().equals(transformationContext.getModelName());
        if (queryModel.isEmpty() || asmDigest == null || expressionDigest == null || measureUnsaved || nameMismatch
                || !transformationContext.getByClass(AsmModel.class).isPresent()
                || !transformationContext.getByClass(ExpressionModel.class).isPresent()) {
            deleteFileIfExists(queryFile);
            if (queryModel.isPresent()) {
                log.warn("Query model {} is not saved: the ASM, measure and expression files of this run were not all written", queryModel.get().getName());
            }
            return;
        }
        executeWrapper(catchError, (QueryModel m) -> {
            try {
                final QueryModelPersistence.SaveResult result = QueryModelPersistence.save(QueryModelPersistence.SaveArguments.saveArguments()
                        .queryModel(m)
                        .asmModel(transformationContext.getByClass(AsmModel.class).get())
                        .expressionModel(transformationContext.getByClass(ExpressionModel.class).get())
                        .asmDigest(asmDigest)
                        .measureDigest(measureDigest)
                        .expressionDigest(expressionDigest)
                        .file(queryFile)
                        .build());
                if (!result.isWritten()) {
                    // save() already deleted a stale file; make it certain for the next reader
                    deleteFileIfExists(queryFile);
                }
            } catch (Exception e) {
                deleteFileIfExists(queryFile);
                throw e;
            }
        }).accept(queryModel.get());
    }

    /**
     * Saves {@code <name>-ui.model} and {@code <name>-ui.json} when the context holds a UI model. A failure is
     * logged as WARN (naming the files and the exception) and never propagated, so it cannot prevent the other
     * models from being saved, whatever the {@code catchError} mode of the caller.
     */
    private static void saveUiModel(TransformationContext transformationContext, File dest) {
        if (transformationContext.getByClass(UiModel.class).isEmpty()) {
            return;
        }
        final String name = transformationContext.getModelName();
        try {
            DefaultClientWorkflowSave.saveUiModel(false, transformationContext, dest);
        } catch (Exception e) {
            log.warn("UI model save failed ({}-ui.model, {}-ui.json in {}): {}", name, name, dest, e.toString(), e);
        }
    }

    private static String digest(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return QueryModelPersistence.sha256Hex(in);
        }
    }

    private static File deleteFileIfExists(File file) {
        if (!file.isDirectory() && file.exists()) {
            file.delete();
        }
        return file;
    }

    public static void saveFixedLiquibaseModel(LiquibaseModel liquibaseModel, OutputStream outputStream) throws IOException, LiquibaseModel.LiquibaseValidationException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            liquibaseModel.saveLiquibaseModel(liquibaseSaveArgumentsBuilder()
                    .validateModel(VALIDATE_MODELS_ON_SAVE)
                    .outputStream(fixUriOutputStream(byteArrayOutputStream)));
            byteArrayOutputStream.writeTo(outputStream);
    }
}
