# Real 2026 Data Sources Registry — Comune di Canicattì (`084011`)

Every connector queries real online endpoints and hashes responses with SHA-256. No mock fallback is triggered if an upstream portal is unreachable, rate-limited, or lacks 2026 records.

## Live Structured 2026 Connectors
1. **INGV FDSNWS Event API** (`https://webservices.ingv.it/fdsnws/event/1/query`, CC BY 4.0) — Live 2026 GeoJSON seismic events in the Canicattì / Agrigento Est bounding box (Modules 26, 40).
2. **Open-Meteo Weather API** (`https://api.open-meteo.com/v1/forecast`, CC BY 4.0) — Observed 2026 temperature, precipitation, wind, and FAO ET0 evapotranspiration for Canicattì (`37.3596, 13.8485`, `Europe/Rome`) (Modules 20, 22, 23).
3. **Copernicus CAMS Air Quality via Open-Meteo** (`https://air-quality-api.open-meteo.com/v1/air-quality`, CC BY 4.0) — 2026 PM10, PM2.5, NO2, O3, and European AQI observations (Module 15).
4. **Copernicus Data Space Ecosystem (CDSE) OData API** (`https://catalogue.dataspace.copernicus.eu/odata/v1/Products`, Copernicus Open License) — Real 2026 Sentinel-2 acquisition metadata intersecting Canicattì with cloud cover percentage (Modules 18, 19, 20, 21, 23, 27).
5. **OpenStreetMap Overpass API** (`https://overpass-api.de/api/interpreter`, ODbL 1.0) — Verified 2D geometries of roads, schools, hospitals/clinics, public buildings, railway station, and water reservoirs (`Madonna Rocca`, `Bastianella`, `Santo Spirito`) (Modules 5, 6, 7, 11, 12, 18, 28, 32, 33, 34).

## Live HTTP Reachability Probes & Institutional Import Sources (20 Portals)
- **Comune di Canicattì — Albo Pretorio** (`comune.canicatti.ag.it`) & **Gestione SITR**
- **AICA Agrigento** (`aicaonline.it`) — Public notices & water rotation bulletins (24h emergency: `800 600 309`)
- **DPC Nazionale** (`protezionecivile.gov.it`) & **DRPC Sicilia** (`protezionecivilesicilia.it`)
- **SITR / Geoportale Regione Siciliana** (`sitr.regione.sicilia.it`)
- **ARPA Sicilia** (`arpa.sicilia.it`), **SIAS Sicilia** (`sias.regione.sicilia.it`), **ISPRA** (`isprambiente.gov.it`), **Catasto Rifiuti ISPRA**
- **NASA FIRMS** (`firms.modaps.eosdis.nasa.gov`)
- **ISTAT Demo** (`demo.istat.it`), **MEF OpenBDAP** (`openbdap.rgs.mef.gov.it`), **ANAC** (`anticorruzione.it`), **OpenCUP** (`opencup.gov.it`), **OpenCoesione** (`opencoesione.gov.it`)
- **ASP Agrigento** (`aspag.it`), **ANAS** (`stradeanas.it`), **RFI** (`rfi.it`)

All restricted or non-API institutional datasets (AICA SCADA/turni, OpenBDAP 2026 budget CSV, ANAC CIG, OSL debt acts, ISTAT provisional 2026 tables) can be ingested through the in-app **Import Istituzionale 2026** workflow with mandatory `referenceYear == 2026`, SHA-256 hashing, and immutable audit logging.
