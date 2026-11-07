#!/usr/bin/env bash
#
# run-comparison.sh - Run ETL vs Zeta full pipeline comparison tests
#
# Usage:
#   ./run-comparison.sh [options]
#
# Options:
#   --mode STRICT|STRUCTURAL|LENIENT   Comparison mode (default: STRICT)
#   --basedir /path/to/models          Additional models directory (comma-separated)
#   --json                             Output JSON results to stdout after tests
#   --help                             Show this help message
#
# External models are auto-discovered from well-known relative paths:
#   - rackinspect: ../../../../rackinspect/model
#   - tatami-tests: ../../judo-tatami-tests/models
# Missing paths are silently skipped.
#
set -euo pipefail

# --- Defaults ---
COMPARISON_MODE="STRICT"
BASEDIR=""
JSON_OUTPUT=false
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# --- Parse arguments ---
while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode)
      COMPARISON_MODE="$2"
      shift 2
      ;;
    --basedir)
      BASEDIR="$2"
      shift 2
      ;;
    --json)
      JSON_OUTPUT=true
      shift
      ;;
    --help|-h)
      head -20 "$0" | tail -18
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      echo "Run with --help for usage." >&2
      exit 1
      ;;
  esac
done

# --- Build system properties ---
MAVEN_PROPS="-Djudo.test.comparison.mode=${COMPARISON_MODE}"

if [[ -n "$BASEDIR" ]]; then
  MAVEN_PROPS+=" -Dpipeline.comparison.basedir=${BASEDIR}"
fi

# --- Print configuration ---
echo ""
echo "============================================"
echo " ETL vs Zeta Full Pipeline Comparison"
echo "============================================"
echo " Mode:    ${COMPARISON_MODE}"
if [[ -n "$BASEDIR" ]]; then
  echo " Extra:   ${BASEDIR}"
fi
echo " Test:    FullPipelineComparisonTest"
echo "============================================"
echo ""

# --- Run tests ---
set +e
./mvnw test \
    -pl judo-pipeline-testing \
    -Dtest="FullPipelineComparisonTest" \
    ${MAVEN_PROPS} \
    -Dsurefire.useFile=false
MVN_EXIT=$?
set -e

# --- JSON output ---
if [[ "$JSON_OUTPUT" == true ]]; then
  JSON_FILE="${SCRIPT_DIR}/judo-pipeline-testing/target/comparison-results.json"
  if [[ -f "$JSON_FILE" ]]; then
    echo ""
    echo "--- Comparison Results JSON ---"
    cat "$JSON_FILE"
  fi
fi

exit $MVN_EXIT
