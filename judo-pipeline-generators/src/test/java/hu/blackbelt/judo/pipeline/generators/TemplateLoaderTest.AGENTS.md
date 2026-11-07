# `TemplateLoaderTest.java`

Spec for `TemplateLoader`, which resolves a generator template to a URI from
three sources, in priority order.

**Resolution order and precedence**

- `templateUri` in the generator's config map wins. It must point at an existing
  file; a missing file raises `PipelineException` rather than falling through.
- `templateDir` in the config map is used next, and likewise must exist.
- When both keys are present, `templateUri` is preferred — asserted explicitly.
- Otherwise the template is looked up on the classpath; a name found on no
  source raises `PipelineException`.

**Caching.** Repeated `resolve` calls for the same template return the cached
URI — a caller must not rely on the filesystem being re-probed per call.

**Degenerate input.** A null config map and an empty config map are both handled
without an NPE; they simply degrade to classpath lookup.

**Construction.** The no-arg constructor uses the thread context `ClassLoader`;
the one-arg constructor stores the supplied loader and uses it for classpath
resolution — the lever for OSGi / plugin classloading.

**Constants.** `CONFIG_KEY_TEMPLATE_URI` is pinned to `"templateUri"` and
`CONFIG_KEY_TEMPLATE_DIR` to `"templateDir"`; these strings are the public YAML
surface, so the test freezes them against refactoring.
