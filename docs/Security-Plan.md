# Local Storage Schema & Security Plan

This document details how **HTML Studio** stores user data locally and protects users from common web-view, filesystem, and release-signing risks.

## Local Database (`html_studio.db`, Room Schema v1)
- **`projects`** — `id` (PK), `name`, `description`, `mode` (`SINGLE_FILE` / `MULTI_FILE`), `entryFile`, `templateId`, `createdAt`, `updatedAt`.
- **`recent_files`** — `compositeKey` (PK), `projectId`, `projectName`, `relativePath`, `fileName`, `openedAt`.
- **`recovery_drafts`** — `compositeKey` (PK), `projectId`, `relativePath`, `content`, `savedAt`.

## User Preferences (`html_studio_prefs`, DataStore)
- **Appearance:** `themeMode` (`SYSTEM`, `LIGHT`, `DARK`), `accentPreset` (6 colors), `glassTransparency` (`0.50f..0.96f`).
- **Editor:** `editorFontSize` (`10..26` sp, default `14`), `tabSize` (`2`, `4`, `8`, default `2`), `useTabs`, `wordWrap`, `showLineNumbers`, `autoSave`, `autoFormatOnSave`.
- **Preview:** `livePreviewAutoRefresh`, `previewDebounceMs` (`200..2000` ms, default `450`), `allowExternalCdn` (default `false`).

## Security & Durability Safeguards
- **WebView Sandboxing** — Both Editor and Preview WebViews disable `allowFileAccess`, `allowContentAccess`, `allowFileAccessFromFileURLs`, and `allowUniversalAccessFromFileURLs`.
- **Minimal JavaScript Bridges + R8 Keep Rules** —
  - `EditorJsBridge` handles editor lifecycle, content updates, cursor telemetry, flush callbacks, and sticky modifier shortcuts (`onShortcutKey`).
  - `PreviewConsoleBridge` exposes only `post(level, message, source, line)` with zero access to device storage or Android system APIs.
  - `app/proguard-rules.pro` explicitly preserves `@JavascriptInterface` bridges, Room entities/DAOs, and persisted enums when release shrinking is enabled.
- **Canonical Path & ZIP Confinement** — `PathSecurity.resolveSafeChild` blocks `..` traversal and control characters while preserving nested project folders. ZIP imports enforce limits of `1000` entries, `20 MB` per entry, and `80 MB` total extracted bytes.
- **Least-Privilege Media & Storage** — Zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`). Photos use Android's Photo Picker; documents, fonts, media, and archives use the Storage Access Framework (SAF).
- **Asset Collision Protection** — Importing a file whose sanitized target path already exists triggers an explicit user prompt (**Replace**, **Keep Both**, or **Cancel**).
- **Network Security** — `usesCleartextTraffic="false"` and `MIXED_CONTENT_NEVER_ALLOW` prevent insecure HTTP/mixed content; external HTTPS CDN requests remain blocked until the user enables **Allow External CDNs**.
- **Android Backup Rules** — `backup_rules.xml` and `data_extraction_rules.xml` explicitly govern `html_studio.db`, `projects/`, and `datastore/html_studio_prefs.preferences_pb`.
- **Release Signing Hygiene** — Keystores (`*.jks`), passwords, and `.env` files are excluded from Git via `.gitignore` and supplied strictly at build time via environment variables or GitHub Actions Secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`). Temporary decoded keystores are removed immediately in CI with `if: always()`.
