#!/usr/bin/env bash
set -euo pipefail
APP_HOME="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [[ -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ]]; then
    exec java -cp "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
fi
# Bootstrap distribution if not merging with an existing Gradle Wrapper.
VERSION="9.2.1"
BASE="${GRADLE_USER_HOME:-$HOME/.gradle}/discodeit-bootstrap"
DIR="$BASE/gradle-$VERSION"
if [[ ! -x "$DIR/bin/gradle" ]]; then
    mkdir -p "$BASE"
    TMP="$(mktemp -d)"
    trap 'rm -rf "$TMP"' EXIT
    URL="https://services.gradle.org/distributions/gradle-${VERSION}-bin.zip"
    echo "Gradle Wrapper JAR가 없어 Gradle ${VERSION}을 설치합니다: $URL" >&2
    curl --fail --location --retry 2 --show-error --silent "$URL" -o "$TMP/gradle.zip"
    unzip -q "$TMP/gradle.zip" -d "$BASE"
fi
exec "$DIR/bin/gradle" -p "$APP_HOME" "$@"
