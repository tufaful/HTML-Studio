# Changelog

All notable releases and updates to **HTML Studio** are documented here.

## [1.0.0] — Initial Public Release

### Highlights for Users
- **Offline Web IDE** — Built-in CodeMirror 6 editor supporting HTML, CSS, JavaScript/JSX, JSON, and Markdown with syntax highlighting, autocomplete, folding, bracket matching, multi-cursor, Emmet expansion, inline HEX/RGB/HSL color picker, find & replace, go-to-line, and code formatting — plus an automatic **Lite** fallback editor.
- **Built for Mobile Typing (Gboard-Friendly)** — Autocorrect, auto-capitalization, spellcheck, and word predictions are permanently disabled across the code editor, Lite fallback, Console REPL, Find & Replace, Color Picker, and File Explorer.
- **Split Editor Toolbar (Phones & Tablets)** — Clean separation between top editing actions (**Undo**, **Redo**, **Find**, **Format**, **Emmet**, **Color Picker**, **Comment**) and a bottom coding bar with pinned **Ctrl** and **Alt** sticky toggle keys, arrow keys (`←` / `→`), `TAB`, and language-aware snippets. The monospace status line sits neatly above the bottom coding bar.
- **Sticky `Ctrl` & `Alt` Shortcuts** — Trigger real IDE shortcuts (`Ctrl+S`, `Ctrl+Shift+S`, `Ctrl+Enter`, `Ctrl+F`, `Ctrl+G`, `Ctrl+E`, `Ctrl+Z`, `Ctrl+Y`, `Ctrl+A`, `Ctrl+/`, `Alt+D`) from either your soft keyboard or a connected hardware keyboard.
- **12 Starter Templates** — 10 fully offline blueprints (including **Multi-Page Website**, **Notes App**, and **Docs Portal**) plus 2 clearly labeled CDN starters (**Bootstrap Starter** and **Tailwind Starter**), each with a custom wireframe preview.
- **Multi-File Projects & Safe Assets** — Nested folder management, flush VS Code-style tabs with language dots, safe tab switching with no lost edits, Photo Picker image import, system file picker import for fonts/audio/video, duplicate asset conflict prompt (`Replace`, `Keep Both`, `Cancel`), ZIP import/export, and crash-recovery drafts.
- **Isolated Live Preview, Console & Checks** — Preview projects over a local virtual HTTPS origin with responsive presets (`Full`, `Mobile`, `Tablet`, `Desktop`, `Custom`), fullscreen mode, draggable split pane on wide screens, live JS REPL & error capture, and fast offline project checks.
- **Adaptive Workspace & Personalization** — Streamlined Workspace Hub, grouped Settings, System/Light/Dark shell themes with 6 accent colors and opacity controls, and an always-light high-contrast code editor.

### Security & Release Quality
- Set final Android Application ID to `com.tufaful.htmlstudio` (Android 7.0+ / API 24–37).
- Blocked unrestricted `file://` and cleartext HTTP access in WebViews, enforced safe path confinement and ZIP size limits (`1000` files, `20 MB`/file, `80 MB` total), and avoided broad storage permissions.
- Enabled release code shrinking and resource optimization (R8) with explicit keep rules for editor/console bridges and saved project data.
- Configured automated GitHub Actions Release CI (`.github/workflows/android-ci.yml`) to verify the offline editor bundle, run all **52** unit & Robolectric tests, and build signed **Release APK & AAB** packages using repository secrets (publishing GitHub Releases automatically on `v*` tags).
- Resolved a timing race condition in `IdeMultiFileWorkflowRobolectricTest` so the full test suite passes reliably across CI runners (`52 passed, 0 failed`).
