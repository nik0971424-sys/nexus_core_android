# SAMSUNG NEXUS OS — финальная архитектура

Версия архитектуры: `PHASE-1`
Статус: утверждённая целевая архитектура перед реализацией
Язык интерфейса: русский
Корень проекта: `~/nexus_core`
Целевое устройство: Samsung Galaxy Tab S10+ 5G, Android 16, arm64-v8a

## 1. Архитектурные принципы

NEXUS OS — модульная персональная цифровая среда поверх поддерживаемых возможностей Android. Базовая реализация не требует root и не заявляет замену ядра Android, firmware, защищённых системных разделов или привилегированных служб. Возможности, зависящие от разрешений, DeX, ADB, Shizuku, Termux:X11 или PRoot, включаются только после фактической проверки.

Система строится вокруг семи слоёв:

1. `NEXUS SHELL` — Android HOME launcher и основной интерфейс.
2. `NEXUS CORE` — состояние, данные, события, безопасность и оркестрация.
3. `NEXUS BRIDGE` — контролируемая связь Android, Termux, Linux и внешних сервисов.
4. `TERMUX ENVIRONMENT` — настоящий нативный Termux и его инструменты.
5. `NEXUS DESKTOP` — desktop-inspired рабочая среда и внутренние окна.
6. `NEXUS AI ENGINE` — независимый слой провайдеров и агентов.
7. `NEXUS MODULES` — 24 независимо тестируемых прикладных модуля.

Каждый компонент имеет явный контракт, capability-gate, журналирование без секретов и проверяемое состояние: `planned`, `designed`, `implemented`, `tested`, `verified`.

## 2. Слои системы

### 2.1. NEXUS SHELL

`NEXUS SHELL` — настоящее Android-приложение с ролью `HOME`. Оно отвечает за dashboard, workspaces, app drawer, поиск, ярлыки, папки, виджеты, темы, обои, настройки и поддерживаемую интеграцию уведомлений. Launcher не получает доступа к защищённым данным других приложений и не изображает системные функции, которых Android не разрешает.

Слой использует Jetpack Compose, Material 3, lifecycle-aware state и `NEXUS CORE` через типизированные use cases. Android-интеграции включают `PackageManager`, `LauncherApps`, app shortcuts, Storage Access Framework, share intents, clipboard, battery/network APIs, календарь, speech recognition и text-to-speech только при использовании соответствующей функции.

### 2.2. NEXUS CORE

`NEXUS CORE` — локальный application backend приложения. Он владеет конфигурацией, Room database, регистрацией модулей, событиями, поисковым индексом, проектами, файлами, разрешениями, агентами, automation, обновлениями и аудитом.

Core не обращается к UI напрямую. UI вызывает use cases и подписывается на `Flow`. Долгие операции выполняются через lifecycle-aware workers. Core разделяет публичные пользовательские данные, конфигурацию, временные данные и секретные метаданные.

### 2.3. NEXUS BRIDGE

`NEXUS BRIDGE` — permission-aware слой интеграции. Он связывает Android-приложение с Termux, Debian ARM64 PRoot, локальными агентами, внешними AI endpoints и другими авторизованными компонентами. Bridge не является обходом Android sandbox и не запрашивает привилегии скрыто.

Основной локальный IPC-транспорт — loopback HTTP на `127.0.0.1`, доступный только локальному устройству. Для процессов, где HTTP не подходит, допускается Unix domain socket внутри защищённого app-private или явно provisioned каталога. Удалённая сеть, `0.0.0.0` и входящие подключения из LAN запрещены по умолчанию.

### 2.4. TERMUX ENVIRONMENT

`TERMUX ENVIRONMENT` остаётся самостоятельной средой. NEXUS запускает только реальные Termux-сессии и команды через согласованный bridge. Существующая конфигурация Termux не перезаписывается. Поддерживаются native Termux, git, Python, Node.js, Java, Gradle, tmux и проектные каталоги, если они реально доступны.

### 2.5. NEXUS DESKTOP

