# Security Architecture — PROJECT J.A.R.V.I.S.

## 1. Secret & Credential Protection
- **No Hardcoded Secrets**: Zero API keys, OAuth client secrets, passwords, or private tokens exist anywhere in source code, `BuildConfig`, or APK assets.
- **Android Keystore Encryption**: User-supplied API keys (Gemini, Groq, OpenRouter, Mistral, custom OpenAI-compatible) are encrypted using `AndroidKeyStore` (`AES/GCM/NoPadding`, 256-bit key, random 12-byte IV per secret) via `AndroidKeystoreSecretVault` (`:core:security`).
- **Backup Exclusion**: `android:allowBackup="false"` and explicit `dataExtractionRules` / `fullBackupContent` exclude encrypted secret preferences from cloud/ADB backups.
- **Header-Only Key Transport**: Gemini keys use the `x-goog-api-key` HTTP header (never URL query parameters); OpenAI-compatible providers use `Authorization: Bearer <token>`.

## 2. Network Security
- `network_security_config.xml` enforces **HTTPS (`cleartextTrafficPermitted="false"`)** globally.
- Cleartext HTTP is restricted strictly to loopback (`127.0.0.1`, `localhost`) and RFC-1918 local-network self-hosted endpoints when explicitly configured by the user (Android 9+ `domain-config` rules).

## 3. Tool Execution & Prompt-Injection Defense
- Every tool call requested by an AI model or user passes through `ToolRegistry` (`:ai:orchestrator`):
  - **Schema & Type Validation** (`InputSanitizer`): Blocks malformed URLs (`javascript:`, `file:`, `intent:` injection), invalid package names, unreasonable math input, and out-of-range timestamps.
  - **Permission Verification**: Checks required Android permissions before claiming execution.
  - **Confirmation Gate**: Sensitive actions (alarms, deletes, future email/calendar writes) require explicit user approval via UI confirmation cards.
  - **Audit Trail**: Every tool invocation (requested, approved, denied, succeeded, failed) is logged in Room `tool_audit_logs` with sensitive values redacted.

## 4. Logging Hygiene
- `RedactingLogger` masks patterns matching `AIza...`, `sk-...`, `gsk_...`, `hf_...`, and `Bearer ...` before writing debug diagnostics.
