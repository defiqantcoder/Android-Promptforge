# PromptForge (Android — Kotlin + Jetpack Compose)

Native Kotlin + Jetpack Compose Material 3 port of **PromptForge**, preserving the `#0F0C1B` **Purple Glass** workstation aesthetic, Android Keystore secret encryption, structured Gemini 3.5 Flash-Lite (`gemini-3.5-flash-lite`) blueprint generation, in-memory Google Stitch `.zip` token extraction, and offline 20-draft persistence.

## Architecture & Package Layout

- `com.promptforge.android.domain`
  - `PromptForgeModels.kt` — `TargetPlatform`, `ComplexityTier`, `BlueprintTab`, `ProjectContext`, `BlueprintBundle`, `StitchZipSummary`, `SavedProjectDraft`, `ThemePreset`, `TooltipMode`.
  - `StackMetadata.kt` — 5-language stack catalog (`Rust`, `Python`, `TypeScript / React`, `Kotlin`, `C# / .NET`), Pros/Cons trade-off matrix, 4-platform delta notes, and Stitch manifest sync helpers.
  - `DiffEngine.kt` — Pure AI diff review (`applyAcceptDiff`, `applyRevertDiff`) and range-safe Markdown section enhancement (`applySectionReplacement`).
- `com.promptforge.android.data`
  - `ApiKeyVault.kt` — Hardware-backed **Android Keystore** (`AES/GCM/NoPadding`, 256-bit) storing encrypted ciphertext inside `noBackupFilesDir/api_key_vault.bin` (plus optional encrypted PocketPal bearer token in `pocketpal_token_vault.bin`). Raw secrets are never exposed to UI state, `SharedPreferences`, backups, or logs.
  - `GeminiClient.kt` — Structured JSON client targeting `gemini-3.5-flash-lite:generateContent` via `x-goog-api-key` header with exponential backoff, `Retry-After` handling, and `AIza...` / `key=...` error redaction.
  - `PocketPalClient.kt` — Optional on-device AI backend targeting PocketPal AI's OpenAI-compatible local HTTP server (`GET /v1/models`, `POST /v1/chat/completions`, default `http://127.0.0.1:8080`, loopback cleartext only via `network_security_config.xml`).
  - `StitchZipParser.kt` — Zero-temp-file in-memory `.zip` parser (`ZipInputStream` over bounded memory buffers) extracting hex color swatches, CSS token names, fonts, radii, spacing scales, and HTML screen manifests into `design.md`.
  - `DraftStore.kt` & `BlueprintExporter.kt` — Atomic 20-draft JSON store (`drafts_v1.json` + `.bak` recovery + corrupt quarantine) and Android Storage Access Framework (`DocumentFile`) folder/ZIP/Share exporters.
- `com.promptforge.android.ui`
  - `PromptForgeViewModel.kt` — Unidirectional `StateFlow` engine with 20-step Undo/Redo and 900 ms debounced offline draft autosave.
  - `PromptForgeApp.kt` — Adaptive Compose layout: split-pane workstation on tablets/foldables/landscape (`>= 840.dp`) and bottom-navigated workstation (`Input Deck`, `Blueprints`, `Stitch Studio`) on compact phones.
  - `components/` — `TopWorkspaceBar`, `InputDeckPane`, `BlueprintConsolePane`, `StitchStudioPane`, `PromptForgeModals`, `InfoTooltip`, and custom Compose Canvas `PromptForgeIcons`.
  - `theme/` — `Purple Glass`, `Obsidian Mint`, and `Midnight` theme palettes with toggleable low-GPU surface mode.

## Build & Verify

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Output debug APK: `app/build/outputs/apk/debug/app-debug.apk`
