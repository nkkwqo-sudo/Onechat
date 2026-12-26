#!/usr/bin/env bash
set -euo pipefail

TARGET="${1:-apk}"
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "=== Notechat PC Helper ==="
if ! command -v java >/dev/null 2>&1; then
  echo "Error: JDK 17+ is required in PATH."
  exit 1
fi

echo "Found Java: $(java -version 2>&1 | head -n 1)"
echo "Project root: $REPO_ROOT"

if [ "$TARGET" = "check" ]; then
  echo "Check complete."
  exit 0
fi

cd "$REPO_ROOT"
if [ -x "./gradlew" ]; then
  ./gradlew :app:assembleDebug
  echo "APK ready: $REPO_ROOT/app/build/outputs/apk/debug/app-debug.apk"
else
  echo "Error: ./gradlew not found."
  exit 1
fi
