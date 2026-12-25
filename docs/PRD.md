# Product Overview & Requirements (PRD)

- **Product:** HTML Studio — Mobile Web IDE
- **Application ID:** `com.tufaful.htmlstudio`
- **Version:** `1.0` (`versionCode = 1`)
- **Platform:** Android 7.0+ (API 24–37), Phones, Foldables & Tablets

## Vision
Give students, hobbyists, and web developers a fast, private, offline-first Android workspace where creating, previewing, debugging, and sharing real HTML, CSS, JavaScript, JSON, and Markdown projects feels effortless on a touchscreen.

## Key User Flows & Implemented Features

### 1. Workspace Hub (Dashboard)
- Clear project and file summary with a direct **+ New** button.
- Four one-tap utility actions: **Scratch**, **HTML** import, **ZIP** import, and **Templates**.
- Live project search, horizontal recent-files strip, clean hairline-divided project list, and quick actions (**Rename**, **Save As Copy**, **Export ZIP**, **Share ZIP**, **Delete**).

### 2. Mobile-First Code Editor
- Locally bundled **CodeMirror 6** editor (HTML, CSS, JS/JSX, JSON, Markdown) with line numbers, folding, bracket matching, autocomplete, multi-cursor, Emmet expansion, inline color picker, find & replace, go-to-line, formatting, and hardware keyboard shortcuts.
- Automatic **Lite** fallback editor if WebView initialization is unavailable on a device.
- **Gboard-Friendly Coding Mode** with autocorrect, auto-capitalization, spellcheck, and suggestions turned off across every code and developer input.
- **Split Editor Toolbar (Phones & Tablets):**
  - *Top Action Bar* — **Undo**, **Redo**, **Find**, **Format**, **Emmet (`Em`)**, **Color Picker**, and **Comment Toggle**.
  - *Status Line* — Engine (`CM6` / `Lite`), armed `CTRL+` / `ALT+` indicator, language, line/column coordinates, and save state.
  - *Bottom Coding Bar* — Pinned **Ctrl** and **Alt** sticky keys plus scrollable arrow keys (`←` / `→`), `TAB`, and language-aware symbols/snippets.
- Flush editor tab rail with file-extension color dots, tab reordering, background tab close without reloading the active file, and lossless save-flush before tab switches.

### 3. Multi-File Projects & Assets
- Single-file and multi-file projects with nested folder trees (`css/`, `js/`, `pages/`, `assets/`).
- Prominent **Files ▾** and **+ Files** triggers that auto-open up to 6 key project files on launch.
- Full file/folder CRUD, Photo Picker image import, system file picker import for fonts/audio/video (`wav`, `ogg`, `webm`, `svg`, `woff2`), and duplicate-name prompt (**Replace**, **Keep Both**, **Cancel**).

### 4. Live Preview, Console & Checks
- Isolated virtual HTTPS preview origin (`https://preview.htmlstudio.local/`) serving saved files and live unsaved edits without unrestricted `file://` access.
- Responsive viewport presets (`Full`, `Mobile`, `Tablet`, `Desktop`, `Custom`), fullscreen toggle, draggable split pane on wide screens (`>= 700.dp`), and underline switcher (`Code`, `Preview`, `Console`, `Checks`).
- Built-in JavaScript REPL plus `console.log`/`info`/`warn`/`error` and runtime error capture.
- Fast offline heuristic checks for syntax issues, basic accessibility, and missing relative assets with tap-to-jump line navigation.

### 5. Starter Templates & Settings
- **12 Starter Templates:** 10 fully offline (including `Multi-Page Website`, `Notes App`, and `Docs Portal`) and 2 optional CDN starters (`Bootstrap Starter`, `Tailwind Starter`), each with a crisp wireframe thumbnail.
- **Grouped Settings:** Appearance (System/Light/Dark, 6 accents, surface opacity), Editor (font size `10–26sp`, indent width, tabs/spaces, word wrap, line numbers, auto-save, format on save), Preview (auto-refresh, debounce `200–2000ms`, Allow External CDNs), Storage & Shortcuts, and About.
- **Always-Light IDE Workspace** ensuring high contrast for code regardless of the app shell theme.

### 6. Privacy, Durability & Release Readiness
- Local-only storage, zero broad storage permissions, atomic file writes, Room crash-recovery drafts, Zip Slip & Zip Bomb limits, R8 code/resource shrinking, and automated signed Release APK/AAB builds via GitHub Actions.

## Known Limitations
- **External CDN Templates** (`Bootstrap Starter`, `Tailwind Starter`) require enabling **Allow External CDNs** and an active internet connection to preview remote styles and scripts.
- **Checks** use fast offline heuristic rules rather than full W3C HTML5, ESLint, or Stylelint engines.
- **Signed Releases** require configuring `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` in GitHub Secrets (or supplying `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` locally).
