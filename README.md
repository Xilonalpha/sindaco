# XILON CIVITAS AI — Canicattì Digital Twin 2026

**Developer:** XilonDev  
**Target Municipality:** Comune di Canicattì (Agrigento, Sicilia, Italia) — Codice ISTAT `084011` — Timezone `Europe/Rome`  
**Platform Runtime:** Native Android Application (Kotlin + Jetpack Compose + Room + Firebase Firestore + Firebase AI Logic)  
**Primary UI Language:** Italiano (with Română and English instant switcher)

## Core Integrity Principles (Non-Negotiable)
1. **Strictly 2026 Data Only**: Every observation, satellite catalog entry, problem record, and institutional import enforces a strict `2026` reference year (`IntegrityGuard.isStrictly2026` + Firestore Security Rules regex validation). Historical records are never presented as 2026 measurements.
2. **Zero Simulations or Fabrications**: No mock sensors, no random numbers, no fake events, no city-center coordinate fallbacks for unknown locations, and no arbitrary priority scores. Missing 2026 datasets are displayed explicitly as `Dato 2026 non disponibile — verifica necessaria`.
3. **2D-First Real GIS**: Renders verified OpenStreetMap / municipal coordinates in 2D (`EPSG:4326`). 3D extrusion is disabled unless verified LiDAR/DSM elevation measurements are explicitly available.
4. **Grounded Municipal AI Assistant**: Powered by Firebase AI Logic (`Firebase.ai` with App Check) strictly grounded in verified 2026 Room/Firestore context, with prompt-injection filtering for external web text.
5. **Replicability**: Municipality parameters (`name`, `istatCode`, `province`, `region`, `timeZoneId`, bounding boxes) are centralized in `MunicipalityConfig.kt`.

## Key Modules & Capabilities
- **Command Center (Plancia)**: Live 2026 KPIs, Mayor Dossier Markdown export, VERIFIED_DATASET_2026 JSON, GeoJSON, and CSV exports via Android ShareSheet.
- **Mappa Criticità 2D**: Interactive pan/zoom canvas plotting verified OSM GIS layers, 2026 INGV/meteo observations, and confirmed localized urban problems (excluding unknown-location records).
- **40 Moduli Tematici**: Full operational catalog from Module 1 (Acqua potabile) to Module 40 (Protezione civile), grouped by macro-domain, with real 2026 ingestion logs and methodological limitations.
- **Registro Criticità & Segnalazioni Cittadine**: Full workflow (`SEGNALATO` -> `IN_VERIFICA` -> `CONFERMATO` -> `IN_INTERVENTO` -> `RISOLTO` / `RESPINTO`), deterministic priority classes, linked interventions, institutional CSV/JSON 2026 import, and GDPR-aware citizen reporting using the zero-permission Android Photo Picker and explicit GPS consent.
- **Assistente AI 2026**: Read-only analytical assistant citing verified source IDs, dates, and SHA-256 provenance hashes.
- **Fonti, Qualità Dati & Accessi**: Live connector status registry (25 real candidate sources), explicit data gap diagnostics, and institutional access checklist.

## LOT 11
See LOT11.md. Web push requires authorized Firebase VAPID configuration and server credentials. Install firebase-admin and google-cloud-firestore in the deployment virtualenv. The optional publisher service is not enabled automatically. Never publish until municipal authorization and emulator/device testing are complete.

LOT13: persistent quota database (CIVITAS_QUOTA_DB), web gateway configuration in mayor-web/config.js. No live deployment.

## LOT14
See [LOT14.md](LOT14.md) for voice input and gateway hardening.

LOT15: Italian response playback via device TTS; see LOT15.md.

## LOT16
See LOT16.md and validation/module-audit.csv for static audit and release blockers.
