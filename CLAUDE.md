# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working in this repository.

## Project

NEXUS OS is a modular AI development environment for Termux. The repository currently contains the initial project structure; implementation tooling and build commands have not been established yet.

## Structure

- `src/` — application source code.
- `tests/` — automated tests.
- `docs/` — project documentation.
- `scripts/` — development and maintenance scripts.

## Agent roles

Agents working on this project operate in these roles:

- **Architect** — defines system boundaries and integration between modules.
- **Programmer** — implements application functionality.
- **Security Auditor** — reviews code and configuration for security issues.
- **Tester** — verifies expected behavior and reports regressions.
- **UI/UX** — designs and reviews user interaction and interface behavior.

## Security and destructive commands

- Keep credentials and API keys out of source code. Store local secrets in `.env`; `.env` is excluded by `.gitignore`.
- Before running destructive commands such as `rm -rf`, explain what will be removed and obtain user confirmation.

## Development commands

No build system, linter, or test runner is configured yet. Add the project-specific commands here when tooling is introduced; do not assume a package manager or test framework before it appears in the repository.

## 6. Автоматический выбор навыков (Auto-Dispatch)
При получении любой задачи, ты ОБЯЗАН проанализировать её и использовать команду /auto, чтобы самостоятельно выбрать нужные навыки из папки .claude/commands/. 
Никогда не начинай сложную задачу без предварительного планирования (/superpowers) и разбивки на этапы (/gsd).
