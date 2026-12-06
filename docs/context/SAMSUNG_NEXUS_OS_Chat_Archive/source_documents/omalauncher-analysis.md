# Omalauncher (dev.omalauncher): полный разбор и инструкция по созданию аналога

> Источники: карточка Google Play `https://play.google.com/store/apps/details?id=dev.omalauncher`, открытый
> исходный код `https://github.com/SimonSchubert/omalauncher` (ветка `main`, версия приложения **1.16.0**,
> versionCode **52**, обновление от 2026-12-03), `docs/ARCHITECTURE.md`, `README.md`, `AGENTS.md`,
> `app/src/main/assets/widgets/README.md` + `docs/*.md`, `THIRD_PARTY.md`, `CHANGELOG.md`.
> Факты ниже сверены по коду; где что-то упомянуто из комментариев/документации, это помечено.
> Я не собирал проект и не запускал его на устройстве — это статический разбор исходников.

---

## 0. Кратко

**Omalauncher** — это Android-лаунчер (домашний экран), написанный на **Kotlin + Jetpack Compose**, который:

1. Воспроизводит вид/UX **Omarchy** (Linux-дистрибутив David Heinemeier Hansson): 23 темы Omarchy + обои +
   стиль + клавиатурное управление + сетка виджетов «как окна терминала».
2. Вводит собственный **декларативный язык виджетов OWL** (`*.owl`), отдельный Gradle-модуль `owl`,
   уровень языка `Compiler.LEVEL = 30`, виджеты/faces/apps/panels/keybar/strip, встроенный Canvas/Shader/3D,
   источники `cmd/http/ws/stream/file/clock` + `android.*`, действия (`run`, `terminal`, `app`, `post`, …),
   **магазин виджетов** (widget store) с отдельным репозиторием `omarchy-widgets`, шаринг ссылкой/QR.
3. Опционально скачивает **Arch Linux ARM (aarch64)** и запускает его **под proot без root** (proot из Termux
   с патчами), делает себя **Wayland-композитором**: каждое Linux-окно = отдельный Android-task/карточка
   в Recents; пакеты **pacman + AUR**; **PulseAudio** → Android AudioTrack; **D-Bus session**; **xdg-open**;
   общая тема; опционально **GPU-ускорение** (Mesa zink + Vulkan PanVK/Turnip); **терминал** на
   **libghostty-vt** + свой **pty**; файловый менеджер **Files**; общие папки телефона (SAF);
   команда **`omalauncher`** внутри Linux для обращения к телефону; команда `omalauncher-sync` + `omalauncher-link`
   для синхронизации между устройствами.
4. Встраивает **coding agents** (Claude Code, Codex, opencode, Grok, Copilot, Crush, Cursor CLI, Antigravity,
   Pi, Hermes, Oh My Pi, Ori, Muse Code, Kimi, Qwen Code, MiniMax Code, Kiro CLI, Kilo, Devin CLI, Amp,
   Command Code): установка через **mise** (или свои инсталляторы), запуск в терминале, **prompt bar**
   внизу экрана, **Voice** (голосовой режим с TTS, озвучкой шагов и подтверждением действий),
   автогенерация `AGENTS.md` для агентов внутри Linux, агент может создавать OWL-виджеты.
5. Приватность: **без аккаунта, без рекламы, без трекинга**; трафик только для тем/виджетов/погоды/Linux/пакетов;
   **foss** и **play** сборки (различия только в разрешениях и апдейтере).
6. **Лицензия MIT** (свой код и арт); third-party исключения в `THIRD_PARTY.md`.

**Самый быстрый путь создать аналог:** форкнуть `SimonSchubert/omalauncher`, переименовать `applicationId`,
заменить ассеты/строки, собрать `./scripts/fetch-proot.sh && ./scripts/fetch-ghostty-vt.sh &&
./scripts/fetch-sherpa.sh && ./gradlew :app:assembleFossDebug`. Если нужно сделать «с нуля» — инструкция ниже
описывает каждый механизм и где он живёт в коде.

---

## 1. Карточка приложения (Google Play)

- **Название:** Omalauncher. **Package/applicationId:** `dev.omalauncher`. **Категория:** Personalization.
- **Разработчик:** Simon Schubert (Simon Schubert-OLD на Play), `sschubert89@gmail.com`, Berlin, Germany.
  GitHub `SimonSchubert`, сайт `https://schubert-simon.de/`, privacy `https://schubert-simon.de/privacy/omalauncher.txt`.
- **Версия:** 1.16.0 (versionCode 52), «What's new»: hall of fame сообщества в конце настроек, ссылки на X/GitHub,
  GPU на Mali, выбор зеркал Arch + retry, виджеты быстрее после рестарта, фиксы терминала/SVG.
- **Требования (README):** **arm64-устройство, Android 10+** (`minSdk = 29`, `targetSdk = 37`, `compileSdk = 37`,
  `ndkVersion` закреплён в `scripts/fetch-proot.sh`, ABI только `arm64-v8a`). Без Linux лаунчер работает
  (темы, обои, Android-приложения, виджеты без команд).
- **Рейтинг ~4.8**, «Rated for 3+», «10K+ downloads», **no data shared / no data collected**, encrypted in transit.
- **Описание (сжато):** keyboard-friendly home screen с видом Omarchy; 22/23 темы + обои + live wallpaper;
  страницы виджетов и закреплённых приложений; встроенные виджеты дата/погода/система; **Faces**;
  магазин виджетов/faces/мини-приложений/игр на «маленьком открытом языке»; app drawer с поиском;
  **Arch Linux ARM под proot без root**; Linux-приложения в отдельных окнах; Wayland-композитор;
  поиск/установка пакетов Arch + AUR; терминальные виджеты; **Files**; тема применяется к Linux;
  **coding agents** + prompt bar; **Voice**; горячие клавиши `Super+T/D/1..9/W`; 12 языков;
  Android-приложение **не аффилировано** с Omarchy/Arch.

---

## 2. Исходный код: репозиторий и структура

GitHub: `https://github.com/SimonSchubert/omalauncher`. Gradle-проект `rootProject.name = "Omalauncher"`,
модули **`:app`** и **`:owl`**. Kotlin, Jetpack Compose, JNI/C.

### Верхний уровень

```
app/                 Android-приложение
  src/main/AndroidManifest.xml
  src/main/kotlin/dev/omalauncher/...   224 Kotlin-файла
  src/main/cpp/                        JNI: wlbridge.c, pty.c, vt.c, scene3d.c, mesh3d.c, pixels.c,
                                       procstat.c, aap.c, noterminal.c; CMakeLists.txt
  src/main/assets/                     темы (23), widgets/*.owl + docs, omarchy-*, aur/*, mesa-zink.tar.xz,
                                       licenses, fonts shims, bwrap-shim.sh, omalauncher*.sh, ...
  src/main/jniLibs/arm64-v8a/          proot (собирается скриптом, gitignored)
  src/main/res/                        строки в 15 языках + en, моноширинный шрифт, Nerd Fonts
  src/foss/, src/play/                 различия сборок; play-permissions.txt
  libs/sherpa-onnx.aar                 собирается скриптом (gitignored)
owl/                                   язык виджетов OWL (чистый Kotlin/JVM, без Android)
  src/main/kotlin/dev/omalauncher/widgets/lang/    Lexer/Parser/Compiler/Schema/Builtins/...
  src/main/kotlin/dev/omalauncher/widgets/market/  магазин: Catalog/Paste/Review/Share/Submit
  src/cli/                             CLI `owl` / `owl.jar`
  src/test/...
patches/proot/                         патчи к proot (0001.., fastpath/fastpath.c)
scripts/                               fetch-proot.sh, fetch-ghostty-vt.sh, fetch-sherpa.sh,
                                       fetch-theme-colors.sh, make-icons.sh, sanitize-c.sh, mesa/...
docs/ARCHITECTURE.md, docs/RELEASING.md, docs/plans/...
art/ store/ fastlane/ .github/workflows/ci.yml
```

### Код приложения `app/src/main/kotlin/dev/omalauncher/`

- **Корень:** `App.kt` (Application; единый `Runtime`; `AppLanguage`; native mesh kernels),
  `Runtime.kt` (главный «клей»: `Proot`, `WaylandServer`, `WindowManager`, `ThemeStore`, `StyleStore`,
  `WidgetEngine`, `Bootstrap`, `AgentStore`, `Pacman`, `Gpu`, `PhoneBridge`, `ComputerLink`, `DeviceSync`,
  `AudioBridge`, `SessionBus`, `OpenBridge`, мосты к Android-данным…; `launchApp`, `start`),
  `MainActivity`, `LinuxWindowActivity`, `OwlAppActivity`, `FilesActivity`, `EditorActivity`, `VoiceActivity`,
  `SettingsActivity`, `PinShortcutActivity`, `ShareInActivity`, `SpeakNowActivity`, `PickActivity`,
  `InstantActivity`, `LinuxService`.
- **`apps/`** — Android-приложения, шорткаты, usage stats, icon packs, work profile/clone.
- **`linux/`** — `Proot`, `Bootstrap`, `Shell`/`GuestShell`, `Pacman`, `Aur`, `Mirrors`, `Agents`, `AgentStore`,
  `PhoneBridge`, `ComputerLink`, `DeviceSync`, `AudioBridge`, `SessionBus`, `OpenBridge`, `LinuxDns`,
  `ProcShim`, `GuestFs`, `Gpu`, `GpuDrivers`, `SystemUpdates`, `LinuxApps`, `LinuxAppCatalog`, `DefaultApps`,
  `LauncherFont`, `TerminalFont`, `Pacman`, `Provisioner`…
- **`wayland/`** — свой Wayland-сервер на Kotlin + JNI: `WaylandServer`, `Compositor`, `XdgShell`, `Client`,
  `Wire`, `Seat`, `Input`, `Clipboard`, `Keymap`, `TextInput`, `WindowRenderer`, `BufferDamage`, `Native`.
- **`terminal/`** — `TerminalSession`, `PtyNative`, `Vt`, `TerminalKeyboard`, + `ui/terminal/NativeTerminalView`.
- **`ui/`** — Compose: `home/`, `settings/`, `store/`, `files/`, `terminal/`, `voice/`, `Palette`, `Theme`,
  `Keyboard`, `KeyFocus`, `WindowManager`, `BrowserView`, icons…
- **`widgets/`** — `WidgetEngine`, `WidgetInstance`, `WidgetServices`, `HomeStore`, `WidgetLayout`, `Market`,
  `render/*`, `runtime/*`, `HomeFile` (TOML), `Shortcut`…
- **`theme/`** — `ThemeStore`, `OmarchyTheme`, `ThemeColors`, `Templates`, `Style`/`StyleStore`, `Toml`,
  `GuestThemeConfig`, `OmarchyWallpaperService`, `ThemeRepo`, `OmarchyRelease`, `Tarball`.
