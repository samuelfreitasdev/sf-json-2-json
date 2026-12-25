#!/usr/bin/env bash
# Reproduces the figures of docs/measurements.md.
# Usage: docs/measurements/reproduce.sh tests|claims|bench|tools|candidates
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
root="$(cd "$here/../.." && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

engine_classpath() { # $1: a checkout of this repository
    (cd "$1" && ./gradlew -q --init-script "$here/classpath.gradle" :sf-core:jar :sf-json-transformer:printCp) |
        sed -n 's/^CP=//p'
}

case "${1:-}" in
tests)
    cd "$root" && ./gradlew :sf-core:test :sf-json-transformer:test --rerun-tasks
    ;;
claims)
    java -cp "$(engine_classpath "$root")" "$here/Claims.java"
    ;;
bench)
    # Each speed-up and the commit right before it.
    git clone -q "$root" "$work/repo"
    for commit in '1f6dfad~1' 1f6dfad '2fb537e~1' 2fb537e; do
        git -C "$work/repo" checkout -q "$commit"
        classpath="$(engine_classpath "$work/repo")"
        # Copied aside: the next build would replace the jars.
        mkdir -p "$work/$commit"
        i=0
        IFS=':' read -r -a jars <<<"$classpath"
        for jar in "${jars[@]}"; do
            i=$((i + 1))
            cp "$jar" "$work/$commit/$i-$(basename "$jar")"
        done
    done
    for round in 1 2; do
        for commit in '1f6dfad~1' 1f6dfad '2fb537e~1' 2fb537e; do
            echo "round $round, $commit: $(java -cp "$work/$commit/*" "$here/Bench.java" 2>/dev/null)"
        done
    done
    ;;
candidates)
    java -cp "$(engine_classpath "$root")" "$here/Candidates.java"
    ;;
tools)
    # Downloads JOLT, JSLT and their dependencies from Maven Central into a temporary folder.
    for artifact in com/bazaarvoice/jolt/jolt-core:0.1.8 com/bazaarvoice/jolt/json-utils:0.1.8 \
        com/schibsted/spt/data/jslt:0.2.0 javax/inject/javax.inject:1 \
        com/fasterxml/jackson/core/jackson-databind:2.22.1 com/fasterxml/jackson/core/jackson-core:2.22.1 \
        com/fasterxml/jackson/core/jackson-annotations:2.22 \
        tools/jackson/core/jackson-databind:3.3.0 tools/jackson/core/jackson-core:3.3.0; do
        path="${artifact%:*}"
        version="${artifact#*:}"
        file="${path##*/}-$version.jar"
        curl -sSf -o "$work/$file" "https://repo1.maven.org/maven2/$path/$version/$file"
    done
    java -cp "$work/*" "$here/OtherTools.java"
    ;;
*)
    echo "Usage: $0 tests|claims|bench|tools|candidates" >&2
    exit 2
    ;;
esac
