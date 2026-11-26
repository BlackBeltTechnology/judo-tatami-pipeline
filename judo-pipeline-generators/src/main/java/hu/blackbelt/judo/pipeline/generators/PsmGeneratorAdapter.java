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
 * Generator adapter for PSM (Platform-Specific Model) code generation.
 * <p>
 * Wraps {@code PsmGenerator.execute(PsmGeneratorParameter)} from the
 * {@code judo-psm-generator-engine} module. Supports SDK core, JAX-RS,
 * RestAssured and other PSM-based templates.
 * <p>
 * <b>Supported template names:</b>
 * <ul>
 *   <li>{@code judo-psm-generator-sdk-core}</li>
 *   <li>{@code judo-psm-generator-jaxrs}</li>
 *   <li>{@code judo-psm-generator-restassured}</li>
 *   <li>{@code judo-psm-generator-report}</li>
 *   <li>Any name matching {@code *psm*} pattern</li>
 * </ul>
 * <p>
 * <b>Context map keys used:</b>
 * <ul>
 *   <li>{@code "psmModel"} — the {@code PsmModel} instance from the pipeline</li>
 * </ul>
 *
 * @deprecated Superseded by {@code hu.blackbelt.judo.tatami.workflow.pipeline.generator.GeneratorWork}
 *             (module {@code judo-tatami-workflow-pipeline-generator}), which runs the generators inside the
 *             workflow on the in-memory models of the TransformationContext (no adapter lookup, no {@code null} context).
 *             Scheduled for removal.
 */
@Deprecated(forRemoval = true)
public class PsmGeneratorAdapter implements GeneratorEngineAdapter<Object> {

    private static final Set<String> SUPPORTED_TEMPLATES = Set.of(
        "judo-psm-generator-sdk-core",
        "judo-psm-generator-jaxrs",
        "judo-psm-generator-restassured",
        "judo-psm-generator-report"
    );

    private static final String PSM_MODEL_KEY = "psmModel";

    private final TemplateLoader templateLoader;

    public PsmGeneratorAdapter() {
        this.templateLoader = new TemplateLoader();
    }

    public PsmGeneratorAdapter(TemplateLoader templateLoader) {
        this.templateLoader = templateLoader;
    }

    @Override
    public boolean supports(String template) {
        if (template == null) return false;
        return SUPPORTED_TEMPLATES.contains(template)
            || template.toLowerCase().contains("psm");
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

        Object psmModel = extractModel(context, PSM_MODEL_KEY);
        if (psmModel == null) {
            return failResult(
                "No PSM model available in pipeline context. "
                + "Ensure the PSM model is loaded (run psm2asm or equivalent) before running the PSM generator.");
        }

        File targetDir = resolveTargetDirFromConfig(config);
        String discriminatorExpr = config.getDiscriminator();

        try {
            return executePsmGeneration(psmModel, templateUri, targetDir, discriminatorExpr, config);
        } catch (Exception e) {
            return GeneratorResult.builder()
                .status(GeneratorStatus.FAILED)
                .errorMessage("PSM generation failed for template '" + templateName + "': " + e.getMessage())
                .build();
        }
    }

    private GeneratorResult executePsmGeneration(
            Object psmModel,
            URI templateUri,
            File targetDir,
            String discriminatorExpr,
            GeneratorConfig config) throws Exception {

        Class<?> generatorClass = loadClass("hu.blackbelt.judo.meta.psm.generator.engine.PsmGenerator");
        Class<?> paramBuilderClass = loadClass("hu.blackbelt.judo.meta.psm.generator.engine.PsmGeneratorParameter");
        Class<?> modelContextClass = loadClass("hu.blackbelt.judo.generator.commons.ModelGeneratorContext");
        Class<?> psmModelClass = loadClass("hu.blackbelt.judo.meta.psm.runtime.PsmModel");

        if (!psmModelClass.isInstance(psmModel)) {
            return failResult("Context object is not a PsmModel instance: " + psmModel.getClass().getName());
        }

        Object generatorContext = buildModelGeneratorContext(modelContextClass, templateUri);
        java.util.function.Predicate<Object> actorTypePredicate = buildDiscriminatorPredicate(discriminatorExpr);

        final File finalTargetDir = targetDir;
        java.util.function.Supplier<File> targetDirSupplier = () -> finalTargetDir;
        java.util.function.Function<Object, File> actorTypeTargetDirResolver = actorType -> {
            String name = getDiscriminatorName(actorType);
            return new File(finalTargetDir, name);
        };

        Object paramBuilder = invokeStaticMethod(paramBuilderClass, "psmGeneratorParameter");
        paramBuilder = invokeMethod(paramBuilder, "psmModel", new Class[]{psmModelClass}, psmModel);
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
                + ". Ensure judo-psm-generator-engine is on the classpath.", e);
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

            return actorType -> {
                org.springframework.expression.spel.support.StandardEvaluationContext ctx =
                    new org.springframework.expression.spel.support.StandardEvaluationContext();
                ctx.setVariable("actorType", actorType);
                ctx.setVariable("model", actorType);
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
