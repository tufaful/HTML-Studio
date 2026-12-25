import { EditorState, Compartment, EditorSelection } from "@codemirror/state";
import {
  EditorView,
  keymap,
  lineNumbers,
  highlightActiveLine,
  highlightActiveLineGutter,
  drawSelection,
  dropCursor,
  highlightSpecialChars,
  crosshairCursor,
  rectangularSelection,
  ViewPlugin,
} from "@codemirror/view";
import {
  defaultKeymap,
  history,
  historyKeymap,
  indentWithTab,
  undo,
  redo,
  selectAll,
  toggleComment,
} from "@codemirror/commands";
import {
  indentOnInput,
  syntaxHighlighting,
  HighlightStyle,
  foldGutter,
  foldKeymap,
  bracketMatching,
  indentUnit,
} from "@codemirror/language";
import {
  autocompletion,
  completionKeymap,
  closeBrackets,
  closeBracketsKeymap,
} from "@codemirror/autocomplete";
import {
  searchKeymap,
  highlightSelectionMatches,
  openSearchPanel,
  closeSearchPanel,
  findNext,
  findPrevious,
  replaceNext,
  replaceAll,
  SearchQuery,
  setSearchQuery,
} from "@codemirror/search";
import { lintGutter, setDiagnostics } from "@codemirror/lint";
import { html } from "@codemirror/lang-html";
import { css } from "@codemirror/lang-css";
import { javascript } from "@codemirror/lang-javascript";
import { json } from "@codemirror/lang-json";
import { markdown } from "@codemirror/lang-markdown";
import { tags as t } from "@lezer/highlight";

// --- Liquid Glass Syntax Highlight Themes ---
function createLiquidDarkTheme(fontSize, accentHex) {
  return EditorView.theme(
    {
      "&": {
        color: "#E6ECF5",
        backgroundColor: "transparent",
        fontSize: `${fontSize}px`,
        height: "100%",
      },
      ".cm-content": {
        caretColor: accentHex || "#38BDF8",
        fontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, monospace",
        padding: "8px 0 120px 0",
      },
      ".cm-cursor, .cm-dropCursor": {
        borderLeftColor: accentHex || "#38BDF8",
        borderLeftWidth: "2px",
      },
      "&.cm-focused .cm-selectionBackground, .cm-selectionBackground, .cm-content ::selection": {
        backgroundColor: "rgba(56, 189, 248, 0.24)",
      },
      ".cm-activeLine": {
        backgroundColor: "rgba(148, 163, 184, 0.08)",
      },
      ".cm-activeLineGutter": {
        backgroundColor: "rgba(148, 163, 184, 0.10)",
        color: "#E2E8F0",
      },
      ".cm-gutters": {
        backgroundColor: "rgba(9, 13, 22, 0.42)",
        color: "#64748B",
        borderRight: "1px solid rgba(255, 255, 255, 0.08)",
        fontFamily: "'JetBrains Mono', ui-monospace, monospace",
        fontSize: `${Math.max(10, fontSize - 1)}px`,
        userSelect: "none",
      },
      ".cm-lineNumbers .cm-gutterElement": {
        padding: "0 8px 0 10px",
        minWidth: "34px",
      },
      ".cm-foldGutter .cm-gutterElement": {
        padding: "0 4px",
        color: "#64748B",
      },
      ".cm-matchingBracket, .cm-nonmatchingBracket": {
        backgroundColor: "rgba(56, 189, 248, 0.22)",
        outline: "1px solid rgba(56, 189, 248, 0.55)",
        borderRadius: "2px",
      },
      ".cm-tooltip": {
        border: "1px solid rgba(255, 255, 255, 0.14)",
        backgroundColor: "rgba(18, 25, 42, 0.96)",
        backdropFilter: "blur(16px)",
        borderRadius: "10px",
        color: "#E6ECF5",
        boxShadow: "0 12px 32px rgba(0,0,0,0.45)",
      },
      ".cm-tooltip-autocomplete > ul > li[aria-selected]": {
        backgroundColor: accentHex || "#0A84FF",
        color: "#FFFFFF",
        borderRadius: "6px",
      },
      ".cm-panels": {
        backgroundColor: "rgba(15, 23, 42, 0.95)",
        color: "#E2E8F0",
        borderTop: "1px solid rgba(255, 255, 255, 0.10)",
      },
      ".cm-searchMatch": {
        backgroundColor: "rgba(250, 204, 21, 0.22)",
        outline: "1px solid rgba(250, 204, 21, 0.5)",
      },
      ".cm-searchMatch.cm-searchMatch-selected": {
        backgroundColor: "rgba(56, 189, 248, 0.35)",
      },
      ".cm-scroller": {
        overflow: "auto",
        lineHeight: "1.6",
        WebkitOverflowScrolling: "touch",
      },
    },
    { dark: true }
  );
}

