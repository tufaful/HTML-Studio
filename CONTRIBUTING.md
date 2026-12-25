# Contributing to HTML Studio

Thank you for contributing to **HTML Studio**!

## Development Workflow

1. Fork the repository and create a feature branch from `main`.
2. Make focused, well-structured changes following the existing MVVM + Repository architecture (`app/src/main/java/com/example/`).
3. If you modify `editor-web/src/editor.js`, rebuild the offline bundle and commit the updated output:
   ```bash
   npm --prefix editor-web ci
   npm --prefix editor-web run build
   ```
4. Keep Compose accessibility and editor input standards intact:
   - Maintain `48.dp` minimum touch targets on interactive elements.
   - Use meaningful `contentDescription` values and `snake_case` `testTag`s on primary controls.
   - Disable autocorrect and auto-capitalization (`KeyboardCapitalization.None`, `autoCorrectEnabled = false`) on all code/developer text inputs.
5. Run the test suite and debug build before opening a pull request:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```

## Security & Hygiene
- Never commit `.jks` keystores, passwords, `.env` files, or API keys.
- Avoid introducing broad storage permissions; use Android Photo Picker or SAF.
