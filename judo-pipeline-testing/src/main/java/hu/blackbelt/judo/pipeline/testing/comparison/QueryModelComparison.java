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

import hu.blackbelt.judo.meta.asm.runtime.AsmModel;
import hu.blackbelt.judo.meta.asm.runtime.AsmUtils;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.tatami.asm2query.QueryModelPersistence;
import hu.blackbelt.judo.tatami.asm2query.QueryIndex;
import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.ENamedElement;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Compares two {@link QueryIndex}es built over <em>different</em> ASM {@code ResourceSet}s (two pipeline runs, or a
 * workflow run in memory and a build from the saved files). Ported from the {@code judo-tatami} workflow test helper
 * {@code QueryIndexComparison}; {@link #compareFiles} compares two saved {@code <name>-query.model} artifacts per key. The ASM objects differ in identity, so every lookup is keyed by the fully qualified ASM
 * name and every query graph is compared as a canonical text: containment structure, attribute values and references
 * (inside the graph by the signature of the target, to ASM elements by fully qualified name). Aliases and {@code Target.index}
 * are counters that depend on build order and are left out, as are the counters and the root order.
 */
public final class QueryModelComparison {

    private QueryModelComparison() {
    }

    /**
     * @return {@code key -> canonical text} of every query, navigation and data query of the index, over the ASM elements
     * of {@code asmUtils}; the key names the kind and the ASM element
     */
    public static Map<String, String> canonicalLookups(final QueryIndex index, final AsmUtils asmUtils) {
        final Map<String, String> result = new TreeMap<>();
        asmUtils.all(EClass.class).forEach(c ->
                index.getQuery(c).ifPresent(q -> result.put("query " + AsmUtils.getClassifierFQName(c), canonical(q))));
        asmUtils.all(EReference.class).forEach(r ->
                index.getNavigation(r).ifPresent(n -> result.put("navigation " + AsmUtils.getReferenceFQName(r), canonical(n))));
        asmUtils.all(EAttribute.class).forEach(a ->
                index.getDataQuery(a).ifPresent(d -> result.put("dataQuery " + AsmUtils.getAttributeFQName(a), canonical(d))));
        return result;
    }

    /**
     * @return {@code ordered/static/... -> sorted fully qualified names} (ordering relations, static sets, entity types that
     * have getter expressions and, per type, the attributes and references that have one)
     */
    public static Map<String, Set<String>> canonicalSets(final QueryIndex index) {
        final Map<String, Set<String>> result = new TreeMap<>();
        result.put("queryTypes", names(index.getQueryTypes(), AsmUtils::getClassifierFQName));
        result.put("navigations", names(index.getNavigationReferences(), AsmUtils::getReferenceFQName));
        result.put("dataQueries", names(index.getDataQueryAttributes(), AsmUtils::getAttributeFQName));
        result.put("orderedTransferRelations", names(index.getOrderedTransferRelations(), AsmUtils::getReferenceFQName));
        result.put("staticAttributes", names(index.getStaticEntityAttributes(), AsmUtils::getAttributeFQName));
        result.put("staticReferences", names(index.getStaticEntityReferences(), AsmUtils::getReferenceFQName));
        index.getEntityTypeExpressionsMap().forEach((type, expressions) -> {
            final String name = AsmUtils.getClassifierFQName(type);
            result.put("expressions " + name + " attributes",
                    names(expressions.getGetterAttributeExpressions().keySet(), AsmUtils::getAttributeFQName));
            result.put("expressions " + name + " references",
                    names(expressions.getGetterReferenceExpressions().keySet(), AsmUtils::getReferenceFQName));
        });
        return result;
    }

    private static <T> Set<String> names(final Set<T> elements, final Function<T, String> name) {
        return elements.stream().map(name).collect(Collectors.toCollection(TreeSet::new));
    }

    /**
     * Many-valued containment features whose order is a build artefact (parallel construction), not part of the model:
     * their elements are put into a canonical order. Every other list keeps its order.
     */
    private static final Set<String> UNORDERED = Set.of("subSelects", "features", "referencedTargets", "joins");

    /**
     * Canonical text of one query graph. Nothing in it depends on the position of an object: a reference inside the graph
     * is written as the signature of its target (the target's subtree, without the target's own graph-internal references),
     * so the text is the same for every build order. Two siblings with the same text are interchangeable.
     */
    public static String canonical(final EObject root) {
        final Set<EObject> graph = Collections.newSetFromMap(new IdentityHashMap<>());
        graph.add(root);
        root.eAllContents().forEachRemaining(graph::add);
        final Map<EObject, String> signatures = new IdentityHashMap<>();
        final Map<EObject, String> texts = new IdentityHashMap<>();
        return text(root, graph, signatures, texts);
    }

    private static String text(final EObject object, final Set<EObject> graph, final Map<EObject, String> signatures,
                               final Map<EObject, String> texts) {
        final String known = texts.get(object);
        if (known != null) {
            return known;
        }
        final StringBuilder out = new StringBuilder(object.eClass().getName()).append('{');
        attributes(object, out);
        for (EReference reference : object.eClass().getEAllReferences()) {
            if (reference.isContainer() || reference.isDerived() || reference.isTransient() || !object.eIsSet(reference)) {
                continue;
            }
            out.append(reference.getName());
            if (reference.isContainment()) {
                out.append(":[");
                final List<EObject> children = contained(object, reference);
                if (UNORDERED.contains(reference.getName())) {
                    final List<String> childTexts = new ArrayList<>();
                    children.forEach(c -> childTexts.add(text(c, graph, signatures, texts)));
                    Collections.sort(childTexts);
                    childTexts.forEach(out::append);
                } else {
                    children.forEach(c -> out.append(text(c, graph, signatures, texts)));
                }
            } else {
                out.append("->[");
                for (EObject target : contained(object, reference)) {
                    out.append(graph.contains(target) ? "@" + signature(target, graph, signatures) : describe(target)).append(',');
                }
            }
            out.append("];");
        }
        final String text = out.append('}').toString();
        texts.put(object, text);
        return text;
    }

    /** Subtree structure without any graph-internal reference. */
    private static String signature(final EObject object, final Set<EObject> graph, final Map<EObject, String> signatures) {
        final String known = signatures.get(object);
        if (known != null) {
            return known;
        }
        final StringBuilder out = new StringBuilder(object.eClass().getName()).append('{');
        attributes(object, out);
        for (EReference reference : object.eClass().getEAllReferences()) {
            if (reference.isContainer() || reference.isDerived() || reference.isTransient() || !object.eIsSet(reference)) {
                continue;
            }
            out.append(reference.getName());
            if (reference.isContainment()) {
                out.append(":[");
                final List<String> childSignatures = new ArrayList<>();
                contained(object, reference).forEach(c -> childSignatures.add(signature(c, graph, signatures)));
                if (UNORDERED.contains(reference.getName())) {
                    Collections.sort(childSignatures);
                }
                childSignatures.forEach(out::append);
            } else {
                out.append("->[");
                for (EObject target : contained(object, reference)) {
                    out.append(graph.contains(target) ? "@" + target.eClass().getName() : describe(target)).append(',');
                }
            }
            out.append("];");
        }
        final String signature = out.append('}').toString();
        signatures.put(object, signature);
        return signature;
    }

    private static void attributes(final EObject object, final StringBuilder out) {
        for (EAttribute attribute : object.eClass().getEAllAttributes()) {
            if (isCounter(object, attribute) || attribute.isDerived() || attribute.isTransient() || !object.eIsSet(attribute)) {
                continue;
            }
            out.append(attribute.getName()).append('=').append(object.eGet(attribute)).append(';');
        }
    }

    /** The values of a reference as a list (one element for a single-valued reference). */
    private static List<EObject> contained(final EObject object, final EReference reference) {
        final List<EObject> values = new ArrayList<>();
        if (reference.isMany()) {
            for (Object value : (Iterable<?>) object.eGet(reference)) {
                values.add((EObject) value);
            }
        } else {
            values.add((EObject) object.eGet(reference));
        }
        return values;
    }

    private static boolean isCounter(final EObject object, final EAttribute attribute) {
        return attribute.getName().equals("alias")
                || (attribute.getName().equals("index") && object.eClass().getName().equals("Target"));
    }

    /** Fully qualified ASM name; the Ecore built-ins (no package, e.g. the type of an identifier) by their name. */
    private static String classifierName(final EClass type) {
        return type.getEPackage() == null ? type.getName() : AsmUtils.getClassifierFQName(type);
    }

    private static String describe(final EObject target) {
        if (target instanceof EClass) {
            return "asm:" + classifierName((EClass) target);
        }
        if (target instanceof EReference) {
            final EReference reference = (EReference) target;
            return "asm:" + classifierName(reference.getEContainingClass()) + "#" + reference.getName();
        }
        if (target instanceof EAttribute) {
            final EAttribute attribute = (EAttribute) target;
            return "asm:" + classifierName(attribute.getEContainingClass()) + "#" + attribute.getName();
        }
        if (target instanceof ENamedElement) {
            return "asm:" + target.eClass().getName() + ":" + ((ENamedElement) target).getName();
        }
        return "foreign:" + target.eClass().getName();
    }

    /**
     * Compares two saved {@code <name>-query.model} artifacts per key. Each artifact is loaded and resolved against the
     * {@code <name>-asm.model} and {@code <name>-expression.model} next to it. Aliases, {@code Target.index} and the root
     * order are left out (see {@link #canonical}); a key present in one artifact only, a differing key text and a differing
     * set (ordering relations, static sets, entity types with getter expressions) are each reported as a difference.
     *
     * @param first        the artifact of the first build (the ETL side of the report)
     * @param second       the artifact of the second build (the Zeta side of the report)
     * @param relativePath the report path of the artifact
     * @return the differences; empty when the artifacts are equivalent
     */
    public static List<ModelDifference> compareFiles(final Path first, final Path second, final String relativePath) {
        final List<ModelDifference> differences = new ArrayList<>();
        final Loaded a;
        final Loaded b;
        try {
            a = Loaded.of(first);
            b = Loaded.of(second);
        } catch (IOException | RuntimeException e) {
            differences.add(ModelDifference.builder().attributeDiff(relativePath, "query-model",
                    "[not comparable]", "[" + e.getClass().getSimpleName() + ": " + e.getMessage() + "]"));
            return differences;
        }
        if (a.unresolved > 0 || b.unresolved > 0) {
            differences.add(ModelDifference.builder().attributeDiff(relativePath, "unresolved-references",
                    String.valueOf(a.unresolved), String.valueOf(b.unresolved)));
        }

        final Map<String, String> lookupsA = canonicalLookups(a.index, a.asmUtils);
        final Map<String, String> lookupsB = canonicalLookups(b.index, b.asmUtils);
        for (Map.Entry<String, String> entry : lookupsA.entrySet()) {
            final String other = lookupsB.get(entry.getKey());
            if (other == null) {
                differences.add(ModelDifference.builder().missingInZeta(relativePath + "#" + entry.getKey()));
            } else if (!other.equals(entry.getValue())) {
                differences.add(ModelDifference.builder().attributeDiff(relativePath + "#" + entry.getKey(), "query",
                        "[query-structure]", "[query-structure]"));
            }
        }
        for (String key : lookupsB.keySet()) {
            if (!lookupsA.containsKey(key)) {
                differences.add(ModelDifference.builder().extraInZeta(relativePath + "#" + key));
            }
        }

        final Map<String, Set<String>> setsA = canonicalSets(a.index);
        final Map<String, Set<String>> setsB = canonicalSets(b.index);
        final Set<String> setKeys = new TreeSet<>(setsA.keySet());
        setKeys.addAll(setsB.keySet());
        for (String key : setKeys) {
            final Set<String> x = setsA.getOrDefault(key, Collections.emptySet());
            final Set<String> y = setsB.getOrDefault(key, Collections.emptySet());
            if (!x.equals(y)) {
                differences.add(ModelDifference.builder().attributeDiff(relativePath + "#" + key, "set", x.toString(), y.toString()));
            }
        }
        return differences;
    }

    /** One query artifact with the models it is resolved against. */
    private static final class Loaded {
        private final AsmModel asmModel;
        private final ExpressionModel expressionModel;
        private final AsmUtils asmUtils;
        private final QueryIndex index;
        private final int unresolved;

        private Loaded(final AsmModel asmModel, final ExpressionModel expressionModel, final QueryIndex index, final int unresolved) {
            this.asmModel = asmModel;
            this.expressionModel = expressionModel;
            this.asmUtils = new AsmUtils(asmModel.getResourceSet());
            this.index = index;
            this.unresolved = unresolved;
        }

        private static Loaded of(final Path queryFile) throws IOException {
            final String fileName = queryFile.getFileName().toString();
            if (!fileName.endsWith(QueryModelPersistence.QUERY_SUFFIX)) {
                throw new IOException("Not a query model file: " + fileName);
            }
            final String name = fileName.substring(0, fileName.length() - QueryModelPersistence.QUERY_SUFFIX.length());
            final Path dir = queryFile.toAbsolutePath().getParent();
            final File asmFile = dir.resolve(name + QueryModelPersistence.ASM_SUFFIX).toFile();
            final File expressionFile = dir.resolve(name + QueryModelPersistence.EXPRESSION_SUFFIX).toFile();
            if (!asmFile.isFile() || !expressionFile.isFile()) {
                throw new IOException("The ASM and expression files of " + fileName + " are missing next to it");
            }
            try {
                final AsmModel asm = AsmModel.loadAsmModel(AsmModel.LoadArguments.asmLoadArgumentsBuilder().file(asmFile));
                final ExpressionModel expression = ExpressionModel.loadExpressionModel(
                        ExpressionModel.LoadArguments.expressionLoadArgumentsBuilder().file(expressionFile).name(name));
                final QueryModelPersistence.LoadResult loaded;
                try (InputStream in = Files.newInputStream(queryFile)) {
                    loaded = QueryModelPersistence.load(name, in, asm.getResource(), expression.getResource());
                }
                final QueryIndex index = QueryIndex.restore(new AsmUtils(asm.getResourceSet()), loaded.getInfo());
                return new Loaded(asm, expression, index, loaded.getUnresolvedProxyCount());
            } catch (ExpressionModel.ExpressionValidationException | AsmModel.AsmValidationException e) {
                throw new IOException(e);
            }
        }
    }
}
