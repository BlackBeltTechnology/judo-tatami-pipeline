# `META-INF/m2e` — Eclipse m2e lifecycle mapping shipped inside the plugin jar

| File | Purpose |
|---|---|
| `lifecycle-mapping-metadata.xml` | Tells m2e how to treat this plugin's three goals inside the Eclipse workspace build. One `pluginExecution` filters goals `psm-default-workflow`, `esm-default-workflow`, `default-workflow` and maps them to `<execute>` with `runOnIncremental=false`, `runOnConfiguration=true` — model generation runs on project configuration/full build only, never on every incremental save. Adding a goal to the plugin without listing it here makes m2e flag it as "not covered by lifecycle configuration". |