`NEXUS DESKTOP` предоставляет desktop-inspired модель: desktop, taskbar, start menu, workspace switching, shortcuts, internal windows, keyboard navigation и интеграцию с DeX. Внутреннее окно NEXUS, реальное Android activity, DeX window и Linux window всегда маркируются разными типами. Визуальная модель Windows не означает запуск Windows.

### 2.6. NEXUS AI ENGINE

AI Engine содержит provider adapters, model registry, routing, agent sessions, prompt/context management, permissions, usage tracking, redacted logging и optional authorized fallback. Claude Code является инструментом разработки и не является ядром NEXUS AI ENGINE.

### 2.7. NEXUS MODULES

Модули подключаются через `ModuleRegistry`, versioned contracts и события. Каждый модуль имеет own UI entry point, use cases, data ownership rules, permission profile, acceptance criteria и integration tests. Модули не получают прямой доступ к секретам и внутренним таблицам другого модуля.

## 3. Реестр 24 модулей

### `MODULE-01` — MY PROJECTS

Центр проектов: создание, категории, статус, описание, файлы, заметки, задачи, Git status, AI sessions, история, поиск, избранное, связь с workspace, локальные проекты и настроенные remote repositories.

### `MODULE-02` — APPLICATION ORGANIZER

Обнаружение Android-приложений, поиск, категории, папки, избранное, recent apps, shortcuts, запуск, work profile где поддерживается, сортировка и usage information при наличии разрешения. Защищённые данные и force-stop без привилегии недоступны.

### `MODULE-03` — NEXUS AI HUB

Единый AI-интерфейс: провайдеры, модели, conversations, context, attachments, project context, prompt templates, usage, сравнение моделей где поддерживается, экспорт, история и статус соединения.

### `MODULE-04` — NEXUS AI AGENTS

Профили и установка агентов, sessions, permissions, working directories, read-only и plan modes, tool access, logs, approval queue, resume, cancel и switching. Поддерживаются только проверенные CLI agents.

### `MODULE-05` — API STUDIO