- **`upgrade/`** — `ManagedFiles`, `Versioned`, `SyncedFile`, `StepJournal`, `Provisioner`, `AppVersion`.
- **`net/`** — HTTPS с pinning, WebSocket, локальная сеть, `Announcements`.
- **`storage/`** — `LauncherData`, `PhoneFolders`, `PhoneStorage`, `SyncedFile`…
- **`system/`** — уведомления, broadcasts, permissions, URL/шаринг, `AppLanguage`.
- **`voice/`** — `VoiceSession`, `AgentLink`, `Speech`, `SherpaVoice`, `Parakeet`, `ParakeetModel`,
  `SupertonicModel`, `Speaker`, `ModelFiles`, `Dictation`…
- **`terminal` + `ui.terminal`**, **`apps`**, **`net`**, **`upgrade`**…

### Документация, которую стоит скопировать

`docs/ARCHITECTURE.md`, `AGENTS.md`, `app/src/main/assets/widgets/README.md`,
`app/src/main/assets/widgets/docs/*.md` (16 файлов: declarations, android, expressions, nodes, handlers,
drawing, screens, faces, apps, panels, browser, keybar, strip, home, sharing, versions), `THIRD_PARTY.md`,
`CHANGELOG.md`. `AGENTS.md` на телефоне генерируется `WidgetEngine` (`The app itself runs coding agents...`).

### Лицензии

Свой код/арт — **MIT**. Исключения (`THIRD_PARTY.md` + `app/src/main/assets/licenses/`, экран
`ui/settings/LicensesScreen.kt`): логотипы агентов (товарные знаки, simple-icons CC0 / lobehub MIT…),
шрифты **Nerd Fonts (MIT)** + Weather Icons (OFL) + MDI (Apache), **Noto Sans Symbols 2 (OFL)**,
темы Omarchy (MIT, DHH), **Mesa 26.2.4** (+wayland-protocols) + патчи, **proot (GPL-2.0, Termux)** +
**talloc (LGPL-3.0)** + **libandroid-shmem (BSD-3)**, **libghostty-vt (MIT)**, **sherpa-onnx**,
**PanVK-kbase** (Mali) / **Turnip KGSL** (Adreno, `vulkan-freedreno`), звук/модели sherpa,
**Google Play In-App Updates** (проприетарная, только `play`-флейвор). Явно: «not affiliated with Omarchy,
Arch Linux, or the makers of the coding agents».

---

## 3. Технологический стек

| Слой | Технологии |
|---|---|
| Язык | Kotlin (app для JVM 11/JDK 17; `owl` для JVM 17), Kotlin Coroutines + Flow |
| UI | **Jetpack Compose** (activity-compose, foundation, ui), AndroidView для SurfaceView/WebView, edge-to-edge |
| Native | **CMake** + **JNI**: `wlbridge.c` (unix-сокеты, fd-passing, shm, compositing в `ANativeWindow`),
`pty.c` + `vt.c` (терминал на **libghostty-vt**), `scene3d.c`+`mesh3d.c` (3D), `pixels.c` (blur/icon masks),
`procstat.c`, `aap.c` (L2CAP для AirPods), fallbacks Kotlin; `noterminal.c` без ghostty-vt |
| Linux | **proot** (Termux fork 5.1.107.102 + `patches/proot/*`, `libproot-loader`, `libtalloc`, `libandroid-shmem`,
`libfastpath.so` «fast lane»), **Arch Linux ARM aarch64**, **pacman** + **AUR** (`yay`-подобный `install.sh` + `fakeroot`),
**mise** (coding agents), **xkbcommon** (keymap), **PulseAudio**, **dbus-daemon**, **foot**, **Mesa/zink + Vulkan**… |
| Wayland | свой композитор (см. §9); `wl_compositor`, `wl_shm`, `wl_subcompositor`, `wl_seat`, `wl_output`,
`wl_data_device_manager`, `xdg_wm_base`, `zxdg_decoration_manager_v1`, `org_kde_kwin_server_decoration_manager`,
`zwp_text_input_manager_v3`; **без XWayland** |
| Виджеты | свой язык **OWL**; рендер на Compose Canvas + `Shader` (AGSL-подобный) + 3D; `Browser` (WebView) |
| Темы | Omarchy `colors.toml` (TOML-подмножество), шаблоны `{{ color }}`/`{{ mix ... }}`, PNG/JPG/WebP обои,
Live Wallpaper, скачивание с GitHub Omarchy pinned ref |
| Сеть | `HttpURLConnection`/свой `net.openHttp` (cert pinning), WebSocket, NSD/mDNS (`NsdManager`),
SSH-like `ComputerLink` через sshd в госте (см. §14) |
| Голос | Android `SpeechRecognizer` (on-device first) + **sherpa-onnx** + **NVIDIA Parakeet TDT 0.6B v3**
(25 языков, 670 МБ, resumable + SHA-256) + **Silero VAD**; TTS: Android `TextToSpeech` +
**Supertonic TTS** (sherpa-onnx); **ничего, кроме текста, в Linux не попадает** |
| Сборка | Gradle KTS, AGP, Kotlin Compose plugin, **flavors `foss`/`play`**, `buildTypes debug/release`
(minify + proguard), NDK pinned, `checkPlayPermissions`, `play-permissions.txt`, CI (`.github/workflows/ci.yml`),
**fastlane** (`Gemfile`, metadata, `docs/RELEASING.md`), `scripts/*` |

---

## 4. Android-каркас лаунчера

### Manifest (`app/src/main/AndroidManifest.xml`)

- **Лаунчер:** `MainActivity`, `singleTask`, `clearTaskOnLaunch`, `excludeFromRecents`, `stateNotNeeded`,
  `windowSoftInputMode=adjustResize`, `resizeableActivity`, intent-filter `MAIN` + **`CATEGORY_HOME`** +
  `CATEGORY_DEFAULT` + `CATEGORY_LAUNCHER`; `autoVerify` https-фильтр на
  `https://simonschubert.github.io/omarchy-widgets/w#owl1.<data>` (шаринг виджетов, `widgets/market/Share.kt`).
  В `MainActivity.requestHomeRole()` запрашивается системная роль HOME (`RoleManager`).
- **Linux-окна:** `LinuxWindowActivity` (`Theme.Omalauncher.Window`, **`documentLaunchMode="always"`**,
  `autoRemoveFromRecents`, `windowSoftInputMode=adjustResize|stateAlwaysHidden`, `resizeableActivity`,
  `handleDeeplinks`…) + **`activity-alias`** с разными `label`/`icon`: `TerminalWindow`, `BtopWindow`,
  `ClaudeWindow`, `OpencodeWindow`, `CodexWindow`, `GrokWindow`, `CopilotWindow`, … (по одному alias на каждый
  агент из `Agent.windowAlias`), чтобы **Recents показывал своё имя/иконку**; `taskAffinity` по умолчанию,
  handle-токен `session-N` + per-process session prefix (`WindowManager`), `AM task` через `intent.data`.
- **OWL-apps:** `OwlAppActivity` (`documentLaunchMode="intoExisting"`, per-app task, label/icon).
- **Прочие активности:** `SettingsActivity`, `FilesActivity` (`singleTask`, свой `taskAffinity`),
  `EditorActivity` (per-file task), `VoiceActivity`, `SpeakNowActivity`, `PickActivity`, `ShareInActivity`
  (+ `activity-alias .ShareToLinux`, enabled только когда Linux установлен; `SEND`/`SEND_MULTIPLE` `*/*`),
  `PinShortcutActivity` (`android.content.pm.action.CONFIRM_PIN_SHORTCUT`, `noHistory`, свой taskAffinity).
- **Сервисы:** `LinuxService` (**foreground service `specialUse`**, уведомление, `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`,
  kills nothing itself; Linux lives while service runs; `Runtime.stopLinux`), `OmarchyWallpaperService`
  (`BIND_WALLPAPER`, live wallpaper), `MediaListener` (**NotificationListenerService** `BIND_NOTIFICATION_LISTENER_SERVICE`
  для `android.media`, `android.notifications`, `notification(...)`, `dnd`, звонков из уведомлений).
- **Provider:** `androidx.core.content.FileProvider` `${applicationId}.files` (+`file_paths.xml`) для шаринга
  файлов Linux/фото-пикера/`omalauncher share`; **backup rules**; `usesCleartextTraffic=true`.
- **queries:** launcher apps, icon-pack intents (`org.adw.launcher.THEMES`, `com.novalauncher.THEME`),
  Android output switcher, `RecognitionService`, `RECOGNIZE_SPEECH`, `TTS_SERVICE`, etc.
- **`uses-feature` optional**, `REQUEST_DELETE_PACKAGES`, no storage permission (SAF для папок).

### Разрешения (play-сборка, см. `app/play-permissions.txt`)

`INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_LOCAL_NETWORK` (Android 17+), `FOREGROUND_SERVICE`,
`FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECORD_AUDIO`, `ACCESS_COARSE_LOCATION` (widgets,
после тапа `location("request")`, approximate only, пока на экране), `READ_CALENDAR` (после `calendar("request")`),
`READ_CONTACTS`, `CALL_PHONE`, `BLUETOOTH_CONNECT` (+`BLUETOOTH` ≤30; AirPods AAP по своему L2CAP-линку),
`REQUEST_DELETE_PACKAGES`, **notification access** (выдаётся вручную), **accessibility/lock** (только `foss`
`launcher("lock")`, не в play), `READ_SMS`/`SEND_SMS`/`READ_CALL_LOG`/`READ_PHONE_STATE`… только **`foss`**
(`app/src/foss/AndroidManifest.xml`; в play `android.sms`/`android.calls` отдают то, что можно собрать из
уведомлений; код проверяет `context.declares(...)`, не flavor!). Фраза из доков: **«Commands never ask for permissions»**,
**«Only what the launcher was already allowed»**.

### `Runtime`

Единый объект `dev.omalauncher.Runtime`, создаётся в `App`. Держит все сервисы, состояние Compose,
`CoroutineScope`, мосты; `start()`, `screenStarted/screenStopped`, `syncGuest`, `stopLinux`, `launchApp`,
`terminal`, `openSettings`, `openVoice`, `edit`, `openFiles`, `agentOf`, `displayName`, `iconNamed`, `panelOf`…
**Классные имена активностей публичные** (home choice, pinned shortcuts, `am start`).

### Хранилище (`storage/LauncherData` + `files/`)

Всё в `context.filesDir`, `SharedPreferences("launcher")`, JSON с `upgrade/Versioned` (`{"v":N,"data":...}` +
миграции, `mapObjects` skip-bad-entry). **Данные лаунчера вне rootfs** и пробрасываются в гостя proot-bind'ами,
поэтому установка/удаление Linux их не трогает:

- `files/arch` — rootfs; `files/omarchy` → `~/.local/share/omarchy`;
- `files/widgets` → `~/.config/omalauncher/widgets`; `files/style` → `~/.config/omalauncher/style`;
  `files/home` → `~/.config/omalauncher/home` (`layout.toml`, `errors`); `files/themes` → `~/.config/omarchy/themes`;
  `files/backgrounds`; `files/tmp` → `/tmp` + `/dev/shm`; `files/xdg` → `/run/user/0`;
- `files/rootfs-steps.json`, `files/launcher-managed.json`, `files/managed.json`, `files/updates.json`,
  `files/setup-agents`, `files/keymap.xkb`, `files/proc/*`, `files/sys/*`, `files/proot.l2s`…;
