# Pipeline Generators Specification

## Purpose

Defines how pipeline generators produce source code from the models (generator Works, template URIs, target directories, errors and result aggregation).

## Requirements

### Requirement: Generator Engine Adapter Interface
The system SHALL provide a common interface for all generator engine adapters.

#### Scenario: All generators implement adapter interface
- **GIVEN** a generator engine adapter (ESM, PSM, JSL, or UI)
- **WHEN** inspecting the adapter
- **THEN** it shall implement GeneratorEngineAdapter interface
- **AND** it shall provide generate() method accepting GeneratorParameter

#### Scenario: Adapter wraps existing generator
- **GIVEN** an existing generator (e.g., EsmGenerator)
- **WHEN** creating the adapter
- **THEN** the adapter shall delegate to the wrapped generator
- **AND** the adapter shall not modify the generator's behavior

#### Scenario: Adapter returns generator result
- **GIVEN** a generator adapter executing generation
- **WHEN** generation completes
- **THEN** a GeneratorResult shall be returned
- **AND** the result shall contain generated files
- **AND** the result shall contain discriminator information

### Requirement: ESM Generator Adapter
The system SHALL provide an adapter for ESM-based code generation.

#### Scenario: Execute ESM generator with valid model
- **GIVEN** a valid ESM model
- **AND** a generator configuration with ESM engine
- **WHEN** executing EsmGeneratorAdapter
- **THEN** generation shall succeed
- **AND** files shall be generated according to template
- **AND** generation shall respect discriminator expression

#### Scenario: ESM generator with actor type discriminator
- **GIVEN** an ESM model with multiple ActorTypes
- **AND** a discriminator expression filtering by actor type name
- **WHEN** executing EsmGeneratorAdapter
- **THEN** only ActorTypes matching the discriminator shall be used
- **AND** generation shall occur only for matching ActorTypes

#### Scenario: ESM generator with template configuration
- **GIVEN** an ESM model
- **AND** a template specified (e.g., judo-esm-fullstack-project-template)
- **WHEN** executing EsmGeneratorAdapter
- **THEN** the specified template shall be loaded
- **AND** generation shall use the loaded template

#### Scenario: ESM generator with invalid model
- **GIVEN** an invalid ESM model (metamodel mismatch)
- **WHEN** executing EsmGeneratorAdapter
- **THEN** a GeneratorException shall be thrown
- **AND** the exception shall include details of the validation error

### Requirement: PSM Generator Adapter
The system SHALL provide an adapter for PSM-based code generation.

#### Scenario: Execute PSM generator with valid model
- **GIVEN** a valid PSM model
- **AND** a generator configuration with PSM engine
- **WHEN** executing PsmGeneratorAdapter
- **THEN** generation shall succeed
- **AND** files shall be generated according to template
- **AND** generation shall respect discriminator expression

#### Scenario: PSM generator with actor type discriminator
- **GIVEN** a PSM model with multiple ActorTypes
- **AND** a discriminator expression filtering by actor type name
- **WHEN** executing PsmGeneratorAdapter
- **THEN** only ActorTypes matching the discriminator shall be used
- **AND** generation shall occur only for matching ActorTypes

#### Scenario: PSM generator with SDK template
- **GIVEN** a PSM model
- **AND** template set to judo-psm-generator-sdk-core
- **WHEN** executing PsmGeneratorAdapter
- **THEN** SDK code shall be generated for matching ActorTypes
- **AND** generated code shall follow SDK template structure

#### Scenario: PSM generator with JAX-RS template
- **GIVEN** a PSM model
- **AND** template set to judo-psm-generator-jaxrs
- **WHEN** executing PsmGeneratorAdapter
- **THEN** JAX-RS code shall be generated for matching ActorTypes
- **AND** generated code shall follow JAX-RS template structure

### Requirement: JSL Generator Adapter
The system SHALL provide an adapter for JSL-based code generation.

#### Scenario: Execute JSL generator with valid model
- **GIVEN** a valid JSL model
- **AND** a generator configuration with JSL engine
- **WHEN** executing JslGeneratorAdapter
- **THEN** generation shall succeed
- **AND** files shall be generated according to template

