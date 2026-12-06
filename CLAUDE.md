# CLAUDE.md

## Проект

SAMSUNG NEXUS OS — модульная персональная цифровая среда для Samsung Galaxy Tab S10+ 5G. Рабочий корень проекта: `~/nexus_core`. Основной язык пользовательского интерфейса и документации — русский; технические идентификаторы и имена API — английские.

Проект объединяет Android HOME launcher, рабочие пространства, NEXUS Core, контролируемый Android–Termux–Linux bridge, нативный Termux, Debian ARM64 через PRoot, desktop-inspired интерфейс, независимый AI Engine, Widget Engine и 24 самостоятельных модуля.

## Утверждённые решения

- `ADR-001`: замена интерфейса — `EXPERIMENTAL`; первая реализация — настоящий Android HOME launcher.
- `ADR-002`: Linux replacement — долгосрочное исследование; практическая Linux-среда — Debian ARM64 через PRoot.
- `ADR-003`: AI — `INDEPENDENT INFRASTRUCTURE`, provider-neutral adapters; Claude Code не является ядром NEXUS OS.
- `ADR-004`: терминал — `BOTH`: native Termux и реальный Linux terminal.
- `ADR-005`: единственный корень — `~/nexus_core`; второй корень `~/nexus-os/` не создавать.
- `ADR-006`: основной APK pipeline — GitHub Actions через `build_ci.sh`.
- `ADR-007`: Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Room/SQLite и Android Keystore.
- `ADR-008`: Debian ARM64 PRoot; графика — Termux:X11 + XFCE/LXQt после проверки; custom Wayland compositor — отдельный эксперимент.
- `ADR-009`: PHASE 2 начинается с `.gitignore` и этого `CLAUDE.md`.

Подробные решения находятся в [DECISIONS.md](DECISIONS.md), архитектура — в [ARCHITECTURE.md](ARCHITECTURE.md), исходные требования — в [MASTER_PROMPT.md](MASTER_PROMPT.md).

## Правила работы

1. Работать маленькими, понятными и независимо проверяемыми шагами.
2. Перед изменением существующих файлов проверить их содержимое и `git status`.
3. Для каждой команды указывать среду: `[ANDROID]`, `[TERMUX]`, `[DEBIAN]`, `[UBUNTU]`, `[ARCH]`, `[ADB]` или `[REMOTE]`.
4. Не устанавливать пакеты, не менять Android-настройки, shell-конфигурацию, API-конфигурацию или системные разделы без отдельного разрешённого шага.
5. Не раскрывать API-ключи, токены, пароли, authorization headers и содержимое секретных файлов.
6. Не выполнять `git commit`, `git push`, прошивку, разблокировку bootloader, изменение partitions или удаление пользовательских данных без явного поручения.
7. Не выдавать планируемую, документированную или предполагаемую возможность за реализованную и проверенную.
8. Не создавать второй корень проекта и не помещать credentials, backups или временные данные в исходный репозиторий.
9. Не переходить самовольно к следующей PHASE. После завершения текущего логического шага остановиться и задать ровно: `Продолжить?`
10. До начала следующего шага дождаться явного ответа пользователя.

## Безопасность

Использовать least privilege, Android Keystore для секретов, Room только для несекретных metadata, SAF для пользовательских файлов, canonical safe paths, allowlisted bridge commands, loopback `127.0.0.1`, scoped capabilities, redacted logs и подтверждение чувствительных операций.

AI-агенты не удаляют важные файлы, не меняют Android settings, не устанавливают системные пакеты, не меняют boot configuration, не прошивают firmware, не публикуют код, не выполняют `git push`, не передают private documents и не меняют credentials без явного подтверждения.

Виджеты и workflows не получают unrestricted shell, filesystem, clipboard, Android services или network. Любой внешний widget проходит validation, permission review и preview до установки.

## Сборка и проверка

Основной APK pipeline выполняется через GitHub Actions. `build_ci.sh` — локальный сценарий запуска CI и ADB-установки; перед запуском его поведение, remote и разрешения должны быть проверены отдельно. Успешная сборка или установка заявляется только при наличии фактического результата.

На текущем этапе проект не предполагает локальный package manager, linter или test runner, пока они не подтверждены в репозитории. Проверки должны соответствовать текущей PHASE и не устанавливать зависимости самовольно.

## Последовательность PHASE

PHASE 0 — read-only аудит среды — завершена и утверждена.

PHASE 1 — финальная архитектура — завершена документами `ARCHITECTURE.md` и `DECISIONS.md`.

PHASE 2 — Termux foundation — выполняется пошагово: `.gitignore` и инструкции, проверка инструментов, безопасная структура каталогов, Git, shell integration, зависимости, backup strategy, diagnostics и build process.

Следующий шаг начинается только после отдельного подтверждения пользователя. После каждого завершённого шага сообщить изменённые файлы, фактическую проверку, ограничения и задать `Продолжить?`.
