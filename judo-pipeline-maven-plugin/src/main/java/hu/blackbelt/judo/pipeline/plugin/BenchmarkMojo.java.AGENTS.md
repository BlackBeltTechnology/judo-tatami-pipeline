# `BenchmarkMojo.java`

Goal `benchmark`, phase `verify`, `requiresDependencyResolution = COMPILE` — the only Mojo here declared `threadSafe = false`.
Parameters: `pipeline.benchmarkMode` (`synthetic`/`real`/`both`, default `synthetic`), `pipeline.benchmarkSizes` (default `10,100,500,1000`), `pipeline.benchmarkIterations` (default `3`), `pipeline.memoryProfiling`, `pipeline.htmlReport` (skipped when unset), `pipeline.benchmarkOutput`.