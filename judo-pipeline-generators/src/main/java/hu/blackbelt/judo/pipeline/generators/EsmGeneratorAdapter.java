package hu.blackbelt.judo.pipeline.generators;

/*-
 * #%L
 * Judo :: Pipeline :: Generators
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

import hu.blackbelt.judo.pipeline.GeneratorConfig;
import hu.blackbelt.judo.pipeline.GeneratorResult;
import hu.blackbelt.judo.pipeline.GeneratorStatus;
import hu.blackbelt.judo.pipeline.PipelineException;

import java.io.File;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generator adapter for ESM (Entity-Service Model) code generation.
 * <p>
 * Wraps {@code EsmGenerator.execute(EsmGeneratorParameter)} from the
 * {@code judo-esm-generator-engine} module. Iterates over all actor types
 * in the ESM model, applies the optional discriminator predicate from
 * {@link GeneratorConfig#getDiscriminator()}, and generates code into
 * per-actor-type subdirectories under the configured target directory.
 * <p>
 * <b>Supported template names:</b>
 * <ul>
 *   <li>{@code judo-esm-fullstack-project-template}</li>
 *   <li>Any name matching {@code *esm*} pattern</li>
 * </ul>
 * <p>
 * <b>Context map keys used:</b>
 * <ul>
 *   <li>{@code "esmModel"} — the {@code EsmModel} instance from the pipeline</li>
 * </ul>
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public class EsmGeneratorAdapter implements GeneratorEngineAdapter<Object> {

    private static final Set<String> SUPPORTED_TEMPLATES = Set.of(
        "judo-esm-fullstack-project-template"
    );

    private static final String ESM_MODEL_KEY = "esmModel";

    private final TemplateLoader templateLoader;

    public EsmGeneratorAdapter() {
        this.templateLoader = new TemplateLoader();
    }

    public EsmGeneratorAdapter(TemplateLoader templateLoader) {
        this.templateLoader = templateLoader;
    }

    @Override
    public boolean supports(String template) {
        if (template == null) return false;
        return SUPPORTED_TEMPLATES.contains(template)
            || template.toLowerCase().contains("esm");
    }

    @Override
    public GeneratorResult generate(GeneratorConfig config, Object context) {
        String templateName = config.getTemplate();

        // Resolve template URI
        URI templateUri;
        try {
            templateUri = templateLoader.resolve(templateName, config.getConfig());
        } catch (PipelineException e) {
            return failResult("Template not found for '" + templateName + "': " + e.getMessage());
        }

        // Extract ESM model from context
        Object esmModel = extractModel(context, ESM_MODEL_KEY);
        if (esmModel == null) {
            return failResult(
                "No ESM model available in pipeline context. "
                + "Ensure the ESM model is loaded before running the ESM generator.");
        }

        // Resolve target directory
        File targetDir = resolveTargetDirFromConfig(config);

        // Evaluate discriminator predicate (converts SpEL expression to Predicate)
        String discriminatorExpr = config.getDiscriminator();

        try {
            return executeEsmGeneration(esmModel, templateUri, targetDir, discriminatorExpr, config);
        } catch (Exception e) {
            return GeneratorResult.builder()
                .status(GeneratorStatus.FAILED)
                .errorMessage("ESM generation failed for template '" + templateName + "': " + e.getMessage())
                .build();
        }
    }

    /**
     * Executes the ESM generator via reflection to avoid compile-time dependency
     * on judo-esm-generator-engine. When the dependency is available on the classpath
     * at runtime, this will invoke {@code EsmGenerator.execute(EsmGeneratorParameter)}.
     */
    private GeneratorResult executeEsmGeneration(
            Object esmModel,
            URI templateUri,
            File targetDir,
            String discriminatorExpr,
            GeneratorConfig config) throws Exception {

        Class<?> generatorClass = loadClass("hu.blackbelt.judo.meta.esm.generator.engine.EsmGenerator");
        Class<?> paramBuilderClass = loadClass("hu.blackbelt.judo.meta.esm.generator.engine.EsmGeneratorParameter");
        Class<?> modelContextClass = loadClass("hu.blackbelt.judo.generator.commons.ModelGeneratorContext");
        Class<?> esmModelClass = loadClass("hu.blackbelt.judo.meta.esm.runtime.EsmModel");

        if (!esmModelClass.isInstance(esmModel)) {
            return failResult("Context object is not an EsmModel instance: " + esmModel.getClass().getName());
        }

        // Build ModelGeneratorContext from templateUri
        Object generatorContext = buildModelGeneratorContext(modelContextClass, templateUri);

        // Build the discriminator predicate - pass-all by default
        Object actorTypePredicate = buildDiscriminatorPredicate(discriminatorExpr);

        // Build the target directory supplier/resolver
        final File finalTargetDir = targetDir;
        java.util.function.Supplier<File> targetDirSupplier = () -> finalTargetDir;
        java.util.function.Function<Object, File> actorTypeTargetDirResolver = actorType -> {
            String name = getDiscriminatorName(actorType);
            return new File(finalTargetDir, name);
        };

        // Build EsmGeneratorParameter via builder
        Object paramBuilder = invokeStaticMethod(paramBuilderClass, "esmGeneratorParameter");
        paramBuilder = invokeMethod(paramBuilder, "esmModel", new Class[]{esmModelClass}, esmModel);
        paramBuilder = invokeMethod(paramBuilder, "generatorContext", new Class[]{modelContextClass}, generatorContext);
        paramBuilder = invokeMethod(paramBuilder, "targetDirectoryResolver",
            new Class[]{java.util.function.Supplier.class}, targetDirSupplier);
        paramBuilder = invokeMethod(paramBuilder, "actorTypeTargetDirectoryResolver",
            new Class[]{java.util.function.Function.class}, actorTypeTargetDirResolver);

        if (actorTypePredicate != null) {
            paramBuilder = invokeMethod(paramBuilder, "actorTypePredicate",
                new Class[]{java.util.function.Predicate.class}, actorTypePredicate);
        }

        Object param = invokeMethod(paramBuilder, "build");

        // Execute: EsmGenerator.execute(EsmGeneratorParameter)
        Object generatorResult = invokeStaticMethod(generatorClass, "execute",
            new Class[]{paramBuilderClass.getSuperclass()}, param);

        return convertGeneratorResult(generatorResult, targetDir);
    }

    private File resolveTargetDirFromConfig(GeneratorConfig config) {
        String target = config.getTargetDirectory();
        if (target == null || target.isEmpty()) {
            target = GeneratorConfig.DEFAULT_TARGET_DIRECTORY;
        }
        return new File(target);
    }

    private Object extractModel(Object context, String key) {
        if (context instanceof Map<?, ?> map) {
            return map.get(key);
        }
        return null;
    }

    private Class<?> loadClass(String className) {
        try {
            return Thread.currentThread().getContextClassLoader().loadClass(className);
        } catch (ClassNotFoundException e) {
            throw new PipelineException("Required class not found: " + className
                + ". Ensure judo-esm-generator-engine is on the classpath.", e);
        }
    }

    private Object buildModelGeneratorContext(Class<?> contextClass, URI templateUri) throws Exception {
        // ModelGeneratorContext has a builder or static factory; use reflection
        try {
            // Try: ModelGeneratorContext.buildContext(ClassLoader, URI)
            var method = contextClass.getMethod("buildContext", ClassLoader.class, URI.class);
            return method.invoke(null, Thread.currentThread().getContextClassLoader(), templateUri);
        } catch (NoSuchMethodException e) {
            // Try the builder pattern
            try {
                Object builder = contextClass.getMethod("generatorContext").invoke(null);
                builder = builder.getClass().getMethod("uris", java.util.List.class)
                    .invoke(builder, List.of(templateUri));
                return builder.getClass().getMethod("build").invoke(builder);
            } catch (Exception ex) {
                throw new PipelineException("Cannot create ModelGeneratorContext from URI: " + templateUri, ex);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private java.util.function.Predicate<Object> buildDiscriminatorPredicate(String discriminatorExpr) {
        if (discriminatorExpr == null || discriminatorExpr.isBlank()) {
            return null; // pass-all; the generator parameter's @Builder.Default handles this
        }

        // Use SpEL-based evaluation
        try {
            org.springframework.expression.ExpressionParser parser =
                new org.springframework.expression.spel.standard.SpelExpressionParser();
            org.springframework.expression.Expression expr = parser.parseExpression(discriminatorExpr);

            return actorType -> {
                org.springframework.expression.spel.support.StandardEvaluationContext ctx =
                    new org.springframework.expression.spel.support.StandardEvaluationContext();
                ctx.setVariable("actorType", actorType);
                ctx.setVariable("model", actorType); // fallback
                Boolean result = expr.getValue(ctx, Boolean.class);
                return Boolean.TRUE.equals(result);
            };
        } catch (Exception e) {
            throw new PipelineException("Invalid discriminator expression: " + discriminatorExpr, e);
        }
    }

    private String getDiscriminatorName(Object discriminator) {
        try {
            var method = discriminator.getClass().getMethod("getFQName");
            return method.invoke(discriminator).toString()
                .replaceAll("[^.A-Za-z0-9_]", "_").toLowerCase();
        } catch (Exception e) {
            return discriminator.toString().replaceAll("[^.A-Za-z0-9_]", "_").toLowerCase();
        }
    }

    private Object invokeStaticMethod(Class<?> clazz, String methodName, Class<?>[] paramTypes, Object... args)
            throws Exception {
        var method = clazz.getMethod(methodName, paramTypes);
        return method.invoke(null, args);
    }

    private Object invokeStaticMethod(Class<?> clazz, String methodName) throws Exception {
        var method = clazz.getMethod(methodName);
        return method.invoke(null);
    }

    private Object invokeMethod(Object target, String methodName) throws Exception {
        // Find method by name (single match)
        for (var m : target.getClass().getMethods()) {
            if (m.getName().equals(methodName) && m.getParameterCount() == 0) {
                return m.invoke(target);
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "#" + methodName + "()");
    }

    private Object invokeMethod(Object target, String methodName, Class<?>[] paramTypes, Object arg)
            throws Exception {
        var method = target.getClass().getMethod(methodName, paramTypes);
        return method.invoke(target, arg);
    }

    private GeneratorResult convertGeneratorResult(Object nativeResult, File targetDir) {
        if (nativeResult == null) {
            return successResult(List.of());
        }
        // The native GeneratorResult<ActorType> has getGeneratedFiles()
        try {
            var filesMethod = nativeResult.getClass().getMethod("getGeneratedFiles");
            @SuppressWarnings("unchecked")
            List<Object> files = (List<Object>) filesMethod.invoke(nativeResult);

            List<String> artifacts = new ArrayList<>();
            for (Object f : files) {
                try {
                    var pathMethod = f.getClass().getMethod("getPath");
                    Object path = pathMethod.invoke(f);
                    if (path != null) {
                        artifacts.add(path.toString());
                    }
                } catch (Exception ignored) {
                    artifacts.add(f.toString());
                }
            }
            return successResult(artifacts);
        } catch (Exception e) {
            // Result conversion failed but generation likely succeeded
            return successResult(List.of(targetDir.getAbsolutePath()));
        }
    }
}
