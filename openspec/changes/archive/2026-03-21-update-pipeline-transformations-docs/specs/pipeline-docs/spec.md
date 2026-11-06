## ADDED Requirements

### Requirement: Pipeline diagram includes JSL entry point
The transformation pipeline diagram in AGENTS.md SHALL show JSL as a top-level entry point with two branches: `jsl2psm` feeding into the existing PSM chain, and `jsl2ui` producing the UI model.

#### Scenario: Agent reads pipeline diagram
- **WHEN** an agent reads the Transformation Pipeline section of AGENTS.md
- **THEN** it SHALL see JSL as an entry point alongside ESM

#### Scenario: JSL-to-UI path is visible
- **WHEN** an agent traces the path from JSL to UI model
- **THEN** it SHALL find `jsl2ui` as a direct transformation producing the UI model

### Requirement: Pipeline diagram includes ESM-to-UI branch
The transformation pipeline diagram SHALL show `esm2ui` as a branch from ESM producing a UI model.

#### Scenario: ESM-to-UI path is visible
- **WHEN** an agent reads the pipeline diagram
- **THEN** it SHALL see `judo-tatami-esm2ui` in the ESM transformation branches

### Requirement: Directory structure lists client and JSL modules
The Directory Structure section SHALL include entries for all modules from `judo-tatami-client` and `judo-tatami-jsl` that exist on disk.

#### Scenario: Client pipeline modules are listed
- **WHEN** an agent reads the Directory Structure section
- **THEN** it SHALL find `judo-tatami-esm2ui`, `judo-tatami-ui-validation`, and `judo-tatami-client-workflow`

#### Scenario: JSL pipeline modules are listed
- **WHEN** an agent reads the Directory Structure section
- **THEN** it SHALL find `judo-tatami-jsl-jsl2psm` and `judo-tatami-jsl-jsl2ui`

### Requirement: Transformation modules table includes all 4 missing modules
The Transformation Modules table SHALL include rows for `judo-tatami-esm2ui`, `judo-tatami-ui-validation`, `judo-tatami-jsl-jsl2psm`, and `judo-tatami-jsl-jsl2ui` with correct Source, Target, Technology, and Description columns.

#### Scenario: ESM2UI in table
- **WHEN** an agent scans the Transformation Modules table
- **THEN** it SHALL find `judo-tatami-esm2ui` with Source=ESM, Target=UI, Technology=ETL/Zeta

#### Scenario: JSL2PSM in table
- **WHEN** an agent scans the Transformation Modules table
- **THEN** it SHALL find `judo-tatami-jsl-jsl2psm` with Source=JSL, Target=PSM, Technology=ETL/Zeta

#### Scenario: JSL2UI in table
- **WHEN** an agent scans the Transformation Modules table
- **THEN** it SHALL find `judo-tatami-jsl-jsl2ui` with Source=JSL, Target=UI, Technology=ETL/Zeta

### Requirement: Stale directory entries are removed
The Directory Structure section SHALL NOT contain entries for `judo-tatami-northwind-esm`, `judo-tatami-northwind-psm`, or `judo-tatami-itest` since these directories do not exist on disk.

#### Scenario: Stale entries absent
- **WHEN** an agent reads the Directory Structure section
- **THEN** it SHALL NOT find `judo-tatami-northwind-esm`, `judo-tatami-northwind-psm`, or `judo-tatami-itest`

### Requirement: Multi-repo mapping is documented
AGENTS.md SHALL include a note clarifying which git repository each pipeline section originates from (judo-tatami, judo-tatami-base, judo-tatami-client, judo-tatami-jsl).

#### Scenario: Agent identifies source repo for a module
- **WHEN** an agent needs to find the source code for `judo-tatami-esm2ui`
- **THEN** the documentation SHALL indicate it lives in `judo-tatami-client`

### Requirement: Related Projects includes judo-tatami-client
The Related Projects section SHALL list `judo-tatami-client` alongside `judo-tatami-jsl`.

#### Scenario: Client repo is listed
- **WHEN** an agent reads the Related Projects section
- **THEN** it SHALL find `judo-tatami-client` with a brief description