Рабочее место HTTP-запросов для `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `HEAD`, `OPTIONS`: URL, headers, parameters, body, authentication, JSON editor, response viewer, status, timing, collections, history, environments, cURL/fetch generation, JSON tools, JWT inspection, URL encoding, Base64 и hash utilities.

### `MODULE-06` — API VAULT

Защищённое управление credentials для OpenAI, Gemini, Claude, DeepSeek, GitHub, GitLab, hosting, databases и custom endpoints. Секреты хранятся через Android Keystore и зашифрованное хранилище, отображаются masked, раскрываются и копируются только явным действием, поддерживаются access control, rotation и deletion.

### `MODULE-07` — PROMPT WORKSHOP

Templates, variables, tags, categories, versions, comparison, restore, import/export, AI optimization, prompt testing, project linking и provider-specific formatting.

### `MODULE-08` — DEVELOPER WORKSPACE

File explorer и редактор для HTML, CSS, JavaScript, TypeScript, Python, Kotlin, Java, SQL, JSON, XML, Markdown и shell scripts; syntax highlighting, search, folding, tabs, indentation, save, import/export, diagnostics, unsaved recovery, AI assistant, terminal, API console и project context. Полная IDE-функциональность подтверждается только тестами.

### `MODULE-09` — NEXUS TERMINAL

Два реальных типа сессий: native Termux и Linux terminal. Поддерживаются sessions, tabs, history, copy/paste, search, theme, keyboard, persistent sessions где возможно, tmux и project-specific working directories. Frontend не симулирует исполнение.

### `MODULE-10` — AUTOMATION

Workflow engine с visual editor, triggers, actions, conditions, scheduling, logs, error handling, permissions, manual approval и execution history. Непроверенные workflow не выполняют unrestricted commands.

### `MODULE-11` — KNOWLEDGE CENTER

Notes, documents, tutorials, code snippets, research, saved AI responses, links, tags, full-text search, project associations и knowledge graph. RAG включается только при настроенной модели или сервисе.

### `MODULE-12` — BACKUP

Backup и restore проектов, кода, prompts, settings, databases, workspaces, documents, widget definitions, themes и configuration. Включает version history, integrity verification, encrypted export, scheduling и reports. Текущие данные не перезаписываются без подтверждения.

### `MODULE-13` — GIT MANAGER

Реальный Git: repositories, GitHub, GitLab, branches, commits, diff, history, merge, status, pull, push, clone и conflict handling. Разрушительные операции требуют подтверждения.

### `MODULE-14` — DATABASE STUDIO

Работа с SQLite, JSON и настроенными внешними databases: tables, records, SQL editor, query history, export, backup, schema inspection и validation.

### `MODULE-15` — TESTING LAB

HTML validation, CSS checks, JavaScript diagnostics, missing files, broken links, JSON validation, responsive testing, accessibility checks, project integrity и test reports.

### `MODULE-16` — CREATIVE STUDIO

Images, video, audio, icons, logos, screenshots, design references, generated media, galleries, tags, collections и project linking. Генерация выполняется только фактически доступными инструментами или авторизованными providers.

### `MODULE-17` — IDEA LAB

Mind maps, nodes, edges, branches, notes, categories, project references и export. Ideas преобразуются в requirements, prompts, plans, tasks и project structures.

### `MODULE-18` — LIFE PLANNER

Calendar, tasks, habits, goals, time blocks, daily/weekly/monthly planning, reports и file-based task import. Импорт сначала читает файл, показывает preview, выявляет duplicates и запрашивает replace, merge или append.

### `MODULE-19` — CLIPBOARD MANAGER

Text/code snippets, commands, categories, favorites, search и history с соблюдением Android clipboard privacy. Непрерывный сбор clipboard запрещён.

### `MODULE-20` — OFFLINE MODE

Доступ без сети к local projects, files, prompts, notes, documents, search, templates, local tools, database и saved reports. Синхронизация после восстановления соединения. Cloud AI не объявляется offline без local model.

### `MODULE-21` — ANALYTICS

Измеряемые project progress, tasks, AI usage, API activity, testing, storage, backups, workflows и development history. Неподтверждённые метрики не создаются.

### `MODULE-22` — VOICE CONTROL

Русские voice commands, speech recognition, speech synthesis, dictation, notes, agent interaction, spoken summaries и переключение text/voice. Распознанный текст показывается до выполнения, sensitive actions требуют подтверждения, постоянная запись запрещена.

### `MODULE-23` — IP & NETWORK CENTER

Public/local IP где разрешено, IPv4/IPv6, DNS, ISP, approximate region, latency, connectivity diagnostics, VPN-related diagnostics и ручное before/after сравнение. VPN status показывается только при проверяемом источнике.

### `MODULE-24` — OPTIMIZATION

Storage, accessible cache, temporary files, duplicate candidates, large files, old downloads, application information, memory и background activity где доступно. Сначала рекомендации, затем действие по подтверждению; автоматическая остановка всех процессов и удаление данных не заявляются.

## 4. Контракты NEXUS BRIDGE

### 4.1. Общие правила

Каждый request содержит `protocolVersion`, `requestId`, `operation`, `issuedAt`, `caller`, `capability` и `payload`. Каждая response содержит `protocolVersion`, `requestId`, `status`, `code`, `message`, `data`, `warnings` и `timestamp`.

`status` принимает значения `ok`, `invalid`, `denied`, `failed`, `unavailable`, `timeout`. `requestId` обеспечивает корреляцию и идемпотентность для операций, где это возможно. JSON UTF-8 обязателен. Размер body, timeout и rate limit задаются по endpoint. Ошибки не содержат credentials, authorization headers и приватное содержимое файлов.

### 4.2. Операции

Первичный реестр команд:

- `nexus.version` — версия protocol и capabilities.
- `nexus.battery` — доступное состояние батареи.
- `nexus.notify` — уведомление через разрешённый Android API.
- `nexus.share` — передача выбранного пользователем content через share intent.
- `nexus.folders` — разрешённые пользовательские каталоги.
- `nexus.ls` — listing только разрешённого scope.
- `nexus.get` — чтение выбранного файла после проверки scope.
- `nexus.put` — запись только в разрешённый target и с atomic write.
- `nexus.pick` — запрос выбора через Android picker.
- `nexus.devices` — capability-aware список подключённых endpoints.
- `nexus.link` — явное создание авторизованной связи.

Для каждой операции проверяются schema, caller identity, capability, path canonicalization, размер, тип данных и требуемое разрешение. Android Storage Access Framework используется там, где app-private доступа недостаточно.

### 4.3. Локальный IPC на 127.0.0.1

Локальный server bind выполняется только на `127.0.0.1`, с короткоживущим session token, выдаваемым через явное linking. Token хранится в защищённом хранилище, не передаётся в логи и имеет expiry/revocation. TLS для loopback оценивается отдельно; localhost не считается автоматически доверенным каналом.

Handshake: `hello` → проверка `protocolVersion`, `clientId`, nonce и capabilities → выдача scoped session → запросы → `revoke`/expiry. Replay защищается nonce и timestamp. Сервис отклоняет неизвестные методы, лишние поля для чувствительных операций, неверные scopes и запросы после revoke.

### 4.4. Termux и Debian ARM64 PRoot

Bridge adapter запускает только allowlisted executable, передаёт аргументы массивом без shell interpolation, задаёт рабочий каталог из разрешённого проекта, ограничивает environment, timeout, output size и process lifetime. Команды shell проходят approval policy. Вывод классифицируется как `stdout`, `stderr`, `exitCode`, `signal` и `duration`.

Debian ARM64 PRoot использует Android kernel и не является отдельной ОС. Bridge явно сообщает capabilities и ограничения: fake root, отсутствие гарантированных kernel services, ограничения `/proc`/`/sys`, background process termination, systemd и GPU uncertainty.

## 5. Данные: SQLite и Room

SQLite — основная локальная база. Room предоставляет entities, DAOs, type converters, transactions, schema export и versioned migrations. Один database owner в `NEXUS CORE`; модули обращаются через use cases и DAO interfaces, а не через произвольные SQL-запросы к чужим таблицам.

Сущности манифеста:

`UserSettings`, `Workspaces`, `DashboardLayouts`, `Widgets`, `Projects`, `ProjectFiles`, `Applications`, `ApplicationCategories`, `AIProviders`, `AIModels`, `AIAgents`, `AgentPermissions`, `Prompts`, `PromptVersions`, `PromptVariables`, `CredentialsMetadata`, `APICollections`, `APIRequests`, `APIEnvironments`, `KnowledgeDocuments`, `KnowledgeTags`, `Workflows`, `WorkflowExecutions`, `Notes`, `Tasks`, `Habits`, `Backups`, `GitRepositories`, `DatabaseConnections`, `TestReports`, `CreativeAssets`, `ClipboardSnippets`, `AnalyticsEvents`.

Relations используют стабильные UUID/ULID, foreign keys, индексы по workspace/project/status/time и soft-delete только там, где это нужно для восстановления. Секретное значение никогда не хранится в Room. `CredentialsMetadata` содержит provider, label, scopes, key alias, createdAt, rotatedAt, lastUsedAt и status, но не token, password или private key.

Android Keystore создаёт и защищает encryption keys. Чувствительные payloads шифруются перед записью в app-private storage; database backup и export используют отдельный encrypted envelope. Keystore alias не раскрывается через UI и не попадает в логи. Потеря ключа означает контролируемую невозможность расшифровки, поэтому recovery/export flow документируется заранее.

Миграции Room идут последовательно, forward-only в установленной базе, с preflight validation, transaction, schema verification и backup checkpoint. Destructive migration запрещена по умолчанию. Rollback выполняется восстановлением проверенной backup-копии или отдельной down-процедурой, если она безопасно реализуема.

## 6. Модель безопасности

Классы данных: `public`, `private`, `credentials`, `configuration`, `temporary`. Threat model учитывает локальный доступ к устройству, malicious widgets/files, prompt injection, untrusted agent instructions, shell commands, network responses, credential leakage, clipboard, backup theft, unauthorized file modification и malicious package recipes.

Основные меры:

- least privilege и capability-based permissions;
- Android runtime permissions только при использовании функции;
- scoped storage и SAF вместо обхода ограничений;
- Android Keystore для секретных ключей;
- redaction в logs, analytics, exceptions и crash reports;
- allowlisted commands и canonical safe paths;
- preview и confirmation для destructive/sensitive actions;
- encrypted backups с integrity verification;
- loopback-only local services и rate limits;
- explicit CORS allowlist для HTTP-компонентов;
- short-lived tokens, revocation и audit events;
- запрет silent delete, publish, push, install, firmware/partition changes и передачи private files во внешний AI.

Widgets и workflows запускаются с изолированными capabilities, resource limits и запретом произвольного shell/network/filesystem доступа. AI output считается недоверенным вводом и не выполняется напрямую.

## 7. UI-архитектура и дизайн-система

UI организован слоями `Navigation`, `Screen`, `ViewModel`, `UseCase`, `Repository` и `DataSource`. Compose state хранится в ViewModel, внешние потоки преобразуются в `StateFlow`, одноразовые события передаются через event channel. Navigation deep links проверяют разрешение и существование объекта. Portrait, landscape, DeX, touch, keyboard, mouse и stylus являются отдельными layout/test profiles.

Базовая тема — `Obsidian`: фон `#0C0C0C`, поверхности `#141414` и `#1A1A1A`, границы `#262626`, светлый текст, сдержанные акценты, высокий контраст, контролируемый blur и умеренные transition. Базовая тема не использует фиолетовые или неоновые кнопки.

