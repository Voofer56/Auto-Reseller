#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
BUILD="$ROOT/build"
rm -rf "$BUILD"
mkdir -p "$BUILD/classes"
find "$ROOT/src/main/java" -name '*.java' -print | sed 's/^/\"/; s/$/\"/' > "$BUILD/sources.txt"
javac -encoding UTF-8 --release 17 -d "$BUILD/classes" @"$BUILD/sources.txt"
cp -R "$ROOT/src/main/resources/." "$BUILD/classes/"
jar --create --file "$BUILD/AutoReseller.jar" --main-class autoreseller.Main -C "$BUILD/classes" .
printf 'Сборка завершена: %s\n' "$BUILD/AutoReseller.jar"