function createLiquidLightTheme(fontSize, accentHex) {
  return EditorView.theme(
    {
      "&": {
        color: "#0F172A",
        backgroundColor: "#FFFFFF",
        fontSize: `${fontSize}px`,
        height: "100%",
      },
      ".cm-content": {
        caretColor: accentHex || "#0A84FF",
        color: "#0F172A",
        backgroundColor: "#FFFFFF",
        fontFamily: "'JetBrains Mono', ui-monospace, SFMono-Regular, Menlo, monospace",
        padding: "8px 0 120px 0",
      },
      ".cm-cursor, .cm-dropCursor": {
        borderLeftColor: accentHex || "#0A84FF",
        borderLeftWidth: "2px",
      },
      "&.cm-focused .cm-selectionBackground, .cm-selectionBackground, .cm-content ::selection": {
        backgroundColor: "rgba(10, 132, 255, 0.18)",
      },
      ".cm-activeLine": {
        backgroundColor: "rgba(15, 23, 42, 0.045)",
      },
      ".cm-activeLineGutter": {
        backgroundColor: "rgba(15, 23, 42, 0.06)",
        color: "#0F172A",
      },
      ".cm-gutters": {
        backgroundColor: "rgba(241, 245, 249, 0.55)",
        color: "#94A3B8",
        borderRight: "1px solid rgba(15, 23, 42, 0.08)",
        fontFamily: "'JetBrains Mono', ui-monospace, monospace",
        fontSize: `${Math.max(10, fontSize - 1)}px`,
        userSelect: "none",
      },
      ".cm-lineNumbers .cm-gutterElement": {
        padding: "0 8px 0 10px",
        minWidth: "34px",
      },
      ".cm-foldGutter .cm-gutterElement": {
        padding: "0 4px",
        color: "#94A3B8",
      },
      ".cm-matchingBracket, .cm-nonmatchingBracket": {
        backgroundColor: "rgba(10, 132, 255, 0.15)",
        outline: "1px solid rgba(10, 132, 255, 0.45)",
        borderRadius: "2px",
      },
      ".cm-tooltip": {
        border: "1px solid rgba(15, 23, 42, 0.12)",
        backgroundColor: "rgba(255, 255, 255, 0.96)",
        borderRadius: "10px",
        color: "#0F172A",
        boxShadow: "0 10px 28px rgba(15, 23, 42, 0.12)",
      },
      ".cm-tooltip-autocomplete > ul > li[aria-selected]": {
        backgroundColor: accentHex || "#0A84FF",
        color: "#FFFFFF",
        borderRadius: "6px",
      },
      ".cm-panels": {
        backgroundColor: "rgba(248, 250, 252, 0.96)",
        color: "#0F172A",
        borderTop: "1px solid rgba(15, 23, 42, 0.10)",
      },
      ".cm-searchMatch": {
        backgroundColor: "rgba(245, 158, 11, 0.25)",
        outline: "1px solid rgba(245, 158, 11, 0.55)",
      },
      ".cm-scroller": {
        overflow: "auto",
        lineHeight: "1.6",
        backgroundColor: "#FFFFFF",
        WebkitOverflowScrolling: "touch",
      },
    },
    { dark: false }
  );
}

