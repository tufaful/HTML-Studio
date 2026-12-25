# Changelog

All notable changes to **HTML Studio** are documented in this file.

## [1.0.0] — Final Release

### Added
- **Offline CodeMirror 6 Engine** (`cm6.bundle.js`, ~622 KB) for HTML, CSS, JavaScript/JSX, JSON, and Markdown, plus a native Compose **Lite** fallback editor, Emmet abbreviation expansion, and inline HEX/RGB/HSL color picker.
- **Gboard-Friendly Coding Mode** — Autocorrect, auto-capitalization, spellcheck, and word predictions permanently disabled across CodeMirror 6 (`EditorView.contentAttributes`), `index.html`, Lite fallback editor, Console REPL, Find & Replace, Color Picker, and File Explorer inputs.
- **Sticky `Ctrl` & `Alt` Modifier Keys** — One-shot toggle pills pinned on the bottom coding bar (with `CTRL+` / `ALT+` status-line indicator) supporting Gboard `beforeinput` interception and hardware keyboards for `Ctrl+S`, `Ctrl+Shift+S`, `Ctrl+Enter`, `Ctrl+F`, `Ctrl+G`, `Ctrl+E`, `Ctrl+Z`, `Ctrl+Y`, `Ctrl+A`, `Ctrl+/`, and `Alt+D`.
- **12 Built-In Starter Templates** — 10 offline templates (including 3 multi-page/multi-file showcase demos: `multi_page`, `notes_multi`, `docs_portal`) and 2 clearly labeled CDN starters (`bootstrap`, `tailwind`).
- **Multi-File Workspace & Safe Assets** — Single HTML and Multi-File modes, prominent `Files ▾` and `+ Files` explorer triggers, nested folder CRUD, lossless CM6 content flushing before tab switches, Photo Picker + SAF imports, duplicate asset conflict prompt (`Replace` / `Keep Both`), and atomic `.tmp` writes.
- **Isolated Live Preview, Console & Diagnostics** — Virtual HTTPS origin (`https://preview.htmlstudio.local/`) with `wav`/`ogg`/`webm` MIME support, viewport presets + custom dimensions, draggable split pane, fullscreen toggle, interactive JS REPL, and offline heuristic validator.
- **GitHub Release & CI Setup** — Added MIT `LICENSE`, `CONTRIBUTING.md`, `SECURITY.md`, GitHub Actions workflow (`.github/workflows/android-ci.yml`), and release-safe `.gitignore` entries.

### Improved
- **Split Editor Toolbar (Phone & Tablet)** — Separated editing controls into a top action bar (**Undo**, **Redo**, **Find**, **Format**, **Emmet**, **Color Picker**, **Comment**) and a bottom coding bar (pinned **Ctrl**/**Alt**, cursor `←`/`→`, `TAB`, and language snippets) with the monospace status line positioned above the bottom bar.
- **Pro-IDE UI Redesign** — Streamlined Workspace Hub dashboard, flush VS Code-style file tabs with language dots, underline pane switcher (`Code`, `Preview`, `Console`, `Checks`), custom `Canvas` wireframe template thumbnails, grouped hairline-divided Settings (with 50 ms slider debounce), and always-light `PureLightIdeTheme`.

### Security & Hardening
- Configured `applicationId` as `com.tufaful.htmlstudio` (`namespace = com.example`).
- Enforced `allowFileAccess = false`, `allowContentAccess = false`, `usesCleartextTraffic="false"`, `MIXED_CONTENT_NEVER_ALLOW`, canonical `PathSecurity` traversal checks, and Zip Bomb limits (`1000` entries, `20 MB`/entry, `80 MB` total).
- Enabled R8 code minification and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) with explicit keep rules for `@JavascriptInterface` bridges (`EditorJsBridge`, `PreviewConsoleBridge`), Room entities/DAOs, and persisted enums in `app/proguard-rules.pro`, plus `backup_rules.xml` and `data_extraction_rules.xml`.

### Verification
- Verified `editor-web` esbuild bundle output (`cm6.bundle.js`, ~622 KB) and confirmed raw-input/sticky-modifier symbols.
- Verified Android compilation (`compile_applet`), release R8 shrinking (`:app:minifyReleaseWithR8`: single `classes.dex` at `3.31 MB` uncompressed / `~1.68 MB` compressed), and all **52** unit & Robolectric tests (`52 passed, 0 failed`).
