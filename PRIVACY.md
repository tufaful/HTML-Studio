# Privacy Policy (Local-Only)

HTML Studio does not collect, sell, transmit, or analyze personal data on developer-operated servers. All projects, source files, imported assets, crash-recovery drafts, and editor preferences remain strictly inside your device's private app storage (`projects/`, `html_studio.db`, and `html_studio_prefs.preferences_pb`).

- **Optional Network Access:** The `INTERNET` permission is used strictly when **Allow External CDNs** is enabled in Settings and your own HTML, CSS, or JavaScript explicitly loads external HTTPS CDN resources (such as Bootstrap or Tailwind) in Live Preview. All core editing, previewing, console debugging, validation, and ZIP export features operate offline.
- **Zero Broad Storage Permissions:** Files and media are accessed solely on demand via Android's system Photo Picker and Storage Access Framework (SAF).
- **Android System Backup:** Device backup and device-to-device transfer follow your Android OS settings as governed by `backup_rules.xml` and `data_extraction_rules.xml`.

For vulnerability reporting and release signing practices, see [`SECURITY.md`](SECURITY.md).