const darkHighlight = HighlightStyle.define([
  { tag: t.keyword, color: "#C084FC", fontWeight: "500" },
  { tag: [t.name, t.deleted, t.character, t.macroName], color: "#E2E8F0" },
  { tag: [t.tagName], color: "#38BDF8" },
  { tag: [t.attributeName], color: "#FBBF24" },
  { tag: [t.propertyName], color: "#67E8F9" },
  { tag: [t.function(t.variableName), t.labelName], color: "#60A5FA" },
  { tag: [t.color, t.constant(t.name), t.standard(t.name)], color: "#F472B6" },
  { tag: [t.definition(t.name), t.separator], color: "#CBD5E1" },
  { tag: [t.typeName, t.className, t.number, t.changed, t.annotation, t.modifier, t.self, t.namespace], color: "#FB923C" },
  { tag: [t.operator, t.operatorKeyword, t.url, t.escape, t.regexp, t.link, t.special(t.string)], color: "#2DD4BF" },
  { tag: [t.meta, t.comment], color: "#64748B", fontStyle: "italic" },
  { tag: t.strong, fontWeight: "bold" },
  { tag: t.emphasis, fontStyle: "italic" },
  { tag: t.link, color: "#38BDF8", textDecoration: "underline" },
  { tag: t.heading, fontWeight: "bold", color: "#60A5FA" },
  { tag: [t.atom, t.bool, t.special(t.variableName)], color: "#F472B6" },
  { tag: [t.processingInstruction, t.string, t.inserted], color: "#4ADE80" },
  { tag: t.invalid, color: "#F87171", textDecoration: "underline wavy #F87171" },
]);

const lightHighlight = HighlightStyle.define([
  { tag: t.keyword, color: "#7C3AED", fontWeight: "500" },
  { tag: [t.name, t.deleted, t.character, t.macroName], color: "#0F172A" },
  { tag: [t.tagName], color: "#0284C7" },
  { tag: [t.attributeName], color: "#B45309" },
  { tag: [t.propertyName], color: "#0E7490" },
  { tag: [t.function(t.variableName), t.labelName], color: "#2563EB" },
  { tag: [t.color, t.constant(t.name), t.standard(t.name)], color: "#BE185D" },
  { tag: [t.definition(t.name), t.separator], color: "#334155" },
  { tag: [t.typeName, t.className, t.number, t.changed, t.annotation, t.modifier, t.self, t.namespace], color: "#C2410C" },
  { tag: [t.operator, t.operatorKeyword, t.url, t.escape, t.regexp, t.link, t.special(t.string)], color: "#0F766E" },
  { tag: [t.meta, t.comment], color: "#64748B", fontStyle: "italic" },
  { tag: t.strong, fontWeight: "bold" },
  { tag: t.emphasis, fontStyle: "italic" },
  { tag: t.link, color: "#0284C7", textDecoration: "underline" },
  { tag: t.heading, fontWeight: "bold", color: "#1D4ED8" },
  { tag: [t.atom, t.bool, t.special(t.variableName)], color: "#DB2777" },
  { tag: [t.processingInstruction, t.string, t.inserted], color: "#15803D" },
  { tag: t.invalid, color: "#DC2626", textDecoration: "underline wavy #DC2626" },
]);

function resolveLanguage(lang) {
  switch ((lang || "html").toLowerCase()) {
    case "css":
      return css();
    case "js":
    case "javascript":
    case "mjs":
    case "ts":
    case "jsx":
      return javascript({ jsx: true });
    case "json":
      return json();
    case "md":
    case "markdown":
      return markdown();
    case "html":
    case "htm":
    case "svg":
    case "xml":
    default:
      return html({ autoCloseTags: true, matchClosingTags: true });
  }
}

