# `CompareMojo.java`

Goal `compare`, phase `verify`, thread-safe. Runs the pipeline in both ETL and Zeta mode and diffs the resulting models to prove Zeta matches the ETL baseline.
`pipeline.comparisonMode` takes `STRICT`/`STRUCTURAL`/`LENIENT`, default `STRUCTURAL`; `pipeline.basedir` roots relative model paths; `pipeline.json` switches stdout to JSON.
`failOnError` defaults `true` — any difference breaks the build.