# SECURITY.md

## Назначение

Безопасность NEXUS OS строится вокруг least privilege, явных capability и подтверждения чувствительных операций. Архитектурные правила соответствуют `ARCHITECTURE.md` и ADR-001—ADR-009.

## Модель угроз

Учитываются: локальный доступ к планшету, вредоносные widgets и импортированные файлы, prompt injection, недоверенные инструкции AI-агентов, shell-команды, сетевые ответы, утечка credentials, clipboard exposure, кража backup, несанкционированная модификация файлов и вредоносные package recipes.

AI-ответы и внешние данные считаются недоверенным вводом. Агент не выполняет их автоматически и не получает unrestricted access по умолчанию.

## Классификация данных

- `public` — данные, допустимые для открытого отображения.
- `private` — проекты, документы, заметки, prompts и пользовательские настройки.
- `credentials` — API keys, tokens, passwords, private keys и authorization material.
- `configuration` — параметры среды, providers, capabilities и версии.
- `temporary` — кэш, временные ответы и промежуточные артефакты.

## Политика секретов

Секреты не записываются в исходный код, Git, README, логи, crash reports, analytics, prompts или обычные database fields. API-ключи не выводятся в терминал и не передаются в чат. `.env*`, `local.properties`, APK и build-артефакты исключаются Git.

`API Vault` хранит только несекретные `CredentialsMetadata` в Room. Значения credentials шифруются и защищаются Android Keystore с отдельными aliases, rotation, revoke, masked display и явными reveal/copy actions. Потеря Keystore key обрабатывается через документированный recovery flow.

## Локальные сервисы и Bridge

Локальные сервисы связываются только через loopback `127.0.0.1`; bind на `0.0.0.0` запрещён по умолчанию. IPC использует protocol version, request ID, nonce, timestamp, короткоживущий scoped token, expiry, revoke, schema validation и rate limits.

NEXUS Bridge проверяет caller, capability, безопасный путь, размер данных, timeout и allowlist команд. Android Storage Access Framework применяется вместо обхода storage restrictions. Ошибки не содержат секреты.

## Human-in-the-Loop

Перед изменением файлов, удалением, установкой пакетов, изменением Android settings, публикацией, `git push`, передачей private data, сменой credentials или запуском опасной команды пользователь видит exact command, working directory, affected files, consequence и risk level.

Widget, workflow и AI-agent получают только явно выданные permissions. Sensitive actions требуют отдельного подтверждения. Аудит фиксирует результат без секретных значений.
