# J.A.R.V.I.S. — Just A Rather Very Intelligent System

A modular, privacy-first, ₹0-budget Android AI Assistant designed for **Hindi, English, and Hinglish**, combining a **Dual-Brain AI Architecture** (extensible Online AI providers + downloadable On-Device Offline Intelligence + deterministic local Android automation) with a futuristic dark-navy Jetpack Compose interface.

## Project Owner & Target Constraints

- **Primary Device**: Infinix GT 30 (Android smartphone)
- **Development Workflow**: Mobile-only (Google Antigravity Mobile / Web + GitHub + GitHub Actions CI/CD)
- **Budget**: ₹0 mandatory cost (no mandatory paid APIs or subscriptions)
- **Languages**: Hindi (हिन्दी), English, Hinglish
- **Voice Target**: Male voice preference, Professional + Friendly personality

## Key Architectural Pillars

1. **Dual-Brain Routing (`:ai:orchestrator`)**: Automatically chooses between **Online AI**, **Offline LLM**, and the **Deterministic Local Command Engine** across `Auto`, `Online Only`, and `Offline Only` modes.
2. **Honest Capability Reporting**: Every response carries its verified source (`Online AI`, `Offline LLM`, `Rule-Based Local Handler`, or `System Status`) and never fakes unavailable capabilities.
3. **Zero Hardcoded Secrets (`:core:security`)**: API keys and OAuth tokens are never stored in source code or APKs; user-supplied keys are encrypted on-device via `AndroidKeyStore` (`AES/GCM/NoPadding`).
4. **Local-First Memory & Reminders (`:core:database`)**: Conversations, 7-category user-controlled personal memory, notes, offline reminders, and tool audit logs are persisted locally in Room SQLite.
5. **Permitted Android Actions (`:feature:actions`)**: Official Android `Intent`, `PackageManager`, `AlarmManager`, `NotificationManager`, `ConnectivityManager`, and `BatteryManager` integrations with confirmation gates for sensitive actions.

## Multi-Module Structure

- `:core:domain` — Pure Kotlin contracts, domain models, dual-brain router interfaces, tool schema & validation contracts
- `:core:security` — `AndroidKeyStore` AES-GCM vault, input sanitizer, redacting logger, runtime permission inspector
- `:core:database` — Room 2.8.5 entities/DAOs (`JarvisDatabase`) and DataStore preferences
- `:ai:online` — Gemini Developer API & OpenAI-compatible REST clients with streaming & rate-limit handling
- `:ai:offline` — Bilingual Hindi/English/Hinglish deterministic command engine, model catalog, RAM/storage advisor, and Phase 3 local LLM engine SPI
- `:ai:orchestrator` — `DualBrainRouter`, `JarvisBrain`, `ToolRegistry` with input validation & confirmation gates
- `:feature:actions` — Device telemetry, installed app launcher, settings shortcuts, offline reminder scheduler & reboot receiver
- `:app` — Jetpack Compose UI (Dark Navy / Electric Blue / Cyan theme, animated JARVIS Core, Dashboard, Chat, AI Model Settings, Memory, Reminders/Notes, Device Control, Privacy/Settings)

## Documentation Index

- [ARCHITECTURE.md](ARCHITECTURE.md)
- [DEVELOPMENT_PLAN.md](DEVELOPMENT_PLAN.md)
- [FEATURES.md](FEATURES.md)
- [API_DOCUMENTATION.md](API_DOCUMENTATION.md)
- [SECURITY.md](SECURITY.md)
- [PRIVACY.md](PRIVACY.md)
- [INSTALLATION_GUIDE.md](INSTALLATION_GUIDE.md)
- [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md)
- [TESTING_REPORT.md](TESTING_REPORT.md)
- [CHANGELOG.md](CHANGELOG.md)
