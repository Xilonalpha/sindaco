# LOT 10 — Document candidate pipeline and release audit
- Added explicit dry-run / apply publisher using Google Cloud Firestore ADC; candidate metadata only, deterministic SHA-256 IDs, source host and byte integrity checks. No live upload performed. Install google-cloud-firestore and use authorized project/database credentials; run monitoring/publish_candidates.py --project PROJECT --database DATABASE, then add --apply only after review. Server SDK bypasses rules; restrict IAM.
- Added staff-only candidate collection and read-only console panel. No candidate becomes a confirmed observation.
- Corrected stale citizen portal path in module catalog; exported all 40 catalog entries to mayor-web/modules.json. Catalog is not proof of working connectors.
- Android moderation already uses serverTimestamp; citizen query already filters by owner. Full Android build and emulator tests not run. Push and 3D not implemented.
- Local tests: Python one test method with six cases plus eight JS suites (63 assertions); JS syntax checked. Test fixtures never published.
