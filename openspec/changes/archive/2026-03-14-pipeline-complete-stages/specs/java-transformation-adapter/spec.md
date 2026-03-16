## ADDED Requirements

### Requirement: JavaTransformationAdapter implements TransformationAdapter for Java-based stages
The `JavaTransformationAdapter` class SHALL implement `TransformationAdapter` and handle transformation stages that have no ETL file and no Zeta class — where the transformation is a pure Java WorkClass.

The adapter SHALL:
- Return `TransformationEngine.JAVA` from `getEngine()`
- Support `ASM2EXPRESSION` as its initial stage
- Be extensible to other Java-only stages in future

#### Scenario: getEngine returns JAVA
- **WHEN** `javaAdapter.getEngine()` is called
- **THEN** it SHALL return `TransformationEngine.JAVA`

#### Scenario: supports ASM2EXPRESSION
- **WHEN** `javaAdapter.supports(PipelineStage.ASM2EXPRESSION)` is called
- **THEN** it SHALL return `true`

#### Scenario: does not support ETL stages
- **WHEN** `javaAdapter.supports(PipelineStage.ESM2PSM)` is called
- **THEN** it SHALL return `false`

### Requirement: JavaTransformationAdapter executes ASM2EXPRESSION via Java WorkClass
When executing `ASM2EXPRESSION`, the adapter SHALL invoke the Java-based expression transformation directly (not via ETL script or Zeta class).

#### Scenario: successful ASM2EXPRESSION execution returns SUCCESS
- **WHEN** `javaAdapter.execute(ASM2EXPRESSION, config)` is called with valid models
- **THEN** the result status SHALL be `PipelineStatus.SUCCESS`
- **THEN** the result engine SHALL be `TransformationEngine.JAVA`

#### Scenario: execution failure returns FAILED with error details
- **WHEN** `javaAdapter.execute(ASM2EXPRESSION, config)` fails due to invalid model
- **THEN** the result status SHALL be `PipelineStatus.FAILED`
- **THEN** the result SHALL contain at least one `PipelineError` with category `TRANSFORMATION`

### Requirement: TransformationEngine enum includes JAVA value
The `TransformationEngine` enum SHALL include a `JAVA` value in addition to `ETL` and `ZETA`.

#### Scenario: JAVA engine value exists
- **WHEN** `TransformationEngine.valueOf("JAVA")` is called
- **THEN** it SHALL return `TransformationEngine.JAVA` without throwing
