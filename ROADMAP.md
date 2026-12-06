# ROADMAP.md

Статусы: `completed` — завершено и проверено; `in_progress` — текущая фаза; `planned` — запланировано; `research` — отдельное исследование.

## PHASE 0 — COMPLETE DEVICE AND ENVIRONMENT AUDIT

**Статус:** `completed`.

Проверены устройство, Android, архитектура, Termux, инструменты, ресурсы, CI, Android launcher feasibility, Linux/PRoot, Wayland и риски. Отчёт утверждён пользователем.

## PHASE 1 — FINAL ARCHITECTURE

**Статус:** `completed`.

Созданы `ARCHITECTURE.md` и `DECISIONS.md`; определены слои, модули, API, database, security, UI, widgets, AI, Bridge, Linux, migrations и testing.

## PHASE 2 — TERMUX FOUNDATION

**Статус:** `in_progress`.

Исправлены `.gitignore` и `CLAUDE.md`, подготовлены документы статуса и безопасности, проверены инструменты, Git и структура. Следующий шаг — базовый коммит и подключение Jetpack Compose после подтверждения.

## PHASE 3 — NEXUS CORE

**Статус:** `planned`.

Configuration, Room database, migrations, events, authentication, permissions, file index, projects, search, registry и logging.

## PHASE 4 — NEXUS SHELL

**Статус:** `planned`.

Настоящий Android HOME launcher, home screen, app drawer, search, pages, shortcuts, folders, theme, settings и базовые widgets.

## PHASE 5 — NEXUS DESKTOP

**Статус:** `planned`.

Desktop, taskbar, start menu, workspaces, internal window model, keyboard navigation и DeX integration where supported.

## PHASE 6 — PROJECT AND FILE SYSTEM

**Статус:** `planned`.

Project manager, file manager, indexing, search, SAF, favorites, recent files, import/export и backup foundations.

## PHASE 7 — AI ECOSYSTEM

**Статус:** `planned`.

Provider adapters, model registry, API Vault, AI Hub, agents, permissions и usage tracking для фактически доступных providers.

## PHASE 8 — DEVELOPER ECOSYSTEM

**Статус:** `planned`.

Developer Workspace, API Studio, Prompt Workshop, Git Manager, Database Studio, Testing Lab и реальные Termux/Linux terminals.

## PHASE 9 — PRODUCTIVITY AND KNOWLEDGE

**Статус:** `planned`.

Life Planner, Knowledge Center, Idea Lab, Clipboard Manager, Offline Mode, Backup и Analytics.

## PHASE 10 — NETWORK AND SYSTEM MANAGEMENT

**Статус:** `planned`.

IP & Network Center, Optimization, system information, resource monitoring и permission-aware Android tools.

## PHASE 11 — WIDGET ENGINE AND LINUX DESKTOP

**Статус:** `research`.

Widget Engine, Widget Studio, Faces, theme synchronization, Debian GUI, application catalog, window integration, Wayland proof of concept и audio/clipboard bridges.

## PHASE 12 — SECURITY AND QUALITY

**Статус:** `planned`.

Security, permissions, performance, memory, battery, storage, accessibility, UI, integration, backup/restore и failure recovery testing.

## PHASE 13 — FINAL INSTALLATION AND DOCUMENTATION

**Статус:** `planned`.

Stable APK, installation/configuration, backup/recovery instructions, user/developer documentation, known limitations, upgrade procedure и final test report.
