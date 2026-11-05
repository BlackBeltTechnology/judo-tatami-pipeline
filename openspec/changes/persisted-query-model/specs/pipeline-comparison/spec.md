## ADDED Requirements

### Requirement: Query Model Artifact Comparison
`PipelineComparator` SHALL exclude `*-query.model` from the textual comparison and SHALL compare it per key (`QueryModelInfo` query, navigation and data-query entries) in every mode, `STRICT` included, ignoring aliases, `Target.index` and root order, which differ between equal builds.

#### Scenario: Two equal parallel builds
- **GIVEN** two builds of the same model with `parallel: true`
- **WHEN** `PipelineComparator` compares their output
- **THEN** the query artifacts SHALL be reported EQUIVALENT
- **AND** differing aliases, `Target.index` values and root order SHALL NOT be reported

#### Scenario: Strict mode
- **GIVEN** two equal builds whose query artifacts differ only in aliases, `Target.index` and root order
- **WHEN** `PipelineComparator` compares them with `STRICT`
- **THEN** the query artifacts SHALL be reported EQUIVALENT
- **AND** no textual difference SHALL be reported for `*-query.model`

#### Scenario: Query entry missing
- **GIVEN** a build whose query artifact lacks one `dataQueries` entry that the other build has
- **WHEN** `PipelineComparator` compares the output
- **THEN** the result SHALL be DIFFERENT
- **AND** the difference SHALL name the missing key

#### Scenario: Artifact present in one output only
- **GIVEN** one output tree with `<name>-query.model` and one without
- **WHEN** `PipelineComparator` compares the trees
- **THEN** the file SHALL be reported as a missing or an extra file
