# API & Free-Tier Dependency Documentation

All external services are **optional**. J.A.R.V.I.S. runs local commands, notes, reminders, memory, and device control at ₹0 with no account required.

## 1. Evaluated Online AI Providers (User-Supplied Free-Tier Keys)

| Service | Purpose | Pricing Model | Verified Free-Tier Notes (Dec 2026) | Auth | Alternative | Mandatory? |
| --- | --- | --- | --- | --- | --- | --- |
| **Google Gemini Developer API** | Cloud reasoning, multilingual chat, tool calling | Free Tier + Pay-as-you-go | Free tier available on select models (e.g., `gemini-live-1`: 5 RPM / 20 RPD; `gemini-transcribe-1`: 30 RPM / 300 RPD; select Flash/Hydrogen models subject to AI Studio rate-limit dashboard). Carbon/Neon are paid-only. Free-tier prompts may be used by Google per terms. | API Key (`x-goog-api-key` header) | Groq, OpenRouter, Offline LLM | Optional |
| **Groq API** | Fast OpenAI-compatible inference | Free Tier + Paid | Tightened Dec 2026 free limits (model-dependent; e.g., ~10 RPM, 100–14,400 RPD depending on model). Returns HTTP 429 on exhaustion. | Bearer API Key | Gemini, OpenRouter, Offline LLM | Optional |
| **OpenRouter** | Unified OpenAI-compatible gateway | Free `:free` variants + Paid | Free model variants (`:free` suffix) have daily request caps resetting 00:00 UTC. | Bearer API Key | Gemini, Groq, Self-hosted | Optional |
| **Mistral La Plateforme** | Mistral chat/coding models | Experiment (Free) + Paid | Experiment tier offers high monthly token allowance with tight ~1 req/s rate limit; prompts may be used for training under Experiment terms. | Bearer API Key | Local LLM, Gemini | Optional |
| **Self-Hosted Endpoint** | LAN/Private Ollama, vLLM, `llama-server` | Free (user hardware) | Limited only by host hardware; requires user-managed HTTPS/LAN trust. | Optional Bearer Key | On-device LiteRT-LM / llama.cpp | Optional |

## 2. Evaluated Free Data & Research APIs (Phase 5)

| Service | Purpose | Pricing / License | Limits & Requirements | Mandatory? |
| --- | --- | --- | --- | --- |
| **Open-Meteo** | Weather forecasts & geocoding | Free non-commercial (CC BY 4.0 attribution required) | No API key; up to ~10,000 calls/day non-commercial | Optional (Phase 5) |
| **Wikimedia / Wikipedia REST API** | Verified factual summaries & search | Free (CC BY-SA) | No API key; requires compliant descriptive `User-Agent` header (~200 req/min) | Optional (Phase 5) |
| **DuckDuckGo Instant Answer API** | Quick entity abstracts | Free | Instant answers only (not full web SERP); subject to availability | Optional (Phase 5) |

## 3. Core Build & Open-Source Android Dependencies

- **Android SDK / Jetpack / Room / DataStore / WorkManager / Navigation / Compose**: Apache 2.0 (Free).
- **Kotlin / Coroutines / Kotlinx Serialization**: Apache 2.0 (Free).
- **GitHub & GitHub Actions**: Free on public repositories (`ubuntu-latest`); 2,000 free minutes/month on private repositories (GitHub Free tier).
- **Planned Phase 2–3 Open-Source Engines**:
  - `vosk-android` (Apache 2.0) — offline STT
  - `sherpa-onnx` (Apache 2.0) / Android `TextToSpeech` — offline TTS (Note: `OHF-Voice/piper1-gpl` runtime moved to GPL-3.0, while archived `rhasspy/piper` and voice models are MIT; license compatibility will be verified before bundling)
  - `litertlm-android` (Apache 2.0) / `llama.cpp` (MIT) — on-device LLM inference (models downloaded separately under their respective model licenses, e.g. Apache 2.0 / Gemma Terms).
