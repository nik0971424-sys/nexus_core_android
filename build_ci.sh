#!/usr/bin/env bash
set -Eeuo pipefail

readonly RUN_ID="${1:-}"
readonly ARTIFACT_DIR=".ci-apk-download"
readonly APK_PATH="app-debug.apk"

fail() {
    printf 'Ошибка: %s\n' "$1" >&2
    exit 1
}

command -v gh >/dev/null 2>&1 || fail "GitHub CLI (gh) не найден."
command -v adb >/dev/null 2>&1 || fail "ADB не найден."
[[ -n "$RUN_ID" ]] || fail "Укажите ID готового GitHub Actions run: ./build_ci.sh <run-id>"
gh auth status >/dev/null 2>&1 || fail "GitHub CLI не авторизован."

rm -f "$APK_PATH"
rm -rf "$ARTIFACT_DIR"

status=$(gh run view "$RUN_ID" --json conclusion --jq '.conclusion') || fail "Не удалось получить статус run $RUN_ID."
[[ "$status" == "success" ]] || fail "Run $RUN_ID завершился со статусом: ${status:-unknown}."

gh run download "$RUN_ID" -n app-debug --dir "$ARTIFACT_DIR" || fail "Не удалось скачать artifact app-debug из run $RUN_ID."
apk_source=$(python3 -c 'from pathlib import Path; files=list(Path(".ci-apk-download").rglob("*.apk")); print(files[0] if files else "")')
[[ -n "$apk_source" && -f "$apk_source" ]] || fail "В artifact app-debug не найден APK."
mv "$apk_source" "$APK_PATH" || fail "Не удалось разместить APK в $APK_PATH."
rm -rf "$ARTIFACT_DIR"

adb devices
adb install -r "$APK_PATH" || fail "ADB не смог установить $APK_PATH."
printf 'APK успешно установлен: %s\n' "$APK_PATH"
