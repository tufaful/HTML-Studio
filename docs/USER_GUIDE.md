# HTML Studio — User Guide

Welcome to **HTML Studio**! This guide walks you through everything you need to create, edit, preview, debug, and export web projects on your Android phone or tablet.

---

## 1. Navigating the Workspace Hub

When you open HTML Studio, you land on the **Workspace Hub** (Dashboard):

- **+ New** — Create a blank single HTML file or a multi-file project.
- **Quick Actions Strip:**
  - **Scratch** — Jump straight into a fresh playground page.
  - **HTML** — Import an existing `.html` file from your device.
  - **ZIP** — Import a zipped website project while keeping its folder structure intact.
  - **Templates** — Browse 12 ready-to-use starter templates with wireframe previews.
- **Recent Files** — Tap any recently opened file to return directly to it.
- **Search & Project Actions** — Filter your projects in real time. Tap a project's menu button to **Rename**, **Save As Copy**, **Export ZIP**, **Share ZIP**, or **Delete**.

On tablets and foldables, the bottom navigation bar automatically adapts into a side **Navigation Rail** for easier thumb reach.

---

## 2. Writing Code with the Split Toolbar

The code editor uses a high-contrast light theme designed for comfortable reading indoors and outdoors, even if your app shell uses Dark Mode.

- **Top Action Bar (above the code):**
  - **Undo / Redo** — Step backward or forward through edits.
  - **Find** — Open Find & Replace (supports case sensitivity, regex, replace, and replace all).
  - **Format** — Clean up indentation across your HTML, CSS, JS, or JSON file.
  - **Em (Emmet)** — Expand shorthand like `ul>li*3` or `div.card>h2+p` into full markup.
  - **Color Picker** — Pick and insert HEX, RGB, or HSL colors inline.
  - **Comment Toggle** — Comment or uncomment the current line or selection.
- **Status Line (above the bottom bar):** Shows the active editor engine (`CM6` or `Lite`), any armed modifier (`CTRL+` / `ALT+`), current language, cursor line & column, and save state (`Saved` / unsaved dot).
- **Bottom Coding Bar (above your keyboard):**
  - Pinned **Ctrl** and **Alt** sticky toggle keys.
  - Scrollable **← / →** cursor arrows, **TAB**, and quick symbols/snippets tailored to the current file type.

### Typing Comfort on Gboard & Soft Keyboards
Autocorrect, auto-capitalization, spellcheck, and word predictions are always turned off in code fields (including the Console REPL, Find & Replace, Color Picker, and File Explorer) so tags like `<div>` or camelCase names like `querySelector` never get rewritten.

### Using Sticky `Ctrl` & `Alt` Shortcuts
1. Tap **Ctrl** or **Alt** once on the bottom bar (the status line displays `CTRL+` or `ALT+`).
2. Tap a shortcut letter on your keyboard (for example, `S` to save, `F` to find, `E` to expand Emmet, or `/` to toggle a comment).
3. The modifier automatically disarms after the shortcut runs. Tap it again anytime to cancel.

---

## 3. Managing Multiple Files & Assets

- Tap **Files ▾** in the top header or **+ Files** on the tab bar to open the **File Explorer**.
- Create nested folders (such as `css/`, `js/`, `pages/`, or `assets/`) and rename, move, or delete files safely.
- **Switching Tabs Safely** — HTML Studio automatically captures pending edits from the active editor before switching to another tab, so you never lose a keystroke.
- **Importing Images, Fonts, Audio & Video:**
  - Images use Android's **Photo Picker** (no broad gallery permission required).
  - Fonts (`.woff2`), scripts, audio/video (`.wav`, `.ogg`, `.webm`), and other assets use Android's file picker.
  - If a file with the same name already exists, you choose **Replace**, **Keep Both**, or **Cancel**.

---

## 4. Live Preview, Console & Checks

Switch between **Code**, **Preview**, **Console**, and **Checks** using the underline tabs — or drag the split-pane divider on wide screens to code and preview side by side.

- **Preview**
  - Choose from **Full**, **Mobile**, **Tablet**, **Desktop**, or **Custom** screen dimensions.
  - Tap **Fullscreen** to inspect your layout without chrome.
  - Relative links (`./css/style.css`, `./about.html`, ES modules) work accurately inside an isolated local preview environment (`https://preview.htmlstudio.local/`).
- **Console**
  - Captures `console.log`, `console.info`, `console.warn`, `console.error`, uncaught errors, and promise rejections.
  - Type JavaScript directly into the **REPL** bar to inspect or test behavior live; use history arrows to recall previous commands.
- **Checks**
  - Runs fast offline checks across your project for syntax issues, basic accessibility warnings, and broken relative asset paths.
  - Tap any issue to jump straight to that file and line number.

---

## 5. Templates & External CDNs

Browse **Templates** to start from 12 curated blueprints across categories:

- **Offline Templates (10):** Ready immediately with no internet required — including multi-page showcases (`Multi-Page Website`, `Notes App`, `Docs Portal`).
- **CDN Starters (2):** **Bootstrap Starter** and **Tailwind Starter** are clearly tagged. To render their remote styles and scripts in Live Preview, open **Settings → Preview → Allow External CDNs** while connected to the internet.

---

## 6. Exporting, Backups & Recovery

- **Export / Share ZIP** — From the Dashboard project menu or IDE menu, export a standard ZIP archive that preserves your folder hierarchy for sharing, GitHub uploads, or desktop editing.
- **Crash-Recovery Drafts** — If the app closes unexpectedly before you save, HTML Studio keeps recovery drafts so you can restore your work next time you open the project.
- **Settings Overview:**
  - **Appearance:** Choose System, Light, or Dark shell theme, pick from 6 accent colors, and adjust surface opacity.
  - **Editor:** Font size (`10–26sp`), indent size (`2`, `4`, `8`), tabs vs. spaces, word wrap, line numbers, auto-save, and format on save.
  - **Preview:** Auto-refresh toggle, refresh delay (`200–2000ms`), and **Allow External CDNs**.
  - **Storage & Shortcuts:** Check local workspace storage usage and review shortcuts.

---

## 7. Troubleshooting Tips

- **Remote Bootstrap/Tailwind styles aren't loading:** Check that your device is online and **Settings → Preview → Allow External CDNs** is turned on.
- **WebView editor unavailable on an older/customized device:** HTML Studio automatically falls back to its built-in **Lite** editor so you can keep editing safely without losing files.
- **Importing a large ZIP fails:** For device safety, ZIP imports enforce limits (`1000` files max, `20 MB` per file, `80 MB` total extracted size). Split oversized media archives into smaller batches if needed.
