#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
BUILD="$ROOT/build/test-classes"
rm -rf "$ROOT/build"
mkdir -p "$BUILD"
find "$ROOT/src/main/java" -name '*.java' -print | sed 's/^/\"/; s/$/\"/' > "$ROOT/build-main-sources.txt"
javac -encoding UTF-8 --release 17 -d "$BUILD" @"$ROOT/build-main-sources.txt"
cp -R "$ROOT/src/main/resources/." "$BUILD/"
printf '"%s"\n' "$ROOT/src/test/java/autoreseller/RegressionTestSuite.java" > "$ROOT/build-test-sources.txt"
javac -encoding UTF-8 --release 17 -cp "$BUILD" -d "$BUILD" @"$ROOT/build-test-sources.txt"
java -Djava.awt.headless=true -ea -cp "$BUILD" autoreseller.RegressionTestSuite "$@"
rm -f "$ROOT/build-main-sources.txt" "$ROOT/build-test-sources.txt"