- `noBackupFilesDir` — модели sherpa-onnx; `cacheDir` — скачанный rootfs tarball;
- `context.getExternalFilesDir(...)` — место для ручного `adb push ArchLinuxARM-aarch64-latest.tar.gz`;
- SAF-папки пользователя (persistable URI permissions) — `storage/PhoneFolders`, bind `/sdcard` → `PhoneStorage.GUEST`.

---

## 5. Главный экран (Home Screen)

Пакет `ui/home`. `LauncherRoot` + `LauncherState`, `Home`, `HomeGrid`, `PagesScreen`, `AppDrawer`, `Folders`,
`ShortcutTile`, `WidgetTile`, `PromptBar`, `HomeMenu`, `ShortcutMenu`, `Panels`, `SideRail`, `Gestures`,
`TerminalTiles`, `AnnouncementDialog`, `PinShortcutDialog`, `LockCue`, `DoubleTaps`.

### Страницы и сетка

- **Многостраничный горизонтальный pager.** Страница 0 — **face** (целая страница одним OWL-виджетом,
  слева от первой обычной страницы; `emptyPageLeft/Right`, `homePage`, `forceSinglePage`,
  `FACE_EDGE`, `screenLeft/screenRight`), далее страницы с тайлами; `Super+1..9` = `requestedPage`;
  `launcher("page:N")`; drag-to-move/reorder pages on `PagesScreen`; `lock`-режим виджета замораживает свайпы.
- **Сетка** (по умолчанию 6 колонок × ~12 рядов, «roughly square cells»; настраивается в `style.toml`:
  `Style.COLUMN_COUNT` и др.), тайлы с границами как у окон Omarchy, радиус/паддинг/прозрачность/`tileFrost`
  (frosted glass через `pixels.c` blur + wallpaper), `gapsIn/gapsOut`, `borderWidth`…
- Тайлы бывают: **Android-приложение**, **Android shortcut**, **pinned web**, **OWL widget**, **OWL app shortcut**,
  **terminal tile**, **browser tile**, **folder**, **flow placeholder**, etc. Долгий тап → select/edit
  (arrow keys + `Menu`/hold Enter), long-press menu (pin/uninstall/edit/voice/share…), drag & drop,
  resize (`minSize`), move between pages, `onPress`/`onLongPress`, keyboard focus navigation
  (`KeyFocus`, arrows/Tab/D-pad, `screenLeft/Right`…).
- **Layout хранится в `~/.config/omalauncher/home/layout.toml`** (`HomeStore`, `HomeFile`, `SyncedFile`;
  unknown keys preserved; external edits re-read; per-screen tables; `page`, `order`, `size`, `x`,`y`, kind,
  app key, `page:`, `order:`, `size:`, `minSize` в самом `.owl` задают первичное размещение — **не пиши туда**,
  лаунчер сам кладёт файл, двигать потом в `layout.toml`).

### App drawer

`AppDrawer` = тоже **OWL-файл `drawer.owl`** (`source d = android.drawer`, `rank`/`strongMatch`, `Popup`,
lazy lists, app actions, work profile, shortcuts, `appAction(...)`, `workApps`, icon packs, recent, agents,
`appAction("voice")`…), поиск с ranking (`AppSearch.kt`, `rank`, initials, score `history`, half-life 2 недели),
`Super+D`, `Super+Space`, `Up` из строки ввода, `Tab`/стрелки, `Enter`, `Esc`, long-press menu, uninstall,
pin to home, edit owl apps, share… `drawer` входит в stock widgets и может быть переписан агентом.

### Prompt bar (строка внизу)

`PromptBar` — единственный input на главном экране. Фокус → список Linux+Android приложений; набор фильтрует;
**Enter**: короткий запрос, называющий приложение (`strongMatch`), открывает его; **предложение** уходит
**кодинг-агенту** (`ask(text)`, `agentInvocation`, терминал с агентом); выбор агента (тап по имени) →
`~/.config/omalauncher/agent`; **микрофон**: hold-to-talk или tap-to-dictate (`Speech.kt`); `Super+A`;
в `foss` — `launcher("lock")`. Сверху — `strip` (`strip.owl`, `android.strip`, recent apps).

### Swipe-down panels / keybar / strip

- `Panels` + `panelOf(Gestures.swipeDown)`, `Super+Down`, `controls.owl` (выключен по умолчанию), `panel "..." {}`
  OWL-файлы, `keyboard`, `opacity`, `PANEL_*`, notification actions, `menu`=dismiss.
- `keybar.owl` — терминальная клавиатурная панель (`keybar "..."`, `pressKey`, `typeText`, `latch`,
  `android.modifiers`, layers, `onPress/onRelease`, `repeats`, `KEYBAR_FILE`), `ExtraKeys`.
- `strip.owl`, `android.strip`, `Row.scroll`.

### Клавиатура и геймпад (`ui/Keyboard.kt`, `ui/KeyFocus.kt`, `wayland/Keys.kt`)

- `MainActivity.dispatchKeyEvent` + `KeyboardBridge` + `KeyboardSink`. **Super+T** terminal, **Super+D** drawer,
  **Super+Space** drawer, **Super+Down** panel, **Super+1..9** pages, **Super+A** prompt, **Super+Esc**,
  **Super+W** close Linux window, **Super+Esc/gamepad B** leave without closing, **Ctrl+=/-** zoom foot,
  arrows/Tab/D-pad navigation, `Menu`/hold Enter long-press, `Enter(A)`, `Esc(B)`, PageUp/PageDown scroll,
  focus traversal `keysFocused`, `keysStartAgain`, `movesFocus`, **`keyPressed`**…
- **Android сам держит Super+Space / Super+Enter**, их нельзя перехватить; POCO/Xiaomi форсят кнопки навигации
  при стороннем лаунчере (это ограничение системы, см. отзыв в Play).
- Hardware keyboard → **Wayland keyboard** для Linux-окон: свой **xkb keymap** (`xkbcli compile-keymap` →
  `keymap.xkb`, +NUL), `Keymap`, `Keys` (keycodes → evdev), `Seat`, `text-input-v3`, IME bridge (`KeyboardSink`),
  `ExtraKeys`, `TerminalKeyboard`; `window zoom`, `releaseHeld`, repeat, modifiers latch.

### Стиль и иконки

`style.toml` + `StyleStore` + `Style` (`Setting.Flag/Number/Name/Count/Text/Color`, миграции, `style-defaults.toml`,
`LauncherStyle`, `Palette`, `MonochromeIcons`, `BareAppIcons`, `TileOpacity/Frost`, `KEYBOARD_BUTTON`,
`STATUS_BAR`, `CoverScreen`, `UnfoldedLayout`, `LauncherFont`, `TerminalFont`, icon packs, `IconMask`,
monospace fallback `nerd_symbols.ttf`, app icons decode PNG/SVG (`androidsvg`, APK-assets), masks/silhouettes…).

### Локализация

`AppLanguage`, `values-*` (en + ar, de, es, fa, fr, in/id, it, ja, pt, ru, tr, uk, vi, zh…), 12 публичных языков
(+ pseudo `en-XA`/`ar-XB`, **no `generateLocaleConfig`**!), `strings_*.xml`, `HardcodedTextTest`, `CommentPolicyTest`;
OWL `strings {}` + `lang`, `str.*`, store languages. `resourceConfigurations`…

---

## 6. Темы Omarchy

### Что такое Omarchy-тема

Каталог `<name>/` с **`colors.toml`** (или legacy `alacritty.toml`), опционально `backgrounds/*.{png,jpg,jpeg,webp}`,
`preview.*`, файлы для гостя (foot.ini, btop, starship, tmux, lazygit, ghostty, kitty, alacritty, vscode, lua…),
`mode = "light"/"dark"` (`theme_type` legacy). **23 встроенных темы** в `app/src/main/assets/themes/*.toml`
(`catppuccin`, `catppuccin-latte`, `tokyo-night`, `nord`, `gruvbox`, `rose-pine`, `kanagawa`, `everforest`,
`flexoki-light`, `matte-black`, `vantablack`, `white`, `retro-82`, `hackerman`, `miasma`, `lumon`, `lupine`,
`solitude`, `starship`, `ethereal`, `jade-horse`, `last-horizon`, `ristretto`…; точный список —
см. каталог), палитра по умолчанию — Tokyo Night. Play-описание говорит «22», README «23», код считает сам.

### `ThemeColors.resolve` — точный cascade (зеркалит `omarchy-theme-color`)

