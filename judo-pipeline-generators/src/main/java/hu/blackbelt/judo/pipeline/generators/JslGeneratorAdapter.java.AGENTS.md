# `JslGeneratorAdapter.java`

Router, not an engine — JSL models reach code generation only as PSM or UI.
`supports` accepts `judo-jsl-fullstack-project-template`, `judo-jsl-springboot-template`, or any template whose lowercased name contains `"jsl"`.
`generate` prefers `uiAdapter` for a UI-bearing template with `"uiModel"`, else `psmAdapter` when `"psmModel"` present, else UI.
Neither model → `FAILED` naming `jsl2psm`/`jsl2ui`.