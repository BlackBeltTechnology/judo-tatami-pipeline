## ADDED Requirements

### Requirement: GeneratorWork executes generator engines as workflow Work
`GeneratorWork` SHALL extend `AbstractTransformationWork` and dispatch to the appropriate generator engine (`PsmGenerator`, `EsmGenerator`, `UiGenerator`) based on the `engine` field in its configuration.

#### Scenario: PSM generator execution
- **WHEN** `GeneratorWork` has `engine: "psm"` and `TransformationContext` contains a `PsmModel`
- **THEN** it calls `PsmGenerator.generateToDirectory()` with the in-memory `PsmModel`
- **AND** generated files are written to the configured `targetDirectory`

#### Scenario: ESM generator execution
- **WHEN** `GeneratorWork` has `engine: "esm"` and `TransformationContext` contains an `EsmModel`
- **THEN** it calls `EsmGenerator.generateToDirectory()` with the in-memory `EsmModel`

#### Scenario: UI generator execution
- **WHEN** `GeneratorWork` has `engine: "ui"` and `TransformationContext` contains a `UiModel`
- **THEN** it calls `UiGenerator.generateToDirectory()` with the in-memory `UiModel`

#### Scenario: Unknown engine type
- **WHEN** `GeneratorWork` has an unrecognized `engine` value
- **THEN** it throws `IllegalArgumentException`

### Requirement: GeneratorWork reads models from TransformationContext
`GeneratorWork` SHALL read the required model directly from `TransformationContext.getByClass()` — no file I/O for model access.

#### Scenario: Model available in context
- **WHEN** `PsmModel` is present in `TransformationContext`
- **THEN** `GeneratorWork` uses it directly without loading from file

#### Scenario: Model not yet available
- **WHEN** the required model is not in `TransformationContext`
- **THEN** `GeneratorWork` throws an exception with a descriptive message indicating which model is missing and suggesting the correct `after` dependency

### Requirement: GeneratorWork resolves template URIs
`GeneratorWork` SHALL resolve template URIs from the `uris` list to create `ModelGeneratorContext`. For `mvn:` URIs, it SHALL use a URI resolver function from `TransformationContext`.

#### Scenario: File URI resolution
- **WHEN** a URI is a local file path
- **THEN** it is resolved directly to a `File` URI

#### Scenario: Maven artifact URI resolution
- **WHEN** a URI starts with `mvn:`
- **THEN** `GeneratorWork` uses the resolver function from `TransformationContext` to resolve it to a local file URI

### Requirement: GeneratorWork passes template parameters
`GeneratorWork` SHALL pass `templateParameters` from its configuration to the generator engine as extra context variables.

#### Scenario: Template parameters available in Handlebars context
- **WHEN** `templateParameters` contains `{apiPrefix: "com.example.api"}`
- **THEN** the Handlebars template context has access to `apiPrefix` variable
