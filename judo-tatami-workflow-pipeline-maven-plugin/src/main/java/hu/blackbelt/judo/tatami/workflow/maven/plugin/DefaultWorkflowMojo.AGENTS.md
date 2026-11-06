# `DefaultWorkflowMojo.java`

`@Mojo(name = "default-workflow")`, bound to `LifecyclePhase.COMPILE` with
`ResolutionScope.COMPILE`. Unlike `EsmDefaultWorkflowMojo` / `PsmDefaultWorkflowMojo`
it does not start from a single model file: it pre-loads any already-built artifact
into a `TransformationContext` and lets `DefaultWorkflow` fill only the gaps.

## Artifact resolution

- `getArtifact(String url)` — accepts a plain filesystem path or a `mvn:` coordinate.
  A `mvn:` url may carry a `!<path-in-archive>` suffix; the part before `!` is
  resolved through `getArtifactResult`, the part after is extracted by
  `getFileFromArchive`. A missing file is only a `getLog().warn`, not a failure —
  callers get a non-existent `File` back.
- `getArtifactResult(String url)` — strips the leading `mvn:` (hardcoded
  `substring(4)`), resolves via `RepositorySystem.resolveArtifact` against
  `repositories`; unresolvable coordinates raise `MojoExecutionException`.
- `getFileFromArchive(File archive, String path)` — dispatches on the archive
  extension (`.tgz`/`.tar.gz` and `.bz2`/`.tar.bzip2` via a compressor + tar stream,
  `.zip`/`.jar` via `ZipArchiveInputStream`); anything else throws `IOException`.
  Matches the entry by exact name equality and copies it to a temp file through a
  4096-byte buffer (`BUFFER_SIZE`). Returns `null` when no entry matches.
- `setContextClassLoader()` unions project compile classpath, plugin artifacts, and
  the plugin `ClassRealm` URLs into a `URLClassLoader` and installs it as the thread
  context classloader. It runs first in `execute()`; failure aborts with
  `MojoExecutionException("Failed to set classloader")`.

## Parameters

Model inputs are urls, not files: `esm`, `psm`, `asm`, `psm2AsmTrace`, `measure`,
`psm2MeasureTrace`, `expression`, `script`, `keycloak`, `asm2KeycloakTrace`,
`operation`, plus `dialects` — a `Map<String, DialectParam>` keyed by dialect name
carrying `rdbms` / `liquibase` / `asm2rdbmsTrace` urls.

Control flags mirror `DefaultWorkflowSetupParameters`: `runInParallel` (true),
`useCache` (declared default `false` but field initialised `true`), `enableMetrics`
(true), the `ignore*` stage and trace switches, `validateModels`, `saveModels`,
`stringMaxLength` (65536), the rdbms naming knobs (`rdbmsCreateSimpleName`,
`rdbmsNameSize`, `rdbmsShortNameSize`, `rdbmsTableNameMaxSize`,
`rdbmsColumnMaxNameSize`) and prefixes (`T_`, `C_`, `FK_`, `FK_INV_`, `J_`), and the
`generate*` toggles. `modelVersion` defaults to `${project.version}`.

Prefixes are passed through `.trim().replace("-", "")` before reaching the builder —
a dash in a configured prefix is silently dropped, not rejected.

## Execution contract

1. Install the context classloader.
2. Build `TransformationContext` + `WorkflowHelper`, with a
   `DefaultWorkflowMetricsCollector` only when `enableMetrics`.
3. Load each supplied artifact. `esm` / `psm` also overwrite `modelName` and
   `modelVersion` from the loaded root — `psm` wins because it is read last.
4. `asm` is loaded only when `ignorePsm2AsmTrace` or `psm2AsmTrace` is set; the same
   guard applies to `measure`/`psm2MeasureTrace` and `keycloak`/`asm2KeycloakTrace`.
   Because the trace url is dereferenced unconditionally inside the branch, setting
   `asm` with `ignorePsm2AsmTrace` but no `psm2AsmTrace` fails on a null url.
5. Per dialect: rdbms is loaded only when both `rdbms` and `asm2rdbmsTrace` are
   present; liquibase is loaded independently.
6. Run `DefaultWorkflow.startDefaultWorkflow()`. An `IllegalStateException` is caught
   and held, not rethrown immediately.
7. When the run failed or `saveModels` is set, `destination.mkdirs()` then
   `DefaultWorkflowSave.saveModels(context, destination, dialectList)`. A held
   execution error is always rethrown as `MojoFailureException` afterwards, so a
   save-phase exception cannot mask the original failure.

`getStreamOf(ResourceSet, Class<T>)` streams `resourceSet.getAllContents()` filtered
to the given type — an unchecked cast, safe only for the filtered class.
