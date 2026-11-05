#!/usr/bin/env bash
# run-comparison.sh — Build SNAPSHOT dependencies and run ETL vs Zeta full-pipeline comparison
#
# Usage: ./run-comparison.sh [OPTIONS]
#
# Options:
#   --mode STRICT|STRUCTURAL|LENIENT   Comparison mode (default: STRUCTURAL)
#   --basedir PATH                     Base directory for external model discovery
#   --skip-build                       Skip building SNAPSHOT dependency modules
#   --perf-only                        Do not fail on model differences (timing only)
#   --json                             Output comparison-results.json to stdout after tests
#   --help                             Show this help message
#
# Environment:
#   PIPELINE_COMPARISON_MODE           Alternative to --mode
#   PIPELINE_COMPARISON_BASEDIR        Alternative to --basedir
#
# Build order (SNAPSHOT modules only):
#   judo-zeta → judo-meta-esm → judo-meta-psm → judo-meta-ui
#   → judo-tatami → judo-tatami-base → judo-tatami-client
#   → judo-tatami-pipeline (this project)
#
# Examples:
#   ./run-comparison.sh
#   ./run-comparison.sh --skip-build --mode STRICT
#   ./run-comparison.sh --basedir /path/to/models --json
#   ./run-comparison.sh --skip-build --json | jq '.stages[] | select(.status == "DIFFERENT")'

set -euo pipefail

# -----------------------------------------------------------------------
# Defaults
# -----------------------------------------------------------------------
MODE="${PIPELINE_COMPARISON_MODE:-SKELETON}"
BASEDIR="${PIPELINE_COMPARISON_BASEDIR:-}"
SKIP_BUILD="false"
PERF_ONLY="false"
JSON_OUTPUT="false"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# src/main/scripts → src → main → judo-pipeline-testing → judo-tatami-pipeline (4 levels up)
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/../../../.." && pwd)"
JUDO_NG_ROOT="$(cd "${PROJECT_ROOT}/../.." && pwd)"

# -----------------------------------------------------------------------
# Argument parsing
# -----------------------------------------------------------------------
usage() {
    grep '^#' "${BASH_SOURCE[0]}" | grep -v '#!/' | sed 's/^# \?//'
    exit 0
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --mode)        MODE="${2:?--mode requires a value}"; shift 2 ;;
        --basedir)     BASEDIR="${2:?--basedir requires a path}"; shift 2 ;;
        --skip-build)  SKIP_BUILD="true"; shift ;;
        --perf-only)   PERF_ONLY="true"; shift ;;
        --json)        JSON_OUTPUT="true"; shift ;;
        --help|-h)     usage ;;
        *) echo "Unknown option: $1" >&2; usage ;;
    esac
done

case "${MODE}" in
    STRICT|SKELETON|STRUCTURAL|LENIENT) ;;
    *) echo "ERROR: Invalid mode '${MODE}'. Valid: STRICT, STRUCTURAL, LENIENT" >&2; exit 1 ;;
esac

# -----------------------------------------------------------------------
# Helper: build a single project with -DskipTests
# -----------------------------------------------------------------------
build_snapshot() {
    local label="$1"
    local dir="$2"

    if [[ ! -d "${dir}" ]]; then
        echo "[WARN] ${label}: directory not found — ${dir}" >&2
        return 0
    fi

    echo ""
    echo ">>> Building ${label} ..."
    (cd "${dir}" && ./mvnw clean install -DskipTests -q) \
        || { echo "[ERROR] Build failed: ${label} (${dir})" >&2; exit 1; }
    echo "    Done: ${label}"
}

# -----------------------------------------------------------------------
# Build SNAPSHOT dependencies
# -----------------------------------------------------------------------
if [[ "${SKIP_BUILD}" == "false" ]]; then
    echo "======================================================================"
    echo " Building SNAPSHOT dependencies"
    echo "======================================================================"

    # 1. judo-zeta (Zeta transformation/validation framework)
    build_snapshot "judo-zeta" "${JUDO_NG_ROOT}/runtime/judo-zeta"

    # 2. Model metamodels
    build_snapshot "judo-meta-esm" "${JUDO_NG_ROOT}/models/judo-meta-esm"
    build_snapshot "judo-meta-psm" "${JUDO_NG_ROOT}/models/judo-meta-psm"
    build_snapshot "judo-meta-ui"  "${JUDO_NG_ROOT}/models/judo-meta-ui"

    # 3. Tatami runtimes
    build_snapshot "judo-tatami"        "${JUDO_NG_ROOT}/runtime/judo-tatami"
    build_snapshot "judo-tatami-base"   "${JUDO_NG_ROOT}/runtime/judo-tatami-base"
    build_snapshot "judo-tatami-client" "${JUDO_NG_ROOT}/runtime/judo-tatami-client"

    echo ""
    echo "======================================================================"
    echo " All SNAPSHOT dependencies built successfully"
    echo "======================================================================"