#### Scenario: JSL generator with custom discriminator
- **GIVEN** a JSL model
- **AND** a discriminator expression using JSL-specific properties
- **WHEN** executing JslGeneratorAdapter
- **THEN** the discriminator shall be evaluated with JSL context
- **AND** only matching elements shall be used for generation

#### Scenario: JSL generator with fullstack template
- **GIVEN** a JSL model
- **AND** template set to judo-jsl-fullstack-karaf-project-template
- **WHEN** executing JslGeneratorAdapter
- **THEN** fullstack Karaf project structure shall be generated

### Requirement: UI Generator Adapter
The system SHALL provide an adapter for UI-based code generation.

#### Scenario: Execute UI generator with valid model
- **GIVEN** a valid UI model
- **AND** a generator configuration with UI engine
- **WHEN** executing UiGeneratorAdapter
- **THEN** generation shall succeed
- **AND** files shall be generated according to template

#### Scenario: UI generator with actor type discriminator
- **GIVEN** a UI model with multiple ActorTypes
- **AND** a discriminator expression filtering by actor type name
- **WHEN** executing UiGeneratorAdapter
- **THEN** only ActorTypes matching the discriminator shall be used

#### Scenario: UI generator with React template
- **GIVEN** a UI model
- **AND** template set to judo-ui-react-template
- **WHEN** executing UiGeneratorAdapter
- **THEN** React application shall be generated for matching ActorTypes
- **AND** generated React app shall follow template structure

#### Scenario: UI generator with TypeScript REST template
- **GIVEN** a UI model
- **AND** template set to judo-ui-typescript-rest-template
- **WHEN** executing UiGeneratorAdapter
- **THEN** TypeScript REST client shall be generated

### Requirement: Discriminator Evaluation
The system SHALL evaluate discriminator expressions to filter elements for generation.

#### Scenario: Evaluate equality discriminator
- **GIVEN** a discriminator expression `actorType.name == 'RestActorType'`
- **AND** an ActorType with name "RestActorType"
- **WHEN** evaluating the discriminator
- **THEN** the result shall be true

#### Scenario: Evaluate inequality discriminator
- **GIVEN** a discriminator expression `actorType.name != 'BrowserActorType'`
- **AND** an ActorType with name "RestActorType"
- **WHEN** evaluating the discriminator
- **THEN** the result shall be true

#### Scenario: Evaluate compound discriminator
- **GIVEN** a discriminator expression `actorType.name == 'RestActorType' && model.name == 'MyModel'`
- **AND** matching conditions
- **WHEN** evaluating the discriminator
- **THEN** the result shall be true

#### Scenario: Evaluate discriminator with method call
- **GIVEN** a discriminator expression `actorType.name.startsWith('Rest')`
- **AND** an ActorType with name "RestActorType"
- **WHEN** evaluating the discriminator
- **THEN** the result shall be true

#### Scenario: Evaluate discriminator with null check
- **GIVEN** a discriminator expression `actorType.description != null`
- **AND** an ActorType with null description
- **WHEN** evaluating the discriminator
- **THEN** the result shall be false

#### Scenario: Evaluate invalid discriminator expression
- **GIVEN** a discriminator expression with invalid syntax
- **WHEN** evaluating the discriminator
- **THEN** a DiscriminatorException shall be thrown
- **AND** the exception shall include the expression and error location

### Requirement: Discriminator Context Variables
The system SHALL provide context variables for discriminator evaluation.

#### Scenario: ESM discriminator context
- **GIVEN** an ESM-based generator
- **WHEN** evaluating discriminator expression
- **THEN** `#actorType` shall be available (current ActorType)
- **AND** `#model` shall be available (ESM Model)
- **AND** additional variables from config shall be available

#### Scenario: PSM discriminator context
- **GIVEN** a PSM-based generator
- **WHEN** evaluating discriminator expression
- **THEN** `#actorType` shall be available (current ActorType)
- **AND** `#model` shall be available (PSM Model)
- **AND** `#entityType` shall be available (current EntityType if applicable)

#### Scenario: JSL discriminator context
- **GIVEN** a JSL-based generator
- **WHEN** evaluating discriminator expression
- **THEN** `#element` shall be available (current JSL element)
- **AND** `#model` shall be available (JSL Model)

