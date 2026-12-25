# Architecture & Technical Design

## Layering (MVVM + Clean Repository)
- `HtmlStudioApplication` & `AppContainer` — Manual dependency injection initializing Room (`HtmlStudioDatabase`), Preferences DataStore (`StudioPreferences`), and `ProjectRepository` without annotation-processor overhead.
- `ui/navigation/` — `AppNavigation` managing Navigation Compose routes (`Dashboard`, `Templates`, `Settings`, `Ide`) and adaptive navigation (`NavigationBar` on compact screens, `NavigationRail` on medium/expanded screens).
- `ui/viewmodel/` — `StudioViewModel` (project list, search, templates, import/export, preferences, storage stats) and `IdeViewModel` (multi-tab state, lossless CM6 flush handshake, live preview overrides, console/REPL, diagnostics, asset conflict resolution).
- `ui/screens/` —
  - `DashboardScreen` (Workspace Hub, utility strip, recent files, grouped project list)
  - `TemplatesScreen` (category filters, custom `Canvas` `TemplateThumbnail` wireframe previews, creation dialog)
  - `SettingsScreen` (grouped preference sections with hairline dividers)
  - `IdeScreen` (`PureLightIdeTheme`, `Files ▾` switcher, flat VS Code-style tab rail, underline pane tabs, split toolbars, monospace status line, sticky `Ctrl`/`Alt` shortcut dispatcher)
  - `FileExplorerSheet`, `AssetManagerPanel`, `DiagnosticsPanel`, and `ConsolePanel`
- `ui/editor/` — `CodeMirrorView` (CM6 WebView + Compose Lite fallback), `PreviewWebView`, `EditorToolbar` (`EditorTopActionBar` & `EditorBottomCodingBar`), `ColorPickerDialog`, `EmmetGuideDialog`, `ColorFormats`.
- `ui/theme/` — `Color.kt`, `Type.kt` (bundled Plus Jakarta Sans & JetBrains Mono), `Theme.kt` (`StudioShapes`, `PureLightIdeTheme`), `GlassComponents.kt` (`LiquidGlassBackdrop`, `LiquidGlassCard`, `FileTypeChip`, `GlassBadge`, `GlassActionPill`).
- `data/repo/` — `ProjectRepository`, `CodeFormatter`, `ProjectValidator`, `EmmetExpander`.
- `data/security/` — `PathSecurity`, `EditorWebViewClient`, `PreviewWebViewClient`.
- `data/db/` — Room (`projects`, `recent_files`, `recovery_drafts`).
- `data/prefs/` — Preferences DataStore (`StudioSettings`).
- `editor-web/` — esbuild project bundling CodeMirror 6 packages into `app/src/main/assets/editor/cm6.bundle.js`.

## Editor Layout (Phones & Tablets)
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
│  Status Line  (CM6  CTRL+ • HTML • Ln 1, Col 1          Clean) │
├────────────────────────────────────────────────────────────────┤
│  EditorBottomCodingBar  [Ctrl][Alt] │ ← → TAB < > "" div ...   │
└────────────────────────────────────────────────────────────────┘
```

## Key Architectural Decisions
1. **Manual DI (`AppContainer`)** — Keeps build times fast and startup predictable with zero Hilt/Dagger runtime reflection.
2. **Virtual Origin Serving (`shouldInterceptRequest`)** — Serves project files and unsaved editor overrides over `https://preview.htmlstudio.local/` (with MIME mapping including `.html`, `.css`, `.js`, `.json`, `.svg`, `.woff2`, `.png`, `.wav`, `.ogg`, `.webm`) so relative links and ES modules resolve without `file://` exposure.
3. **Offline First** — CodeMirror 6 (`cm6.bundle.js` ~622 KB + `index.html` + `jetbrains_mono.ttf`, ~680 KB total in `assets/editor/`) and UI fonts (`res/font/`) ship inside the APK.
4. **Raw Gboard Input & Sticky Modifiers** — `EditorView.contentAttributes` and host container attributes disable autocorrect, auto-capitalization, spellcheck, and autocomplete permanently; `beforeinput` and `keydown` handlers intercept single characters while `Ctrl` or `Alt` is armed and forward them via `EditorJsBridge.onShortcutKey`, while Compose inputs enforce `KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false)`.
5. **Lossless Tab Switching** — Switching or saving tabs emits `EditorCommand.FlushContent(requestId)` and awaits the live CM6 document buffer before loading the next tab; closing background tabs or tapping the already-active tab avoids redundant editor reloads.
6. **Always-Light IDE Workspace** — `PureLightIdeTheme` isolates the code editor, file explorer, asset manager, and IDE dialogs in a crisp light palette regardless of the app-wide Dark/System shell theme.
7. **Atomic Writes & Safe Imports** — Text/asset saves write to a `.tmp` sibling before renaming, and asset imports check for collisions before prompting (`Replace` or `Keep Both`).
