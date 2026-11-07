# `EsmDefaultWorkflowMojo.java`

`@Mojo(name = "esm-default-workflow", defaultPhase = LifecyclePhase.COMPILE,
requiresDependencyResolution = ResolutionScope.COMPILE)`. Entry point is ESM, so the
run produces PSM itself — contrast `PsmDefaultWorkflowMojo`, which enters one stage
later.

## Classloading

`setContextClassLoader()` unions three sources into one `URLClassLoader` whose parent
is `EsmDefaultWorkflowMojo.class.getClassLoader()`:

- `project.getCompileClasspathElements()` — the consuming project's compile classpath,
- `pluginDescriptor.getArtifacts()` — dependencies declared on the plugin itself,
- `pluginDescriptor.getClassRealm().getURLs()`.

It is installed as the thread context classloader and runs first in `execute()`; any
failure aborts with `MojoExecutionException("Failed to set classloader")`. This is the
mechanism that makes the reflective generator below resolvable — a generator class on
the project classpath is invisible without it.

## Model source — two mutually exclusive paths

- Both `esmGeneratorClassName` and `esmGeneratorMethodName` non-empty (checked with
  Guava `isNullOrEmpty`): the class is loaded from the context classloader,
  `generatorClass.getMethod(name)` must be a public no-arg method, and it is invoked
  on `generatorClass.newInstance()` — so the generator needs a public no-arg
  constructor. Its return value is cast to `EsmModel` and set via `parameters.esmModel`.
- Otherwise `parameters.esmModelSourceURI(esmModelFile.toURI())`. `esmModelFile` is
  unvalidated; leaving both the file and the generator pair unset NPEs here.

`ClassNotFoundException`, `NoSuchMethodException`, `InstantiationException`,
`IllegalAccessException` and `InvocationTargetException` all surface as
`MojoFailureException("An error occurred during the setup phase of the workflow.")`.

## Parameters

`destination`, `dialectList`, `runInParallel` (true), `enableMetrics` (true),
`useCache` (true), `validateModels` (false), `stringMaxLength` (65536), and the stage
switches `ignoreEsm2Psm`, `ignorePsm2Asm`, `ignorePsm2Measure`, `ignoreAsm2Rdbms`,
`ignoreAsm2Keycloak`, `ignoreRdbms2Liquibase`, `ignoreAsm2Expression`,
`ignoreAsm2Script`, `ignoreScript2Operation` — all forwarded to
`DefaultWorkflowSetupParameters.defaultWorkflowSetupParameters()`. Unlike
`DefaultWorkflowMojo` it exposes no `ignore*Trace` flags and no rdbms naming knobs.

## Failure handling

`startDefaultWorkflow()` throwing `IllegalStateException` triggers a best-effort
`DefaultWorkflowSave.saveModels(transformationContext, destination, dialectList)`
whose own exception is swallowed by an empty catch, then rethrows as
`MojoFailureException`. That rescue path does **not** call `destination.mkdirs()` —
only the success path does — so partial output on failure depends on the directory
already existing.
