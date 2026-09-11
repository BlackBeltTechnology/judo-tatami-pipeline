# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.report`

Renders finished `BenchmarkResult` lists into a self-contained HTML comparison report.

| File | Purpose |
|---|---|
| `HtmlReportGenerator.java` | Emits one HTML page from `List<BenchmarkResult>`: summary table (ETL avg, Zeta avg, avg speedup), Chart.js time + speedup canvases, and a per-run detail table. Exports `generate(List<BenchmarkResult>, File)`, which `mkdirs()` the parent and overwrites the target. Summary and charts count only non-failed runs; failed runs still render as a `FAILED` row carrying `getErrorMessage()`. Chart.js loads from a CDN, so the report needs network to draw. |
