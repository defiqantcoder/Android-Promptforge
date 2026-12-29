# AGENTS.md — PromptForge (Android)

## Project Identity
- **App Name:** PromptForge (Android)
- **Stack:** Kotlin, Jetpack Compose Material 3, Coroutines, Android Keystore, Storage Access Framework
- **Min SDK / Target SDK:** 26 / 36 (Compile SDK 37.2)

## Hard Rules
1. **API Key Security:** Never store, log, or expose the Gemini API key in UI state, `SharedPreferences`, backups, or logs. Always encrypt/decrypt exclusively in `ApiKeyVault` backed by `AndroidKeyStore` (`AES/GCM/NoPadding`).
2. **Error Handling:** Sanitize all network/API errors in `GeminiClient.sanitizeErrorText` before surfacing to the UI.
3. **UI Aesthetic:** Preserve the `#0F0C1B` Purple Glass aesthetic (`Purple Glass`, `Obsidian Mint`, `Midnight` presets) and universal `InfoTooltip` coverage.
4. **Zero Temp File Clutter:** Parse uploaded Stitch `.zip` archives in memory inside `StitchZipParser` using `ZipInputStream`.

## Verification Commands
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
