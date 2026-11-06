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

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.measure.runtime.MeasureModel;
import hu.blackbelt.judo.meta.query.QueryModelInfo;
import hu.blackbelt.judo.meta.query.Select;
import hu.blackbelt.judo.meta.query.runtime.QueryModel;
import hu.blackbelt.judo.tatami.asm2expression.Asm2ExpressionWork;
import hu.blackbelt.judo.tatami.asm2query.Asm2QueryWork;
import hu.blackbelt.judo.tatami.asm2query.QueryIndex;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import hu.blackbelt.judo.tatami.core.workflow.work.TransformationContext;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import hu.blackbelt.model.northwind.esm.NorthwindEsmModel;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static hu.blackbelt.judo.meta.asm.runtime.AsmModel.LoadArguments.asmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.LoadArguments.esmLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments.esmSaveArgumentsBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.LoadArguments.expressionLoadArgumentsBuilder;
import static hu.blackbelt.judo.meta.measure.runtime.MeasureModel.LoadArguments.measureLoadArgumentsBuilder;
import static hu.blackbelt.judo.tatami.workflow.DefaultWorkflowSave.saveModels;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The query stage of the legacy workflow and its save, over the Northwind ESM (TP-1, TP-6, TP-9, TP-11, TP-12, TP-22,
 * TP-55, TP-57). Every run takes the same ESM bytes: {@code fullDemo()} assigns fresh ids on each call.
 *
 * <p>Runs other than the default one skip the script, operation and keycloak stages: they are not under test and the
 * script compilation dominates the run time.</p>
 */
public class QueryModelWorkflowTest {

    /** The model name of the Northwind ESM, the name of every saved file. */
    private static final String NAME = "northwind";
    private static final List<String> HSQLDB = List.of("hsqldb");

    private static byte[] esmBytes;

    /** One default run, shared by the read-only tests (TP-1, TP-22, TP-57). */
    private static Run defaultRun;
    private static File defaultDir;

    @TempDir
    static File sharedTemp;

    @BeforeAll
    static void runDefaultWorkflow() throws Exception {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        NorthwindEsmModel.fullDemo().saveEsmModel(esmSaveArgumentsBuilder().validateModel(false).outputStream(bytes));
        esmBytes = bytes.toByteArray();

        defaultDir = new File(sharedTemp, "default");
        assertTrue(defaultDir.mkdirs());
        // all defaults of DefaultWorkflowSetupParameters (the query stage is on): only the dialect list is required
        defaultRun = run(defaultDir, HSQLDB, b -> { });
    }

    private static final class Run {
        final TransformationContext context;
        final WorkReport report;

        Run(final TransformationContext context, final WorkReport report) {
            this.context = context;
            this.report = report;
        }
    }

    private static Run run(final File dir, final List<String> dialects,
                           final Consumer<DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder> customizer) throws Exception {
        final EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
        final DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder builder = DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                .esmModel(esm)
                .dialectList(dialects);
        customizer.accept(builder);
        final EsmDefaultWorkflow workflow = new EsmDefaultWorkflow(builder);
        final WorkReport report = workflow.startDefaultWorkflow();
        saveModels(false, workflow.getTransformationContext(), dir, dialects);
        return new Run(workflow.getTransformationContext(), report);
    }

    /** A run without the stages that are not under test. */
    private static Run lightRun(final File dir, final List<String> dialects,
                                final Consumer<DefaultWorkflowSetupParameters.DefaultWorkflowSetupParametersBuilder> customizer) throws Exception {
        return run(dir, dialects, b -> {
            b.ignoreAsm2Script(true).ignoreScript2Operation(true).ignoreAsm2Keycloak(true);
            customizer.accept(b);
        });
    }

    private static File newDir(final String name) {
        final File dir = new File(sharedTemp, name);
        assertTrue(dir.mkdirs(), "could not create " + dir);
        return dir;
    }

    private static List<String> queryFiles(final File dir) {
        final String[] names = dir.list((d, n) -> n.endsWith("-query.model"));
        return names == null ? new ArrayList<>() : Arrays.stream(names).sorted().collect(Collectors.toList());
    }

    // ------------------------------------------------------------------------------------------------------------

