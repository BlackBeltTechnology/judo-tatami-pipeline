## 1. Delete stale files

- [x] 1.1 Delete `README.adoc`
- [x] 1.2 Delete `CONTRIBUTING.adoc`
- [x] 1.3 Delete `judo-tatami-workflow-pipeline-maven-plugin/README.adoc`
- [x] 1.4 Delete `judo-tatami-workflow-pipeline-maven-plugin-docs/` directory (pages/index.adoc, pages/_attributes.adoc, _attributes.adoc)

## 2. Rewrite README.md

- [x] 2.1 Rewrite `README.md` with correct project name, badge, introduction, quick start, module table, 12 pipeline stages, 3 engines, docs index, build instructions, license

## 3. Update legacy plugin README

- [x] 3.1 Rewrite `judo-tatami-workflow-pipeline-maven-plugin/README.md` as thin pointer to new docs (label as legacy, link to migration guide and user guide)

## 4. Fix transformation docs

- [x] 4.1 Update `docs/transformation/README.md` — change EPSILON to ETL, remove DUAL, update Maven plugin reference to `judo-pipeline-maven-plugin`, fix See Also links
- [x] 4.2 Update `docs/transformation/esm2psm.md` — update Maven plugin reference to `judo-pipeline-maven-plugin`
- [x] 4.3 Update `docs/transformation/asm2script.md` — update Maven plugin reference, fix "currently falls back to Epsilon" language, update engine names
- [x] 4.4 Update `docs/transformation/script2operation.md` — same fixes as asm2script.md
