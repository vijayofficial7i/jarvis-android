# Installation Guide (Android / Infinix GT 30)

## 1. Obtaining the APK
- Download the verified `app-debug.apk` (Phase 1) or signed `app-release.apk` (Phase 8) from the project's **GitHub Actions Artifacts** or **GitHub Releases** directly in your Android browser.

## 2. Installing on Android (No Root Required)
1. Tap the downloaded `.apk` file in your browser downloads or Files app.
2. Android will prompt **"Install unknown apps"** for your browser or file manager — enable it for that app (you can disable it again right after installation).
3. If Google Play Protect shows a warning for a self-built/unsigned debug APK, tap **More details -> Install anyway** only if you verified the build came from your own GitHub Actions run.
4. Launch **J.A.R.V.I.S.** and complete the 3-step onboarding.

## 3. Recommended Infinix XOS Settings (For Reliable Reminders)
Infinix XOS devices include **Phone Master / Power Manager**, which can stop background alarms/reminders when the screen stays off:
1. **Battery Optimization**: `Settings -> Apps -> J.A.R.V.I.S. -> Battery -> Unrestricted` (or `No restrictions`).
2. **Auto-Start**: `Phone Master -> Startup Manager` (or `Settings -> Apps -> Special access -> Auto-start`) -> Enable **J.A.R.V.I.S.** so reminders reschedule automatically after phone reboot.
3. **App Freeze / Deep Sleep**: Exclude **J.A.R.V.I.S.** from Deep Sleep if listed.
4. **Notifications & Exact Alarms**: Grant Notifications (`POST_NOTIFICATIONS`) and Alarms & Reminders when prompted (or in the in-app **Privacy & Permissions** screen).

## 4. Optional Online AI Key Setup (₹0 Free Tier)
1. Open the **AI Models** tab inside J.A.R.V.I.S.
2. Choose a provider (e.g., Google Gemini API from Google AI Studio, Groq, or OpenRouter).
3. Paste your personal API key (encrypted locally via Android Keystore) and tap **Test Connection**.
4. Leave empty to run 100% offline with local commands, reminders, notes, and memory.
