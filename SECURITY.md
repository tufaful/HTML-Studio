# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in **HTML Studio**, please **do not** open a public issue with exploit details. Report it privately through GitHub Security Advisories (or to the repository maintainer directly) with:

- Affected version and Android API level
- Minimal reproduction steps or proof-of-concept
- Expected vs. actual security impact

## Supported Versions

| Version | Supported |
| --- | --- |
| `1.0.x` | Yes |

## Security Architecture Highlights

- **No unrestricted `file://` access** in Editor or Preview WebViews (`allowFileAccess = false`, `allowContentAccess = false`).
- **Virtual origin isolation** (`https://preview.htmlstudio.local/`) with `usesCleartextTraffic="false"` and `MIXED_CONTENT_NEVER_ALLOW`.
- **Canonical path confinement & ZIP guards** (`1000` max entries, `20 MB` max single entry, `80 MB` max total extracted size).
- **Minimal JS bridges** (`EditorJsBridge` & `PreviewConsoleBridge`) retained explicitly in `app/proguard-rules.pro`.
- **Zero broad storage permissions** — media and documents use Android Photo Picker and SAF.
- **Secret & keystore hygiene** — release signing credentials must be injected via `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables and must never be committed to source control.
