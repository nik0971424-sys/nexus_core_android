# SAMSUNG NEXUS OS — журнал архитектурных решений

Документ фиксирует ADR-001 — ADR-009, утверждённые для PHASE 1. Все решения относятся к целевой архитектуре и не означают, что соответствующая возможность уже реализована или проверена на устройстве.

## ADR-001 — Замена интерфейса: EXPERIMENTAL

**Статус:** Accepted / Experimental

**Контекст:** Проект должен дать пользователю цельную рабочую среду, но обычное Android-приложение не может заменить kernel, firmware, lock screen, notification shade, protected settings или privileged system services. Целевой планшет работает с заблокированным загрузчиком и активным verified boot.

**Решение:** Реализовать настоящий Android `HOME` launcher как первую практическую форму замены интерфейса. Отдельно исследовать launcher shortcuts, app drawer, dashboard, widgets, notification access, justified accessibility, DeX, overlays, device-owner, ADB/Shizuku и root-only capabilities. Системную замену оставить долгосрочным исследованием.

**Последствия:** Базовая система не требует root и использует поддерживаемые Android APIs. Возможности, зависящие от специальных ролей или разрешений, включаются только после проверки. Нельзя обещать полную замену Android или перехват всех системных действий.

## ADR-002 — Linux: REPLACE как долгосрочное исследование

**Статус:** Accepted / Research-only

**Контекст:** Linux является важной частью концепции, но PRoot, контейнер, виртуальная среда, удалённый desktop и настоящий Linux, загружаемый на устройстве, имеют разные свойства. На конкретном планшете загрузчик заблокирован, verified boot зелёный, Knox активен, а native Linux feasibility не подтверждена.

**Решение:** Исследовать genuine Linux replacement отдельно и без предположения о достижимости. Практическая среда реализации — Debian ARM64 через PRoot на Android. Графический этап начинается с Termux:X11 и XFCE/LXQt; custom Wayland compositor остаётся экспериментальной подфазой.

**Последствия:** PRoot документируется как Linux user space на Android kernel, а не как отдельная ОС. Ограничения fake root, `/proc`/`/sys`, systemd, фоновых процессов, пакетов и GPU учитываются в capability model. Нельзя разблокировать bootloader, прошивать firmware, менять partitions или стирать данные без отдельного feasibility report, recovery strategy и явного разрешения.

## ADR-003 — AI: INDEPENDENT INFRASTRUCTURE

**Статус:** Accepted

**Контекст:** Предпочтительный рабочий ecosystem может меняться, а Claude Code — это инструмент разработки через настроенный gateway, не универсальное ядро будущей ОС. Google, Anthropic, OpenAI-compatible, DeepSeek и локальные endpoints имеют разные протоколы, доступность, лимиты и права.

**Решение:** Создать provider-neutral `NEXUS AI ENGINE` с общим контрактом, независимыми adapters, model registry, routing, agent orchestration, permission profiles, context management, redacted logging и usage tracking. Подключать только фактически доступные и авторизованные providers.

**Последствия:** Замена провайдера не требует перестройки core и UI. Различия протоколов должны быть отражены adapters, а не скрыты ложной совместимостью. Подписка на AI-продукт не считается доказательством API-доступа. Private files, credentials и clipboard не отправляются автоматически.

## ADR-004 — Терминал: BOTH

**Статус:** Accepted

**Контекст:** Пользователь нуждается одновременно в нативных Android-инструментах и Linux user space. Termux и Debian/Ubuntu/Arch через PRoot — разные среды с разными kernel и процессными ограничениями.

**Решение:** Поддерживать два реальных типа терминала: `TERMUX` и выбранный Linux terminal. NEXUS Terminal может быть общим frontend, но каждая сессия явно маркируется средой, working directory и capability profile. Команды выполняются в настоящих PTY/процессах, а не в симуляции.

**Последствия:** Сессии, tabs, history, tmux, copy/paste и project directories должны учитывать ограничения Android background execution. Bridge запускает только проверенные команды с ограничением аргументов, окружения, timeout и output size. Нельзя выдавать демонстрационный вывод за результат выполнения.

## ADR-005 — Единый корень проекта: `~/nexus_core`

**Статус:** Accepted

**Контекст:** В исходном master prompt упоминается `~/nexus-os/`, но фактический Git-репозиторий и рабочая среда проекта находятся в `~/nexus_core`. Создание второго корня создаст расхождение между документами, сборкой и исходниками.