// --- Editor State & Compartments ---
const languageConf = new Compartment();
const themeConf = new Compartment();
const highlightConf = new Compartment();
const tabSizeConf = new Compartment();
const wrapConf = new Compartment();
const lineNumbersConf = new Compartment();

let currentDark = false;
let currentFontSize = 14;
let currentAccent = "#0A84FF";
let currentTabSize = 2;
let currentUseTabs = false;
let currentWordWrap = true;
let currentShowLineNumbers = true;
let suppressNotify = false;
let changeTimer = null;
let armedCtrl = false;
let armedAlt = false;
let view = null;

function notifyAndroid(method, payload) {
  try {
    if (window.HtmlStudioEditorBridge && typeof window.HtmlStudioEditorBridge[method] === "function") {
      window.HtmlStudioEditorBridge[method](payload);
    }
  } catch (_) {
    // Ignore when tested outside WebView
  }
}

function flushPendingChange() {
  if (changeTimer) {
    clearTimeout(changeTimer);
    changeTimer = null;
    if (view && !suppressNotify) {
      notifyAndroid("onContentChanged", view.state.doc.toString());
    }
  }
}

function buildUpdateListener() {
  return EditorView.updateListener.of((update) => {
    if (update.docChanged && !suppressNotify) {
      if (changeTimer) clearTimeout(changeTimer);
      changeTimer = setTimeout(() => {
        changeTimer = null;
        if (view && !suppressNotify) {
          notifyAndroid("onContentChanged", view.state.doc.toString());
        }
      }, 120);
    }
    if (update.selectionSet || update.docChanged) {
      const sel = update.state.selection.main;
      const line = update.state.doc.lineAt(sel.head);
      const col = sel.head - line.from + 1;
      const count = update.state.selection.ranges.length;
      notifyAndroid(
        "onCursorChanged",
        JSON.stringify({ line: line.number, col, selections: count, length: update.state.doc.length })
      );
    }
  });
}

// Lightweight status plugin for immediate ready handshake
const readyPlugin = ViewPlugin.fromClass(
  class {
    constructor() {
      setTimeout(() => notifyAndroid("onEditorReady", "ok"), 0);
    }
  }
);

function dispatchStickyShortcut(key, shift) {
  const ctrl = armedCtrl;
  const alt = armedAlt;
  armedCtrl = false;
  armedAlt = false;
  notifyAndroid("onShortcutKey", JSON.stringify({ key, ctrl, alt, shift: !!shift }));
}

const rawInputAttributes = EditorView.contentAttributes.of({
  autocorrect: "off",
  autocapitalize: "off",
  spellcheck: "false",
  autocomplete: "off",
  "data-gramm": "false",
});

const stickyModifierHandlers = EditorView.domEventHandlers({
  beforeinput(event) {
    if (!armedCtrl && !armedAlt) return false;
    if (event.inputType === "insertText" && typeof event.data === "string" && event.data.length === 1) {
      event.preventDefault();
      const ch = event.data;
      dispatchStickyShortcut(ch, ch >= "A" && ch <= "Z");
      return true;
    }
    if (event.inputType === "insertParagraph" || event.inputType === "insertLineBreak") {
      event.preventDefault();
      dispatchStickyShortcut("Enter", false);
      return true;
    }
    return false;
  },
  keydown(event) {
    if (!armedCtrl && !armedAlt) return false;
    if (event.key === "Shift" || event.key === "Control" || event.key === "Alt" || event.key === "Meta") {
      return false;
    }
    if (event.key === "Enter") {
      event.preventDefault();
      dispatchStickyShortcut("Enter", event.shiftKey);
      return true;
    }
    if (typeof event.key === "string" && event.key.length === 1) {
      event.preventDefault();
      dispatchStickyShortcut(event.key, event.shiftKey || (event.key >= "A" && event.key <= "Z"));
      return true;
    }
    return false;
  },
});

