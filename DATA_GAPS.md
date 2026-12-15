# Verified 2026 Data Gaps & Institutional Access Requirements

In compliance with XILON CIVITAS AI integrity rules, missing 2026 datasets are explicitly declared here rather than filled with estimates or pre-2026 historical archives:

1. **AICA Water Network Telemetry & Turni Idrici (Modules 1–4)**: No public machine-readable JSON/SCADA API exists for Canicattì reservoirs (Madonna Rocca, Bastianella, Santo Spirito). Requires institutional feed agreement with AICA or structured CSV/JSON upload via the in-app Institutional Import tool.
2. **Albo Pretorio PDF Full-Text & Protocollo Comunale (Modules 5–10, 28–29, 35–38)**: Public web pages are probed for reachability and 2026 notices, while complete signed PDF acts and internal protocol databases require institutional API/export credentials from Comune di Canicattì.
3. **2026 Municipal Budget, OSL Debt & SIOPE+ (Modules 35–36)**: Detailed 2026 commitments (`impegnato`), payments (`pagato`), and OSL liquidation schedules require municipal Ragioneria export (CSV/JSON) or authenticated OpenBDAP/SIOPE+ institutional extracts.
4. **3D Building Extrusion & LiDAR/DSM Elevation (Module 28)**: 3D rendering is strictly disabled because verified high-resolution 2026 LiDAR/DSM building heights for Canicattì are not available in public open APIs.
5. **NASA FIRMS Direct Active Fire CSV Feed (Module 21)**: Requires an optional NASA `MAP_KEY` for automated CSV polling; without it, portal availability is verified and DRPC Sicilia / Copernicus records are referenced.
6. **ARPA Sicilia / SIAS Raw Sensor Streams & EGMS InSAR 2026 (Modules 15–17, 27)**: Public portals are probed; Copernicus CAMS provides verified 2026 air quality observations while validated 2026 ground-level station CSVs and EGMS 2026 interferometric releases await official publication or regional institutional credentials.
7. **ISTAT 2026 Demographics & ISPRA 2026 Waste Totals (Modules 13, 30)**: Official 2026 consolidated annual figures are published by ISTAT and ISPRA according to statutory release calendars; historical pre-2026 series are strictly excluded from 2026 KPIs.
