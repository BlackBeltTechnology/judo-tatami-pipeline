# Proposal — yaml-pipeline-generators (JNG-6452)

Mirror of the master change `openspec/changes/yaml-pipeline-generators/` of the judo-ng superproject (design D9); the
master `proposal.md` / `design.md` / `test-plan.md` are the authority.

## Why

`judo-pipeline:execute` and `judo-pipeline:generate` produced no source code and did not say so: the `generators:`
block was parsed but never run, the `generate` goal found no adapters and passed no models, and the docs claimed the
opposite. A real project (rackinspect) also needs several template URIs per generator, helper classes per template
family and several template families in one run.

## What Changes

- Generators run as one generic `GeneratorWork` inside the workflow (new plain-jar module
  `judo-tatami-workflow-pipeline-generator`), on the in-memory PSM / ESM / UI model, scheduled by `after`, with an
  ordered `uris` list, a class loader per generator and fail-loud results (`GeneratorResults`, `SKIPPED` status).
- YAML schema: `engine`, `type`, `uris`, `classpath`, `after`, `targetDirectory`, `templateParameters`, `actors`,
  `applications`, `helpers`, `contextAccessor`, `scanDependencies`, `scanPackages`, `validateChecksum`,
  `variablePrecedence`, `parameterFiles`, `enabled`; `ConfigValidator` rejects what cannot run.
- `generate` goal reuses `GeneratorWork` on models loaded from `destination`; `failOnError` defaults to `true`;
  `pipeline.generator` matches the generator `name`; `pipeline.discriminator` is removed.
- `judo-pipeline-generators`, `GeneratorAdapter`, `PipelineAggregator(Impl)` are `@Deprecated(forRemoval = true)`.
- Northwind end-to-end generation (SDK, JAX-RS, React with an override directory, ESM test template) in the default
  build of `judo-pipeline-maven-plugin-test`.

## Spec deltas

- MODIFIED / REMOVED: `pipeline-config` (generator keys, validation, defaults), `pipeline-maven-plugin` (generate
  goal parameters, error handling), `pipeline-generators` (adapter, discriminator and template-loading requirements
  removed; target directory, errors and result aggregation modified).
- ADDED: `pipeline-generator-execution`, `pipeline-generator-config`, `pipeline-generate-goal` (copies of the master
  specs).

## Supersedes

`pipeline-generator-context-wiring` and `pipeline-maven-plugin-northwind-test`: their remaining tasks are marked done
or "superseded by yaml-pipeline-generators (JNG-6452)" with the reason; both are archived with this change.
