# Documentation Specification

## Overview

This specification defines the requirements for documentation updates including format conversion and transformation documentation.

## ADDED Requirements

### Requirement: REQ-DOC-001 - AsciiDoc to Markdown Conversion

AsciiDoc files (except those in pages/ directories) SHALL be converted to Markdown.

#### Scenario: README conversion
- Given: README.adoc exists
- When: Documentation conversion is performed
- Then: README.md is created with equivalent content
- And: README.adoc is removed

#### Scenario: CONTRIBUTING conversion
- Given: CONTRIBUTING.adoc exists
- When: Documentation conversion is performed
- Then: CONTRIBUTING.md is created with equivalent content

#### Scenario: Pages directory exclusion
- Given: AsciiDoc files exist in pages/ directory
- When: Documentation conversion is performed
- Then: Files in pages/ directory are NOT converted
- And: Antora-style documentation is preserved

### Requirement: REQ-DOC-002 - PlantUML to Mermaid Conversion

PlantUML diagrams in converted documents SHALL be converted to Mermaid.

#### Scenario: Sequence diagram conversion
- Given: A PlantUML sequence diagram
- When: The containing document is converted
- Then: The diagram is converted to Mermaid syntax
- And: The diagram renders equivalently

#### Scenario: Component diagram conversion
- Given: A PlantUML component diagram
- When: The containing document is converted
- Then: The diagram is converted to Mermaid syntax

#### Scenario: Activity diagram conversion
- Given: A PlantUML activity diagram
- When: The containing document is converted
- Then: The diagram is converted to Mermaid flowchart syntax

### Requirement: REQ-DOC-003 - Transformation Rule Documentation

All transformation rules SHALL be documented.

#### Scenario: Documentation directory structure
- Given: Transformation documentation is created
- When: The docs/transformation/ directory is checked
- Then: Documentation files exist for each transformation module

#### Scenario: ESM2PSM documentation
- Given: ESM2PSM transformation exists
- When: Documentation is complete
- Then: All transformation rules are documented
- And: Input/output mappings are described
- And: Extension methods are documented

#### Scenario: Rule description format
- Given: A transformation rule is documented
- When: The documentation is read
- Then: The rule name, purpose, and mapping are clear
- And: Any guards or conditions are explained

### Requirement: REQ-DOC-004 - README Updates

Project README files SHALL be updated with current information.

#### Scenario: Root README update
- Given: The root README is converted to Markdown
- When: Documentation is complete
- Then: Build instructions are current
- And: Module descriptions are accurate
- And: Links are working

#### Scenario: Module README updates
- Given: Module-specific READMEs exist
- When: Documentation is complete
- Then: Module purpose is clearly described
- And: Usage examples are provided where appropriate

### Requirement: REQ-DOC-005 - AGENTS.md Accuracy

The AGENTS.md file SHALL accurately reflect the project structure.

#### Scenario: Project structure accuracy
- Given: AGENTS.md describes the project
- When: The file is reviewed
- Then: All modules are listed
- And: Technology stack is current
- And: Build commands are correct

#### Scenario: Zeta information
- Given: AGENTS.md is updated
- When: Zeta integration is complete
- Then: Zeta annotations are documented
- And: Dual mode configuration is explained
- And: Testing patterns are described

### Requirement: REQ-DOC-006 - API Documentation

Public APIs SHALL be documented with Javadoc.

#### Scenario: Zeta executor documentation
- Given: Esm2PsmZeta class is created
- When: The class is documented
- Then: Public methods have Javadoc
- And: Usage examples are provided
- And: Parameters are described

#### Scenario: Common module documentation
- Given: judo-tatami-common module is created
- When: Public classes are documented
- Then: TransformationMode and ValidationMode are documented
- And: ModelComparator usage is documented
