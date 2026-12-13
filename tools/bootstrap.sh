#!/usr/bin/env bash
# Creates the Gradle wrapper (gradle/wrapper/gradle-wrapper.jar) if it is missing.
# The jar is not committed because it is a binary; everything else is.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if [ -f gradle/wrapper/gradle-wrapper.jar ]; then
  echo "Gradle-Wrapper ist vorhanden."
  exit 0
fi

VERSION="8.7"
CACHE="${TMPDIR:-/tmp}/cppstudio-gradle"
DIST="$CACHE/gradle-$VERSION"
mkdir -p "$CACHE"

if [ ! -x "$DIST/bin/gradle" ]; then
  echo "Lade Gradle $VERSION ..."
  curl -fL --retry 3 -o "$CACHE/gradle.zip" \
    "https://services.gradle.org/distributions/gradle-$VERSION-bin.zip"
  unzip -q -o "$CACHE/gradle.zip" -d "$CACHE"
fi

echo "Erzeuge Wrapper ..."
JAVA_HOME="${JAVA_HOME:-}" "$DIST/bin/gradle" wrapper --gradle-version "$VERSION" --no-daemon
echo "Fertig. Jetzt: ./gradlew assembleDebug"
