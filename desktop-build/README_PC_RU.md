# Notechat для ПК (Windows / macOS / Linux)

Этот проект создан на **Android (Kotlin + Jetpack Compose)** и уже включает встроенный **PC / Desktop режим** для широких окон:
- Постоянная сворачиваемая боковая панель с профилем, статусом сети и быстрыми кнопками
- Трёхколоночный интерфейс чатов с перетаскиваемым разделителем ширины списка
- Правая панель информации о чате (участники, статистика медиа/голосовых/файлов, E2EE, закреплённые сообщения, быстрые действия)
- Горячие клавиши: `Ctrl+1..5`, `Ctrl+Tab`, `Ctrl+F`, `Ctrl+N`, `Ctrl+M`, `Ctrl+P`, `Ctrl+I`, `Ctrl+Enter`, `Ctrl+/`, `Esc`
- Поддержка мыши/трекпада (курсоры наведения и изменения ширины)

## Способ 1 — Самый быстрый (полный функционал сразу)

1. В меню настроек AI Studio экспортируйте **APK** (или скачайте **ZIP-архив** проекта и соберите APK командой ниже).
2. На Windows/macOS/Linux установите готовый APK через:
   - **Windows**: BlueStacks, LDPlayer или Google Play Games for PC Developer Emulator
   - **ChromeOS / планшеты / Android Desktop**: установка APK напрямую
3. При открытии в широком окне автоматически включится настольный режим Notechat.

Сборка APK из распакованного ZIP-архива:
- **Windows (PowerShell)**: `.\desktop-build\build_windows_exe.ps1 -Target apk`
- **macOS / Linux**: `bash ./desktop-build/build_macos_linux.sh apk`

## Способ 2 — Отдельный нативный установщик `.exe` / `.msi` / `.dmg` / `.AppImage`

Эта папка изолирована от основного Android `settings.gradle.kts`, чтобы не ломать сборку APK.
Чтобы выпустить настоящий нативный клиент под Windows/macOS/Linux через **Compose Multiplatform Desktop**:

1. Установите **JDK 17+** (например, Eclipse Temurin) и **Android Studio / IntelliJ IDEA**.
2. Создайте Desktop-модуль Compose Multiplatform (плагин `org.jetbrains.compose` + `kotlin("jvm")`), настроив:
   - `nativeDistributions.targetFormats(TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.AppImage)`
   - `packageName = "Notechat"`
   - `packageVersion = "1.0.0"`
3. Перенесите переиспользуемые Compose-экраны и модели (`NovaDesktopSidebarRail`, `NovaDesktopChatLayout`, `NovaDesktopShortcuts`, `NovaModels`).
4. Замените Android-специфичные модули на десктопные аналоги:
   - `Firebase Android SDK` -> Firebase REST API или Firebase Admin/Web SDK (через WebView/Ktor)
   - `CredentialManager` (Google Sign-In) -> OAuth2 в системном браузере с локальным callback
   - `BiometricPrompt` -> пароль / Windows Hello / системная связка ключей
   - `MediaRecorder` / `CameraX` / `WebRTC` -> JVM/нативные медиа-библиотеки или WebRTC desktop
   - `DataStore` -> локальный файл настроек в `~/.notechat/` или `%APPDATA%\Notechat\`
5. Для сборки `.msi` / `.exe` на Windows потребуется **WiX Toolset v3** (для MSI/EXE packaging в Compose Desktop).

> Важно: не публикуйте `google-services.json` и ключи API в публичных репозиториях.
