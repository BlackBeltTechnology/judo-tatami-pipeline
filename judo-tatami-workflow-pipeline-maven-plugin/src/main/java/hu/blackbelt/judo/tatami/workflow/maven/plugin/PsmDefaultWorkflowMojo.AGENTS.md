# `PsmDefaultWorkflowMojo.java`

`@Mojo(name = "psm-default-workflow", defaultPhase = LifecyclePhase.COMPILE,
requiresDependencyResolution = ResolutionScope.COMPILE)`. Structural twin of
`EsmDefaultWorkflowMojo`, entering the pipeline at PSM: it builds a
`PsmDefaultWorkflow`, so ESM→PSM never runs and no `ignoreEsm2Psm` parameter exists.

## Differences that matter against the ESM mojo

- `setContextClassLoader()` unions only `project.getCompileClasspathElements()` and
  `pluginDescriptor.getClassRealm().getURLs()`. It omits
  `pluginDescriptor.getArtifacts()`, which the ESM mojo includes — a narrower
  classpath for the reflective generator path below.
- `useCache` is annotated `defaultValue = "false"` while the field initialises to
  `true`. Maven injects the annotation default when the parameter is left
  unconfigured, so the field initialiser only applies if injection is bypassed.
- It is not `@SneakyThrows`-annotated and declares no `getArtifactFile` helper.

## Model source — two mutually exclusive paths

- Both `psmGeneratorClassName` and `psmGeneratorMethodName` non-empty (Guava
  `isNullOrEmpty`): the class is loaded from the installed context classloader,
  `getMethod(name)` must be public and no-arg, invoked on `newInstance()` — public
  no-arg constructor required — and the result is cast to `PsmModel` and passed to
  `parameters.psmModel`.
- Otherwise `parameters.psmModelSourceURI(psmModelFile.toURI())`, unvalidated.

Reflection failures (`ClassNotFoundException`, `NoSuchMethodException`,
`InstantiationException`, `IllegalAccessException`, `InvocationTargetException`)
become `MojoFailureException("An error occurred during the setup phase of the
workflow.")`.

## Parameters

`destination`, `dialectList`, `runInParallel` (true), `enableMetrics` (true),
`validateModels` (false), `stringMaxLength` (65536), and the stage switches
`ignorePsm2Asm`, `ignorePsm2Measure`, `ignoreAsm2Rdbms`, `ignoreAsm2Keycloak`,
`ignoreRdbms2Liquibase`, `ignoreAsm2Expression`, `ignoreAsm2Script`,
`ignoreScript2Operation`, forwarded to
`DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()`.

Note `PsmModel.PsmValidationException` is imported but never referenced — validation
failures propagate from inside the workflow, not from this mojo.

## Failure handling

An `IllegalStateException` from `startDefaultWorkflow()` triggers a best-effort
`DefaultWorkflowSave.saveModels(...)` with an empty catch, then rethrows as
`MojoFailureException`. `destination.mkdirs()` happens only on the success path, so
the rescue save requires the directory to already exist.
