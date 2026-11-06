## 1. Pipeline Diagram

- [x] 1.1 Add JSL entry point to the Transformation Pipeline diagram with two branches: `jsl2psm → PSM` and `jsl2ui → UI Model`
- [x] 1.2 Add `esm2ui → UI Model` branch to the ESM section of the pipeline diagram
- [x] 1.3 Add `ui-validation` as a validation step next to the UI model in the diagram

## 2. Directory Structure

- [x] 2.1 Remove stale entries: `judo-tatami-northwind-esm`, `judo-tatami-northwind-psm`, `judo-tatami-itest` from the Directory Structure section
- [x] 2.2 Add new section "UI/Client Pipeline" under Directory Structure with `judo-tatami-esm2ui`, `judo-tatami-ui-validation`, `judo-tatami-client-workflow`, including their source repo note (`judo-tatami-client`)
- [x] 2.3 Add new section "JSL Pipeline" under Directory Structure with `judo-tatami-jsl-jsl2psm`, `judo-tatami-jsl-jsl2ui`, including their source repo note (`judo-tatami-jsl`)

## 3. Transformation Modules Table

- [x] 3.1 Add row for `judo-tatami-esm2ui` (Source: ESM, Target: UI, Technology: ETL/Zeta, Description: Generate UI model from Enterprise Service Model)
- [x] 3.2 Add row for `judo-tatami-ui-validation` (Source: UI, Target: -, Technology: Java, Description: UI model validation)
- [x] 3.3 Add row for `judo-tatami-jsl-jsl2psm` (Source: JSL, Target: PSM, Technology: ETL/Zeta, Description: Transform JSL source model to Platform Specific Model)
- [x] 3.4 Add row for `judo-tatami-jsl-jsl2ui` (Source: JSL, Target: UI, Technology: ETL/Zeta, Description: Transform JSL source model to UI model)
- [x] 3.5 Add new table section headers for "UI/Client Pipeline" and "JSL Pipeline" to keep the table organized

## 4. Multi-Repo Mapping

- [x] 4.1 Add a repo-mapping note (e.g., a small table or annotated list) explaining the 4 repos: `judo-tatami` (core/ESM/script), `judo-tatami-base` (PSM/ASM chains), `judo-tatami-client` (UI pipeline), `judo-tatami-jsl` (JSL front-end)

## 5. Related Projects

- [x] 5.1 Add `judo-tatami-client` to the Related Projects section with description: "UI/client transformation pipeline (ESM→UI)"