Реестр тем: `Obsidian`, `Titanium`, `Cosmic`, `Aurora`, `Tokyo Night`, `Catppuccin`, `Catppuccin Latte`, `Gruvbox`, `Nord`, `Rose Pine`, `Kanagawa`, `Everforest`, `Flexoki`, `Light`, `Custom`.

Каждая тема задаёт design tokens: background, surface, foreground, muted, accent, primary, secondary, border, selection, error, success, warning, transparency, blur, shadow, wallpaper, typography, icons, grid spacing, widget sizes, sidebar, taskbar и animation policy. Все компоненты используют токены, а не локальные hard-coded цвета. Читаемость, Cyrillic rendering, accessibility и performance имеют приоритет над декоративными эффектами.

## 8. NEXUS Widget Engine и Widget Studio

`NEXUS Widget Engine` — versioned declarative runtime. Формат NEXUS Widget Definition содержит manifest, schema version, layout tree, data sources, state, events, theme bindings и declared permissions. Он не копирует OWL syntax или implementation без отдельного решения.

Pipeline: source → lexer/parser → AST → schema validation → capability validation → compiled/interpreted plan → sandboxed runtime → Compose/native renderer. Поддерживаются widget, full-screen `Face`, mini-app, panel, keybar, strip, canvas, shader, 3D scene, terminal view и browser view только после отдельных capability checks.

