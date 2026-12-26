# Architecture — PROJECT J.A.R.V.I.S.

## 1. Ten-System Layered Architecture

| System | Module(s) | Responsibility |
| --- | --- | --- |
| A. Android Presentation Layer | `:app` | Jetpack Compose Material 3 UI, Navigation, ViewModels, Animated JARVIS Core |
| B. AI Orchestration Layer | `:ai:orchestrator`, `:core:domain` | Dual-brain routing, multi-turn context assembly, structured tool validation & execution |
| C. Voice Processing Layer | `:feature:voice` (Phase 2) | Vosk / Whisper STT, Android TTS / Piper TTS, wake-word foreground service |
| D. Local Intelligence Layer | `:ai:offline` | Deterministic Hindi/English/Hinglish engine, model catalog, LiteRT-LM / llama.cpp SPI |
| E. Online Intelligence Layer | `:ai:online` | Gemini API & OpenAI-compatible HTTP/SSE clients, error mapping, fallback signals |
| F. Android Action Execution Layer | `:feature:actions` | App launch, settings shortcuts, telemetry, exact/inexact alarms, Sharesheet |
| G. Memory & Database Layer | `:core:database` | Room SQLite (`conversations`, `messages`, `memories`, `notes`, `reminders`, `models`, `tool_audit_logs`) + DataStore |
| H. External Integration Layer | `:feature:integrations` (Phase 6) | Gmail, Calendar, Drive, Spotify, Home Assistant via OAuth/local network |
| I. Notification Layer | `:feature:actions` (Phase 1+4) | Reminder channels, boot rescheduling, optional `NotificationListenerService` (Phase 4) |
| J. Security & Permission Layer | `:core:security` | `AndroidKeyStore` AES-256-GCM vault, input validation, redaction, permission inspection |

## 2. Dual-Brain Routing Flow

```text
User Input (Hindi / English / Hinglish)
   │
   ▼
[InputSanitizer] ──► [DualBrainRouter]
                          │
        ┌─────────────────┼─────────────────┐
        ▼                 ▼                 ▼
  Local Command     Offline LLM         Online AI
  (Rule Engine)    (GGUF / LiteRT-LM)   (Gemini / OpenAI-compat)
        │                 │                 │
        └─────────────────┼─────────────────┘
                          ▼
               [ToolRegistry Validator]
                 │                  │
         (Low-risk action)   (Sensitive action)
                 │                  │
                 │           [Confirmation UI]
                 ▼                  ▼
          [DeviceActionGateway / Repository]
                          │
                          ▼
        [ToolAuditLogger + Honest Capability Badge]
```

## 3. Dependency Rules

1. `:core:domain` depends only on Kotlin stdlib and `kotlinx-coroutines-core` (zero Android imports).
2. `:ai:orchestrator` depends only on `:core:domain` (enables millisecond JVM unit testing).
3. `:core:security`, `:core:database`, `:ai:online`, `:ai:offline`, `:feature:actions` implement `:core:domain` interfaces.
4. `:app` wires implementations via a deterministic manual `AppContainer` (`JarvisApplication`).
5. Individual AI backends (`GeminiProvider`, `OpenAiCompatibleProvider`, future `LiteRtLmEngine` / `LlamaCppEngine`) can be swapped without modifying UI or database schemas.
