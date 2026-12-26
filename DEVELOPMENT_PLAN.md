# Development Plan — PROJECT J.A.R.V.I.S.

## Roadmap (Phases 1–8)

### Phase 1 — Project Foundation & Dual-Brain Core (Current)
- Multi-module Kotlin/Gradle setup (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).
- Room SQLite + DataStore + `AndroidKeyStore` AES-GCM vault.
- Dual-Brain Router (`Auto`, `Online Only`, `Offline Only`), Tool Registry with schema validation & audit logging, honest capability attribution.
- Online AI HTTP clients (Gemini Developer API + OpenAI-compatible endpoints) using user-supplied encrypted keys.
- Offline bilingual Hindi/English/Hinglish deterministic command engine (telemetry, apps, settings, calculator, notes, reminders, memory).
- Futuristic Dark Navy / Cyan Jetpack Compose UI with Animated JARVIS Core, Dashboard, Chat, AI Model Settings, Memory, Reminders/Notes, Device Control, Privacy & Settings.
- JUnit unit tests + GitHub Actions CI + verified initial Debug APK.

### Phase 2 — Voice Intelligence
- Android `SpeechRecognizer` + offline Vosk Hindi/English/Hinglish speech recognition evaluation.
- Android TTS male voice tuning + Piper/Sherpa-ONNX offline Hindi/English TTS benchmarking on Infinix GT 30.
- Opt-in "Hey JARVIS" wake-word foreground service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`) with visible indicator and battery controls.

### Phase 3 — Genuine On-Device Offline LLM
- Integrate `LiteRT-LM` (`com.google.ai.edge.litertlm:litertlm-android`) and/or `llama.cpp` JNI (`arm64-v8a` GGUF) behind `LocalLlmEngine`.
- Resumable WorkManager model downloader, SHA-256 verification, RAM/thermal monitoring, and storage eviction.
- Benchmark Gemma 4 E2B / Qwen 3.5 / Llama 3.2 on confirmed Infinix GT 30 hardware.

### Phase 4 — Extended Android Control, CameraX & PDF
- Notification summarization via explicit `NotificationListenerService` opt-in + category filters.
- CameraX visual assistant + OCR/VQA (`Permissions`: `CAMERA` with active indicator).
- Streaming/chunked PDF text extraction & summarization without OOM.

### Phase 5 — Internet Research Engine
- Free/open search & retrieval adapters (Wikimedia REST API, Open-Meteo, DuckDuckGo Instant Answer, explicit URL reader with rate limits).
- Fact vs. estimate vs. unverified claim separation with clickable source citations.

### Phase 6 — External App Integrations
- Gmail & Google Calendar via official Google OAuth (with confirmation before sending/modifying).
- Optional Google Drive, Spotify, and Home Assistant local network integration.

### Phase 7 — Advanced Features & Desktop Companion Protocol
- Coding assistant tools, custom personality presets, conversation auto-summarization.
- Encrypted LAN/relay Desktop Companion sync protocol (Android remains 100% standalone).

### Phase 8 — Final Release & Hardening
- Full security audit, R8/ProGuard optimization, release keystore signing, Infinix XOS soak tests, and signed release APK.
