# Changelog — PROJECT J.A.R.V.I.S.

## [0.1.0-alpha] - 2026-12-26 (Phase 1 — Project Foundation)
### Added
- Multi-module clean Gradle architecture across 8 modules (`:core:domain`, `:core:security`, `:core:database`, `:ai:online`, `:ai:offline`, `:ai:orchestrator`, `:feature:actions`, `:app`).
- `JarvisDatabase` (Room 2.8.5 + KSP 2.3.16) with exported schema v1 covering conversations, messages, 7-category personal memory, offline notes, reminders, local model catalog, and tool audit logs.
- `AndroidKeystoreSecretVault` (`AES/GCM/NoPadding`) + `RedactingLogger` + `InputSanitizer` + `network_security_config.xml`.
- `DualBrainOrchestrator` + `ToolRegistry` supporting `Auto`, `Online Only`, and `Offline Only` routing with schema validation, confirmation cards for sensitive tools, and honest capability badges (`Online AI`, `Offline LLM`, `Rule Engine • Offline`, `System Status`).
- `HttpOnlineAiClient` supporting user-supplied free-tier keys for Google Gemini API, Groq, OpenRouter, Mistral, and custom OpenAI-compatible endpoints.
- `BilingualRuleCommandEngine` supporting Hindi, English, and Hinglish offline commands (date/time, math, live telemetry, reminders, notes, memory, app launch, settings shortcuts).
- `AndroidDeviceGateway` + `ReminderAlarmReceiver` + `BootCompletedReceiver` for live device telemetry, app launching, settings intents, and reboot-resilient offline reminder notifications.
- Futuristic Dark Navy / Electric Blue / Cyan Jetpack Compose UI with Animated JARVIS Core Orb, Onboarding, Dashboard, Chat, AI Models, Reminders & Notes, Memory Manager, Device Control, and Privacy/Permissions + Infinix XOS guide.
- GitHub Actions workflow (`.github/workflows/android-ci.yml`) and 11 project documentation files.

### Verified
- 11/11 JUnit tests passed (`:core:domain:test`, `:ai:offline:testDebugUnitTest`, `:ai:orchestrator:test`).
- Clean zero-warning debug APK built (`app/build/outputs/apk/debug/app-debug.apk`, `minSdk=26`, `targetSdk=36`, `compileSdk=36`).
