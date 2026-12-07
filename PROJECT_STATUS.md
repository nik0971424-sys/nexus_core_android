# PROJECT_STATUS.md

## Текущий статус

- Релиз разработки: `NEXUS OS v0.3` — Launcher Shell, локальное SQLite-хранилище и рабочие пространства.
- `PHASE 0 — COMPLETE DEVICE AND ENVIRONMENT AUDIT` и `PHASE 1 — FINAL ARCHITECTURE`: завершены.
- Текущий рабочий корень: `~/nexus_core`.
- v0.3 подготовлен к проверке GitHub Actions; статус сборки и установки фиксируется только после фактического запуска.

## Зафиксированная среда

- Samsung Galaxy Tab S10+ 5G, Android 16, arm64-v8a.
- SoC MediaTek `mt6989`, GPU Mali, загрузчик заблокирован, Knox активен.
- Около 3.5 GiB доступной ОЗУ; свободное место около 57 GiB.
- Доступны Git, Python, Node.js, Java, Gradle, ADB, tmux и PRoot.
- `cmake` отсутствует; Debian ARM64 PRoot rootfs ещё не установлен.

## Архитектура и сборка

- Семь слоёв NEXUS OS и 24 модуля описаны в `ARCHITECTURE.md`.
- ADR-001—ADR-009 зафиксированы в `DECISIONS.md`.
- Android stack: Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Room/SQLite, Android Keystore.
- Основной CI/CD: GitHub Actions с JDK 17 и Gradle 8.2.
- `build_ci.sh` — сценарий запуска CI и ADB-установки; его действия требуют отдельной проверки.
- Локальная среда содержит Java 21 и Gradle 9.9.3; совместимость локальной сборки не подтверждена.

## Созданные и обновлённые документы

- `README.md`, `CLAUDE.md`, `.gitignore`.
- `ARCHITECTURE.md`, `DECISIONS.md`.
- `PROJECT_STATUS.md`, `SECURITY.md`, `ROADMAP.md`.
- `KNOWN_ISSUES.md`, `CHANGELOG.md`.
- `MASTER_PROMPT.md` сохранён как исходный манифест требований.

## Реализовано и границы

- Android HOME intent-filter добавлен при сохранении обычного запуска `CATEGORY_LAUNCHER`.
- `NexusStorage` предоставляет SQLite-таблицы закреплённых приложений и быстрых заметок/задач.
- Shell v0.3 включает App Drawer с закреплением, Dock, сохраняемые заметки и живые сведения о системе/Termux.
- AI Engine, Android Keystore vault, Bridge, Widget Engine и остальные модули остаются будущей работой.
- Графический Linux, Wayland, GPU acceleration, native Linux replacement и Google AI access не подтверждены.

## Следующий спринт

v0.4 запланирован для AI Engine: provider-neutral adapters и безопасное хранение ключей через Android Keystore. Реализация требует отдельной проверки фактической доступности провайдеров и политик разрешений.
