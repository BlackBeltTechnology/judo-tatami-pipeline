# mojo-esm-input Specification

## Purpose
TBD - created by archiving change pipeline-mojo-facade-wiring. Update Purpose after archive.

## Requirements

### Requirement: ESM model file accepted as Mojo parameter
`PipelineMojo` SHALL accept an `esm` parameter specifying the path to an ESM model file. The parameter SHALL support file paths and `mvn:` Maven artifact URIs.

#### Scenario: ESM model from local file
- **WHEN** the Mojo is configured with `<esm>${basedir}/model/mymodel.model</esm>`
- **THEN** the Mojo loads the ESM model from the specified file path
- **AND** passes the `EsmModel` to the workflow factory

#### Scenario: ESM model from Maven artifact URI
- **WHEN** the Mojo is configured with `<esm>mvn:group:artifact:version!northwind-esm.model</esm>`
- **THEN** the Mojo resolves the Maven artifact using Aether, extracts the model, and loads it

#### Scenario: No ESM model provided
- **WHEN** the `esm` parameter is not set
- **THEN** the Mojo logs a warning and skips pipeline execution

#### Scenario: ESM file not found
- **WHEN** the `esm` parameter points to a non-existent file
- **THEN** the Mojo throws `MojoExecutionException` with a descriptive message

### Requirement: Model version from ESM model
`PipelineMojo` SHALL extract the model name and version from the loaded `EsmModel`. The `modelVersion` parameter SHALL override the version if explicitly set.

#### Scenario: Version from ESM model
- **WHEN** the ESM model has version "1.0.0" and no `modelVersion` parameter is set
- **THEN** the model version used is "1.0.0"

#### Scenario: Version override via parameter
- **WHEN** `<modelVersion>2.0.0</modelVersion>` is set
- **THEN** the model version used is "2.0.0"