- `background` ← `color0`; `foreground` ← `color7`;
- red/green/yellow/blue/magenta/cyan ← `color1..6`, bright_* ← `color9..14`, `magenta↔purple`;
- `light_foreground`←color7/foreground; `bright_foreground`←color15/foreground; `cursor`=bright_foreground;
- `lighter_background`←color0/background; `dark_foreground`←color8; `muted`←color8; `selection*`…;
- `dark_background` = mix(background,#000,0.25); `darker_background` = mix(...,0.5); `brown`=mix(orange,#000,.5);
- `bright_red...` = mix(color,#fff,0.2); `color0..15` алиасы на семантические; `mode`↔`theme_type`;
  `mode` по умолчанию по **luminance**. `mix`, `rgb`, `strip`…

### Шаблоны (`Templates.kt`, зеркало `omarchy-theme-set` без Hyprland)

`{{ key }}`, `{{ key_strip }}`, `{{ key_rgb }}`, `{{ mix a b amount }}`, `{{ mix_strip ... }}`, `{{ mix_rgb ... }}`;
шаблоны из `omarchy/default/themed/*.tpl` рендерятся в `~/.local/state/omarchy/current/theme/`,
`foot.ini.tpl` с `selection_*`, тема может переопределять файлы; unknown token остаётся как есть.

### Откуда темы берутся

- Встроенные 23 + пользовательские `~/.config/omarchy/themes/<name>` (поверх built-in пофайлово, как `omarchy-theme-set`),
  `files/themes` (+`files/backgrounds` extra); симлинки пропускаются; `THEME_NAME` regex;
  **deny-list для repo-тем** (`alacritty.toml`, `foot.ini`, `ghostty.conf`, `kitty.conf`, `vscode.json`, `*.lua`,
  `.git`/`.omalauncher-source` marker `isFromRepo`) — **тема не может принести код**.
- **Скачивание:** `OmarchyRelease` качает с GitHub pinned `ThemeStore.OMARCHY_REF` +
  `BACKGROUNDS_REF` (omarchy-themes-backgrounds), список файлов из `assets/omarchy-files.txt` (~80 МБ,
  resumable, per-file, keep across interrupts; `scripts/fetch-theme-colors.sh`), кладёт в `files/omarchy`;
  кэш-маркер `.omalauncher-ref`; смена ref → перекачка. **Community themes** с `omarchy.org/themes`;
  `ThemeRepo`, `ThemeCatalog`, QR/git…; `omarchy-theme-install`-аналог.
- **Обои:** тема + свои `backgrounds`, `extraBackgrounds`, `NUMBERED` порядок, пересортировка при добавлении,
  `preview`, `linkBackground` → `current/background`; `decodeForScreen`; **Live wallpaper**
  `OmarchyWallpaperService` + `res/xml/wallpaper.xml`, тема как обои для системы.

### Применение темы

`ThemeStore.apply/current`, `Palette.apply`, `LauncherStyle`, `Style`, **`GuestThemeConfig`**:
`render()` пишет `~/.local/state/omarchy/current/theme` + `theme.name`, рендерит `.tpl`, ставит
`btop.current.theme` symlink, темы для **Claude Code** (`~/.claude/themes/omarchy.json`) и **Pi**
(`~/.pi/agent/themes/omarchy-system.json`, `~/.pi/agent/settings.json`), GTK3/4 `settings.ini`+`gtk.css`
(accent + dark), `BASHRC`, foot.ini, fastfetch (с очисткой Omarchy-команд), **live recolor** `foot` через OSC
(`recolorTerminals`, `pgrep`, `pkill -SIGUSR2 btop`), `syncGuest`, theme env; всё применяется **и к Linux-приложениям**.
Формат цветов виджетов OWL = **имена темы** (`accent`, `foreground`, `muted`, `red`, `color4`, `#rrggbb`…).

---

## 7. OWL — язык виджетов (отдельный модуль `owl`)

### Идея

**«A small declarative language in the spirit of QML»**, `*.owl`, **hot reload за ~1 с** (FileObserver +
recompile, `.check`, `.errors`, `owl-check`, `owl-send`). **Ошибки никогда не роняют главный экран**:
значение → `null`/`�?�`, сообщение в `.errors/<file>.txt`, тайл показывает ошибку. Один файл = один виджет;
именование `NN-name.owl`. **Нет отдельного кода приложения — фичи добавляются правкой `.owl`.**
Первое слово файла определяет вид:

| Вид | Смысл |
|---|---|
| `widget "name" { }` | тайл на домашнем экране |
| `face "name" { }` | целая страница-«лицо» (`docs/faces.md`) |
| `app "name" { }` | полноэкранное приложение в app drawer + свой task (`docs/apps.md`) |
| `panel "name" { }` | вью, открываемая свайпом (`docs/panels.md`) |
| `keybar "name" { }` | терминальная клавиатурная панель (`docs/keybar.md`) |
| `strip "name" { }` | полоска над prompt bar (`docs/strip.md`) |

Stock-файлы (`app/src/main/assets/widgets/*.owl`, `Seeded`): `drawer.owl`, `controls.owl`, `keybar.owl`,
`strip.owl`, `45-terminal`, `10-today`, `20-fetch`, `50-*`, `*-clock`, `*-system`, `*-memory`… +
`examples/` (десятки примеров: games `space-bounce`, `sky-raid`, `sunset-heist`, `canyon-run`, faces,
`ntfy`, `github-inbox`, `phone`, `messages`, `airpods`, `calendar`, `browser`, `ai-bar`, `keybar-*`…).
`HomeStore` кладёт новый файл сам по `page/order/size`.

### Грамматика и семантика (`owl/src/.../lang/`: `Lexer`, `Parser`, `Compiler`, `Schema`, `Builtins`, `Program`, `Ast`, `Value`, `Json`)

```
widget "memory" {
  meta { owl: 30; description: "..."; version: "1.0"; license: "MIT"; category: "system"; ... }
  page: 1  order: 2  size: 3x4  minSize: 2x3  lock: <expr>  fps: <expr>  // + screen/padding/background/onTap

  source mem = cmd("free -b | awk ...") every 5s        // + json/status/optional/timeout
  source x = stream("...")  source x = http(url, headers, pin) every 10m
  source x = ws(url)  source x = file("~/x.json") json  source now = clock every 1s
  source bat = android.battery                           // см. android-источники ниже
  state count = 0 persist  state token = null secret     // + validators; `set/remove/merge/scan/reduce...`
  let used = num(words(mem)[1])  let hist = history(pct, 40) persist  let p = prev(x)
  component Name(a, b = 1) { ... }
  asset logo = base64"..."                               // <2MB; шрифт или картинка
  strings { en { title: "today" } ru { title: "сегодня" } ... }
  requires { pacman: ["jq", "curl"] }                     // `Program.needsLinux`; `optional` источники

  onTap: ...   onLongPress: ...   onPress/onRelease/onDrag/onDragEnd/onTouch/onPull/onKey/onSubmit...
  every 10s { ... }  every frame { ... dt }  at endsAt { ... }  when cond { ... }  on x { value, old }
  on x first {...}  on x each {...}  // + handler-level if/let, read-before-write, ...

  Column { ... } Row { } Box { } Grid { } Flow { }       // layout + lazy/reverse, spans...
  Text Button Image Progress Ring Sparkline Slider Input Canvas Shader Terminal Browser Spacer Popup ...
  // `if c { } else { }`, `for x in list key ... { }`, `let` внутри узлов, компоненты
}
```

- **Выражения:** `null`, bool, number (units `5m`,`3x2`,`12dp`,`1e9` НЕТ — «unknown unit 'e'»!),
  string + интерполяция `"${...}"`, lists/maps, `??`, `?.`, тернарный, `in`, ranges, `!`, `~`, arithmetic,
  string fns, **list/map fns** (`map/filter/sortBy/reduce/scan/groupBy/flatten/set/remove/merge/chunk/rank/strongMatch/...`),
  **dates/times** (`parseTime`, `fmtTime`, `fmtAgo`, `fmtNum`, time zones), **randomness only in handlers** +
  `hash`, `history`, `prev`, `enc`, `sh`, `toJson`, `fromBase64/toBase64`, `paste()`, `matchAll`…
  (полный список `docs/expressions.md` + `Builtins.kt` + `SINCE`).
- **Тема-цвета по имени**, `frost`, gradients, fonts, `mask:`, `app:`, `icon:`, `asset`, `https://` images,
  `src:` из Linux/`/sdcard`, sprites…
- **`meta { owl: N }`** — версия языка; `Compiler.LEVEL=30`; `SINCE` в `Schema.kt`; `docs/versions.md`;
  лаунчер показывает «needs a newer launcher»; **правило `AGENTS.md`:** любая зависимая фича → bump level + `SINCE` + docs.
- **Лимиты (`BuildLimits`, docs):** ≤500 узлов/тайл (1000 face/app/panel/keybar/strip/screen), ≤4000 drawing calls
  (owl<28: 2000), ≤1000 list items, ≤64 images + 128 SVGs одновременно, ≤4 streams, ≤1MB `file`/`http`,
  output `cmd` ≤4MB, timeout `cmd` 10s default→5min, `post`…, step budget per update, `run` 30s, …

### Источники данных

**Linux (нужен Linux, иначе placeholder; `optional` + `linux`):** `cmd`, `stream`, `file`.
**Android (без Linux):** `http`, `ws`, `clock`, `android.*`.
**`Program.needsLinux`:** `cmd/stream/file` не-`optional`, `Terminal`, run/terminal/app actions, `requires`.

**`android.*` (см. `docs/android.md`, `widgets/runtime/*`, `WidgetServices`, `WidgetInstance`, `Schema`):**
`android.battery`, `android.device`, `android.system`, `android.network`, `android.power`, `android.sim`,
`android.media`, `android.notifications`, `android.volume`, `android.alarm`, `android.modes`, `android.apps`,
`android.agents`, `android.recent`, `android.drawer`, `android.strip`, `android.speech`, `android.location`,
`android.airpods`, `android.calendar`, `android.motion`, `android.calls`, `android.sms`, `android.modifiers`…
всё с `every`, updated as it changes; права запрашиваются **только тапом** (`location/calendar/calls/sms/
airpods/volume("request")`, `speech`, …), **виджет не может спросить сам**; см. `AskPermission`, `PermissionsScreen`,
`Market/Review` (что показывается ревьюерам магазина). Примеры полей — `docs/android.md`.

### Действия (handlers; `docs/handlers.md`)

set state (`x = ...`, `set`, `remove`, `merge`, `scan`, `if/let`, read-before-write), `refresh()`,
`terminal(cmd[,title])`, `app(linux)`, `run(cmd)`, `x = run(cmd)`, `androidApp(pkg|key)`, `open(key)`,
`appAction(...)`, `shortcuts`, `workApps`, `ask(text[,agent])`, `copy`, `x=paste()`, `notify`, `post`/`send`/`url`,
`share`, `haptic`, `sound`, `torch`, `dnd`, `volume`, `notification(...)`, `settings(...)`, `airpods(...)`,
`location("request")`, `calendar(...)`, `calls(...)`, `sms(...)`, `pressKey`, `typeText`, `latch`, `pickImages`,
`speech(...)`, `media(...)`, `launcher(...)`, `screen()`, `close()`, `back`/`web(...)`, `sleep`… (см. таблицу).
**secrets `state x = null secret`:** Android Keystore **AES-256-GCM** (`SecretBox`, alias `owl-secrets`,
12-byte IV first; ключ не покидает keystore), хранится в `.secrets`…, **никогда не персистится в открытом виде**,
можно только подставить в `http/post/ws` (headers/body/`enc(url)`), нельзя читать; **store review** проверяет.

### Рендеринг (`app/.../widgets/render`, `runtime`)

`WidgetEngine` → `WidgetInstance` (source scheduling, triggers, state, persisted `PersistedValues`
`{"v":1,"savedAt","values"}`, `SecretBox`, `RunLimit`, error capture, `optional`, linux detection) →
`Render.kt` → **Compose Canvas** (`Canvas.kt`, `Frost`, `Ripple`, `Pull`, `Inputs`, `Props`, `PixelsNative`),
`SceneNative`/`MeshNative` (C `scene3d`/`mesh3d`, Kotlin fallbacks, OBJ, `Bsp`, `Space3d`, 3D `scene/model/cube/
plane/sphere/cylinder/cone/terrain/mesh`, `project`, `turn`, `dot/cross/norm/dist`, `light/ambient/fog`),
**`Shader`** (`ShaderCost`, GLSL-подобный, `uniform shader`, arrays), **`Terminal` node** (own pty в tile,
TextureView; `TerminalWindows`; not previewed), **`Browser` node** (WebView; https only; no file/content;
JS+DOM-storage только `js`; **no JS bridge**; shared profile/cookies; touch/IME rules; `web(...)`; `BrowserView`),
SVG/AndroidSVG, sprites, fonts, `screen { }` full-screen, `Popup`, `ripple`, `tileOpacity/Frost`, `fps`, `lock`.
**Widgets run while page or neighbour on screen; Compose pager composes only current page; lasting state in `WidgetInstance`.**

### Магазин (widget store; `widgets/market/*` + `widgets/Market.kt` + `ui/store`)

Отдельный репо **`SimonSchubert/omarchy-widgets`**, публикуется GitHub Pages: **`index.json`** (widgets),
**`faces.json`, `apps.json`, `panels.json`…**, per-language catalogs, `announcements.json`
(`minVersionCode`; `net/Announcements`), **`omarchy-widgets/w#owl1.<data>`** share-links + QR (`Share`, `Paste`),
**`Review.kt`** (privacy/safety checks: `android.*`, `paste`, `sms`, `calls`, secrets, asks, …),
**`Submit`**, **`owl.jar` CLI checker для CI магазина** (`./gradlew :owl:owlJar`), previews (`owl-check` PNG),
`meta`, `version`, `sha256`, `pages`, `requires`, `owl` level, edited detection, updates, hall of fame…
**OWL-виджеты = переносимы между foss/play; play-ограничения = «data that isn't there».**

### `owl-check` / `owl-send` (внутри Linux; `assets/` + `WidgetEngine`)

`owl-check <file.owl>` — компилирует, ждёт загрузки, печатает ошибки, рендерит **preview PNG**
(`.preview`, 3x4 @528x712 + live data; `screen`-preview; app screen; exits 1 on errors; `runtime: warning` не считается),
показывает `layout.toml` placement. `owl-send <file> set <state> <value>` / … — inbox `.inbox` `<id>.req/.done`.
**Agents on the phone read `app/src/main/assets/widgets/docs/*.md` (shipped inside APK) + generated `AGENTS.md`.**

---

## 8. Linux внутри: proot + Arch Linux ARM

### Почему proot

**Без root.** Android-приложение — обычный uid; **proot** (`ptrace`, `LD_PRELOAD`-loader, `--link2symlink`,
`-0` fake root, bind mounts, `--kill-on-exit`) создаёт видимость полноценной файловой системы `rootfs`
и fake `/dev`,`/proc`,`/sys`. Собирается из **Termux proot fork 5.1.107.102** + `patches/proot/*.patch`
(+ `fastpath/fastpath.c`, `PROOT_L2S_DIR`, CPU pinning…) скриптом `scripts/fetch-proot.sh`
(**NDK 30.0.16248370**, talloc 2.5.0, libandroid-shmem 0.7, `PROOT_LOADER`, `PROOT_TMP_DIR`,
патч `libtalloc.so.2→libtalloc.so`, exec из `nativeLibraryDir` `useLegacyPackaging=true`, `libproot.so`→exec,
`PROOT_UNBUNDLE_LOADER`, readelf-offset `pokedata_workaround`, sha256 pinning, `.source` re-hash check,
**release build requires libproot.so**; `patches/proot` изменения требуют пересборки).
**`proot-distro`-подобные stand-ins**, `bwrap` shim (`assets/bwrap-shim.sh`, `/usr/local/bin/bwrap`) — user namespaces недоступны.

### rootfs и bootstrap (`linux/Bootstrap.kt`, `linux/Mirrors.kt`, `linux/LinuxDns.kt`, `upgrade/*`)

- **Скачивание:** `http://os.archlinuxarm.org/os/ArchLinuxARM-aarch64-latest.tar.gz`
  (**~830 МБ**; проверка места ~900MB + ~2.1GB; resume `Range`+`If-Range` ETag/Last-Modified `.part`+`.version`;
  NETWORK_TRIES=3 + 5s backoff; `NoRetry`; `ENOSPC`; cancel; `adb push` в `external-files`; кэш в `cacheDir`;
  **или `foss`-release tarball**); ручной tarball имеет приоритет.
- **Распаковка:** commons-compress `TarArchiveInputStream`+`GZIP`, symlinks через `Os.symlink`,
  **hard links копируются** (нет hardlinks в app storage), `chmod`, skip `boot`, `usr/lib/firmware`,
  `usr/lib/modules`, `dev`, **`NoExtract`** в pacman.conf, удаление ядра `linux-aarch64` + `linux-firmware`
  (`pacman -Rdd`), **`checkForks`** (`echo forks | cat`, 30s, **kernel 4.14 + Android cgroup-v2 freezer bug #105**),
  `requireSpace`, `journal.reset`, `provisioner.forgetAll`, atomic, delete rootfs on failure.
- **Настройка (`etc-2`, `machine-id`, keyring…):** `/etc/resolv.conf` (см. ниже), `/etc/hosts`, `LANG=C.UTF-8`,
  **mirrorlist** (`Mirrors.ordered` по стране телефона + регион; `mirror.archlinuxarm.org` + HOSTS; rotate on
  download failure + `clearSyncDatabases`; retired `eu...`), `pacman.conf` патч (`DisableSandbox`,
  `DisableDownloadTimeout`, remove `DownloadUser/CheckSpace/DisableSandbox/NoExtract`, `NoExtract`,
  **pacman drops privileges + Landlock don't work under proot**), `machine-id`, `pacman-key --init/--populate
  archlinuxarm`, keymap, packages, agents. `NO_EXTRACT`, `CLIAMP` (Omarchy Winamp-style `cliamp` v2.3.0,
  sha256, `/usr/local/bin`), `dbus`, etc.
- **Ordered idempotent steps** (`Step`, `rootfs-steps.json` `StepJournal`, **ids like `packages-2` → bump on change**,
  `network` vs offline, `optional`, `isDone`, retries, `stage`, progress, log `OutputTail`, **4 update mechanisms**
  см. §12; `update()` before-start offline + background network; `runBacklog`; `ManagedFiles`).
- **PACKAGES** (`CORE_PACKAGES`): `foot`, `ttf-dejavu`, `btop`, `fastfetch`, `ttf-jetbrains-mono`,
  `ttf-nerd-fonts-symbols-mono`, `neovim`, `starship`, `eza`, `bat`, `fd`, `ripgrep`, `fzf`, `zoxide`, `tmux`,
  `gum`, `jq`, `tealdeer`, `man-db`, `less`, `dua-cli`, `inxi`, `whois`, `git`, `bash-completion`, `pulseaudio`,
  `pulseaudio-alsa`, `micro`, `inetutils`, `sudo`, … + `pacman`, base keyring; `pacmanInstall` = `pacman -Sy[y]u
  --noconfirm --needed` + `rm -rf /var/cache/pacman/pkg/*`; `pacman -Rns`; `mise`; Omarchy-config seeds (`Managed`).
- **Состояние:** `LinuxState` (Checking/NotInstalled/Installing(stage,step,progress,log)/Failed/Installed/Removing),
  `LinuxService` FGS + уведомление; `setup-agents`; first-run **выбор агентов**; **`stopLinux`** (`linux_stopped`,
  killAll, FGS off, bridges stay); **`remove()`** удаляет только `files/arch` + `rootfs-steps` + `managed.json` +
  keymap…, **launcher data survives**; `proot.killAll()` SIGKILL **всех** proot + loader; `releasePacman`
  (`db.lck`, `dropUnfinished`); `prepare()` (`tmp` discard, `xdg`, mounts, `bwrap` cleanup…).

### Как запускаются команды (`linux/Proot.kt`, `linux/Shell.kt`, `linux/GuestShell.kt`)

- `libproot.so` + args: `--kill-on-exit` (кроме app `keepChildren`), `--link2symlink -0 -r <rootfs>`,
  `PROOT_L2S_DIR`, proc-shim binds, `-b /dev -b /proc -b <sys>:/sys -b /sys/devices/system/cpu`,
  CJK font bind (`/system/fonts/NotoSansCJK-Regular.ttc` → `/usr/share/fonts/android/...`), data binds
  (§4), `/sdcard`, `-w /root`, `/usr/bin/env -i` **чистое окружение**:
  `HOME=/root USER=root LANG=C.UTF-8 TZ=... TERM=xterm-256color PATH=...:~/.local/bin:~/.local/share/mise/shims
  XDG_RUNTIME_DIR=/run/user/0 DBUS_SESSION_BUS_ADDRESS=... WAYLAND_DISPLAY=wayland-0 XDG_SESSION_TYPE=wayland
  GDK_BACKEND=wayland QT_QPA_PLATFORM=wayland MOZ_ENABLE_WAYLAND=1 SDL_VIDEODRIVER=wayland BROWSER=xdg-open
  EDITOR=omarchy-edit VISUAL=omarchy-edit DISABLE_AUTOUPDATER=1 OPENCODE_DISABLE_AUTOUPDATE=1 GROK_DISABLE_AUTOUPDATER=1
  MISE_NPM_PACKAGE_MANAGER=npm` + **graphicsEnv** (`SOFTWARE_ENV`/GPU) + **`LD_PRELOAD=libfastpath.so`**
  (CPU pinning + fast lane; `PROOT_HOME_CPU`, `PROOT_FASTPATH`; `cpuPinning` pref)`, `PROOT_LOADER`, `LD_LIBRARY_PATH`.
- `/bin/sh -c <script>`; `Proot.run` streaming (`\n`+`\r` `forEachOutputLine`, `OutputTail` progress-bar collapse);
  `runJob`, `trackedJob` (mirror rotate retry); **`GuestShell` persistent bash** + `ShellPool`, marker protocol
  `__omarchy_done_N__`, `timeout`, `PIPESTATUS`, stdout cap 4MB/stderr 8KB, `/dev/null`, `timeoutSeconds`,
  `ShellResult`, retry only idempotent; `ptyCommand`.
- **`GuestFs`** safe path resolution inside guest (`..` clamps, symlink loops rejected, can't escape; `hostFile`/
  `guestFile`/`guestPath`; only bound/rootfs visible); `guestVisible`; `PhoneStorage`.

### Подмены Android/proot (`ProcShim`, `LinuxDns`, …)

- **`/proc` stand-ins:** `stat`, `uptime`, `loadavg`, `version`, `vmstat` (если Android SELinux прячет),
  переписываются in-place, 1s update, FileObserver ACCESS/OPEN, own-UID CPU ticks (`procstat.c`, Kotlin fallback),
  `/proc/stat` CPU только по своему дереву, **btime**, padded; `/sys` stub; **`/sys/devices/system/cpu`**;
  `/dev/shm`→tmp; `machine-id`; `hostname` (`inetutils`); `sudo -u`…
- **DNS:** `LinuxDns` следит `ConnectivityManager` (default network/VPN), пишет `/etc/resolv.conf` с marker,
  не трогает пользовательский, `8.8.8.8/1.1.1.1` fallback; **guest shares phone network**.
- `xdg-open`-шимы, `OpenBridge`, `omarchy-*` команды… (§10, §11, §12).

### pacman + AUR (`linux/Pacman.kt`, `linux/Aur.kt`, `linux/Mirrors.kt`, `app/src/main/assets/aur/*`)

`pacman -Ss` parse + **AUR RPC v5 `search?by=name-desc`**, merge/sort/rank, `installed` из `var/lib/pacman/local`
(`REASON=1` skip, `dropUnfinished`), `MAX_RESULTS`, install `pacman -Syyu --noconfirm --needed` + cache clean,
**AUR `install.sh` + `fakeroot` + `yay`**, remove `-Rns`, `lock` Mutex + agent lock + pacman lock ordering,
`SystemUpdates` (§12). **«Search and install packages from Arch Linux ARM and the AUR.»**

### Coding agents (`linux/Agents.kt`, `linux/AgentStore`)

См. §10.

### Опциональный GPU (`linux/Gpu.kt`, `linux/GpuDrivers.kt`, `scripts/mesa`, `app/src/main/assets/mesa-zink`)

Opt-in. `gpuKind`: **Mali** `/dev/mali0` (Pixel 7+/recent MediaTek) → **PanVK-kbase** pinned
(zenithblue-oss/panvk-kbase-android); **Adreno 6xx+** `/dev/kgsl-3d0` + `/sys/class/kgsl/kgsl-3d0/gpu_model`
→ **Turnip KGSL** (`vulkan-freedreno`, lfdevs/mesa-for-android-container `turnip-26.3.0-devel-…`);
unknown/older Adreno not offered. sha256, install to `/usr/local`, ICD `/usr/local/share/vulkan/icd.d`
(pacman doesn't own), `pacman` install Mesa + Vulkan loader, **`MESA_LOADER_DRIVER_OVERRIDE=zink`**, **zink**,
**patched Mesa 26.2.4** (`0001-egl-wayland-keep-zink-on-shm.patch`, `0002-zink-acquire...`, `MESA_VK_WSI_DEBUG=sw`,
**shm frames anyway**, `/usr/local/omalauncher-mesa`, `MESA_ZINK_*` stamp, `mesa-zink.tar.xz`,
`scripts/mesa/build-aarch64.sh`), probe `vulkaninfo`+`eglinfo`, check `Build.FINGERPRINT+os.version`, recheck
after every system update, **fallback `SOFTWARE_ENV` `LIBGL_ALWAYS_SOFTWARE=1`, `VK_ICD_FILENAMES/VK_DRIVER_FILES=
lavapipe`, `LAVAPIPE_ICD`**, conceal ICD, `GALLIUM_DRIVER=llvmpipe app`, retry, **`graphicsEnv`**, terminal apps
(foot) stay CPU. (`SOFTWARE_ENV`…)

---

## 9. Wayland-композитор (с нуля, на Kotlin + немного C)

`wayland/` + `app/src/main/cpp/wlbridge.c`. **Omalauncher IS the Wayland server**; клиенты — Linux-приложения
из проота (`WAYLAND_DISPLAY=wayland-0`, `XDG_RUNTIME_DIR=/run/user/0`, `XDG_SESSION_TYPE=wayland`, GTK/Qt/etc.),
`foot`, `Terminal` node… **без XWayland**.

### Протокол

- **Unix domain socket** `files/xdg/wayland-0`, JNI `Native.listen/accept` (`SOCK_STREAM|SOCK_CLOEXEC`,
  `CMSG_SPACE(28)`, **fd-passing**, `recvmsg/sendmsg`, `SCM_RIGHTS`, `MAX_FDS=28`, SIGBUS guard, `setjmp`…);
  accept thread; per-client thread; `MAX_CLIENTS=256`, `MAX_NESTING=32`, `wl_registry`, `wl_callback`, `wl_display`.
- **Globals:** `wl_compositor` v4, `wl_subcompositor`, `wl_shm` v1 (**ARGB8888/XRGB8888**; **`wl_shm_pool`
  fd + mmap read-only**, `mmap`/`munmap`, pool resize, `wl_buffer` `offset/stride`, `attach/damage/frame/release/
  transform/scale`…), `wl_seat` v5 (pointer/keyboard/touch; **keymap fd** XKB_V1; key repeat info; `wl_pointer`,
  `wl_keyboard`, `wl_touch`; enter/leave/motion/button/axis/frame/axis_stop/axis_discrete/axis_source/axis_value120;
  `serial`, `wl_data_device`…), `wl_output` v3 (geometry/mode/scale/done/name; `OutputInfo`;
  `updateOutput`, `screenDpi`, `density`, `applyAppLayout`, `scale`; keyboard `updateOutput`…), `wl_data_device_manager`
  v3 (clipboard/selection/primary/drag-and-drop; `Clipboard`, `GuestImages`, `AndroidClipboard`; images; `offer`/
  `request`, `wl_data_source`, `set_selection`, `receive`, `start_drag`…), **`xdg_wm_base` v3** (`xdg_surface`,
  **`xdg_toplevel`** title/app_id/min/max size/`configure`/`close`, states maximized/fullscreen/activated/…,
  `set_window_geometry`, `ack_configure`, `xdg_popup`, `xdg_positioner`, `set_parent`, grabs, `xdg_wm_base.ping/pong`,
  `zxdg_decoration_manager_v1`, `org_kde_kwin_server_decoration_manager` server-side decorations,
  `zwp_text_input_manager_v3`/`zwp_text_input_v3` for IME cursor, `wl_surface` commit/damage/frame callbacks/
  `wl_subsurface`, `wl_region`, `wl_output`…). `Wire.kt` protocol framing, `Client.kt`.
- **`wl_surface.frame` callbacks** + `Choreographer` vsync; `OrphanFrames`; hidden windows get none; `flushFrames`;
  `requestFrame`; `contentChanged`; `surfaceCommitted`; `surfaceDestroyed`.

### Рендеринг (`WindowRenderer`, `BufferDamage`, `wlbridge.c`, `docs/ARCHITECTURE.md «Rendering»`)

**commit копирует только damaged rects shm→per-surface pixel store (вне server lock), буфер сразу release'ится;**
`storeCopy`, `storeAlloc/Free`, **`BufferDamage` per buffer**, `windowClear`, `windowBlit`, `windowBegin/End`,
**`ANativeWindow`**, `windowCreate/Release`, canary, translucent, lock whole window each frame (не только dirty),
`SurfaceView`, `WindowRenderer` per-window thread at vsync snapshot surface tree redraw dirty→post→frame callbacks,
`windowBlit` alpha… **`wl_shm` frames even with GPU** (zink→kopper→Vulkan WSI→shm, §8).

### Окна как Android-apps (`WindowManager`, `LinuxWindowActivity`, `OwlAppActivity`, `Runtime`)

`XdgToplevel`, `SurfaceHit`, hit-testing incl. popups/subsurfaces, `appWindows`, `embedded` (`claim`, terminal tiles,
Browser…), `openAppWindow(handle)`, `activity-alias`, **`documentLaunchMode=always` → own Recents card**,
`autoRemoveFromRecents`, `describeTask(label, icon)`, `taskIcon` initials, `handle` per-process session prefix,
`focus`, `configure(w/scale,h/scale,activated)`, `applyAppLayout`, `close`, `dismissPopups`, **`applyAppLayout`
+ `visibleHeight`** IME handling, `windowSize`, `zoom` (Ctrl+=/-→foot), `keyboard` integration, `back` =
dismiss popup/leave (`Super+Esc`, B) vs close (`Super+W`)…; `Linux apps` list из **XDG `.desktop`**
(`/usr/share/applications`, `~/.local/share/applications`, user overrides, `NoDisplay/Hidden`, `Type=Application`,
`Terminal`, `Exec` field codes `%fFuUdDnNickvm`, `StartupWMClass`, `Icon` resolve hicolor sizes/pixmaps/SVG,
`id/wmClass match`, `app_id`, icons; `LinuxAppCatalog`, `GuestFs`; `DefaultApps` curated
`foot/btop/omarchy-files/micro/omarchy-voice/cliamp` + hidden; `agent-*.desktop`, `rootFlags`
`chromium --no-sandbox`, `code --no-sandbox --user-data-dir`, …); **`launchApp` `proot.run(exec…, keepChildren=true)`**;
`TERMINAL_COMMAND=foot`, `FILES_COMMAND=omarchy-files`, `EDIT_COMMAND=omarchy-edit`, `VOICE_COMMAND=omarchy-voice`;
`GuestThemeConfig`, `SessionBus`, `AudioBridge`…

### Ввод (`wayland/Input.kt`, `Keys.kt`, `Seat.kt`, `Keymap.kt`, `TextInput.kt`, `ui/Keyboard*`, `TerminalKeyboard`)

Touch→tap=left, long-press=right, drag=scroll (touch-capable apps get real `wl_touch`); pointer; scroll sources;
`Keymap` evdev; **`xkbcli compile-keymap` US → `keymap.xkb`**; `keyPressed`; `releaseHeld`; modifiers;
`text-input-v3` + Android IME; **`KeyboardSink`**; `ExtraKeys`; `Ctrl/Alt/Shift/Super` latch (`android.modifiers`,
`latch`, `pressKey`, `typeText`, `pickImages`); `wl_data_device` DnD; `Clipboard` sync Android↔guest; `zoom`;
`Super` reserved by Android; `applyAppLayout` on IME; `KeyboardBridge` + `GuestImages` (`/tmp/clipboard`…).

---

## 10. Встроенный терминал

`app/src/main/cpp/pty.c` (**pty** `openpt`, `grantpt`, `unlockpt`, `ptsname`, `fork`, `execve`, `setsid`,
`TIOCSCTTY`, `winsize`, `TIOCSWINSZ`, `kill`, `SIGWINCH`…), `vt.c` + **libghostty-vt** (`scripts/fetch-ghostty-vt.sh`,
Zig → `libghostty-vt.a`, pinned, `.source` re-hash; **`noterminal.c` fallback → no built-in terminal, only foot**),
`terminal/TerminalSession`, `PtyNative`, `Vt`, `TerminalKeyboard`, `ui/terminal/NativeTerminalView`
(glyph atlas, box-drawing, colors from theme, `emPx`, `padPx`, selection, mouse, paste…), **`TerminalWindows`**,
`TerminalTiles`, `LinuxWindowActivity.TerminalWindow`, OWL **`Terminal` node**, **`45-terminal`**,
`keybar.owl`, `keybar`-related, `TERMINAL_COMMAND=foot`, built-in shell = `proot.ptyCommand(script)`
(`exec bash`… / agent / `foot` window…), `TERM=xterm-256color`, `omarchy-edit` fallback `micro`, `EDITOR/VISUAL`,
live recolor OSC + btop SIGUSR2, `foot.ini` includes theme + `TerminalFont.PATH`, `font` family, `Nerd Fonts`.
Careful bits from comments: Claude Code doesn't redraw first frame after resize; Super+W; `startTerminal` once;
`columns/rows`, `cellWidth/Height`, `faces`, IME padding; `ExtraKeys`; **leave-without-closing `Super+Esc`**…

---

## 11. `omalauncher` — команда внутри Linux (`linux/PhoneBridge.kt` + `assets/omalauncher.sh`)

**Интерфейс Linux→телефон.** Скрипт `/usr/local/bin/omalauncher` (+`phone` alias), `Managed.Owned`.
**Протокол:** `FileObserver` inbox `XDG_RUNTIME_DIR/phone`, `<id>.req` (args NUL-separated, текст может содержать
переводы строк), `<id>.ack` сразу, `<id>.done` = `ok` + JSON | `usage:` | `denied:` | `error:`;
**exit 1** error/nothing, **2** usage, **3** denied, **4** launcher not running; **2-minute timeout**…
`OmalauncherScriptTest.commandsAgree`. **«Commands never ask for permissions»; только то, на что лаунчер уже разрешено.**

```
omalauncher location      # approx {lat,lon,accuracy,time}   (denied if not allowed)
omalauncher calendar [days]  # 14 default, 1..366, ≤1000
omalauncher battery       # +saver
omalauncher airpods [mode|...]   # read / change ANC/transparency/adaptive/conversation/oneBud/earDetection/
                                 # adaptiveLevel/next; Android 16 QPR3+; BT; etc.
omalauncher notify "title" ["text"]
omalauncher share <files...>     # Android share sheet (FileProvider; only Linux-visible files)
omalauncher folders               # phone folders user let Linux reach
omalauncher ls [Folder[/path]]    # name/dir/size/modified
omalauncher get <Folder/...>... <linux-dest>
omalauncher put <linux...>... <Folder[/path]>
omalauncher pick [dir]            # Android picker → copy into Linux (~/Downloads default; PickActivity; ≤110s)
omalauncher devices [...]         # DeviceSync + ComputerLink
omalauncher version               # {version,versionCode,commands[]}
omalauncher link ...              # ComputerLink
omalauncher-sync ...              # omalauncher-sync.sh, same as Omarchy plugin; NSD
```

**Агентам об этом говорят** (`AGENTS.md`, `VOICE_PROMPT`, `WidgetEngine`, docs); **`omalauncher version`**;
**`phone` still works**. Виджеты используют те же Android-мосты напрямую.

---

## 12. Аудио, D-Bus, xdg-open, файлы, share, апдейты

- **Audio** (`linux/AudioBridge.kt`): PulseAudio в госте, `module-pipe-sink` **FIFO `audio.fifo` s16le 48k stereo**,
  `module-native-protocol-unix`, `module-suspend-on-idle`, свой `/tmp/pulse.pa`, supervisor restart backoff,
  **`AudioTrack` blocking write pacing**, pause-when-idle; `pulseaudio-alsa`.
- **D-Bus** (`linux/SessionBus.kt`): `dbus-daemon --session --address=unix:path=/run/user/0/bus --nofork
  --nopidfile`, supervisor, **`DBUS_SESSION_BUS_ADDRESS`**, portals on demand. (No systemd.)
- **xdg-open** (`linux/OpenBridge.kt`): `xdg-open`/`x-www-browser` shims → FIFO `open.fifo` → Android browser
  (**OAuth callbacks work since guest shares network**); `omarchy-files`, `omarchy-voice`, `omarchy-edit`
  (reply FIFO + **fallback `micro`**; `EDITOR/VISUAL`); `BROWSER=xdg-open`.
- **Files** (`ui/files`, `FilesActivity`, `storage/PhoneFolders/PhoneStorage`, `omalauncher` commands, share-in,
  `EditorActivity`, `GuestFs`, SAF + `pick`, `ACTION_DELETE`, `FileProvider`, copy/move/rename/delete/open/share,
  Linux home + chosen phone folders, `/sdcard` bind + Android 11+ rules…).
- **Share-in:** `ShareInActivity` + `ShareToLinux` alias → files → `~/Downloads`, text/link → `shared-<ts>.txt`;
  alias enabled only when Linux installed.
- **Updates** (см. §13).

---

## 13. Updates, версионирование, managed files (`upgrade/`, `linux/SystemUpdates.kt`)

**Четыре механизма для существующих установок (никогда не ломать данные):**

1. **Rootfs steps** (`Bootstrap` ordered ids + `rootfs-steps.json`, new id on change, offline-before-network,
   retries, `Managed`).
2. **Launcher-provided files** (`ManagedFiles`, `Policy.Owned` always match APK / `Policy.Seeded` update only if
   unchanged & not user-deleted, drop removed, sha256 manifests `launcher-managed.json` + `managed.json`,
   atomic write, sync every start).
3. **Saved data** (`Versioned` `{"v":N,"data"}` + migrations, `SyncedFile`, `StepJournal`, per-entry skip).
4. **OWL** (`Compiler.LEVEL`, `meta { owl:N }`, `SINCE`, `needs newer launcher`, store `index` format number…).

**System updates** (user-started only!): every ≤6h while on screen (+15m retry) check `pacman -Sy` on **private
`/tmp` copy of DBs + symlink local** (no partial upgrades/locks) + `mise outdated --json`, `#pacman`/`#mise`,
`PendingUpdates`, dot on settings gear; **update all** = `pacman -Syyu` + cache clean + `mise self-update` +
`mise upgrade` + `MISE_PRUNE/MISE_CLEANUP` + own updaters + `OWN_UPDATES`, under `agents.lock`+`pacman.lock`,
recheck GPU, `updates.json`… **«Nothing updates automatically.»**
**Launcher itself:** `play` flavor Google **Play In-App Updates** (`app/src/play/LauncherUpdates.kt`),
`foss` GitHub Releases API (≤1h) → release page, F-Droid handles itself; `AppVersion`, in-app update notice +
`announcements.json`. **Guest processes die with app; no state across update.**

---

## 14. Coding agents + Voice

### Coding agents (`linux/Agents.kt`, `linux/AgentStore`, `voice/AgentLink.kt`, `ui/...`)

`Agent(bin,name,description,pkg,command,node,own)`. **AGENTS** (mise `use -g`, `mise self-update`, `node@lts`,
`MISE_*`, `MISE_NPM_PACKAGE_MANAGER=npm`, own installer `OwnInstaller(install/update/remove/done)` for Hermes…;
`mise` bootstrapped `curl mise.run | sh`; `arm64` only; `windowAlias`; **`agent-<bin>.desktop`** `Terminal=true`
+ icon; `codex` system `danger-full-access` + `daemon_auto_start=false` under proot + bwrap shim; `rootFlags`…;
`isInstalled` shims; `choose`→`~/.config/omalauncher/agent`; `remove` + `mise prune` + running-app rule; `release`.
**`agentInvocation(agent,prompt,readOnly)`** per-agent CLI flags + prompt quoting + leading-dash protection +
**read-only/plan mode** (`claude --permission-mode plan`, `agy --mode plan`, Hermes `-t file` + no `--yolo`…)…
**Prompt bar → `ask(...)` → terminal + agent.** Voice uses `AgentLink`. **`omalauncher notify` told to agents.**

### Voice (`voice/`, `VoiceActivity`, `ui/voice`, `Speaker`, `Speech`…)

- **Speech-to-text (`Speech.kt`):** `voice/Speech` picks **Parakeet** if downloaded + language ∈ 25
  (`sherpa-onnx` **NVIDIA Parakeet TDT 0.6B v3 int8**, pinned HF, ~670MB, resumable + SHA-256, `noBackupFilesDir`,
  **Silero VAD**, mic itself, **whole-phrase decode + re-decode partial**, 16kHz; `SherpaVoice`, `Parakeet.kt`,
  `scripts/fetch-sherpa.sh` **AAR from source**, `proguard-sherpa`, **JDK17**), **else Android `SpeechRecognizer`:
  on-device Google first → default RecognitionService → `RECOGNIZE_SPEECH` screen (`SpeakNowActivity`)**;
  `RECORD_AUDIO`; **only text reaches Linux**; `android.speech` widgets share `Speech`; `Dictation`.
- **TTS (`Speaker.kt`):** Android **`TextToSpeech`** (query TTS_SERVICE; language follows app not phone;
  word progress; rate/voice) + optional **Supertonic TTS** sherpa-onnx pinned model + voices + languages…
- **Voice session (`VoiceSession.kt` + `AgentLink.kt`):** launch agent in Linux terminal-less mode per agent
  with **voice system prompt `VOICE_PROMPT`** (short spoken answers, no markdown, language of user, `omalauncher`
  hints…), stream **`LinkEvent`** (Session/Ready/Text/Thinking/Working/Step(+images)/Ask/Question/Done/Retrying/
  Failed…), **approvals: `answer(id,allow,always,instead)`, `answerQuestion`, asks before running command/change,
  read-only `agentInvocation` where supported**, cancel, resume (`resume`, `ResumeFailed`), `foldsPrompts`,
  `instructed`, switch typing↔voice, shows actions + images, speaks replies, `omarchy-voice`, `appAction("voice")`,
  `speech(...)`, `Dictation`, `omalauncher notify`. **«It answers out loud, shows what it's doing and asks before
  it runs a command or changes a file.»**

---

## 15. ComputerLink + DeviceSync (multi-device; `linux/ComputerLink.kt`, `linux/DeviceSync.kt`, `docs/plans/computer-link.md`)

- **DeviceSync:** `omalauncher-sync.sh`, **Android NSD** finds devices, `/run/user/0/omalauncher-devices`,
  `omalauncher devices`, sync (widgets/themes/style…; `Device`, own id, paused…), `omalauncher sync`.
- **ComputerLink:** **sshd in guest as `omalauncher-link` user** (fake root privsep crashes proot; only
  `omalauncher-link.sh` allowed; `assets/omalauncher-link.sh`), **QR `Invite`** (ssh key + name + secret),
  `hello` proof **host key signed with secret (HMAC)**, `omalauncher link`, **same `handle()`**, NSD discovery,
  `Managed`, `ZXing` QR…, linking with Omarchy computers. `omalauncher devices` output.

---

## 16. Приватность и безопасность (что важно сохранить)

- No account/ads/tracking; internet only for documented downloads; **Play data-safety: nothing collected/shared**;
  encrypted in transit + `net` pinning; **OWL secrets Keystore AES-GCM**; no storage permission + SAF;
  `https`-only Browser; no JS bridge; `DENIED_FROM_REPO`; `Review`; `omalauncher` never asks;
  `proot` sandbox-ish isolation **is NOT a security sandbox** (agents run as fake root inside; `danger-full-access`;
  bwrap shim!); `Safe` ordering; **human oversight**: visible actions, asks, `readOnly`, `Recents`, logs…
- Два «железных» принципа продукта из `AGENTS.md`/`docs`: existing installs keep working; two builds one language.

---

## 17. Сборка и разработка

```bash
# требования: Linux/macOS, JDK 17, Android SDK (compileSdk 37, NDK pinned 30.0.16248370), bsdtar, python3, unzip,
# для mesa/ghostty: zig, gcc; arm64 device
./scripts/fetch-proot.sh          # Termux proot + patches + talloc + libandroid-shmem + libfastpath -> app/src/main/jniLibs/arm64-v8a (gitignored)
./scripts/fetch-ghostty-vt.sh     # libghostty-vt -> app/src/main/cpp/ghostty-vt (optional; w/o it no built-in terminal)
JAVA_HOME=<JDK17> ./scripts/fetch-sherpa.sh   # sherpa-onnx AAR -> app/libs (app won't compile without it!)
./gradlew :app:installFossDebug   # or :app:assembleFossDebug / :app:assemblePlayRelease
# optional offline rootfs: adb push ArchLinuxARM-aarch64-latest.tar.gz /sdcard/Android/data/dev.omalauncher/files/
# tests:
./gradlew :owl:test :app:testFossDebugUnitTest :owl:owlJar
./gradlew :app:assembleFossDebug :app:lintFossDebug :app:lintPlayDebug
./scripts/sanitize-c.sh
# debug: adb shell am start -n dev.omalauncher/.MainActivity --es exec '<cmd>'  (+ output logcat)
# fetch-theme-colors.sh, make-icons.sh, screenshot scripts, fastlane, keystore.properties for release…
```

- `app/build.gradle.kts`: `applicationId`, `minSdk29/targetSdk37/compileSdk37`, `versionCode`, `versionName`,
  `arm64-v8a`, CMake `src/main/cpp/CMakeLists.txt`, `useLegacyPackaging`, keepDebugSymbols libproot*,
  `prootNdk` read from script, **checks `.source` hashes + pinned proot version + ghostty/sherpa freshness**,
  `checkPlay<Variant>Permissions` vs `play-permissions.txt`, `bundle language enableSplit=false`, pseudo locales,
  `composeStability`, proguard `proguard-sherpa`, `proguard-reproducible`, `proguard-android-optimize`.
- **flavors `foss`/`play`**, **one language**, `context.declares(...)`, `foss`-only permissions + accessibility,
  play-only `app-update`. CI runs tests/lint/build + C sanitizers. `docs/RELEASING.md` + `fastlane`.
- `AGENTS.md` conventions (for you and agents): style, `strings_*` ×15 + `values-*`, `HardcodedTextTest`,
  `CommentPolicyTest`, no `inline` owl→app, no `generateLocaleConfig`, docs part of feature, tests…

---

## 18. Подробная инструкция: как построить приложение с такими же фишками

### Уровень 0 — «Точный аналог»

1. `git clone`/fork `SimonSchubert/omalauncher`, смени `applicationId`, app name, icons (`art/`, `scripts/make-icons.sh`),
   `app_name`, support/privacy links, `PACKAGE`, `Market.REPO`, `BASE`, `ThemeStore.OMARCHY_REF/BACKGROUNDS_REF`,
   свой keystore, fastlane metadata; оставь лицензии + `THIRD_PARTY`.
2. Собери по §17; проверь `:owl:test`, `testFossDebugUnitTest`, `lint`; `fetch-*`.
3. Дальше расширяй OWL-ассеты/stock widgets и `style.toml`, не трогая Kotlin, чтобы «фишки» были такими же.

### Уровень 1 — Свой лаунчер с нуля (минимальный MVP по слоям)

**A. Android launcher (без Linux).** Новый Android-проект Kotlin+Compose; `MainActivity` + `CATEGORY_HOME`;
`RoleManager`; grid + pages + pinned apps + app drawer + search; `PackageManager`/`LauncherApps`
(+`launch`, shortcuts, icons, work profile); `layout.toml`; `SharedPreferences`/`Versioned`; wallpaper; settings;
keyboard shortcuts; `REQUEST_DELETE_PACKAGES`; `CONFIRM_PIN_SHORTCUT`. → получишь лаунчер.
**B. Темы.** Поддержка Omarchy `colors.toml` + `ThemeColors.resolve` + `Templates` + обои + `Palette` +
свои `style.toml` + (опц.) скачивание pinned Omarchy + user themes + `GuestThemeConfig`.
**C. Свой язык виджетов OWL.** Отдельный модуль; Lexer→Parser→AST→Compiler→`Program`; `Schema`; `Builtins`;
evaluator; sources/triggers/state; Compose render; `FileObserver` hot-reload; error sandbox; `meta owl`;
`LEVEL`+`SINCE`; `owl-check`; stock widgets; docs **for agents**. → получишь «виджеты как код».
**D. Android-мосты.** `android.*`; права; notification listener; media session; location/calendar/contacts/calls/
SMS (foss!); SAF; `androidApp`; `rank`; `PhoneBridge`-подобный protocol.
**E. Linux (самое сложное).**
   1. **proot** собрать как в `fetch-proot.sh` (+патчи); `rootfs` ArchLinuxARM aarch64 tarball; `Bootstrap` steps;
      pacman; `GuestShell`.
   2. **Wayland-сервер**: wire protocol + `wl_shm` + `xdg-shell` + `wl_seat` + `wl_output` + clipboard +
      `zxdg_decoration` + `text-input-v3`; JNI fd-passing; `WindowRenderer`; Android `SurfaceView`;
      **each toplevel → own activity**; keymap; touch; output; **wl_shm rendering** (GPU опционально позже).
   3. **Glue**: env, binds, `/proc` `/sys` shims, DNS, D-Bus, `xdg-open`, PulseAudio→AudioTrack, keymap, `foot`,
      `/sdcard`, `GuestFs`, killAll, update mechanisms.
   4. **`omalauncher` bridge** + **agents (mise)** + **GuestThemeConfig** + **PhoneBridge** + `ComputerLink`.
**F. Терминал.** **pty + libghostty-vt** (или `ncurses`-renderer) + theme; `foot`; `keybar`.
**G. GPU (опционально).** Mesa zink + Vulkan ICD + patched Mesa + probe + fallback (долго; можно пропустить).
**H. Voice (опционально).** Android STT + sherpa-onnx + TTS + `AgentLink` + approvals (+`omalauncher` prompt).
**I. Store.** GitHub-Pages JSON catalog + sha256 + `Review` + share-links + `owl.jar` CI + `announcements`.
**J. Обновления/миграции.** 4 механизма §13 + `Versioned` + `Managed` + `StepJournal`.
**K. Полировка.** локализация ×15, RTL, accessibility, `HardcodedTextTest`, `CommentPolicyTest`, proguard,
reproducible, `play-permissions.txt`, F-Droid/foss, `AGENTS.md`, docs.

### Минимальный «скелет» OWL-виджета (пример)

```owl
widget "memory" {
  meta { owl: 30 }
  size: 3x4
  source mem = cmd("free -b | awk '/Mem:/ {print $2, $3}'") every 5s
  let used = num(words(mem)[1])
  let total = num(words(mem)[0])
  let pct = total ? used / total * 100 : null
  onTap: terminal("btop")
  Column {
    Text { text: "memory"; style: muted }
    Text { text: "${round(pct)}%"; style: title; color: pct > 85 ? red : foreground }
    Progress { value: pct; animate value: spring() }
    Sparkline { values: history(pct, 40); min: 0; max: 100; area: true; fill: width; weight: 1 }
  }
}
```

### Команда внутри Linux (для агентов) — см. §11; `omalauncher --help`.

---

## 19. Ключевые технические детали / подводные камни (из кода и комментариев)

- **API 29+:** exec только из `nativeLibraryDir`; `useLegacyPackaging=true`; Android extracts only `lib*.so`;
  патч `libtalloc.so.2→libtalloc.so`; `PROOT_LOADER`.
- **Hard links запрещены в app storage:** `--link2symlink` + `PROOT_L2S_DIR` + tar-copy; **mise under proot**
  (`MISE_NPM_PACKAGE_MANAGER=npm`, prune ×3), `mise cache clear`, proot `.l2s.*`.
- **pacman under proot:** `DisableSandbox`, `DisableDownloadTimeout`, remove `DownloadUser/CheckSpace`, `NoExtract`,
  **no Landlock**, **no privilege drop**, `db.lck` cleanup, `dropUnfinished`, `pacman-key`, **no `sudo` needed
  (fake root)**, `bwrap` shim, `bubblewrap` empty-file cleanup; `machine-id`.
- **Kernel quirks:** `checkForks` (#105 cgroup v2 freezer 4.14), `PTRACE_POKEDATA` loader patch, `pokedata_workaround`
  offset, `PROOT_HOME_CPU`/`fastpath`, `killAll` (SIGKILLed proot leaves untraced tracees!), `--kill-on-exit`
  vs app `keepChildren`, `LD_LIBRARY_PATH`, `PROOT_TMP_DIR`, **`/proc` hidden files → shims**, SELinux,
  `ACCESS_LOCAL_NETWORK`, POCO/Xiaomi gesture-nav restriction, Android 12+ `startForeground` restart,
  Android keeps Super+Space/Enter, `generateLocaleConfig` crash, no language splits, `extractNativeLibs`.
- **Wayland quirks:** `wl_shm` only + release, damage per buffer + `BufferDamage`, lock whole window,
  `frame` vs `Choreographer`, orphans, `hidden → no frame callbacks`, `wl_data_device`, `xkb`, `text-input-v3`,
  `documentLaunchMode`, `taskAffinity`, `Recents` naming, `taskIcon`, `surface` vs `visibleHeight` IME,
  Claude-Code redraw bug, `Ctrl+=/-`, `Super+W`, `Super+Esc`, `applyAppLayout` recompute…
- **OWL quirks:** read docs §«Mistakes to avoid» (no `1e9`, `let` order, `let` scope in node, no storing arrow fns,
  words vs quoted values, handlers inside component, `animate offset` same node, `on x` first, `Progress` sizes,
  read-before-write, secrets, `random` only handlers/state…); `null` never error; `screen` vs tile; `optional`;
  `needsLinux`; `runtime: warning`; `.errors`; `owl-check`…
- **Voice quirks:** Android STT + on-device; `SpeechRecognizer` restarts; VAD; only text; TTS engines; approvals;
  `readOnly`; `VOICE_PROMPT`; `omalauncher` name mishearing…
- **Privacy:** no storage permission; SAF persistable; `FileProvider` can't reach app's own files; `omalauncher`
  can't share launcher's files; `denied` vs `usage` vs `error` exit codes…

---

## 20. Ссылки

- Play: `https://play.google.com/store/apps/details?id=dev.omalauncher`
- GitHub repo: `https://github.com/SimonSchubert/omalauncher` (MIT); `CHANGELOG.md`, `docs/ARCHITECTURE.md`,
  `docs/RELEASING.md`, `AGENTS.md`, `THIRD_PARTY.md`
- Widget store repo: `https://github.com/SimonSchubert/omarchy-widgets`,
  `https://simonschubert.github.io/omarchy-widgets/` (`index.json`, `faces.json`, `apps.json`, `announcements.json`,
  `w#owl1.…`), `owl` CLI docs inside APK `app/src/main/assets/widgets/`
- **Omarchy:** `https://omarchy.org`, themes `https://omarchy.org/themes`, `https://github.com/omacom/omarchy`
- **Arch Linux ARM:** `http://os.archlinuxarm.org`, mirrors `mirror.archlinuxarm.org` + `*.mirror.archlinuxarm.org`;
  `https://aur.archlinux.org/rpc/v5`; `https://mise.run`; **mise**; **proot (Termux)**; **libghostty-vt / Ghostty**;
  **sherpa-onnx**; **Parakeet**; **Supertonic**; **Mesa**; **PanVK**; **Turnip**; **PulseAudio**; **foot**…
- Author X/GitHub; `https://schubert-simon.de/`; privacy `.../privacy/omalauncher.txt`; support `sschubert89@gmail.com`.

---

## 21. Ограничения достоверности

- Анализ сделан **по исходникам и документации репозитория + карточке Play**, без сборки/запуска и без доступа
  к устройству; числовые значения (версии, размеры, тайминги, лимиты) взяты из кода/доков на момент загрузки
  `main` (приложение **1.16.0 / 52**).
- Описание на Play говорит «22 themes», README/README в репо — «23»; в ассетах **23 `.toml`**.
- Некоторые перечисления (список агентов, список `android.*`, `Style`-ключи, stock `.owl`, `PACKAGES`)
  даются «в полном объёме на момент чтения», точнее смотреть файлы.
- `websearch` в среде был недоступен; внешние факты проверялись точечным `webfetch` GitHub/Play; что не
  подтверждено — так и сказано.