fi

# -----------------------------------------------------------------------
# Build and test this project
# -----------------------------------------------------------------------
echo ""
echo "======================================================================"
echo " JUDO Pipeline Full Comparison: Epsilon (ETL) vs Zeta"
echo "======================================================================"
echo " Mode:       ${MODE}"
echo " Basedir:    ${BASEDIR:-<northwind only>}"
echo " Skip build: ${SKIP_BUILD}"
echo " Project:    ${PROJECT_ROOT}"
echo "======================================================================"
echo ""

MVN_ARGS=(
    "test"
    "-pl" "judo-pipeline-testing"
    "-am"
    "-Dtest=FullPipelineComparisonTest"
    "-Djudo.test.comparison.mode=${MODE}"
    "-Dsurefire.failIfNoSpecifiedTests=false"
)

if [[ -n "${BASEDIR}" ]]; then
    MVN_ARGS+=("-Dpipeline.comparison.basedir=${BASEDIR}")
fi

if [[ "${PERF_ONLY}" == "true" ]]; then
    echo "[INFO] Performance-only mode: model differences are reported but do not fail the build"
    MVN_ARGS+=("-Djudo.test.comparison.enabled=false")
fi

cd "${PROJECT_ROOT}"
mvn "${MVN_ARGS[@]}"
EXIT_CODE=$?

# -----------------------------------------------------------------------
# Post-test: print per-stage summary table and optionally emit JSON
# -----------------------------------------------------------------------
JSON_FILE="${PROJECT_ROOT}/judo-pipeline-testing/target/comparison-results.json"

if [[ -f "${JSON_FILE}" ]]; then
    echo ""
    echo "======================================================================"
    echo " Per-stage comparison summary"
    echo "======================================================================"

    if command -v jq &>/dev/null; then
        printf "%-22s %-12s %-12s %-12s %-10s %-8s\n" \
            "Stage" "Result" "ETL Time" "ZETA Time" "Speedup" "Diffs"
        echo "------------------------------------------------------------------------------------"
        jq -r '.stages[] |
            [.stage, .status,
             ((.etlMs | tostring) + "ms"),
             ((.zetaMs | tostring) + "ms"),
             (.speedup + "x"),
             (.differences | tostring)] |
            @tsv' "${JSON_FILE}" 2>/dev/null \
            | awk -F'\t' '{ printf "%-22s %-12s %-12s %-12s %-10s %-8s\n", $1,$2,$3,$4,$5,$6 }' \
            || true
        echo "------------------------------------------------------------------------------------"

        TOTAL=$(jq '.stages | length' "${JSON_FILE}" 2>/dev/null || echo "?")
        EQUIV=$(jq '[.stages[] | select(.status == "EQUIVALENT")] | length' "${JSON_FILE}" 2>/dev/null || echo "?")
        DIFF=$(jq  '[.stages[] | select(.status == "DIFFERENT")]  | length' "${JSON_FILE}" 2>/dev/null || echo "?")
        SKIP=$(jq  '[.stages[] | select(.status == "SKIPPED")]    | length' "${JSON_FILE}" 2>/dev/null || echo "?")
        printf "Total: %s | Equivalent: %s | Different: %s | Skipped: %s\n" \
            "${TOTAL}" "${EQUIV}" "${DIFF}" "${SKIP}"

        if [[ "${DIFF}" != "0" && "${DIFF}" != "?" ]]; then
            echo ""
            echo " Stages with differences:"
            jq -r '.stages[] | select(.status == "DIFFERENT") |
                "  - \(.stage): \(.differences) diff(s)"' "${JSON_FILE}" 2>/dev/null || true
        fi
    else
        echo "[INFO] Install 'jq' for a formatted summary table."
        echo "[INFO] Results saved to: ${JSON_FILE}"
    fi

    if [[ "${JSON_OUTPUT}" == "true" ]]; then
        echo ""
        cat "${JSON_FILE}"
    fi
fi

exit ${EXIT_CODE}
