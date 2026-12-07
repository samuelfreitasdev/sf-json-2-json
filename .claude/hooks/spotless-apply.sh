#!/usr/bin/env bash
# Stop hook: format Kotlin sources once per turn, only when Kotlin files changed.
set -euo pipefail
cd "${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel)}"

if git status --porcelain -- '*.kt' '*.kts' | grep -q .; then
    ./gradlew spotlessApply -q >&2 || echo "spotlessApply failed; run ./gradlew spotlessApply" >&2
fi
exit 0