    /**
     * TP-1: the default run writes the query file next to the ASM and expression files.
     */
    @Test
    void defaultRunWritesTheQueryFileNextToAsmAndExpressionFiles() {
        assertThat(defaultRun.report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertTrue(new File(defaultDir, NAME + "-asm.model").isFile(), "asm file in " + Arrays.toString(defaultDir.list()));
        assertTrue(new File(defaultDir, NAME + "-expression.model").isFile(), "expression file");
        assertTrue(new File(defaultDir, NAME + "-query.model").isFile(), "query file");
        assertThat(defaultRun.context.getByClass(QueryModel.class).isPresent(), equalTo(true));
    }

    /**
     * Extra to TP-1: the sequential execution mode runs the stage too (own step after the last block, both modes).
     */
    @Test
    void sequentialRunWritesTheQueryFile() throws Exception {
        final File dir = newDir("sequential");
        final Run run = lightRun(dir, HSQLDB, b -> b.runInParallel(false));
        assertThat(run.report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(queryFiles(dir), equalTo(List.of(NAME + "-query.model")));
    }

    /**
     * TP-6: one query file whatever the number of dialects.
     */
    @Test
    void oneQueryFileForOneAndForSeveralDialects() throws Exception {
        final File one = newDir("dialect-one");
        assertThat(lightRun(one, List.of("hsqldb"), b -> { }).report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(queryFiles(one), equalTo(List.of(NAME + "-query.model")));

        final File two = newDir("dialect-two");
        assertThat(lightRun(two, List.of("hsqldb", "postgresql"), b -> { }).report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(queryFiles(two), equalTo(List.of(NAME + "-query.model")));
    }

    /**
     * TP-9: the stage leaves the expression model as the extraction made it.
     */
    @Test
    void queryStageDoesNotChangeTheExpressionModel() throws Exception {
        final File withStage = newDir("expression-on");
        final File withoutStage = newDir("expression-off");
        lightRun(withStage, HSQLDB, b -> { });
        lightRun(withoutStage, HSQLDB, b -> b.ignoreAsm2Query(true));

        assertThat(queryFiles(withStage), hasSize(1));
        assertThat(queryFiles(withoutStage), hasSize(0));

        final ExpressionModel a = loadExpression(new File(withStage, NAME + "-expression.model"));
        final ExpressionModel b = loadExpression(new File(withoutStage, NAME + "-expression.model"));
        final List<EObject> rootsA = a.getResource().getContents();
        final List<EObject> rootsB = b.getResource().getContents();
        assertThat(rootsA.size(), equalTo(rootsB.size()));
        assertThat(rootsA.size(), greaterThan(0));
        for (int i = 0; i < rootsA.size(); i++) {
            // root by root, each with a fresh helper (one shared helper pairs objects across roots)
            assertThat("expression root " + i, new EcoreUtil.EqualityHelper().equals(rootsA.get(i), rootsB.get(i)), equalTo(true));
        }
    }

    /**
     * TP-11: a run that rewrites the ASM without the stage removes the artifact an earlier run left.
     */
    @Test
    void staleQueryFileIsDeletedWhenTheAsmIsRewrittenWithoutTheStage() throws Exception {
        final File dir = newDir("stale");
        lightRun(dir, HSQLDB, b -> { });
        assertThat(queryFiles(dir), hasSize(1));

        final Run second = lightRun(dir, HSQLDB, b -> b.ignoreAsm2Query(true));
        assertThat(second.report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertTrue(new File(dir, NAME + "-asm.model").isFile(), "the ASM was rewritten");
        assertThat(queryFiles(dir), hasSize(0));
    }

    /**
     * TP-12: a run that writes no ASM leaves the artifact alone.
     */
    @Test
    void queryFileIsUntouchedWhenNoAsmIsWritten() throws Exception {
        final File dir = newDir("untouched");
        lightRun(dir, HSQLDB, b -> { });
        final File query = new File(dir, NAME + "-query.model");
        assertTrue(query.isFile());
        assertTrue(query.setLastModified(query.lastModified() - 3_600_000L));
        final long mtime = query.lastModified();
        final long size = query.length();

        final Run second = lightRun(dir, HSQLDB, b -> b.ignorePsm2Asm(true));
        assertThat(second.report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(second.context.getByClass(AsmModel.class).isPresent(), equalTo(false));

        assertTrue(query.isFile());
        assertThat(query.lastModified(), equalTo(mtime));
        assertThat(query.length(), equalTo(size));
    }

    /**
     * TP-22: the artifact of the workflow run (built from its in-memory models) equals a build from the saved files,
     * as a runtime without the artifact builds it at boot.
     */
    @Test
    void workflowBuiltIndexEqualsTheIndexBuiltFromTheSavedFiles() throws Exception {
        final AsmModel workflowAsm = defaultRun.context.getByClass(AsmModel.class).orElseThrow();
        final QueryModel workflowQuery = defaultRun.context.getByClass(QueryModel.class).orElseThrow();
        final QueryIndex workflowIndex = QueryIndex.restore(workflowAsm.getResourceSet(), workflowQuery);

        final AsmModel savedAsm = AsmModel.loadAsmModel(asmLoadArgumentsBuilder().file(new File(defaultDir, NAME + "-asm.model")));
        final MeasureModel savedMeasure = MeasureModel.loadMeasureModel(measureLoadArgumentsBuilder()
                .file(new File(defaultDir, NAME + "-measure.model")).name(NAME));
        final TransformationContext boot = new TransformationContext(NAME);
        boot.put(savedAsm);
        boot.put(savedMeasure);
        new Asm2ExpressionWork(boot).execute();
        new Asm2QueryWork(boot).execute();
        final QueryModel bootQuery = boot.getByClass(QueryModel.class).orElseThrow();
        final QueryIndex bootIndex = QueryIndex.restore(savedAsm.getResourceSet(), bootQuery);

        final Map<String, String> expected = QueryIndexComparison.canonicalLookups(workflowIndex, new AsmUtils(workflowAsm.getResourceSet()));
        final Map<String, String> actual = QueryIndexComparison.canonicalLookups(bootIndex, new AsmUtils(savedAsm.getResourceSet()));
        assertThat(expected.size(), greaterThan(0));
        assertThat("lookup keys", actual.keySet(), equalTo(expected.keySet()));
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            assertThat(entry.getKey(), actual.get(entry.getKey()), equalTo(entry.getValue()));
        }
        assertThat(QueryIndexComparison.canonicalSets(bootIndex), equalTo(QueryIndexComparison.canonicalSets(workflowIndex)));
    }

    /**
     * Guards TP-22's comparison: an untouched copy of a query graph has the same canonical text, a copy with one feature
     * removed does not.
     */
    @Test
    void canonicalComparisonSeesAChangedQuery() {
        final AsmModel asm = defaultRun.context.getByClass(AsmModel.class).orElseThrow();
        final QueryIndex index = QueryIndex.restore(asm.getResourceSet(),
                defaultRun.context.getByClass(QueryModel.class).orElseThrow());
        final Select query = new AsmUtils(asm.getResourceSet()).all(org.eclipse.emf.ecore.EClass.class)
                .map(c -> index.getQuery(c).orElse(null))
                .filter(q -> q != null && !q.getFeatures().isEmpty())
                .findFirst().orElseThrow();

        final Select copy = EcoreUtil.copy(query);
        assertThat(QueryIndexComparison.canonical(copy), equalTo(QueryIndexComparison.canonical(query)));
        copy.getFeatures().remove(0);
        assertThat(QueryIndexComparison.canonical(copy), not(equalTo(QueryIndexComparison.canonical(query))));
    }

    /**
     * TP-55: without an expression model the stage is skipped with a WARN; the run succeeds and writes no artifact.
     */
    @Test
    void stageIsSkippedWithAWarningWithoutAnExpressionModel() throws Exception {
        final Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(Asm2QueryWork.class);
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        final File dir = newDir("no-expression");
        try {
            final Run run = lightRun(dir, HSQLDB, b -> b.ignoreAsm2Expression(true));
            assertThat(run.report.getStatus(), equalTo(WorkStatus.COMPLETED));
            assertThat(run.context.getByClass(ExpressionModel.class).isPresent(), equalTo(false));
            assertThat(run.context.getByClass(QueryModel.class).isPresent(), equalTo(false));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
        final List<String> warnings = appender.list.stream()
                .filter(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.toList());
        assertThat(warnings.stream().anyMatch(m -> m.contains("expression model not found")), equalTo(true));
        assertTrue(new File(dir, NAME + "-asm.model").isFile());
        assertThat(queryFiles(dir), hasSize(0));
    }

    /**
     * D4 A1: an expression model preloaded into the context (the {@code expression} parameter of the Maven plugin) was
     * not extracted in this run: no query model is built, the run succeeds, and the save removes the stale artifact an
     * earlier run left next to the rewritten ASM. The skip is logged as a WARN.
     */
    @Test
    void preloadedExpressionModelSkipsTheStageAndDeletesTheStaleQueryFile() throws Exception {
        final File dir = newDir("preloaded-expression");
        lightRun(dir, HSQLDB, b -> { });
        final File query = new File(dir, NAME + "-query.model");
        assertTrue(query.isFile(), "the earlier run left a query file");
        final File expressionFile = new File(defaultDir, NAME + "-expression.model");

        final Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(Asm2QueryWork.class);
        final ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        final WorkReport report;
        final TransformationContext context;
        try {
            final EsmModel esm = EsmModel.loadEsmModel(esmLoadArgumentsBuilder().inputStream(new ByteArrayInputStream(esmBytes)));
            final EsmDefaultWorkflow workflow = new EsmDefaultWorkflow(DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()
                    .esmModel(esm)
                    .dialectList(HSQLDB)
                    .ignoreAsm2Script(true).ignoreScript2Operation(true).ignoreAsm2Keycloak(true));
            new WorkflowHelper(workflow).loadExpressionModel(NAME, null, expressionFile.toURI());
            report = workflow.startDefaultWorkflow();
            context = workflow.getTransformationContext();
            saveModels(false, context, dir, HSQLDB);
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }

        assertThat(report.getStatus(), equalTo(WorkStatus.COMPLETED));
        assertThat(context.getByClass(ExpressionModel.class).isPresent(), equalTo(true));
        assertThat(context.getByClass(QueryModel.class).isPresent(), equalTo(false));
        assertTrue(new File(dir, NAME + "-asm.model").isFile(), "the ASM was rewritten");
        assertTrue(new File(dir, NAME + "-expression.model").isFile(), "the preloaded expression model was saved");
        assertThat(queryFiles(dir), hasSize(0));
        assertThat(appender.list.stream()
                .filter(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .map(ILoggingEvent::getFormattedMessage)
                .anyMatch(m -> m.contains("expression model not extracted in this run")), equalTo(true));
    }

    /**
     * TP-57: the expression and query files one run saved reload from disk, every reference resolved, and the query
     * model's expression references are objects of the reloaded expression resource.
     */
    @Test
    void sameRunExpressionAndQueryFilesReloadResolved() throws Exception {
        final AsmModel asm = AsmModel.loadAsmModel(asmLoadArgumentsBuilder().file(new File(defaultDir, NAME + "-asm.model")));
        final ExpressionModel expression = loadExpression(new File(defaultDir, NAME + "-expression.model"));

        final QueryModelPersistence.LoadResult loaded;
        try (InputStream in = new FileInputStream(new File(defaultDir, NAME + "-query.model"))) {
            loaded = QueryModelPersistence.load(NAME, in, asm.getResource(), expression.getResource());
        }
        assertThat(loaded.getUnresolvedProxyCount(), equalTo(0));

        final QueryModelInfo info = loaded.getInfo();
        assertThat(info, notNullValue());
        assertThat(info.getEntityTypeExpressions().size(), greaterThan(0));

        final Resource expressionResource = expression.getResource();
        int expressionReferences = 0;
        final List<EObject> all = new ArrayList<>();
        all.add(info);
        info.eAllContents().forEachRemaining(all::add);
        for (EObject object : all) {
            for (EReference reference : object.eClass().getEAllReferences()) {
                if (reference.isContainment() || reference.isContainer() || reference.isDerived() || !object.eIsSet(reference)) {
                    continue;
                }
                final List<EObject> targets = reference.isMany()
                        ? castList(object.eGet(reference)) : List.of((EObject) object.eGet(reference));
                for (EObject target : targets) {
                    assertThat("proxy " + target, target.eIsProxy(), equalTo(false));
                    if (target.eClass().getEPackage().getNsURI().contains("expression")) {
                        expressionReferences++;
                        assertThat("expression reference of " + object.eClass().getName() + "." + reference.getName(),
                                target.eResource() == expressionResource, equalTo(true));
                    }
                }
            }
        }
        assertThat(expressionReferences, greaterThan(0));
    }

    @SuppressWarnings("unchecked")
    private static List<EObject> castList(final Object list) {
        return (List<EObject>) list;
    }

    private static ExpressionModel loadExpression(final File file) throws IOException {
        try {
            return ExpressionModel.loadExpressionModel(expressionLoadArgumentsBuilder().file(file).name(NAME));
        } catch (ExpressionModel.ExpressionValidationException e) {
            throw new IOException(e);
        }
    }
}