function initEditor() {
  const parent = document.getElementById("editor-root");
  if (!parent) return;

  try {
    const state = EditorState.create({
      doc: "",
      extensions: [
        lineNumbersConf.of(lineNumbers()),
        highlightActiveLineGutter(),
        highlightSpecialChars(),
        history(),
        foldGutter(),
        drawSelection(),
        dropCursor(),
        EditorState.allowMultipleSelections.of(true),
        indentOnInput(),
        bracketMatching(),
        closeBrackets(),
        autocompletion(),
        rectangularSelection(),
        crosshairCursor(),
        highlightActiveLine(),
        highlightSelectionMatches(),
        lintGutter(),
        wrapConf.of(currentWordWrap ? EditorView.lineWrapping : []),
        tabSizeConf.of([
          EditorState.tabSize.of(currentTabSize),
          indentUnit.of(currentUseTabs ? "\t" : " ".repeat(currentTabSize)),
        ]),
        languageConf.of(resolveLanguage("html")),
        themeConf.of(createLiquidLightTheme(currentFontSize, currentAccent)),
        highlightConf.of(syntaxHighlighting(lightHighlight)),
        keymap.of([
          ...closeBracketsKeymap,
          ...defaultKeymap,
          ...searchKeymap,
          ...historyKeymap,
          ...foldKeymap,
          ...completionKeymap,
          indentWithTab,
        ]),
        rawInputAttributes,
        stickyModifierHandlers,
        buildUpdateListener(),
        readyPlugin,
      ],
    });

    view = new EditorView({ state, parent });
  } catch (err) {
    notifyAndroid("onEditorError", String((err && err.message) || err || "CodeMirror init failed"));
  }
}

