# AGENTS.md — `generator-templates` (test fixtures)

Tiny Handlebars templates for `GeneratorWork` tests. Each engine dir holds descriptor YAML(s) (`<type>.yaml`) and templates.

| Path | Purpose |
| --- | --- |
| `psm/base/` | `psm-test` (model.txt, `<actor>/actor.txt`, vars.txt printing `p` and `myKey`), `psm-helper` (uses `helperMarker` + `accessorTag` of a helper jar), `psm-broken` (syntax error). See change: yaml-pipeline-generators. |
| `psm/override/` | `psm-test` override: `model.txt` from `model-override.hbs` (layering tests). See change: yaml-pipeline-generators. |
| `esm/base/` | `esm-test`: model.txt + one file per actor type. See change: yaml-pipeline-generators. |
| `ui/base/` | `ui-test`: one `<application>/app.txt` per application (`applicationBased`). See change: yaml-pipeline-generators. |
