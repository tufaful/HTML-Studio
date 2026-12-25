# Contributing to HTML Studio

Thank you for helping improve **HTML Studio**! Whether you are fixing a bug, refining documentation, or adding a feature, here is how to get started cleanly.

## Getting Started

1. Fork the repository and create a new branch from `main`.
2. Open the project in Android Studio (requires **JDK 21** and **Android SDK API 37**).
3. Follow the existing MVVM + Repository layout under `app/src/main/java/com/example/`.

## Rebuilding the Offline Editor

If you edit anything inside `editor-web/src/`, rebuild the bundled CodeMirror 6 script and include the updated output in your pull request (**Node.js 20+** required):

```bash
npm --prefix editor-web ci
npm --prefix editor-web run build
```

## Quality Checklist

Before opening a pull request, make sure your change respects these user-experience standards:

- **Touch Accessibility** — Keep at least `48.dp` touch targets and clear `contentDescription` labels on interactive controls, with `snake_case` `testTag`s on primary actions.
- **Raw Coding Input** — Keep autocorrect and auto-capitalization disabled (`KeyboardCapitalization.None`, `autoCorrectEnabled = false`) on all code and developer input fields.
- **Always-Light Code Editor** — Keep the IDE workspace inside `PureLightIdeTheme` for reliable syntax contrast.
- **No Unnecessary Permissions** — Always prefer Android's Photo Picker and Storage Access Framework (SAF) over broad storage permissions.
- **Tests Pass** — Run the full local test suite before submitting:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```

## Release & Secret Hygiene

- Never commit `.jks` keystores, passwords, `.env` files, or API keys.
- Pull requests run unit tests and verify the CodeMirror 6 bundle automatically via `.github/workflows/android-ci.yml`.
- Signed Release APK and AAB builds run only on trusted pushes/manual triggers using repository secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`).