// --- Public API invoked by native Kotlin WebView ---
window.HtmlStudioCM = {
  setDocument(content, language, initialLine) {
    if (!view) return;
    if (changeTimer) {
      clearTimeout(changeTimer);
      changeTimer = null;
    }
    suppressNotify = true;
    try {
      const text = content || "";
      const effects = [languageConf.reconfigure(resolveLanguage(language || "html"))];
      view.dispatch({
        changes: { from: 0, to: view.state.doc.length, insert: text },
        effects,
        selection: EditorSelection.cursor(0),
        scrollIntoView: true,
      });
      if (typeof initialLine === "number" && initialLine > 1) {
        const target = Math.max(1, Math.min(view.state.doc.lines, initialLine));
        const line = view.state.doc.line(target);
        view.dispatch({
          selection: EditorSelection.cursor(line.from),
          scrollIntoView: true,
        });
      }
    } finally {
      suppressNotify = false;
    }
    notifyAndroid("onContentSynced", "ok");
  },

  setLanguage(language) {
    if (!view) return;
    view.dispatch({
      effects: languageConf.reconfigure(resolveLanguage(language || "html")),
    });
  },

  flushPendingChange() {
    flushPendingChange();
    return view ? view.state.doc.toString() : "";
  },

  getDocument() {
    flushPendingChange();
    return view ? view.state.doc.toString() : "";
  },

  setStickyModifiers(ctrl, alt) {
    armedCtrl = !!ctrl;
    armedAlt = !!alt;
    if (view && (armedCtrl || armedAlt)) {
      view.focus();
    }
  },

  applyConfig(cfgJson) {
    if (!view) return;
    const cfg = typeof cfgJson === "string" ? JSON.parse(cfgJson) : cfgJson;
    if (typeof cfg.dark === "boolean") currentDark = cfg.dark;
    if (typeof cfg.fontSize === "number") currentFontSize = cfg.fontSize;
    if (typeof cfg.accent === "string") currentAccent = cfg.accent;
    if (typeof cfg.tabSize === "number") currentTabSize = Math.max(2, Math.min(8, cfg.tabSize));
    if (typeof cfg.useTabs === "boolean") currentUseTabs = cfg.useTabs;
    if (typeof cfg.wordWrap === "boolean") currentWordWrap = cfg.wordWrap;
    if (typeof cfg.showLineNumbers === "boolean") currentShowLineNumbers = cfg.showLineNumbers;

    view.dispatch({
      effects: [
        themeConf.reconfigure(
          currentDark
            ? createLiquidDarkTheme(currentFontSize, currentAccent)
            : createLiquidLightTheme(currentFontSize, currentAccent)
        ),
        highlightConf.reconfigure(syntaxHighlighting(currentDark ? darkHighlight : lightHighlight)),
        tabSizeConf.reconfigure([
          EditorState.tabSize.of(currentTabSize),
          indentUnit.of(currentUseTabs ? "\t" : " ".repeat(currentTabSize)),
        ]),
        wrapConf.reconfigure(currentWordWrap ? EditorView.lineWrapping : []),
        lineNumbersConf.reconfigure(currentShowLineNumbers ? lineNumbers() : []),
      ],
    });
    document.body.classList.toggle("light-theme", !currentDark);
  },

  insertText(text, cursorOffset) {
    if (!view) return;
    const ranges = view.state.selection.ranges;
    const tx = view.state.changeByRange((range) => {
      const insert = text || "";
      const pos = typeof cursorOffset === "number" ? range.from + cursorOffset : range.from + insert.length;
      return {
        changes: { from: range.from, to: range.to, insert },
        range: EditorSelection.cursor(Math.max(range.from, Math.min(range.from + insert.length, pos))),
      };
    });
    view.dispatch(tx);
    view.focus();
  },

  undo() {
    if (view) {
      undo(view);
      view.focus();
    }
  },

  redo() {
    if (view) {
      redo(view);
      view.focus();
    }
  },

  selectAll() {
    if (view) {
      selectAll(view);
      view.focus();
    }
  },

  toggleComment() {
    if (view) {
      toggleComment(view);
      view.focus();
    }
  },

  addCursorBelow() {
    if (!view) return;
    const sel = view.state.selection.main;
    const line = view.state.doc.lineAt(sel.head);
    if (line.number >= view.state.doc.lines) return;
    const nextLine = view.state.doc.line(line.number + 1);
    const col = sel.head - line.from;
    const nextPos = Math.min(nextLine.to, nextLine.from + col);
    view.dispatch({
      selection: view.state.selection.addRange(EditorSelection.cursor(nextPos)),
    });
    view.focus();
  },

  openFind() {
    if (view) {
      openSearchPanel(view);
    }
  },

  closeFind() {
    if (view) {
      closeSearchPanel(view);
    }
  },

  computeMatchStats(query, caseSensitive) {
    if (!view || !query) return { current: 0, total: 0 };
    const docText = view.state.doc.toString();
    const hay = caseSensitive ? docText : docText.toLowerCase();
    const needle = caseSensitive ? query : query.toLowerCase();
    const sel = view.state.selection.main;
    let total = 0;
    let current = 0;
    let idx = 0;
    while ((idx = hay.indexOf(needle, idx)) !== -1) {
      total++;
      if (idx === sel.from && sel.to === idx + needle.length) {
        current = total;
      }
      idx += Math.max(1, needle.length);
    }
    if (current === 0 && total > 0) {
      // Find first match at or after cursor
      const after = hay.indexOf(needle, sel.from);
      if (after >= 0) {
        let pos = 0;
        let count = 0;
        while ((pos = hay.indexOf(needle, pos)) !== -1) {
          count++;
          if (pos === after) {
            current = count;
            break;
          }
          pos += Math.max(1, needle.length);
        }
      }
    }
    return { current, total };
  },

  getMatchStats(query, caseSensitive) {
    return JSON.stringify(this.computeMatchStats(query || "", !!caseSensitive));
  },

  findQuery(query, caseSensitive, replaceText, action) {
    if (!view) return JSON.stringify({ current: 0, total: 0 });
    const q = new SearchQuery({
      search: query || "",
      caseSensitive: !!caseSensitive,
      replace: replaceText || "",
    });
    view.dispatch({ effects: setSearchQuery.of(q) });
    if (action === "next") findNext(view);
    else if (action === "prev") findPrevious(view);
    else if (action === "replace") replaceNext(view);
    else if (action === "replaceAll") replaceAll(view);
    return JSON.stringify(this.computeMatchStats(query || "", !!caseSensitive));
  },

  goToLine(lineNumber) {
    if (!view) return;
    const target = Math.max(1, Math.min(view.state.doc.lines, lineNumber || 1));
    const line = view.state.doc.line(target);
    view.dispatch({
      selection: EditorSelection.cursor(line.from),
      scrollIntoView: true,
    });
    view.focus();
  },

  moveCursor(delta) {
    if (!view) return;
    const len = view.state.doc.length;
    const head = view.state.selection.main.head;
    const next = Math.max(0, Math.min(len, head + (delta || 0)));
    view.dispatch({
      selection: EditorSelection.cursor(next),
      scrollIntoView: true,
    });
    view.focus();
  },

  getCurrentLineAndCol() {
    if (!view) return JSON.stringify({ line: "", col: 0, lineFrom: 0 });
    const head = view.state.selection.main.head;
    const line = view.state.doc.lineAt(head);
    return JSON.stringify({ line: line.text, col: head - line.from, lineFrom: line.from });
  },

  getColorTokenAtCursor() {
    if (!view) return JSON.stringify({ line: "", col: 0, lineFrom: 0 });
    const head = view.state.selection.main.head;
    const line = view.state.doc.lineAt(head);
    return JSON.stringify({ line: line.text, col: head - line.from, lineFrom: line.from });
  },

  replaceRange(from, to, text) {
    if (!view) return;
    const len = view.state.doc.length;
    const safeFrom = Math.max(0, Math.min(len, from || 0));
    const safeTo = Math.max(safeFrom, Math.min(len, to || safeFrom));
    const insert = text || "";
    view.dispatch({
      changes: { from: safeFrom, to: safeTo, insert },
      selection: EditorSelection.cursor(safeFrom + insert.length),
      scrollIntoView: true,
    });
    view.focus();
  },

  getBeforeCursor() {
    if (!view) return "";
    const head = view.state.selection.main.head;
    const line = view.state.doc.lineAt(head);
    return view.state.doc.sliceString(line.from, head);
  },

  replaceBeforeCursor(deleteCount, insertText, cursorOffset) {
    if (!view) return;
    const head = view.state.selection.main.head;
    const from = Math.max(0, head - Math.max(0, deleteCount || 0));
    const insert = insertText || "";
    const pos = typeof cursorOffset === "number" ? from + cursorOffset : from + insert.length;
    view.dispatch({
      changes: { from, to: head, insert },
      selection: EditorSelection.cursor(Math.max(from, Math.min(from + insert.length, pos))),
      scrollIntoView: true,
    });
    view.focus();
  },

  setDiagnostics(itemsJson) {
    if (!view) return;
    try {
      const items = typeof itemsJson === "string" ? JSON.parse(itemsJson) : itemsJson;
      const doc = view.state.doc;
      const diags = (items || []).map((it) => {
        const lineNum = Math.max(1, Math.min(doc.lines, it.line || 1));
        const line = doc.line(lineNum);
        const col = Math.max(0, (it.column || 1) - 1);
        const from = Math.min(line.to, line.from + col);
        const to = Math.min(line.to, Math.max(from + 1, line.to));
        return {
          from,
          to,
          severity: it.severity === "error" ? "error" : it.severity === "warning" ? "warning" : "info",
          message: it.message || "Issue",
        };
      });
      view.dispatch(setDiagnostics(view.state, diags));
    } catch (_) {
      // ignore malformed diagnostics
    }
  },
};

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", initEditor);
} else {
  initEditor();
}
