# `TemplateLoader.java`

Resolves a template name to a `URI` for the engine adapters. Exports `resolve(templateName, configMap)`; config keys `CONFIG_KEY_TEMPLATE_URI = "templateUri"`, `CONFIG_KEY_TEMPLATE_DIR = "templateDir"`.
Resolution order: `templateUri`, `templateDir`, classpath `/{name}/template.yaml`, `/{name}/descriptor.yaml`.
Caches resolved URIs in plain `HashMap` — not thread-safe. Unresolvable or unreachable URI → `PipelineException`.