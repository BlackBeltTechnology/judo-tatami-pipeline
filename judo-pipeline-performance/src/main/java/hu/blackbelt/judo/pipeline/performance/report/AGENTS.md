# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.report`

Renders finished `BenchmarkResult` lists into a self-contained HTML comparison report.

| File | Purpose |
|---|---|
| `HtmlReportGenerator.java` | `generate(List<BenchmarkResult>, File)` renders summary table + Chart.js canvases; failed runs render `FAILED` with `getErrorMessage()` → see `HtmlReportGenerator.java.AGENTS.md` |
