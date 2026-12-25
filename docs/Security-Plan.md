# Database Schema & Security Plan

## Room Database (`html_studio.db`, Schema v1)
- **`projects`**: `id` (PK), `name`, `description`, `mode` (`SINGLE_FILE` / `MULTI_FILE`), `entryFile`, `templateId`, `createdAt`, `updatedAt`.
- **`recent_files`**: `compositeKey` (PK), `projectId`, `projectName`, `relativePath`, `fileName`, `openedAt`.
- **`recovery_drafts`**: `compositeKey` (PK), `projectId`, `relativePath`, `content`, `savedAt`.

## Preferences DataStore (`html_studio_prefs`)
- `themeMode` (`SYSTEM`, `LIGHT`, `DARK`)
- `accentPreset` (6 curated accent colors)
- `glassTransparency` (`0.50f..0.96f`)
- `editorFontSize` (`10..26` sp, default `14`)
- `tabSize` (`2`, `4`, `8`, default `2`)
- `useTabs`, `wordWrap`, `showLineNumbers`, `autoSave`, `autoFormatOnSave`
- `livePreviewAutoRefresh`, `previewDebounceMs` (`200..2000` ms, default `450`)
- `allowExternalCdn` (default `false`)

## Security & Durability Safeguards
- **WebView Isolation:** `allowFileAccess = false`, `allowContentAccess = false`, `allowFileAccessFromFileURLs = false`, and `allowUniversalAccessFromFileURLs = false` are enforced on both Editor and Preview WebViews.
- **Minimal JS Bridges + R8 Rules:**
  - `EditorJsBridge` handles editor lifecycle, content updates, cursor telemetry, flush callbacks, and sticky modifier shortcuts (`onShortcutKey`).
  - `PreviewConsoleBridge` exposes only `post(level, message, source, line)` with zero filesystem or sensitive Android API exposure.
  - `app/proguard-rules.pro` explicitly retains `@JavascriptInterface` classes/methods and Room entities/DAOs for release minification builds.
- **Path & ZIP Confinement:**
  - `PathSecurity.resolveSafeChild` enforces canonical path containment against `..` traversal and control characters while preserving valid subfolder structures inside ZIP archives.
  - ZIP extraction enforces strict Zip Bomb limits: max `1000` entries, max `20 MB` per entry, and max `80 MB` total extracted bytes.
- **Least-Privilege Media & Storage:** Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`); images use the zero-permission Android Photo Picker and documents/archives use SAF.
- **Asset Collision Protection:** Importing an asset whose sanitized target path already exists triggers an explicit user decision (`Replace`, `Keep Both`, or `Cancel`).
- **Network Security:** `usesCleartextTraffic="false"` in `AndroidManifest.xml` and `mixedContentMode = MIXED_CONTENT_NEVER_ALLOW` on WebViews; external CDN requests are blocked unless explicitly enabled by the user.
- **Backup & Data Extraction Rules:** `backup_rules.xml` and `data_extraction_rules.xml` explicitly govern `html_studio.db`, `projects/`, and `datastore/html_studio_prefs.preferences_pb`.
- **Release Signing Hygiene:** Upload keystores (`*.jks`), passwords, and `.env` files are excluded from Git via `.gitignore` and supplied strictly via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`).
