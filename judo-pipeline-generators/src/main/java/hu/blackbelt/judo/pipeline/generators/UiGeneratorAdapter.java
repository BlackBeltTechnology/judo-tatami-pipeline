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
 * Generator adapter for UI code generation.
 * <p>
 * Wraps {@code UiGenerator.execute(UiGeneratorParameter)} from the
 * {@code judo-ui-generator-engine} module. Iterates over all applications
 * in the UI model, applies the optional discriminator predicate, and generates
 * per-application UI code into the configured target directory.
 * <p>
 * <b>Supported template names:</b>
 * <ul>
 *   <li>{@code judo-ui-react-template}</li>
 *   <li>{@code judo-ui-typescript-rest-template}</li>
 *   <li>{@code judo-ui-flutter-template}</li>
 *   <li>Any name matching {@code *ui*} pattern</li>
 * </ul>
 * <p>
 * <b>Context map keys used:</b>
 * <ul>
 *   <li>{@code "uiModel"} — the {@code UiModel} instance from the pipeline</li>
 * </ul>
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public class UiGeneratorAdapter implements GeneratorEngineAdapter<Object> {

    private static final Set<String> SUPPORTED_TEMPLATES = Set.of(
        "judo-ui-react-template",
        "judo-ui-typescript-rest-template",
        "judo-ui-e2e-template",
        "judo-ui-flutter-template"
    );

    private static final String UI_MODEL_KEY = "uiModel";

    private final TemplateLoader templateLoader;

    public UiGeneratorAdapter() {
        this.templateLoader = new TemplateLoader();
    }

    public UiGeneratorAdapter(TemplateLoader templateLoader) {
        this.templateLoader = templateLoader;
    }

    @Override
    public boolean supports(String template) {
        if (template == null) return false;
        return SUPPORTED_TEMPLATES.contains(template)
            || (template.toLowerCase().contains("ui") && !template.toLowerCase().contains("psm"));
    }

    @Override
    public GeneratorResult generate(GeneratorConfig config, Object context) {
        String templateName = config.getTemplate();

        URI templateUri;
        try {
            templateUri = templateLoader.resolve(templateName, config.getConfig());
        } catch (PipelineException e) {
            return failResult("Template not found for '" + templateName + "': " + e.getMessage());
        }

        Object uiModel = extractModel(context, UI_MODEL_KEY);
        if (uiModel == null) {
            return failResult(
                "No UI model available in pipeline context. "
                + "Ensure the UI model is loaded (run esm2ui or jsl2ui) before running the UI generator.");
        }

        File targetDir = resolveTargetDirFromConfig(config);
        String discriminatorExpr = config.getDiscriminator();

        try {
            return executeUiGeneration(uiModel, templateUri, targetDir, discriminatorExpr, config);
        } catch (Exception e) {
            return GeneratorResult.builder()
                .status(GeneratorStatus.FAILED)
                .errorMessage("UI generation failed for template '" + templateName + "': " + e.getMessage())
                .build();
        }
    }

    private GeneratorResult executeUiGeneration(
            Object uiModel,
            URI templateUri,
            File targetDir,
            String discriminatorExpr,
            GeneratorConfig config) throws Exception {

        Class<?> generatorClass = loadClass("hu.blackbelt.judo.meta.ui.generator.engine.UiGenerator");
        Class<?> paramBuilderClass = loadClass("hu.blackbelt.judo.meta.ui.generator.engine.UiGeneratorParameter");
        Class<?> modelContextClass = loadClass("hu.blackbelt.judo.generator.commons.ModelGeneratorContext");
        Class<?> uiModelClass = loadClass("hu.blackbelt.judo.meta.ui.runtime.UiModel");

        if (!uiModelClass.isInstance(uiModel)) {
            return failResult("Context object is not a UiModel instance: " + uiModel.getClass().getName());
        }

        Object generatorContext = buildModelGeneratorContext(modelContextClass, templateUri);
        java.util.function.Predicate<Object> applicationPredicate = buildDiscriminatorPredicate(discriminatorExpr);

        final File finalTargetDir = targetDir;
        java.util.function.Supplier<File> targetDirSupplier = () -> finalTargetDir;
        java.util.function.Function<Object, File> appTargetDirResolver = application -> {
            String name = getDiscriminatorName(application);
            return new File(finalTargetDir, name);
        };

        Object paramBuilder = invokeStaticMethod(paramBuilderClass, "uiGeneratorParameter");
        paramBuilder = invokeMethod(paramBuilder, "uiModel", new Class[]{uiModelClass}, uiModel);
        paramBuilder = invokeMethod(paramBuilder, "generatorContext", new Class[]{modelContextClass}, generatorContext);
        paramBuilder = invokeMethod(paramBuilder, "targetDirectoryResolver",
            new Class[]{java.util.function.Supplier.class}, targetDirSupplier);
        paramBuilder = invokeMethod(paramBuilder, "applicationTargetDirectoryResolver",
            new Class[]{java.util.function.Function.class}, appTargetDirResolver);

        if (applicationPredicate != null) {
            paramBuilder = invokeMethod(paramBuilder, "applicationPredicate",
                new Class[]{java.util.function.Predicate.class}, applicationPredicate);
        }

        Object param = invokeMethod(paramBuilder, "build");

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
                + ". Ensure judo-ui-generator-engine is on the classpath.", e);
        }
    }

    private Object buildModelGeneratorContext(Class<?> contextClass, URI templateUri) throws Exception {
        try {
            var method = contextClass.getMethod("buildContext", ClassLoader.class, URI.class);
            return method.invoke(null, Thread.currentThread().getContextClassLoader(), templateUri);
        } catch (NoSuchMethodException e) {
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
            return null;
        }
        try {
            org.springframework.expression.ExpressionParser parser =
                new org.springframework.expression.spel.standard.SpelExpressionParser();
            org.springframework.expression.Expression expr = parser.parseExpression(discriminatorExpr);

            return application -> {
                org.springframework.expression.spel.support.StandardEvaluationContext ctx =
                    new org.springframework.expression.spel.support.StandardEvaluationContext();
                ctx.setVariable("application", application);
                ctx.setVariable("actorType", application); // backward compat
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
        try {
            var filesMethod = nativeResult.getClass().getMethod("getGeneratedFiles");
            @SuppressWarnings("unchecked")
            List<Object> files = (List<Object>) filesMethod.invoke(nativeResult);
            List<String> artifacts = new ArrayList<>();
            for (Object f : files) {
                try {
                    Object path = f.getClass().getMethod("getPath").invoke(f);
                    if (path != null) artifacts.add(path.toString());
                } catch (Exception ignored) {
                    artifacts.add(f.toString());
                }
            }
            return successResult(artifacts);
        } catch (Exception e) {
            return successResult(List.of(targetDir.getAbsolutePath()));
        }
    }
}
