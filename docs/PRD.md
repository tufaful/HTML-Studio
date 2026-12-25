# Product Requirements Document (PRD)

- **Product:** HTML Studio — Mobile Web IDE
- **Application ID:** `com.tufaful.htmlstudio` (`namespace = com.example`)
- **Version:** `1.0` (`versionCode = 1`, Min SDK `24`, Target/Compile SDK `37`)

## Goals
Deliver a complete, offline-first Android IDE for creating, editing, previewing, debugging, validating, and exporting single-file and multi-file HTML, CSS, JavaScript, JSON, and Markdown web projects with a fast, developer-grade UI.

## Implemented Scope

### 1. Workspace Hub (Dashboard)
- Clean workspace header with live project/file counts and direct `+ New` creation action.
- Compact 4-action utility strip (`Scratch`, `HTML` import, `ZIP` import, `Templates`).
- Real-time project search, horizontal recent-files strip, grouped project list with hairline dividers, and row context actions (`Rename`, `Save As Copy`, `Export ZIP`, `Share ZIP`, `Delete`).

### 2. Code Editor (`CodeMirror 6` + `Lite` Fallback)
- Locally bundled CodeMirror 6 engine (`HTML`, `CSS`, `JS/JSX`, `JSON`, `Markdown`) with line numbers, folding, bracket matching, autocomplete, multi-cursor, Emmet expansion, inline color picker, find/replace, go-to-line, undo/redo, code formatting, and hardware keyboard shortcuts.
- **Gboard-Friendly Raw Input Mode:** Autocorrect, auto-capitalization, spellcheck, and word predictions are always off inside CodeMirror 6, the Lite fallback editor, Console REPL, Find & Replace, Color Picker, and File Explorer inputs.
- **Split Toolbar (Phones & Tablets):**
  - *Top Action Bar* (above code): `Undo`, `Redo`, `Find`, `Format`, `Emmet (Em)`, `Color Picker`, and `Comment Toggle`.
  - *Status Line* (above bottom bar): `CM6` / `Lite`, armed `CTRL+` / `ALT+` indicator, language, cursor coordinates, and dirty/clean status.
  - *Bottom Coding Bar* (above keyboard): pinned `Ctrl` and `Alt` sticky toggle keys plus horizontally scrollable cursor arrows (`←` / `→`), `TAB`, and language-specific symbols/snippets.
- Flush browser/VS Code-style editor tab rail with file-extension color dots, active-tab accent bar, tab reordering (`Move Left`/`Right`), rename, save-as, background tab close without resetting the active tab, and lossless CM6 `FlushContent` sync before tab switching.

### 3. Multi-File Explorer & Asset Manager
- Single-file and multi-file project support with nested folder trees.
- Prominent `Files ▾` top-bar trigger and `+ Files` tab-rail trigger for immediate multi-file discoverability, auto-opening up to 6 key project files on launch.
- Full file/folder CRUD, Photo Picker image import, SAF file/font/audio/video import (including `wav`, `ogg`, `webm`, `svg`, `woff2`), and duplicate filename collision dialog (`Replace`, `Keep Both`, `Cancel`).

### 4. Live Preview, Console & Diagnostics
- Virtual HTTPS origin (`https://preview.htmlstudio.local/`) serving saved workspace assets plus unsaved editor overrides without unrestricted `file://` access.
- Responsive viewport presets (`Full`, `Mobile`, `Tablet`, `Desktop`, `Custom`), fullscreen toggle, draggable split pane on wide screens (`>= 700.dp`), and underline pane switcher (`Code`, `Preview`, `Console`, `Checks`).
- Console log & error capture (`log`, `info`, `warn`, `error`, uncaught exceptions, unhandled rejections) plus an interactive JS REPL.
- Offline heuristic HTML/CSS/JS/JSON syntax, basic accessibility, and missing relative asset validator with line jump support.

### 5. Templates & Settings
- **12 Starter Templates:** 10 fully offline (including 3 multi-page / multi-file showcase demos: `multi_page`, `notes_multi`, `docs_portal`) and 2 clearly labeled CDN starters (`bootstrap`, `tailwind`), each rendered with a custom Canvas wireframe thumbnail.
- **Grouped Settings:** `APPEARANCE` (System/Light/Dark, 6 accents, surface opacity), `EDITOR` (font size `10..26sp`, indent width, tabs, word wrap, line numbers, auto save, format on save), `PREVIEW` (auto refresh, allow external CDNs, debounce `200..2000ms`), `STORAGE & SHORTCUTS`, and `ABOUT`.
- **Always-Light IDE:** `PureLightIdeTheme` wraps the IDE screen, explorer, asset manager, menus, and dialogs for consistent high-contrast code readability.

### 6. Security & Durability
- Zero unrestricted `file://` access, Zip Slip & Zip Bomb limits, atomic file writes, Room crash-recovery drafts, zero broad storage permissions, R8/ProGuard keep rules for `@JavascriptInterface` and Room, and explicit Android backup/data-extraction rules.

## Known Limitations
- External CDN templates (`Bootstrap Starter`, `Tailwind Starter`) require enabling **Allow External CDNs** and an active internet connection to load remote assets in Live Preview.
- Diagnostics rely on fast offline heuristic checks rather than full W3C HTML5, ESLint, or Stylelint parsers.
- Release APK/AAB signing requires developer-provided keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`).
