#!/usr/bin/env bash
# run-benchmark.sh — Execute JUDO Pipeline performance benchmarks
#
# Usage: ./run-benchmark.sh [OPTIONS]
#
# Options:
#   --mode synthetic|real|both         Benchmark mode (default: both)
#   --sizes N,N,...                    Entity counts for synthetic benchmarks (default: 10,100,500,1000)
#   --basedir PATH                     Base directory for real model benchmarks
#   --iterations N                     Number of measured iterations (default: 3)
#   --warmup N                         Number of warmup iterations (default: 2)
#   --memory-profiling                 Enable memory usage profiling
#   --html PATH                        Output path for HTML report (default: target/benchmark-report.html)
#   --help                             Show this help message
#
# Examples:
#   ./run-benchmark.sh
#   ./run-benchmark.sh --mode synthetic --sizes 10,100,500
#   ./run-benchmark.sh --mode real --basedir /path/to/models --memory-profiling
#   ./run-benchmark.sh --iterations 5 --warmup 3 --html reports/benchmark.html

set -euo pipefail

# Defaults
MODE="both"
SIZES="10,100,500,1000"
BASEDIR=""
ITERATIONS="3"
WARMUP="2"
MEMORY_PROFILING="false"
HTML_REPORT="target/benchmark-report.html"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../../../.." && pwd)"

usage() {
    grep '^#' "${BASH_SOURCE[0]}" | grep -v '#!/' | sed 's/^# \?//'
    exit 0
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --mode)
            MODE="${2:?--mode requires a value}"; shift 2 ;;
        --sizes)
            SIZES="${2:?--sizes requires values}"; shift 2 ;;
        --basedir)
            BASEDIR="${2:?--basedir requires a path}"; shift 2 ;;
        --iterations)
            ITERATIONS="${2:?--iterations requires a number}"; shift 2 ;;
        --warmup)
            WARMUP="${2:?--warmup requires a number}"; shift 2 ;;
        --memory-profiling)
            MEMORY_PROFILING="true"; shift ;;
        --html)
            HTML_REPORT="${2:?--html requires a path}"; shift 2 ;;
        --help|-h)
            usage ;;
        *)
            echo "Unknown option: $1" >&2; usage ;;
    esac
done

# Validate mode
case "${MODE}" in
    synthetic|real|both) ;;
    *) echo "ERROR: Invalid mode '${MODE}'. Valid: synthetic, real, both" >&2; exit 1 ;;
esac

echo "======================================================================"
echo " JUDO Pipeline Performance Benchmark"
echo "======================================================================"
echo " Mode:        ${MODE}"
echo " Sizes:       ${SIZES}"
echo " Iterations:  ${ITERATIONS} (${WARMUP} warmup)"
echo " Memory:      ${MEMORY_PROFILING}"
echo " HTML report: ${HTML_REPORT}"
[[ -n "${BASEDIR}" ]] && echo " Real models: ${BASEDIR}"
echo "======================================================================"
echo ""

cd "${PROJECT_ROOT}"

# Convert comma-separated sizes to JUnit system properties
SIZES_ARRAY="${SIZES}"

MVN_ARGS=(
    "test"
    "-pl" "judo-pipeline-performance"
    "-am"
    "-Dgroups=performance"
    "-DskipUTs=false"
    "-Dpipeline.benchmark.iterations=${ITERATIONS}"
    "-Dpipeline.benchmark.warmup=${WARMUP}"
    "-Dpipeline.benchmark.memory=${MEMORY_PROFILING}"
    "-Dpipeline.benchmark.htmlReport=${HTML_REPORT}"
)

[[ -n "${BASEDIR}" ]] && MVN_ARGS+=("-Dpipeline.benchmark.basedir=${BASEDIR}")

case "${MODE}" in
    synthetic)
        MVN_ARGS+=("-Dtest=PipelinePerformanceBenchmarkTest#benchmarkSyntheticModel+generateReport")
        ;;
    real)
        MVN_ARGS+=("-Dtest=PipelinePerformanceBenchmarkTest#benchmarkRealModels+generateReport")
        ;;
    both)
        MVN_ARGS+=("-Dtest=PipelinePerformanceBenchmarkTest")
        ;;
esac

mvn "${MVN_ARGS[@]}"
EXIT_CODE=$?

echo ""
echo "======================================================================"
if [[ -f "${HTML_REPORT}" ]]; then
    echo " HTML report: ${HTML_REPORT}"
fi
if [[ -f "target/benchmark-results.json" ]]; then
    echo " JSON report: target/benchmark-results.json"
fi
echo "======================================================================"
exit ${EXIT_CODE}
