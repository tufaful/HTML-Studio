# HTML Studio

![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--37)-3DDC84?logo=android&logoColor=white)
![Offline](https://img.shields.io/badge/Offline--First-Yes-0EA5E9)
![Tests](https://img.shields.io/badge/Tests-52%20Passing-10B981)
![License](https://img.shields.io/badge/License-MIT-blue)

**Write, preview, debug, and export real web projects right on your Android phone or tablet — completely offline.**

**HTML Studio** is a fast, distraction-free mobile web IDE built for learners, students, and web developers who want a desktop-style coding workflow on Android without ads, accounts, or constant internet requirements.

---

## Quick Start

1. **Install** the latest signed APK from the repository's **Releases** page (Android 7.0 or newer).
2. **Create your first project** from the Workspace Hub using **+ New**, **Scratch**, **Templates**, or by importing an existing **HTML** file or **ZIP** archive.
3. **Write code** in the distraction-free editor with syntax highlighting, autocomplete, Emmet shortcuts, and Gboard-friendly raw input.
4. **Tap Play (▶)** to open your live preview, switch viewports (`Mobile`, `Tablet`, `Desktop`, or `Custom`), inspect output in **Console**, or run **Checks** for quick syntax and asset issues.
5. **Save or Export** your project as a clean ZIP archive preserving your full folder structure.

Need a step-by-step walkthrough? Read the **[User Guide](docs/USER_GUIDE.md)**.

---

## Why You'll Enjoy Using HTML Studio

- **Built for Offline Coding** — The CodeMirror 6 editor, monospace typography, syntax highlighting, linting, and 10 of the 12 starter templates work anywhere without an internet connection.
- **No Fighting Your Keyboard** — Autocorrect, auto-capitalization, spellcheck, and word suggestions stay turned off in the editor, Find & Replace, Console REPL, Color Picker, and File Explorer so your code stays exactly as you type it.
- **Split Toolbar Made for Thumbs** — Editing actions (**Undo**, **Redo**, **Find**, **Format**, **Emmet**, **Color Picker**, **Comment**) sit cleanly at the top, while **Ctrl**, **Alt**, arrow keys (`←` / `→`), `TAB`, and language-aware symbols stay right above your keyboard beneath the status line.
- **Sticky `Ctrl` & `Alt` Shortcuts** — Tap **Ctrl** or **Alt** once on the bottom coding bar, then tap a letter on your phone keyboard to trigger real IDE shortcuts like `Ctrl+S` (Save), `Ctrl+F` (Find), or `Ctrl+/` (Toggle Comment).
- **Multi-File Projects & Safe Assets** — Work with nested folders (`css/`, `js/`, `pages/`, `assets/`), flush VS Code-style file tabs, crash-recovery drafts, duplicate-file prompts (`Replace` / `Keep Both` / `Cancel`), and clean ZIP import/export.
- **Isolated Live Preview & Console** — Test responsive layouts (`Full`, `Mobile`, `Tablet`, `Desktop`, `Custom`), go fullscreen, or use a draggable side-by-side split pane on tablets and foldables. Capture `console.log`/`warn`/`error` messages and run live JavaScript in the built-in REPL.
- **Privacy First, Zero Broad Storage Permissions** — Your projects never leave your device. Images and documents are imported strictly when you choose them through Android's built-in Photo Picker and file picker.

---

## Keyboard & Sticky Modifier Shortcuts

Works with both **sticky on-screen `Ctrl` / `Alt` buttons** and connected **Bluetooth / USB hardware keyboards**:

| Shortcut | Action |
| --- | --- |
| `Ctrl + S` | Save active file |
| `Ctrl + Shift + S` | Save all open files |
| `Ctrl + Enter` | Run / refresh Live Preview |
| `Ctrl + F` | Open Find & Replace |
| `Ctrl + G` | Go to a specific line number |
| `Ctrl + E` | Expand Emmet abbreviation |
| `Ctrl + Z` / `Ctrl + Y` | Undo / Redo |
| `Ctrl + A` | Select all code |
| `Ctrl + /` | Toggle line comment |
| `Alt + D` | Add a second cursor below |

---

## Starter Templates (12 Included)

- **100% Offline (10):** Blank HTML, HTML + CSS + JS, Portfolio Website, Multi-Page Website, Notes App (modular JavaScript), Docs Portal (nested folders), Landing Page, Responsive Website, Login Page, and Dashboard UI.
- **External CDN Starters (2):** Bootstrap Starter and Tailwind Starter. Core editing always works offline; enable **Allow External CDNs** in Settings with an internet connection to preview remote CDN styles and scripts.

---

## App Information

| Detail | Value |
| --- | --- |
| **App Name** | HTML Studio |
| **Package / Application ID** | `com.tufaful.htmlstudio` |
| **Version** | `1.0` (`versionCode = 1`) |
| **Minimum Android** | Android 7.0 (API 24) |
| **Target Android** | API 37 |
| **License** | MIT |

---

## Documentation

| Document | Audience | Purpose |
| --- | --- | --- |
| **[User Guide](docs/USER_GUIDE.md)** | Users | Step-by-step instructions for projects, editing, preview, assets, and settings |
| **[Changelog](CHANGELOG.md)** | Users | Release notes and what's included in version `1.0.0` |
| **[Privacy Policy](PRIVACY.md)** | Users | Plain-language overview of local storage, network use, and backups |
| **[Security Policy](SECURITY.md)** | Users & Researchers | How HTML Studio protects your device and how to report vulnerabilities |
| **[Product Overview](docs/PRD.md)** | Product & Contributors | Complete feature scope and known limitations |
| **[Architecture](docs/Architecture.md)** | Developers | Codebase structure, editor layout, and technical design decisions |
| **[Database & Security Plan](docs/Security-Plan.md)** | Developers | Local storage schema, WebView isolation, and release hardening |
| **[Contributing](CONTRIBUTING.md)** | Contributors | Building, testing, and submitting pull requests |

---

## Building from Source (For Developers)

Requires **JDK 21**, **Android SDK (API 37)**, and **Node.js 20+** (only needed if modifying `editor-web/`).

```bash
# Optional: rebuild the bundled CodeMirror 6 editor
npm --prefix editor-web ci
npm --prefix editor-web run build

# Run unit and Robolectric tests (52 tests)
./gradlew :app:testDebugUnitTest

# Build a signed release APK & AAB (requires your upload keystore)
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease :app:bundleRelease
```

> Release builds are also automated via GitHub Actions (`.github/workflows/android-ci.yml`), which runs the full test suite and signs Release APKs & AABs using repository secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`). Pushing a `v*` tag automatically attaches both files to a GitHub Release.