Data sources: clock, local approved files, HTTP allowlist, WebSocket allowlist, approved Android data, Termux/Linux commands через Bridge, streams, project data и AI responses. Runtime предоставляет timers, events, persistent state, localization, theme integration, hot reload, preview, diagnostics и error isolation.

Manifest обязательно содержит name, version, author, license, description, category, permissions, network requirements, Android/Linux requirements и resource limits. Установка включает import validation, static review, permission explanation, preview, test run и explicit approval. Widget не получает API keys, arbitrary user files, clipboard, Android services, shell или network без выданного scope.

`Widget Studio` предоставляет create/edit, source editor, live preview, test, debug, schema validation, logs, version save/restore, import/export, share, install/remove и AI-assisted generation. Сгенерированный AI definition всегда проходит те же validation, preview и permission gates.

## 9. AI Engine

Общий `ProviderAdapter` нормализует capability discovery, models, chat, streaming, tool calling, embeddings, errors, quotas и usage. Реализуются независимые adapters для Anthropic-compatible API, OpenAI-compatible API, Google Gemini API, DeepSeek API, иных authorized endpoints и local inference endpoint. Одинаковый интерфейс не скрывает различия протоколов.

`ModelRegistry` хранит публичные model metadata и capability flags. `Router` выбирает модель по задаче, policy, budget, latency и user choice. `AgentOrchestrator` создаёт sessions, связывает project context, применяет permission profile и помещает опасные операции в approval queue. Режимы: `read-only`, `plan`, `user-approved changes`, `restricted execution`, `full access` только для явно ограниченной сессии.

