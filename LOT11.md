# LOT 11 — Push and publication deployment
- Web opt-in FCM subscription, service worker, owner-only token rules, authorized server sender with fresh custom claims check and generic notification. One token per UID; no incident-triggered delivery yet. Configure public VAPID key, HTTPS, Firebase Admin credentials; explicitly run notify_staff.py --project PROJECT --database DATABASE --apply to send. Default dry run. No messages sent. Android push not implemented.
- Optional systemd publisher service, explicit environment file and virtualenv; administrator must enable/schedule after collector completes. Candidate status unchanged. No live imports.
- Local validation: eight JS suites (63 assertions), seven new role cases, six previous Python cases, JS syntax. Firebase emulator and Android build not run.
- No production records added. No deployment performed. All prior modules retained; catalog is not proof of operational coverage.
