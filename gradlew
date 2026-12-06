#!/bin/sh

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)

if command -v gradle >/dev/null 2>&1; then
    exec gradle "$@"
fi

printf '%s\n' "Gradle is not installed. Install Gradle or generate the full wrapper with: gradle wrapper" >&2
exit 1
