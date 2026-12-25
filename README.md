# HTML Studio — Mobile Web IDE

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024--37)-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Engine](https://img.shields.io/badge/Editor-CodeMirror%206%20Offline-0EA5E9)
![Tests](https://img.shields.io/badge/Tests-52%20Passing-10B981)
![License](https://img.shields.io/badge/License-MIT-blue)

Offline-first native Android Web IDE built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **Storage Access Framework (SAF)**, and a locally bundled **CodeMirror 6** engine.

## Application Identity

| Field | Value |
| --- | --- |
| **App Name** | HTML Studio |
| **Application ID** | `com.tufaful.htmlstudio` |
| **Namespace** | `com.example` |
| **Version** | `1.0` (`versionCode = 1`) |
| **Min SDK** | `24` (Android 7.0) |
| **Target / Compile SDK** | `37` |

## Key Features

- **Offline CodeMirror 6 Engine** (`app/src/main/assets/editor/cm6.bundle.js`, ~622 KB + bundled `jetbrains_mono.ttf`) supporting HTML, CSS, JavaScript/JSX, JSON, and Markdown with syntax highlighting, autocomplete, bracket matching, code folding, multi-cursor, Emmet expansion, inline color picker, find & replace, undo/redo, and lint gutter — plus a Compose **Lite** fallback editor if WebView initialization is unavailable.
- **Gboard-Friendly Coding Mode & Sticky Modifiers** — Autocorrect, auto-capitalization, spellcheck, and word predictions are permanently disabled across CodeMirror 6, the Lite editor, Console REPL, Find & Replace, Color Picker, and File Explorer inputs. Pinned **Ctrl** and **Alt** sticky toggle keys let soft-keyboard users trigger IDE shortcuts seamlessly.
- **Split Editor Toolbar (Phone & Tablet)** — Document actions (**Undo**, **Redo**, **Find**, **Format**, **Emmet**, **Color Picker**, **Comment Toggle**) live in a calm top bar above the code canvas, while **Ctrl**, **Alt**, cursor arrows (`←` / `→`), `TAB`, and language-aware symbols/snippets stay right above the keyboard below the minimal monospace status bar.
- **Pro-IDE & Adaptive Liquid Glass Shell** — Streamlined Workspace Hub dashboard, custom Compose `Canvas` wireframe thumbnails for all templates, grouped hairline-divided Settings, System/Light/Dark app themes with 6 accent presets and opacity control, and an always-light high-contrast IDE (`PureLightIdeTheme`).
- **Multi-File Workspace & Lossless Tabs** — Single HTML File and Multi-File Project modes, VS Code-style flush editor tabs with language dots, prominent `Files ▾` and `+ Files` explorer triggers, nested folder CRUD, lossless CM6 content flushing before switching tabs, and ZIP import/export preserving folder structure.
- **Isolated Live Preview & Console** — Virtual HTTPS origin (`https://preview.htmlstudio.local/`) with zero unrestricted `file://` access, responsive viewport presets (`Full`, `Mobile`, `Tablet`, `Desktop`, `Custom`), fullscreen mode, draggable split pane on wide screens, interactive JS REPL, and `console.log`/`info`/`warn`/`error` + runtime error capture.
- **Offline Validator & Safe Asset Manager** — Heuristic HTML/CSS/JS/JSON syntax, accessibility, and missing asset checks with line-jump navigation; Android Photo Picker + SAF imports (zero broad storage permissions), duplicate asset collision prompt (`Replace` / `Keep Both`), atomic writes, crash-recovery drafts, and Zip Slip + Zip Bomb limits.

## Sticky Modifier Shortcuts (Gboard & Hardware Keyboards)

| Shortcut | Action |
| --- | --- |
| `Ctrl + S` | Save active file |
| `Ctrl + Shift + S` | Save all files |
| `Ctrl + Enter` | Run / refresh live preview |
| `Ctrl + F` | Toggle Find & Replace |
| `Ctrl + G` | Go to Line |
| `Ctrl + E` | Expand Emmet abbreviation |
| `Ctrl + Z` / `Ctrl + Y` | Undo / Redo |
| `Ctrl + A` | Select all |
| `Ctrl + /` | Toggle line comment |
| `Alt + D` | Add cursor below (CM6) |

## Built-In Templates (12 Total)

- **Fully Offline (10):** Blank HTML, HTML + CSS + JS, Portfolio Website, Multi-Page Website (`index.html`, `about.html`, `contact.html`, shared CSS/JS & JSON), Notes App (modular multi-file JS), Docs Portal (nested `pages/`, `styles/`, `scripts/` folders), Landing Page, Responsive Website, Login Page, Dashboard UI.
- **External CDN (2, clearly marked):** Bootstrap Starter, Tailwind Starter (core editing works offline; remote CDN previews require enabling **Allow External CDNs** and an internet connection).

## Build, Test & Release

### Prerequisites
- **JDK 21** (Temurin recommended)
- **Android SDK** (API 37 build tools & platform)
- **Node.js 20+** (only needed when rebuilding the CodeMirror 6 bundle)

### Commands
```bash
# 1. Optional: rebuild the offline CodeMirror 6 bundle
npm --prefix editor-web ci
npm --prefix editor-web run build

# 2. Build Debug APK
./gradlew :app:assembleDebug

# 3. Run JVM & Robolectric Test Suite (52 tests)
./gradlew :app:testDebugUnitTest

# 4. Build Signed Release APK / AAB
export KEYSTORE_PATH=/path/to/upload-keystore.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease :app:bundleRelease
```

## Documentation Index

- [`docs/PRD.md`](docs/PRD.md) — Product requirements, implemented scope, and known limitations.
- [`docs/Architecture.md`](docs/Architecture.md) — MVVM architecture, split toolbar diagram, and key engineering decisions.
- [`docs/Security-Plan.md`](docs/Security-Plan.md) — Room schema, DataStore preferences, and security hardening.
- [`PRIVACY.md`](PRIVACY.md) — Local-only privacy policy.
- [`SECURITY.md`](SECURITY.md) — Vulnerability reporting and release signing hygiene.
- [`CONTRIBUTING.md`](CONTRIBUTING.md) — Contribution workflow and PR checklist.
- [`CHANGELOG.md`](CHANGELOG.md) — Final `1.0.0` release notes.
- [`LICENSE`](LICENSE) — MIT License.
