# Architecture & Technical Design

This guide gives contributors and technical users a clear map of how **HTML Studio** is structured under the hood.

## High-Level Architecture (MVVM + Repository)
- **`HtmlStudioApplication` & `AppContainer`** — Lightweight manual dependency injection initializing local storage (`HtmlStudioDatabase`), user preferences (`StudioPreferences`), and `ProjectRepository` without runtime reflection overhead.
- **`ui/navigation/`** — `AppNavigation` handles type-safe routes (`Dashboard`, `Templates`, `Settings`, `Ide`) and adapts automatically between a bottom `NavigationBar` (phones) and a side `NavigationRail` (tablets and foldables).
- **`ui/viewmodel/`** — `StudioViewModel` drives the project hub, search, templates, import/export, settings, and storage stats; `IdeViewModel` manages multi-tab editing, lossless CM6 flush handshakes, live preview overrides, console/REPL, project checks, and asset conflict prompts.
- **`ui/screens/`** — `DashboardScreen`, `TemplatesScreen` (custom `Canvas` wireframe thumbnails), `SettingsScreen` (grouped hairline-divided preferences), `IdeScreen` (`PureLightIdeTheme`, split toolbars, flush file tabs, sticky `Ctrl`/`Alt` shortcut dispatcher), `FileExplorerSheet`, `AssetManagerPanel`, `DiagnosticsPanel`, and `ConsolePanel`.
- **`ui/editor/`** — `CodeMirrorView` (offline CM6 WebView + Compose Lite fallback), `PreviewWebView`, `EditorToolbar` (`EditorTopActionBar` & `EditorBottomCodingBar`), `ColorPickerDialog`, `EmmetGuideDialog`, and `ColorFormats`.
- **`ui/theme/`** — Centralized `Color.kt`, bundled `Plus Jakarta Sans` & `JetBrains Mono` typography (`Type.kt`), `PureLightIdeTheme` (`Theme.kt`), and shared adaptive surfaces (`GlassComponents.kt`).
- **`data/repo/`** — `ProjectRepository`, `CodeFormatter`, `ProjectValidator`, and `EmmetExpander`.
- **`data/security/`** — `PathSecurity`, `EditorWebViewClient`, and `PreviewWebViewClient`.
- **`data/db/` & `data/prefs/`** — Local Room tables (`projects`, `recent_files`, `recovery_drafts`) and Preferences DataStore (`StudioSettings`).
- **`editor-web/`** — esbuild source bundling CodeMirror 6 into `app/src/main/assets/editor/cm6.bundle.js`.

## Split Editor Layout (Phones & Tablets)
```text
┌────────────────────────────────────────────────────────────────┐
│  IDE Header  (←  Files ▾  Project Title        ▶  💾  ⋮)      │
├────────────────────────────────────────────────────────────────┤
│  File Tab Rail  (index.html  style.css  app.js  + Files)       │
├────────────────────────────────────────────────────────────────┤
│  Pane Switcher (compact only)  Code | Preview | Console | Checks│
├────────────────────────────────────────────────────────────────┤
│  EditorTopActionBar  (Undo Redo Find Format Em 🎨 <!--)        │
├────────────────────────────────────────────────────────────────┤
│              CodeMirrorView (CM6 / Lite Fallback)              │
│       (autocorrect="off" autocapitalize="off" spellcheck=false)│
├────────────────────────────────────────────────────────────────┤
│  Find & Replace Bar  (collapsible)                             │
├────────────────────────────────────────────────────────────────┤
│  Status Line  (CM6  CTRL+ • HTML • Ln 1, Col 1          Saved) │
├────────────────────────────────────────────────────────────────┤
│  EditorBottomCodingBar  [Ctrl][Alt] │ ← → TAB < > "" div ...   │
└────────────────────────────────────────────────────────────────┘
```

## Key Engineering Decisions
1. **Offline-First Bundling** — CodeMirror 6 (`cm6.bundle.js`, ~622 KB) plus bundled UI and monospace fonts ship directly inside the APK so coding never requires network access.
2. **Virtual HTTPS Preview Origin** — Project files and unsaved edits are intercepted and served over `https://preview.htmlstudio.local/` with accurate MIME types (including `.html`, `.css`, `.js`, `.json`, `.svg`, `.woff2`, `.png`, `.wav`, `.ogg`, `.webm`) so relative links and ES modules work without `file://` exposure.
3. **Raw Mobile Keyboard Input & Sticky Modifiers** — `EditorView.contentAttributes` and host HTML attributes permanently disable autocorrect, auto-capitalization, spellcheck, and autocomplete; `beforeinput` / `keydown` handlers forward armed `Ctrl`/`Alt` combos over `EditorJsBridge.onShortcutKey`, while Compose inputs set `KeyboardCapitalization.None` and `autoCorrectEnabled = false`.
4. **Lossless Tab Switching** — Switching tabs or saving emits `EditorCommand.FlushContent(requestId)` and awaits the live CM6 buffer before loading the next document. Closing background tabs or re-tapping the active tab avoids unnecessary reloads.
5. **Always-Light IDE Workspace** — `PureLightIdeTheme` keeps code readability crisp regardless of whether the outer app shell uses Light, Dark, or System mode.
6. **Atomic Writes & Collision Safety** — Saves write to a temporary `.tmp` sibling before renaming, and duplicate asset imports prompt the user before overwriting.
7. **Automated Release CI** — `.github/workflows/android-ci.yml` accepts SDK licenses via the runner's preinstalled `cmdline-tools/latest/bin/sdkmanager`, verifies the `editor-web` bundle, runs all 52 unit & Robolectric tests, and builds signed Release APKs & AABs (R8 minified & resource-shrunk) using repository secrets.
