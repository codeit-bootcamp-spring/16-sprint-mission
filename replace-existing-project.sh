#!/usr/bin/env bash
set -euo pipefail

SOURCE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"

if [[ $# -ne 1 ]]; then
  echo "사용법: bash replace-existing-project.sh /경로/16-sprint-mission" >&2
  exit 2
fi

TARGET_DIR="$(cd "$1" && pwd -P)"
if [[ "$SOURCE_DIR" == "$TARGET_DIR" ]]; then
  echo "이미 이 압축파일 디렉터리입니다. 기존 Git 프로젝트 경로를 지정해 주세요." >&2
  exit 2
fi
if [[ "$TARGET_DIR" == / || "$TARGET_DIR" == "$HOME" ]]; then
  echo "안전하지 않은 대상 경로입니다." >&2
  exit 2
fi
if [[ ! -f "$TARGET_DIR/build.gradle" || ! -d "$TARGET_DIR/.git" ]]; then
  echo "대상은 Git .git 디렉터리와 build.gradle이 있는 기존 프로젝트여야 합니다." >&2
  exit 2
fi
if [[ "$SOURCE_DIR" == "$TARGET_DIR/"* || "$TARGET_DIR" == "$SOURCE_DIR/"* ]]; then
  echo "압축을 기존 Git 프로젝트 내부가 아닌 별도 위치에 풀어주세요." >&2
  exit 2
fi

BACKUP_DIR="$(dirname "$TARGET_DIR")/$(basename "$TARGET_DIR")-before-jpa-$(date +%Y%m%d-%H%M%S)"
if [[ -e "$BACKUP_DIR" ]]; then
  echo "백업 폴더가 이미 있습니다: $BACKUP_DIR" >&2
  exit 1
fi
mkdir -p "$BACKUP_DIR"
for item in src build.gradle settings.gradle .gitignore README.md gradlew gradlew.bat gradle; do
  if [[ -e "$TARGET_DIR/$item" ]]; then
    cp -R "$TARGET_DIR/$item" "$BACKUP_DIR/$item"
  fi
done
printf '기존 파일 백업 완료: %s\n' "$BACKUP_DIR"

# Remove old Java implementations, old tests, and old static resources completely.
rm -rf "$TARGET_DIR/src/main/java/com/sprint/mission/discodeit" \
       "$TARGET_DIR/src/main/resources" \
       "$TARGET_DIR/src/test"
mkdir -p "$TARGET_DIR/src/main/java/com/sprint/mission" \
         "$TARGET_DIR/src/main" \
         "$TARGET_DIR/src" \
         "$TARGET_DIR/reference"
cp -R "$SOURCE_DIR/src/main/java/com/sprint/mission/discodeit" "$TARGET_DIR/src/main/java/com/sprint/mission/"
cp -R "$SOURCE_DIR/src/main/resources" "$TARGET_DIR/src/main/"
cp -R "$SOURCE_DIR/src/test" "$TARGET_DIR/src/"
cp -R "$SOURCE_DIR/reference/." "$TARGET_DIR/reference/"
for item in build.gradle settings.gradle .gitignore README.md PR_NOTES.md; do
  cp "$SOURCE_DIR/$item" "$TARGET_DIR/$item"
done

# Keep the user's existing official Wrapper JAR and its launcher when available.
mkdir -p "$TARGET_DIR/gradle/wrapper"
cp "$SOURCE_DIR/gradle/wrapper/gradle-wrapper.properties" "$TARGET_DIR/gradle/wrapper/"
if [[ ! -f "$TARGET_DIR/gradlew" ]]; then
  cp "$SOURCE_DIR/gradlew" "$TARGET_DIR/gradlew"
fi
if [[ ! -f "$TARGET_DIR/gradlew.bat" ]]; then
  cp "$SOURCE_DIR/gradlew.bat" "$TARGET_DIR/gradlew.bat"
fi
chmod +x "$TARGET_DIR/gradlew" || true
printf '새 JPA 소스 반영 완료: %s\n' "$TARGET_DIR"
echo '이제 PostgreSQL 계정/DB를 생성한 뒤 ./gradlew clean build를 확인하세요.'
