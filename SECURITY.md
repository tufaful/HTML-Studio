# Security Policy

HTML Studio is designed to let you safely write, import, and preview web code directly on your Android device.

## Reporting a Vulnerability

If you discover a security issue, please **do not** share exploit details in a public GitHub issue. Report it privately through **GitHub Security Advisories** (or directly to the repository maintainer) and include:

- The app version (`1.0`) and your Android version / API level
- Clear steps to reproduce the issue
- What you expected vs. what actually happened

## Supported Versions

| Version | Supported |
| --- | --- |
| `1.0.x` | Yes |

## How HTML Studio Protects Your Device

- **Sandboxed Web Preview** — Both the code editor and Live Preview run with unrestricted `file://` and `content://` access turned off. Projects are served through an isolated virtual HTTPS origin (`https://preview.htmlstudio.local/`), and cleartext HTTP / mixed content are blocked.
- **No Broad Storage Permissions** — Your gallery and personal files are never scanned. You grant access only to the specific image, file, or ZIP archive you pick via Android's Photo Picker or system file picker.
- **Safe ZIP & File Handling** — Path validation prevents files from escaping a project's private folder, and ZIP imports enforce strict safety limits (`1000` files max, `20 MB` per file, `80 MB` total extracted size). Duplicate asset imports ask before overwriting (`Replace`, `Keep Both`, or `Cancel`).
- **Minimal JavaScript Bridges** — Editor and console WebViews expose only strictly scoped communication methods, with zero direct access to your device's filesystem or sensitive Android APIs.
- **Signing Key Hygiene** — Official release builds are signed via protected CI secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`). Private keystores (`.jks`) and passwords are never committed to source control.