Перед sensitive action UI показывает exact command, working directory, affected files, expected consequence и risk level. Prompt/context manager применяет data classification, redaction и explicit attachment selection. Не отправляются автоматически private files, credentials или clipboard. Logging хранит provider/model/session metadata и redacted content; cost и token usage основаны на реальных ответах.

## 10. Linux и Android integration

Первичная Linux-среда — Debian ARM64 через PRoot. Нативный Termux и Debian terminal остаются разными session types. Графический этап начинается с Termux:X11 и XFCE/LXQt после отдельной проверки доступности; custom Wayland compositor — экспериментальная подфаза. Arch/Ubuntu и native Linux replacement не становятся зависимостями без feasibility evidence.

Интеграции включают package manager, `.desktop` discovery, validated launch commands, shared files, `xdg-open`, clipboard, keyboard/IME, fonts, PulseAudio и D-Bus только когда подтверждены. Linux rootfs, databases, user documents и backups хранятся вне disposable build directories. Фоновый Linux можно pause/stop.

Android bridge использует HOME, PackageManager, LauncherApps, SAF, intents, clipboard, notifications, calendar, speech, TTS, battery, network, media sessions, settings и justified accessibility. Permissions запрашиваются по требованию и отображаются пользователю.

## 11. Обновления и миграции

Каждый релиз имеет application version, schema version, widget language version, configuration version и manifest hash. Update pipeline выполняет preflight, проверку свободного места, backup checkpoint, проверку подписи/целостности, ordered setup, migration и postflight verification. Запись файлов — через temp file, fsync где доступно и atomic rename.

Managed files обновляются только если hash соответствует последней управляемой версии; пользовательские изменения защищаются. Provisioning idempotent, повторный запуск не дублирует сущности и разрешения. При ошибке система сохраняет диагностику, останавливает опасные шаги и предлагает rollback/recovery. Никаких silent destructive updates.

## 12. Стратегия тестирования

Пирамида тестов: unit для domain/use cases и parser; Room migration/schema tests; repository tests; Bridge contract tests; security tests; integration tests на Termux/PRoot capability profiles; Compose UI tests; device tests на реальном планшете; performance, memory, battery, storage, accessibility, backup/restore и failure-recovery tests.

Каждое acceptance criterion проверяет UI, data, functionality, permissions, errors, persistence, recovery, security, performance и integration. Реальный Bridge тестирует invalid, denied, failed, unavailable, timeout и успешные ответы. Widget tests проверяют parser, schema, sandbox, resource limits и permission denial. AI tests используют provider mocks для протокола и authorized integration tests для фактических endpoints без секретов в репозитории.

CI выполняет статический анализ, unit/migration/security tests и сборку. На устройстве проверяются HOME role, launcher, orientation, DeX, touch, keyboard, app lifecycle, Termux sessions, PRoot sessions, offline mode и upgrade/recovery. Feature matrix не переводит функцию в `verified` без реального результата теста.

## 13. Границы текущей реализации

Эта архитектура не утверждает, что PRoot является отдельным kernel, что GPU/Wayland работают, что любой AI provider доступен, что все Super-key shortcuts перехватываются Android, что произвольные GTK/Qt приложения наследуют тему или что native Linux replacement возможен. Эти свойства остаются capability-gated и требуют отдельного проверяемого результата.