#### Scenario: UI discriminator context
- **GIVEN** a UI-based generator
- **WHEN** evaluating discriminator expression
- **THEN** `#actorType` shall be available (current ActorType)
- **AND** `#application` shall be available (UI Application)
- **AND** `#model` shall be available (UI Model)

### Requirement: Template Loading
The system SHALL load template descriptors from template projects.

#### Scenario: Load template by name
- **GIVEN** a template name (e.g., judo-psm-generator-sdk-core)
- **WHEN** loading the template
- **THEN** the template descriptor YAML shall be loaded
- **AND** template files shall be accessible

#### Scenario: Load template with custom location
- **GIVEN** a template name with custom path
- **WHEN** loading the template
- **THEN** the template from the custom location shall be loaded

#### Scenario: Template not found
- **GIVEN** a template name that does not exist
- **WHEN** loading the template
- **THEN** a TemplateNotFoundException shall be thrown
- **AND** the exception shall include the template name

#### Scenario: Invalid template descriptor
- **GIVEN** a template with invalid descriptor YAML
- **WHEN** loading the template
- **THEN** a TemplateException shall be thrown
- **AND** the exception shall include the validation error

### Requirement: Target Directory Resolution
The system SHALL resolve target directories with property expansion.

#### Scenario: Resolve target directory with property expansion
- **GIVEN** a target directory with `${project.basedir}` reference
- **WHEN** resolving the target directory
- **THEN** the property shall be expanded to actual project base directory

#### Scenario: Resolve relative target directory
- **GIVEN** a relative target directory path
- **WHEN** resolving the target directory
- **THEN** the path shall be resolved relative to project root

#### Scenario: Resolve absolute target directory
- **GIVEN** an absolute target directory path
- **WHEN** resolving the target directory
- **THEN** the absolute path shall be used as-is

### Requirement: Generator Error Handling
The system SHALL handle generator errors gracefully.

#### Scenario: Generator with template error
- **GIVEN** a template with syntax error
- **WHEN** executing generator
- **THEN** a TemplateProcessingException shall be thrown
- **AND** the exception shall include the template name and error location

#### Scenario: Generator with file write error
- **GIVEN** a target directory without write permissions
- **WHEN** executing generator
- **THEN** a FileWriteException shall be thrown
- **AND** the exception shall include the target path and reason

#### Scenario: Generator with discriminator evaluation error
- **GIVEN** a discriminator expression that throws exception
- **WHEN** executing generator
- **THEN** a DiscriminatorException shall be thrown
- **AND** the element shall be excluded from generation
- **AND** the exception shall be logged

### Requirement: Concurrent Generation
The system SHALL support concurrent generation for multiple discriminators.

#### Scenario: Generate for multiple discriminators in parallel
- **GIVEN** multiple ActorTypes matching discriminator
- **AND** parallel execution enabled
- **WHEN** executing generator
- **THEN** generation shall occur in parallel for each ActorType
- **AND** total execution time shall be less than sequential

#### Scenario: Concurrent generation with thread safety
- **GIVEN** multiple ActorTypes being generated in parallel
- **WHEN** accessing shared resources (e.g., model)
- **THEN** no race conditions shall occur
- **AND** generation shall be thread-safe

### Requirement: Generator Result Aggregation
The system SHALL aggregate results from all generator executions.

#### Scenario: Aggregate results from multiple generators
- **GIVEN** multiple generator configurations
- **WHEN** executing all generators
- **THEN** a combined GeneratorResult shall be returned
- **AND** the result shall contain generated files from all generators
- **AND** the result shall contain metrics per generator

#### Scenario: Aggregate successful and failed generators
- **GIVEN** multiple generator configurations
- **AND** some generators succeed, some fail
- **WHEN** executing all generators
- **THEN** the result shall have status PARTIAL
- **AND** successful generator outputs shall be included
- **AND** failed generator errors shall be included

#### Scenario: Write generator result summary
- **GIVEN** generator execution complete
- **WHEN** writing result summary
- **THEN** a table shall be printed showing each generator's status
- **AND** generated file counts shall be shown
- **AND** execution times shall be shown
