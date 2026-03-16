# Zeta Transformation Refactoring Specification

## ADDED Requirements

### Requirement: @Primary Annotation Removal

Zeta transformation rules MUST NOT use the `@Primary` annotation. The combination of `@Transform(type = X.class)` with a single `TransformFunction<X, Y>` for that source type is sufficient to define the transformation rule.

#### Scenario: Primary annotation is not required

Given a Zeta transformation rule with `@Transform(type = Model.class)`
When the rule is processed by the Zeta framework
Then the `@Primary` annotation is not present
And the rule still correctly transforms source elements to target elements

#### Scenario: Multiple rules for same source type use guards

Given multiple Zeta transformation rules with the same `@Transform(type = X.class)`
When each rule has a distinct guard condition
Then no single rule should be marked as `@Primary`
And each rule is selected based on its guard evaluation

### Requirement: Named equivalent() Method Usage

All `ctx.equivalent()` calls MUST use the named form `ctx.equivalent(source, RULE_NAME)` (2-argument form) instead of the type-based form `ctx.equivalent(source, targetClass)`.

#### Scenario: Named equivalent resolves to specific rule

Given a transformation rule that needs to invoke another rule
When calling `ctx.equivalent(source, CREATE_ENTITY_TYPE)`
Then the Zeta framework invokes the rule named "CreateEntityType"
And returns the transformed element

#### Scenario: Named equivalent ensures correct rule selection

Given multiple rules can transform the same source type via guards
When using named equivalent with specific rule name
Then the correct rule is invoked based on the rule name
Rather than relying on type-based resolution which may be ambiguous

### Requirement: ETL Difference Comments

All Zeta transformation rules MUST include inline comments documenting differences from the equivalent ETL transformation.

#### Scenario: Rule has implementation difference from ETL

Given a Zeta transformation rule with implementation that differs from ETL
When the rule is documented
Then a Javadoc comment explains the difference
And the comment references the ETL equivalent pattern

#### Scenario: Rule uses different API method than ETL

Given a Zeta rule that uses `ctx.createTarget()` instead of ETL's explicit ID construction
When the rule is documented
Then a comment explains that Zeta auto-generates IDs
And the comment shows the ETL pattern for reference

## MODIFIED Requirements

### Requirement: Existing Zeta Transformation Rules

Existing Zeta transformation rules in the following files MUST be modified:
- `NamespaceRules.java`
- `TypeRules.java`
- `MeasureRules.java`
- `DataRules.java`
- `ServiceRules.java`
- `OperationRules.java`
- `ActorRules.java`
- `ExpressionTypeRules.java`

#### Scenario: Remove @Primary from NamespaceRules

Given the file `NamespaceRules.java`
When processing the transformation rules
Then remove `@Primary` from `createModel()` method
And remove `@Primary` from `createPackage()` method

#### Scenario: Update equivalent calls in NamespaceRules

Given the file `NamespaceRules.java`
When processing equivalent() calls
Then update `ctx.equivalent(source, Model.class)` to `ctx.equivalent(source, CREATE_MODEL)`
And similar updates for Package transformations

#### Scenario: Remove @Primary from all rule files

Given all 8 Zeta transformation rule files
When processing the files
Then remove all `@Primary` annotations from all transformation rules
And verify no regression in test results

### Requirement: Type-based equivalent() Calls

All type-based `ctx.equivalent(source, targetClass)` calls MUST be updated to named form.

#### Scenario: Convert type-based to named equivalent

Given a call `ctx.equivalent(source, Attribute.class)`
When updating to named form
Then change to `ctx.equivalent(source, CREATE_ATTRIBUTE)`
And update the static import for the rule name constant

#### Scenario: Convert container equivalent calls

Given a call `ctx.equivalent(container, Measure.class)`
When updating to named form
Then change to `ctx.equivalent(container, CREATE_MEASURE)`
And update all similar calls throughout the codebase

## REMOVED Requirements

### Requirement: @Primary Annotation Usage

The `@Primary` annotation pattern MUST be removed from the Zeta transformation codebase.

#### Scenario: @Primary no longer appears in rule files

Given the Zeta transformation rule files
When searching for `@Primary`
Then no occurrences are found
And the annotation is no longer imported or used

## Requirements Cross-Reference

| Requirement | Affected Files | Validation Method |
|-------------|----------------|-------------------|
| @Primary Removal | 8 rule files | Search for @Primary = 0 results |
| Named equivalent() Usage | 8 rule files | Named equivalent calls use RULE_NAME |
| ETL Difference Comments | 8 rule files | Javadoc comments added |
| Rule Modifications | 8 rule files | All tests pass |
| Type-based equivalent Removal | 8 rule files | No type-based equivalent() calls |
| @Primary Annotation Removed | 8 rule files | @Primary annotation not imported |
