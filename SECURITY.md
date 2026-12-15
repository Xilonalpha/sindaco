# Security, Privacy & Governance — XILON CIVITAS AI

## Authentication & Access Control
- **Google Sign-In via Jetpack Credential Manager**: Required before any cloud Firestore read/write. Anonymous sign-in is disabled and prohibited.
- **Zero-Trust Firestore Security Rules (`firestore.rules`)**:
  - Strict owner isolation under `/users/{uid}/...` (`isOwner(uid)`).
  - Server-enforced `2026` regex validation on `observationDate` / `referenceYear == 2026`.
  - Strict field allowlists (`hasOnly(...)`) rejecting ghost fields or document `id` fields.
  - Citizen reports are locked to initial status `SEGNALATO` (never auto-confirmed).
  - Terminal statuses (`RISOLTO`, `RESPINTO`) are immutable once closed.
  - Audit logs (`audit_logs`) are strictly append-only (`update, delete: if false`).
  - Verified against local Firestore Emulator (`firestore.test.js`: 6/6 tests passing).

## Privacy & Google Play Policy Compliance
- **Zero Storage Permissions**: Photo attachment in Citizen Reports uses the zero-permission Android Photo Picker (`PickVisualMedia`).
- **Explicit GPS Consent**: Fine/coarse location is requested only when the user opts in via runtime permission flow (`RequestMultiplePermissions`), and citizen submissions support anonymous reporting (`anonymousSubmission = true`).
- **Prompt Injection Defense**: Untrusted external web excerpts are stripped of HTML/scripts and instruction-override patterns (`IntegrityGuard.sanitizeExternalText`) before entering AI context.
- **AI Protection**: Firebase AI Logic requests are protected via Firebase App Check (`RecaptchaEnterpriseProviderFactory` in release, `DebugAppCheckProviderFactory` in debug).