**Решение:** Единственным корнем проекта считать `~/nexus_core`. Все архитектурные документы, исходники, Android-модули, тесты и CI относятся к этому корню. Архитектурный путь в документах приведён к фактической среде.

**Последствия:** Не создаётся параллельный `~/nexus-os/`. Структура каталогов может развиваться внутри `~/nexus_core` по мере реализации, а внешние данные, credentials, caches и backups остаются вне репозитория или в защищённых data directories.

## ADR-006 — Основной конвейер сборки APK: облачный GitHub Actions + `build_ci.sh`

**Статус:** Accepted

**Контекст:** На планшете доступны Java, Gradle и Android-инструменты, но PHASE 0 зафиксировала ограниченность локальной среды и необходимость воспроизводимой сборки. GitHub Actions и существующий `build_ci.sh` уже определяют облачный путь сборки и ADB-установки.

**Решение:** Основным конвейером считать GitHub Actions. `build_ci.sh` используется как управляемый сценарий запуска облачной сборки и, при наличии разрешённого подключения, установки APK по ADB. Локальная сборка остаётся диагностическим или резервным вариантом после проверки совместимости.

**Последствия:** CI должен быть воспроизводимым, не содержать секреты и подтверждать наличие реально созданного APK. Установка по ADB является отдельным действием с явным контролем устройства. Нельзя заявлять успешную сборку или установку без фактического результата.

## ADR-007 — Android stack: Kotlin + Jetpack Compose + Material 3 + Coroutines/Flow + Room + Android Keystore

**Статус:** Accepted

**Контекст:** Требуется единая типобезопасная архитектура Android-приложения с современным UI, реактивным состоянием, локальной базой и защищённым хранением секретов. Система должна поддерживать launcher, dashboard, modules и device-aware layouts.

**Решение:** Использовать Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Room на SQLite и Android Keystore. UI следует слоям Navigation/Screen/ViewModel/UseCase/Repository/DataSource. Room владеет versioned migrations, а credentials values находятся вне базы и шифруются ключами Keystore.

**Последствия:** Архитектура получает единый design token system, lifecycle-aware state и проверяемые database migrations. Секреты нельзя помещать в Room, source files, logs или Git. Любая возможность, требующая Android permission, запрашивает её только при использовании.

## ADR-008 — Linux distribution и графика: Debian ARM64 PRoot; Termux:X11 + XFCE/LXQt; Wayland отдельно

**Статус:** Accepted

**Контекст:** PHASE 0 установила arm64-v8a, Android kernel и отсутствие установленного Linux rootfs, Termux:X11 и XFCE session. Требуется выбрать практичную последовательность с минимальным риском для данных и ресурсов планшета.

**Решение:** Целевым PRoot-дистрибутивом считать Debian ARM64. Не устанавливать несколько дистрибутивов без обоснования. Графическую среду начинать с Termux:X11 и XFCE или LXQt после отдельной проверки. Кастомный Wayland compositor, file descriptor passing, Linux windows и GPU acceleration вынести в экспериментальную подфазу.

**Последствия:** Первые Linux acceptance tests относятся к terminal, package management, filesystem bridge и стабильности PRoot. Нельзя считать графику, hardware acceleration, XWayland или native Linux replacement доступными до фактической проверки. Данные пользователя хранятся вне disposable rootfs и временных build directories.

## ADR-009 — PHASE 2 начинается с `.gitignore` и `CLAUDE.md`

**Статус:** Accepted / Deferred to PHASE 2

**Контекст:** PHASE 0 выявила, что `.gitignore` не исключает `.env*`, `*.apk` и `build/`, а существующий `CLAUDE.md` устарел и конфликтует с пошаговыми правилами `MASTER_PROMPT.md`. Эти проблемы создают риск публикации артефактов и неоднозначного поведения при дальнейшей разработке.

**Решение:** В начале PHASE 2 сначала исправить `.gitignore` и переписать `CLAUDE.md` в соответствии с актуальным `MASTER_PROMPT.md`, фактическим корнем `~/nexus_core`, правилами безопасности и утверждёнными ADR. Изменения выполнить отдельным проверяемым шагом до foundation tooling.

**Последствия:** До PHASE 2 текущие файлы не изменяются. После исправления Git должен игнорировать локальные secrets, APK и build outputs, а инструкции должны согласованно описывать шаги, роли, environment labels и запрет опасных действий. Этот ADR не разрешает автоматически удалять уже существующие untracked файлы или переписывать пользовательскую работу.
