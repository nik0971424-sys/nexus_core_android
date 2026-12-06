# SAMSUNG NEXUS OS

SAMSUNG NEXUS OS — модульная персональная цифровая среда для Samsung Galaxy Tab S10+ 5G. Проект развивается в единственном корне `~/nexus_core` и объединяет Android HOME launcher, рабочие пространства, Termux, Debian ARM64 через PRoot, desktop-inspired интерфейс, независимый AI Engine, Widget Engine и 24 прикладных модуля.

Базовый стек Android: Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Room/SQLite и Android Keystore. Основной APK pipeline — GitHub Actions; `build_ci.sh` используется как управляемый сценарий CI и ADB-установки. Архитектура не заявляет root, замену Android или готовность экспериментальных Linux-возможностей без фактической проверки.

## Текущий статус

- PHASE 0 — read-only аудит среды: завершена и утверждена.
- PHASE 1 — финальная архитектура: документы созданы и проверены.
- PHASE 2 — Termux foundation: выполняется пошагово.
- Текущий приоритет: безопасная настройка репозитория и подготовка проверяемого конвейера разработки.

## Основные документы

- [PROJECT_STATUS.md](PROJECT_STATUS.md) — текущая фаза, результаты и следующий шаг.
- [ARCHITECTURE.md](ARCHITECTURE.md) — финальная архитектура семи слоёв и 24 модулей.
- [DECISIONS.md](DECISIONS.md) — ADR-001—ADR-009.
- [SECURITY.md](SECURITY.md) — модель безопасности и политика секретов.
- [ROADMAP.md](ROADMAP.md) — фазы PHASE 0—PHASE 13.
- [KNOWN_ISSUES.md](KNOWN_ISSUES.md) — подтверждённые ограничения и неизвестные области.
- [CHANGELOG.md](CHANGELOG.md) — история изменений по фазам.
- [CLAUDE.md](CLAUDE.md) — правила работы с репозиторием.
- [MASTER_PROMPT.md](MASTER_PROMPT.md) — исходный манифест требований.

## Структура

- `app/` — Android-приложение.
- `src/` — исходная структура проекта.
- `tests/` — тестовые материалы.
- `docs/` — дополнительная документация.
- `scripts/` — вспомогательные скрипты.
- `.github/workflows/` — CI-конфигурация.

## Ограничения

Нативная Linux-замена Android, custom Wayland compositor, GPU-ускорение, PRoot rootfs и доступ к Google AI остаются непроверенными или экспериментальными. Подробности находятся в [KNOWN_ISSUES.md](KNOWN_ISSUES.md).
