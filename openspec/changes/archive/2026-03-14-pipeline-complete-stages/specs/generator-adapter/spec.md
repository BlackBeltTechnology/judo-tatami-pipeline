## ADDED Requirements

### Requirement: GeneratorAdapter interface defines template-driven generation contract
A `GeneratorAdapter` interface SHALL be created with:
- `GeneratorResult generate(GeneratorConfig config, TransformationContext context)` — executes the generator
- `boolean supports(String template)` — returns true if this adapter handles the given template identifier

#### Scenario: GeneratorAdapter is an interface
- **WHEN** a class implements `GeneratorAdapter`
- **THEN** it SHALL be required to provide `generate()` and `supports()` implementations

### Requirement: TemplateGeneratorAdapter implements GeneratorAdapter for SDK/UI generators
`TemplateGeneratorAdapter` SHALL implement `GeneratorAdapter` and delegate to template-driven generation engines (e.g., `judo-psm-generator-sdk-core`).

Supported templates include:
- `psm-sdk-core` — SDK code generation from PSM model via judo-psm-generator-sdk-core
- `esm-fullstack` — Full-stack template from ESM model
- `ui-react` — UI React template generation

#### Scenario: supports returns true for psm-sdk-core template
- **WHEN** `templateAdapter.supports("psm-sdk-core")` is called
- **THEN** it SHALL return `true`

#### Scenario: generate produces GeneratorResult with artifacts
- **WHEN** `templateAdapter.generate(config, context)` is called with a valid PSM in the context
- **THEN** the result SHALL contain a list of generated artifact paths
- **THEN** the result status SHALL be `GeneratorStatus.SUCCESS`

#### Scenario: generate failure returns FAILED result
- **WHEN** template execution throws an exception
- **THEN** the result status SHALL be `GeneratorStatus.FAILED`
- **THEN** the result SHALL include an error message

### Requirement: PipelineAggregator.execute() runs configured generators after transformations complete
After all transformation stages succeed (or partially succeed), `execute()` SHALL run all configured generators in order.

#### Scenario: generators run after successful transformation
- **WHEN** all configured transformation stages succeed
- **THEN** `execute()` SHALL invoke each configured `GeneratorAdapter`
- **THEN** `PipelineResult` SHALL include generator results

#### Scenario: generators do not run after critical transformation failure
- **WHEN** a transformation stage returns `PipelineStatus.FAILED`
- **THEN** configured generators SHALL NOT run
- **THEN** the pipeline SHALL halt at the failed stage
