# Architecture — XILON CIVITAS AI (Canicattì 2026)

## Runtime Environment Honesty
This deliverable is built as a complete, native **Android (Kotlin + Jetpack Compose)** application inside the AI Studio Android runtime environment. External server-side containers (PostgreSQL/PostGIS, FastAPI, Celery/Redis) cannot be hosted inside an Android APK; instead, every architectural concern is implemented natively using production Android & Google Cloud equivalents:

| Capability | Android Production Implementation |
|---|---|
| Local Structured Cache & Provenance | **Room SQLite** (`CivicDatabase`: `observations_2026`, `source_status`, `satellite_products_2026`, `gis_features_2026`) |
| Durable Cloud Sync & Multi-User Isolation | **Firebase Firestore** (Named DB `ai-studio-android-xilonciv-ed8b8e93-52ab-48e1-8c12-74a35d981f27`) with zero-trust `firestore.rules` |
| Authentication | **Firebase Auth + Google Sign-In via Jetpack Credential Manager** (no anonymous auth) |
| Real 2026 Online Ingestion | **OkHttp** live connectors (`RealConnectors.kt`) with SHA-256 payload hashing and strict 2026 date validation |
| Grounded Municipal AI | **Firebase AI Logic** (`Firebase.ai`, `GenerativeBackend.googleAI()`) protected by **Firebase App Check** |
| Geographic Visualization | Interactive 2D WGS84 Canvas (`CriticalityMapScreen.kt`) using real OSM Overpass & 2026 event coordinates |
| Exports & Dossiers | `ReportExporter.kt` generating Markdown Mayor Dossier, JSON, CSV, and EPSG:4326 GeoJSON via `Intent.ACTION_SEND` |

## Layer Structure (`app/src/main/java/com/example/`)
- `core/firebase/`: `AppCheckConfig.kt`, `AuthHelper.kt`, `FirestoreErrorHandler.kt`
- `core/integrity/`: `MunicipalityConfig.kt`, `IntegrityGuard.kt`
- `core/i18n/`: `AppStrings.kt` (IT / RO / EN)
- `domain/model/`: `CivicModels.kt`, `ModuleCatalog.kt` (40 modules, 25 sources), `FirestoreModels.kt`
- `data/local/`: `CivicEntities.kt`, `CivicDao.kt`, `CivicDatabase.kt`
- `data/remote/`: `RealConnectors.kt`
- `data/repository/`: `CivicCloudRepository.kt`, `CivicIngestionRepository.kt`, `CivicAiRepository.kt`, `ReportExporter.kt`
- `ui/`: `CivicViewModel.kt`, `CivicAppShell.kt`, `theme/*`, `screens/*`
