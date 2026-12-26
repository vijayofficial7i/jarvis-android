# Features Matrix — PROJECT J.A.R.V.I.S.

Status legend: `[Implemented]` (built & unit-tested), `[Foundation Ready]` (architecture/interface implemented, full runtime in later phase), `[Planned]` (scheduled for upcoming phase).

| Feature | Phase | Status | Notes |
| --- | --- | --- | --- |
| Multi-module clean architecture | 1 | Implemented | 8 Gradle modules with strict boundaries |
| Futuristic Dark Navy/Cyan UI + JARVIS Core | 1 | Implemented | Jetpack Compose Material 3 + Canvas orb |
| Dual-Brain Router (Auto / Online / Offline) | 1 | Implemented | Connectivity + provider + capability routing |
| Honest Capability Badges on every answer | 1 | Implemented | Distinguishes Online AI, Offline LLM, Rule Engine |
| Hindi / English / Hinglish local command engine | 1 | Implemented | Time/date, math, telemetry, apps, settings, notes, reminders, memory |
| Structured Tool Registry + Input Validation + Audit Log | 1 | Implemented | Confirmation required for sensitive actions |
| Gemini & OpenAI-compatible Online AI client | 1 | Implemented | User-supplied key in Keystore vault; zero hardcoded keys |
| AI Model Settings screen (provider, model, storage/RAM info) | 1 | Implemented | Real persisted config + connection tester |
| Personal AI Memory (7 categories, export/import, wipe) | 1 | Implemented | Global memory disable + per-entry deletion |
| Local Reminders & Notes with Notifications + Boot Receiver | 1 | Implemented | Offline Room storage + Android alarms |
| Device Control (Installed apps, Settings intents, Telemetry) | 1 | Implemented | Live Battery, Network, Storage, App Launcher |
| Privacy & Permissions Dashboard + XOS Battery Guide | 1 | Implemented | Live permission state + Android settings links |
| Voice STT / Male TTS / "Hey JARVIS" Wake Word | 2 | Planned | Vosk, Android SpeechRecognizer, TTS/Piper |
| On-Device Neural LLM Runtime (`LiteRT-LM` / `llama.cpp`) | 3 | Foundation Ready | Interface + Model Catalog + Storage checks ready; native inference in Phase 3 |
| CameraX Vision & PDF Document Intelligence | 4 | Planned | OCR, VQA, chunked PDF extraction |
| `NotificationListenerService` Smart Summaries | 4 | Planned | Opt-in category controls |
| Internet Research Engine with Citations | 5 | Planned | Open-Meteo, Wikimedia REST, web extraction |
| Gmail, Calendar, Drive, Spotify, Home Assistant | 6 | Planned | OAuth + explicit confirmation |
| Desktop Companion Sync & Coding Assistant Tools | 7 | Planned | Standalone Android-first design |
