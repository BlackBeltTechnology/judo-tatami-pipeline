# Pipeline Performance Benchmark Guide

This guide explains how to use the Pipeline Aggregator's benchmarking framework to
measure and compare the performance of ETL and Zeta transformation engines.

## Overview

The benchmark framework can:

- Generate synthetic models of configurable sizes (10 – 1000+ entities)
- Run each stage N times (with warmup), recording elapsed time and memory
- Compute median, min, max, stddev, and throughput
- Compare ETL vs Zeta side-by-side
- Output results as JSON and/or HTML

---

## Quick Start

```bash
# Run full benchmark (synthetic + real models)
mvn pipeline:benchmark

# Synthetic models only
mvn pipeline:benchmark -Dpipeline.benchmarkMode=synthetic

# Real models from a directory
mvn pipeline:benchmark -Dpipeline.benchmarkMode=real \
    -Dpipeline.basedir=src/test/resources/models

# Compare both engines
mvn pipeline:benchmark -Dpipeline.benchmarkMode=both

# Custom sizes and iteration count
mvn pipeline:benchmark \
    -Dpipeline.benchmarkSizes=10,100,500,1000 \
    -Dpipeline.benchmarkIterations=5

# Generate HTML report
mvn pipeline:benchmark -Dpipeline.html=target/benchmark.html
```

---

## Benchmark Modes

| Mode | Description |
|------|-------------|
| `synthetic` | Generate synthetic models of varying sizes and benchmark them |
| `real` | Benchmark real model files discovered from `--basedir` |
| `both` (default) | Run both synthetic and real benchmarks |

---

## Synthetic Model Sizes

Predefined profiles:

| Profile | Entity Count | Attrs/Entity | Relations/Entity | Depth |
|---------|-------------|--------------|-----------------|-------|
| `SMALL` | 10 | 5 | 2 | 1 |
| `MEDIUM` | 100 | 8 | 3 | 2 |
| `LARGE` | 500 | 12 | 5 | 3 |
| `XLARGE` | 1000 | 15 | 7 | 4 |

Custom sizes via `-Dpipeline.benchmarkSizes=10,50,200,500`.

---

## Benchmark Parameters

| Parameter | Property | Default | Description |
|-----------|----------|---------|-------------|
| `benchmarkMode` | `pipeline.benchmarkMode` | `both` | Benchmark mode |
| `benchmarkSizes` | `pipeline.benchmarkSizes` | `10,100,500,1000` | Entity counts (comma-separated) |
| `benchmarkIterations` | `pipeline.benchmarkIterations` | `3` | Measurement iterations |
| `warmupIterations` | `pipeline.warmupIterations` | `1` | Warmup iterations (discarded) |
| `memoryProfiling` | `pipeline.memoryProfiling` | `false` | Enable memory measurement |
| `html` | `pipeline.html` | (none) | HTML report output path |
| `basedir` | `pipeline.basedir` | `src/test/resources/models` | Real models directory |

---

## Understanding Results

### JSON Output

Results are written to `target/benchmark-pipeline-metrics.json`:

```json
{
  "benchmarkMode": "both",
  "totalRuns": 8,
  "engineComparison": [
    {
      "size": "e100_a8_r3_d2",
      "etlMedianMs": 1250,
      "zetaMedianMs": 320,
      "speedupFactor": 3.9,
      "memoryReductionPercent": 42
    }
  ],
  "results": [
    {
      "engine": "ZETA",
      "profile": "e100_a8_r3_d2",
      "medianMs": 320,
      "minMs": 298,
      "maxMs": 361,
      "stdDev": 28.4,
      "throughput": 312.5,
      "peakMemoryMb": 128,
      "error": false
    }
  ]
}
```

### HTML Report

When `--html` is specified, an HTML report is generated with:
- Bar chart: ETL vs Zeta execution time by model size
- Line chart: Speedup factor trend across sizes
- Detailed table: All metrics per run
- Summary section: Average speedup, best/worst case, memory reduction

---

## Bash Script

```bash
scripts/run-benchmark.sh
scripts/run-benchmark.sh --mode synthetic
scripts/run-benchmark.sh --sizes 10,100,500
scripts/run-benchmark.sh --iterations 10
scripts/run-benchmark.sh --memory-profiling
scripts/run-benchmark.sh --html target/benchmark.html
scripts/run-benchmark.sh --basedir /opt/models
scripts/run-benchmark.sh --help
```

---

## Memory Profiling

Enable with `-Dpipeline.memoryProfiling=true` (or `--memory-profiling` in the script).

When enabled:
- `Runtime.totalMemory() - Runtime.freeMemory()` is sampled before and during each run.
- Peak memory usage is recorded in MB.
- Memory reduction percentage (ETL vs Zeta) is reported in the comparison section.

**Note**: Memory profiling adds ~5–10% overhead per run. For pure timing benchmarks,
leave it disabled.

---

## Warmup and Variance

The benchmark automatically runs `warmupIterations` (default: 1) iterations before
recording measurements. Warmup iterations are discarded. This reduces JVM JIT noise.

The final reported value is the **median** of `benchmarkIterations` runs. Standard
deviation, min, and max are also reported to characterize variance.

For stable results: use at least 3 warmup iterations and 5 measurement iterations on
production hardware. On CI, 1 warmup + 3 iterations is a reasonable default.

---

## Baseline Tracking

The benchmark framework supports saving and comparing against a baseline:

- A baseline is saved to `target/pipeline-benchmark-baseline.json` after the first run.
- Subsequent runs compare against the baseline.
- If performance degrades by more than **20%** (configurable), the comparison is flagged.
- Baseline regressions are highlighted in the HTML report.

To reset the baseline, delete `target/pipeline-benchmark-baseline.json`.

---

## JUnit Integration

Performance tests are tagged with `@Tag("performance")` and excluded from the default
test run. Enable them with:

```bash
mvn test -Dgroups=performance
```

Or via the dedicated Maven profile:

```bash
mvn test -Pperformance
```

Individual parameterized tests run each engine against each configured model size.
Tests are skipped (not failed) if the pipeline execution itself errors out — this
prevents benchmark infrastructure failures from blocking CI.

---

## Resource Cleanup

After each benchmark run, temporary model files are deleted. Only the final JSON and HTML
reports are retained. This prevents disk accumulation when benchmarking large synthetic
models.
