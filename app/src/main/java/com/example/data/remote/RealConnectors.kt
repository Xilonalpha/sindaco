package com.example.data.remote

import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityConfig
import com.example.data.local.GisFeatureEntity
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.domain.model.DataSourceDefinition
import com.example.domain.model.EvidenceType
import com.example.domain.model.LocationPrecision
import com.example.domain.model.ObservationKind
import com.example.domain.model.SourceStatus
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class ConnectorResult(
    val sourceId: String,
    val status: SourceStatus,
    val httpCode: Int?,
    val observations: List<ObservationEntity> = emptyList(),
    val satelliteProducts: List<SatelliteProductEntity> = emptyList(),
    val gisFeatures: List<GisFeatureEntity> = emptyList(),
    val rejectedNon2026Count: Int = 0,
    val responseHash: String? = null,
    val errorMessage: String? = null
)

/**
 * Real HTTP ingestion engine executing live 2026 public queries with exponential backoff,
 * SHA-256 provenance hashing, strict 2026 temporal validation, and zero fabricated fallback data.
 */
class RealCivicConnectors(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val romeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        .withZone(ZoneId.of("Europe/Rome"))

    private fun nowRomeIso(): String = romeFormatter.format(Instant.now())

    private suspend fun executeWithBackoff(request: Request, maxRetries: Int = 2): Pair<Int?, String?> =
        withContext(Dispatchers.IO) {
            var attempt = 0
            var lastCode: Int? = null
            var lastError: Exception? = null
            while (attempt <= maxRetries) {
                try {
                    client.newCall(request).execute().use { response ->
                        lastCode = response.code
                        val body = response.body?.string()
                        if (response.isSuccessful) {
                            return@withContext response.code to body
                        }
                        if (response.code in 400..499 && response.code != 429) {
                            return@withContext response.code to null
                        }
                    }
                } catch (e: Exception) {
                    lastError = e
                }
                attempt++
                if (attempt <= maxRetries) {
                    delay(450L * attempt)
                }
            }
            if (lastError != null && lastCode == null) {
                throw lastError
            }
            lastCode to null
        }

    /**
     * 1. INGV FDSNWS Real 2026 Seismic Observations (Module 26 & 40)
     */
    suspend fun fetchIngvSeismic2026(config: MunicipalityConfig): ConnectorResult {
        val sourceId = "SRC_INGV_FDSNWS"
        val bbox = config.seismicMonitorBbox
        val url = "https://webservices.ingv.it/fdsnws/event/1/query" +
            "?format=geojson&starttime=2026-01-01T00:00:00&endtime=2026-12-31T23:59:59" +
            "&minlat=${bbox.minLat}&maxlat=${bbox.maxLat}&minlon=${bbox.minLon}&maxlon=${bbox.maxLon}&limit=40"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "XilonCivitasAI-Canicatti-2026/1.0")
                .get()
                .build()
            val (code, body) = executeWithBackoff(req)
            if (code == 204) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.OPERATIVA,
                    httpCode = 204,
                    observations = emptyList(),
                    responseHash = IntegrityGuard.sha256("INGV_204_NO_EVENTS_2026")
                )
            }
            if (code !in 200..299 || body.isNullOrBlank()) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.NON_RAGGIUNGIBILE,
                    httpCode = code,
                    errorMessage = "HTTP ${code ?: "timeout"} da INGV FDSNWS"
                )
            }
            val hash = IntegrityGuard.sha256(body)
            val retrieved = nowRomeIso()
            val root = JSONObject(body)
            val features = root.optJSONArray("features")
            val obsList = mutableListOf<ObservationEntity>()
            var rejected = 0

            if (features != null) {
                for (i in 0 until features.length()) {
                    val feat = features.optJSONObject(i) ?: continue
                    val props = feat.optJSONObject("properties") ?: continue
                    val geom = feat.optJSONObject("geometry")
                    val coords = geom?.optJSONArray("coordinates")
                    val eventTime = props.optString("time", "")
                    if (!IntegrityGuard.isStrictly2026(eventTime)) {
                        rejected++
                        continue
                    }
                    val lon = coords?.optDouble(0)?.takeIf { !it.isNaN() }
                    val lat = coords?.optDouble(1)?.takeIf { !it.isNaN() }
                    val depthKm = coords?.optDouble(2)?.takeIf { !it.isNaN() }
                    val mag = props.optDouble("mag").takeIf { !it.isNaN() }
                    val magType = props.optString("magType", "ML")
                    val place = IntegrityGuard.sanitizeExternalText(props.optString("place", "Area Agrigento"))
                    val eventId = props.optString("eventId", feat.optString("id", "ingv_$i"))
                    val validCoords = IntegrityGuard.isValidCoordinate(lat, lon, bbox)

                    obsList.add(
                        ObservationEntity(
                            recordId = "INGV_2026_$eventId",
                            municipalityCode = config.istatCode,
                            moduleId = 26,
                            sourceId = sourceId,
                            sourceUrl = "https://terremoti.ingv.it/event/$eventId",
                            sourceDocumentId = eventId,
                            documentHash = hash,
                            sourcePage = null,
                            evidenceExcerpt = "Evento sismico $magType ${mag ?: "N/D"} — $place (profondità ${depthKm?.let { "%.1f km".format(it) } ?: "N/D"})",
                            observationDate = eventTime,
                            referencePeriodStart = eventTime,
                            referencePeriodEnd = eventTime,
                            publicationDate = eventTime,
                            retrievalDate = retrieved,
                            lastVerificationDate = retrieved,
                            validFrom = eventTime,
                            validUntil = null,
                            latitude = if (validCoords) lat else null,
                            longitude = if (validCoords) lon else null,
                            geometry = if (validCoords) "POINT($lon $lat)" else null,
                            coordinateReferenceSystem = "EPSG:4326",
                            spatialAccuracy = "Localizzazione strumentale INGV",
                            locationPrecision = if (validCoords) LocationPrecision.PUNTO.name else LocationPrecision.SCONOSCIUTA.name,
                            measurementUnit = magType,
                            originalValue = mag?.toString(),
                            normalizedValue = mag,
                            extractionMethod = "INGV FDSNWS GeoJSON Parser",
                            verificationStatus = VerificationStatus.CONFERMATO.name,
                            evidenceType = EvidenceType.CAUSA_DIMOSTRATA.name,
                            observationKind = ObservationKind.MISURAZIONE_DIRETTA.name,
                            uncertaintyDescription = "Incertezza ipocentrale standard rete sismica nazionale INGV.",
                            dataLicense = "CC BY 4.0",
                            responsibleAuthority = "INGV",
                            relatedDocuments = null,
                            supersededBy = null,
                            privacyClassification = "PUBBLICO"
                        )
                    )
                }
            }
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.OPERATIVA,
                httpCode = code,
                observations = obsList,
                rejectedNon2026Count = rejected,
                responseHash = hash
            )
        } catch (e: Exception) {
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.NON_RAGGIUNGIBILE,
                httpCode = null,
                errorMessage = e.localizedMessage ?: "Errore connessione INGV"
            )
        }
    }

    /**
     * 2. Open-Meteo Real 2026 Observed Weather & ET0 Drought Balance (Modules 20, 22, 23)
     */
    suspend fun fetchOpenMeteoWeather2026(config: MunicipalityConfig): ConnectorResult {
        val sourceId = "SRC_OPENMETEO_WEATHER"
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${config.centerLat}&longitude=${config.centerLon}" +
            "&current=temperature_2m,relative_humidity_2m,precipitation,rain,wind_speed_10m" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_sum,et0_fao_evapotranspiration" +
            "&timezone=Europe%2FRome&past_days=10&forecast_days=1"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "XilonCivitasAI-Canicatti-2026/1.0")
                .get()
                .build()
            val (code, body) = executeWithBackoff(req)
            if (code !in 200..299 || body.isNullOrBlank()) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.NON_RAGGIUNGIBILE,
                    httpCode = code,
                    errorMessage = "HTTP ${code ?: "timeout"} da Open-Meteo"
                )
            }
            val hash = IntegrityGuard.sha256(body)
            val retrieved = nowRomeIso()
            val root = JSONObject(body)
            val obsList = mutableListOf<ObservationEntity>()
            var rejected = 0

            val current = root.optJSONObject("current")
            if (current != null) {
                val time = current.optString("time", "")
                if (IntegrityGuard.isStrictly2026(time)) {
                    val temp = current.optDouble("temperature_2m").takeIf { !it.isNaN() }
                    val hum = current.optDouble("relative_humidity_2m").takeIf { !it.isNaN() }
                    val rain = current.optDouble("precipitation").takeIf { !it.isNaN() }
                    val wind = current.optDouble("wind_speed_10m").takeIf { !it.isNaN() }
                    obsList.add(
                        ObservationEntity(
                            recordId = "METEO_CUR_${time.replace(":", "")}",
                            municipalityCode = config.istatCode,
                            moduleId = 22,
                            sourceId = sourceId,
                            sourceUrl = url,
                            sourceDocumentId = "current_$time",
                            documentHash = hash,
                            sourcePage = null,
                            evidenceExcerpt = "Meteo da modello Canicattì: Temp ${temp ?: "N/D"} °C, Umidità ${hum ?: "N/D"}%, Pioggia ${rain ?: "N/D"} mm, Vento ${wind ?: "N/D"} km/h",
                            observationDate = time,
                            referencePeriodStart = time,
                            referencePeriodEnd = time,
                            publicationDate = null,
                            retrievalDate = retrieved,
                            lastVerificationDate = retrieved,
                            validFrom = time,
                            validUntil = null,
                            latitude = config.centerLat,
                            longitude = config.centerLon,
                            geometry = "POINT(${config.centerLon} ${config.centerLat})",
                            coordinateReferenceSystem = "EPSG:4326",
                            spatialAccuracy = "Griglia meteorologica ~1–9 km su centroide Canicattì",
                            locationPrecision = LocationPrecision.QUARTIERE.name,
                            measurementUnit = "°C",
                            originalValue = temp?.toString(),
                            normalizedValue = temp,
                            extractionMethod = "Open-Meteo JSON API",
                            verificationStatus = VerificationStatus.IN_VERIFICA.name,
                            evidenceType = EvidenceType.ASSOCIAZIONE.name,
                            observationKind = ObservationKind.INDICATORE_DERIVATO.name,
                            uncertaintyDescription = "Analisi griglia meteorologica Open-Meteo (Europe/Rome); validare con stazioni SIAS locali.",
                            dataLicense = "CC BY 4.0",
                            responsibleAuthority = "Open-Meteo",
                            relatedDocuments = null,
                            supersededBy = null,
                            privacyClassification = "PUBBLICO"
                        )
                    )
                } else {
                    rejected++
                }
            }

            val daily = root.optJSONObject("daily")
            if (daily != null) {
                val dates = daily.optJSONArray("time")
                val precipArr = daily.optJSONArray("precipitation_sum")
                val et0Arr = daily.optJSONArray("et0_fao_evapotranspiration")
                val tMaxArr = daily.optJSONArray("temperature_2m_max")
                var totalPrecip = 0.0
                var totalEt0 = 0.0
                var validDays = 0
                var firstDate: String? = null
                var lastDate: String? = null

                if (dates != null) {
                    for (i in 0 until dates.length()) {
                        val d = dates.optString(i, "")
                        if (!IntegrityGuard.isStrictly2026(d)) {
                            rejected++
                            continue
                        }
                        val p = precipArr?.optDouble(i)?.takeIf { !it.isNaN() }
                        val et = et0Arr?.optDouble(i)?.takeIf { !it.isNaN() }
                        val tmax = tMaxArr?.optDouble(i)?.takeIf { !it.isNaN() }
                        if (p != null && et != null && p.isFinite() && et.isFinite() && p >= 0 && et >= 0) {
                            totalPrecip += p
                            totalEt0 += et
                            if (firstDate == null) firstDate = d
                            lastDate = d
                            validDays++
                        }

                        if (i >= dates.length() - 3 && tmax != null) {
                            obsList.add(
                                ObservationEntity(
                                    recordId = "METEO_TMAX_$d",
                                    municipalityCode = config.istatCode,
                                    moduleId = 22,
                                    sourceId = sourceId,
                                    sourceUrl = url,
                                    sourceDocumentId = "daily_$d",
                                    documentHash = hash,
                                    sourcePage = null,
                                    evidenceExcerpt = "Temperatura massima giornaliera $d: ${"%.1f".format(tmax)} °C | Pioggia: ${p?.let { "%.1f mm".format(it) } ?: "N/D"}",
                                    observationDate = d,
                                    referencePeriodStart = d,
                                    referencePeriodEnd = d,
                                    publicationDate = null,
                                    retrievalDate = retrieved,
                                    lastVerificationDate = retrieved,
                                    validFrom = d,
                                    validUntil = d,
                                    latitude = config.centerLat,
                                    longitude = config.centerLon,
                                    geometry = "POINT(${config.centerLon} ${config.centerLat})",
                                    coordinateReferenceSystem = "EPSG:4326",
                                    spatialAccuracy = "Griglia meteorologica comunale",
                                    locationPrecision = LocationPrecision.QUARTIERE.name,
                                    measurementUnit = "°C",
                                    originalValue = tmax.toString(),
                                    normalizedValue = tmax,
                                    extractionMethod = "Open-Meteo Daily Series",
                                    verificationStatus = VerificationStatus.IN_VERIFICA.name,
                                    evidenceType = EvidenceType.ASSOCIAZIONE.name,
                                    observationKind = ObservationKind.INDICATORE_DERIVATO.name,
                                    uncertaintyDescription = "Temperatura aria 2m; non sostituisce LST termica satellitare.",
                                    dataLicense = "CC BY 4.0",
                                    responsibleAuthority = "Open-Meteo",
                                    relatedDocuments = null,
                                    supersededBy = null,
                                    privacyClassification = "PUBBLICO"
                                )
                            )
                        }
                    }
                }
                if (validDays > 0 && lastDate != null) {
                    val waterBalance = totalPrecip - totalEt0
                    obsList.add(
                        ObservationEntity(
                            recordId = "DROUGHT_BAL_${firstDate}_$lastDate",
                            municipalityCode = config.istatCode,
                            moduleId = 20,
                            sourceId = sourceId,
                            sourceUrl = url,
                            sourceDocumentId = "et0_balance_$lastDate",
                            documentHash = hash,
                            sourcePage = null,
                            evidenceExcerpt = "Bilancio idrico climatico derivato (solo $validDays giorni con entrambe le misure 2026): Pioggia ${"%.1f".format(totalPrecip)} mm − ET0 FAO ${"%.1f".format(totalEt0)} mm = ${"%.1f".format(waterBalance)} mm",
                            observationDate = lastDate,
                            referencePeriodStart = firstDate,
                            referencePeriodEnd = lastDate,
                            publicationDate = null,
                            retrievalDate = retrieved,
                            lastVerificationDate = retrieved,
                            validFrom = firstDate,
                            validUntil = lastDate,
                            latitude = config.centerLat,
                            longitude = config.centerLon,
                            geometry = "POINT(${config.centerLon} ${config.centerLat})",
                            coordinateReferenceSystem = "EPSG:4326",
                            spatialAccuracy = "Area comunale Canicattì",
                            locationPrecision = LocationPrecision.QUARTIERE.name,
                            measurementUnit = "mm (P - ET0)",
                            originalValue = "%.2f".format(waterBalance),
                            normalizedValue = waterBalance,
                            extractionMethod = "Indicatore derivato P - ET0 FAO",
                            verificationStatus = VerificationStatus.IN_VERIFICA.name,
                            evidenceType = EvidenceType.ASSOCIAZIONE.name,
                            observationKind = ObservationKind.INDICATORE_DERIVATO.name,
                            uncertaintyDescription = "Indicatore agroclimatico derivato; verificare con bollettini siccità Autorità di Bacino Sicilia.",
                            dataLicense = "CC BY 4.0",
                            responsibleAuthority = "Open-Meteo",
                            relatedDocuments = null,
                            supersededBy = null,
                            privacyClassification = "PUBBLICO"
                        )
                    )
                }
            }

            ConnectorResult(
                sourceId = sourceId,
                status = if (obsList.isNotEmpty()) SourceStatus.OPERATIVA else SourceStatus.DATI_2026_ASSENTI,
                httpCode = code,
                observations = obsList,
                rejectedNon2026Count = rejected,
                responseHash = hash
            )
        } catch (e: Exception) {
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.NON_RAGGIUNGIBILE,
                httpCode = null,
                errorMessage = e.localizedMessage ?: "Errore connessione Open-Meteo"
            )
        }
    }

    /**
     * 3. Copernicus CAMS Air Quality 2026 (Module 15)
     */
    suspend fun fetchAirQuality2026(config: MunicipalityConfig): ConnectorResult {
        val sourceId = "SRC_OPENMETEO_AQ"
        val url = "https://air-quality-api.open-meteo.com/v1/air-quality" +
            "?latitude=${config.centerLat}&longitude=${config.centerLon}" +
            "&current=pm10,pm2_5,nitrogen_dioxide,ozone,european_aqi&timezone=Europe%2FRome"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "XilonCivitasAI-Canicatti-2026/1.0")
                .get()
                .build()
            val (code, body) = executeWithBackoff(req)
            if (code !in 200..299 || body.isNullOrBlank()) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.NON_RAGGIUNGIBILE,
                    httpCode = code,
                    errorMessage = "HTTP ${code ?: "timeout"} da Copernicus CAMS Air Quality"
                )
            }
            val hash = IntegrityGuard.sha256(body)
            val retrieved = nowRomeIso()
            val current = JSONObject(body).optJSONObject("current")
            val time = current?.optString("time", "") ?: ""
            if (!IntegrityGuard.isStrictly2026(time)) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.DATI_2026_ASSENTI,
                    httpCode = code,
                    rejectedNon2026Count = 1,
                    responseHash = hash
                )
            }
            val pm10 = current?.optDouble("pm10")?.takeIf { !it.isNaN() }
            val pm25 = current?.optDouble("pm2_5")?.takeIf { !it.isNaN() }
            val no2 = current?.optDouble("nitrogen_dioxide")?.takeIf { !it.isNaN() }
            val o3 = current?.optDouble("ozone")?.takeIf { !it.isNaN() }
            val eaqi = current?.optDouble("european_aqi")?.takeIf { !it.isNaN() }

            val obs = ObservationEntity(
                recordId = "AQ_CAMS_${time.replace(":", "")}",
                municipalityCode = config.istatCode,
                moduleId = 15,
                sourceId = sourceId,
                sourceUrl = url,
                sourceDocumentId = "cams_$time",
                documentHash = hash,
                sourcePage = null,
                evidenceExcerpt = "Qualità aria Copernicus CAMS: EAQI ${eaqi?.toInt() ?: "N/D"} | PM10 ${pm10 ?: "N/D"} µg/m³ | PM2.5 ${pm25 ?: "N/D"} µg/m³ | NO2 ${no2 ?: "N/D"} µg/m³ | O3 ${o3 ?: "N/D"} µg/m³",
                observationDate = time,
                referencePeriodStart = time,
                referencePeriodEnd = time,
                publicationDate = null,
                retrievalDate = retrieved,
                lastVerificationDate = retrieved,
                validFrom = time,
                validUntil = null,
                latitude = config.centerLat,
                longitude = config.centerLon,
                geometry = "POINT(${config.centerLon} ${config.centerLat})",
                coordinateReferenceSystem = "EPSG:4326",
                spatialAccuracy = "Griglia europea Copernicus CAMS ~10 km",
                locationPrecision = LocationPrecision.QUARTIERE.name,
                measurementUnit = "µg/m³ (PM10)",
                originalValue = pm10?.toString(),
                normalizedValue = pm10,
                extractionMethod = "Copernicus CAMS JSON API",
                verificationStatus = VerificationStatus.IN_VERIFICA.name,
                evidenceType = EvidenceType.ASSOCIAZIONE.name,
                observationKind = ObservationKind.INDICATORE_DERIVATO.name,
                uncertaintyDescription = "Modello regionale assimilato CAMS; non sostituisce centraline certificate ARPA Sicilia.",
                dataLicense = "CC BY 4.0",
                responsibleAuthority = "Copernicus CAMS / ARPA Sicilia",
                relatedDocuments = null,
                supersededBy = null,
                privacyClassification = "PUBBLICO"
            )
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.OPERATIVA,
                httpCode = code,
                observations = listOf(obs),
                responseHash = hash
            )
        } catch (e: Exception) {
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.NON_RAGGIUNGIBILE,
                httpCode = null,
                errorMessage = e.localizedMessage ?: "Errore connessione Air Quality"
            )
        }
    }

    /**
     * 4. Copernicus Data Space Ecosystem (CDSE) Real 2026 Sentinel-2 Catalog (Modules 18, 19, 20, 21, 23, 27)
     */
    suspend fun fetchCopernicusSentinel2026(config: MunicipalityConfig): ConnectorResult {
        val sourceId = "SRC_COPERNICUS_CDSE"
        val wkt = config.municipalBbox.toWktPolygon()
        val filter = "Collection/Name eq 'SENTINEL-2' and OData.CSC.Intersects(area=geography'SRID=4326;$wkt') and ContentDate/Start gt 2026-01-01T00:00:00.000Z"
        val encodedFilter = URLEncoder.encode(filter, "UTF-8")
        val url = "https://catalogue.dataspace.copernicus.eu/odata/v1/Products?\$filter=$encodedFilter&\$orderby=ContentDate/Start%20desc&\$top=10&\$expand=Attributes"
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "XilonCivitasAI-Canicatti-2026/1.0")
                .get()
                .build()
            val (code, body) = executeWithBackoff(req)
            if (code !in 200..299 || body.isNullOrBlank()) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.NON_RAGGIUNGIBILE,
                    httpCode = code,
                    errorMessage = "HTTP ${code ?: "timeout"} da Copernicus CDSE"
                )
            }
            val hash = IntegrityGuard.sha256(body)
            val retrieved = nowRomeIso()
            val items = JSONObject(body).optJSONArray("value")
            val products = mutableListOf<SatelliteProductEntity>()
            val obsList = mutableListOf<ObservationEntity>()
            var rejected = 0

            if (items != null) {
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val name = obj.optString("Name", "")
                    val contentDate = obj.optJSONObject("ContentDate")
                    val startIso = contentDate?.optString("Start", "") ?: ""
                    if (!IntegrityGuard.isStrictly2026(startIso)) {
                        rejected++
                        continue
                    }
                    var cloudCover: Double? = null
                    val attrs = obj.optJSONArray("Attributes")
                    if (attrs != null) {
                        for (a in 0 until attrs.length()) {
                            val attr = attrs.optJSONObject(a) ?: continue
                            if (attr.optString("Name") == "cloudCover") {
                                cloudCover = attr.optDouble("Value").takeIf { !it.isNaN() }
                            }
                        }
                    }
                    val prodId = obj.optString("Id", name)
                    products.add(
                        SatelliteProductEntity(
                            productId = name.ifBlank { prodId },
                            municipalityCode = config.istatCode,
                            collectionName = "SENTINEL-2 L2A/L1C",
                            acquisitionDateIso = startIso,
                            cloudCoverPercent = cloudCover,
                            resolutionMeters = 10,
                            processingMethod = "Maschera nuvole SCL + correzione atmosferica Sen2Cor; indici spettrali NDVI/NDWI/NDMI/NBR/dNBR solo tra acquisizioni 2026.",
                            supportedIndices = "NDVI, NDWI, NDMI, NBR, dNBR",
                            limitationNotice = "Risoluzione 10m/20m: NON idonea a rilevare buche stradali, crepe strutturali o perdite su tubazioni. Anomalie != diagnosi certa.",
                            sourceUrl = "https://catalogue.dataspace.copernicus.eu/odata/v1/Products($prodId)",
                            documentHash = hash,
                            retrievalDateIso = retrieved
                        )
                    )
                    if (i < 3) {
                        obsList.add(
                            ObservationEntity(
                                recordId = "SAT_S2_${prodId.take(24)}",
                                municipalityCode = config.istatCode,
                                moduleId = 18,
                                sourceId = sourceId,
                                sourceUrl = "https://catalogue.dataspace.copernicus.eu/odata/v1/Products($prodId)",
                                sourceDocumentId = name,
                                documentHash = hash,
                                sourcePage = null,
                                evidenceExcerpt = "Acquisizione Sentinel-2 2026: $name | Copertura nuvolosa: ${cloudCover?.let { "%.1f%%".format(it) } ?: "N/D"} | Risoluzione 10m",
                                observationDate = startIso,
                                referencePeriodStart = startIso,
                                referencePeriodEnd = startIso,
                                publicationDate = startIso,
                                retrievalDate = retrieved,
                                lastVerificationDate = retrieved,
                                validFrom = startIso,
                                validUntil = null,
                                latitude = config.centerLat,
                                longitude = config.centerLon,
                                geometry = wkt,
                                coordinateReferenceSystem = "EPSG:4326",
                                spatialAccuracy = "10m (bande B02/B03/B04/B08) / 20m (SWIR)",
                                locationPrecision = LocationPrecision.QUARTIERE.name,
                                measurementUnit = "% cloudCover",
                                originalValue = cloudCover?.toString(),
                                normalizedValue = cloudCover,
                                extractionMethod = "Copernicus CDSE OData v1 API",
                                verificationStatus = VerificationStatus.CONFERMATO.name,
                                evidenceType = EvidenceType.CAUSA_DIMOSTRATA.name,
                                observationKind = ObservationKind.METADATO_SATELLITARE.name,
                                uncertaintyDescription = "Elaborazione bande spettrali richiede download GeoTIFF/Sen2Cor; solo metadati prodotto verificati su mobile.",
                                dataLicense = "Copernicus Open License",
                                responsibleAuthority = "ESA / Copernicus EU",
                                relatedDocuments = null,
                                supersededBy = null,
                                privacyClassification = "PUBBLICO"
                            )
                        )
                    }
                }
            }
            ConnectorResult(
                sourceId = sourceId,
                status = if (products.isNotEmpty()) SourceStatus.OPERATIVA else SourceStatus.DATI_2026_ASSENTI,
                httpCode = code,
                observations = obsList,
                satelliteProducts = products,
                rejectedNon2026Count = rejected,
                responseHash = hash
            )
        } catch (e: Exception) {
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.NON_RAGGIUNGIBILE,
                httpCode = null,
                errorMessage = e.localizedMessage ?: "Errore connessione Copernicus CDSE"
            )
        }
    }

    /**
     * 5. OpenStreetMap Overpass Real GIS Vector Features for Canicattì (ISTAT 084011)
     */
    suspend fun fetchOverpassGisFeatures(config: MunicipalityConfig): ConnectorResult {
        val sourceId = "SRC_OSM_OVERPASS"
        val query = """
            [out:json][timeout:18];
            (
              node["amenity"~"school|hospital|clinic|townhall|police|fire_station"](37.335,13.820,37.382,13.878);
              way["amenity"~"school|hospital|clinic|townhall"](37.335,13.820,37.382,13.878);
              node["railway"="station"](37.335,13.820,37.382,13.878);
              node["man_made"~"water_tower|reservoir_covered|water_works"](37.320,13.800,37.395,13.895);
              way["highway"~"primary|secondary|tertiary"](37.345,13.830,37.375,13.868);
            );
            out center 60;
        """.trimIndent()
        return try {
            val formBody = ("data=" + URLEncoder.encode(query, "UTF-8"))
                .toRequestBody("application/x-www-form-urlencoded".toMediaType())
            val req = Request.Builder()
                .url("https://overpass-api.de/api/interpreter")
                .header("User-Agent", "XilonCivitasAI-Canicatti-2026/1.0")
                .post(formBody)
                .build()
            val (code, body) = executeWithBackoff(req, maxRetries = 1)
            if (code !in 200..299 || body.isNullOrBlank()) {
                return ConnectorResult(
                    sourceId = sourceId,
                    status = SourceStatus.PARZIALMENTE_DISPONIBILE,
                    httpCode = code,
                    errorMessage = "Overpass HTTP ${code ?: "timeout"}"
                )
            }
            val hash = IntegrityGuard.sha256(body)
            val retrieved = nowRomeIso()
            val elements = JSONObject(body).optJSONArray("elements")
            val gisFeatures = mutableListOf<GisFeatureEntity>()

            if (elements != null) {
                for (i in 0 until elements.length()) {
                    val el = elements.optJSONObject(i) ?: continue
                    val tags = el.optJSONObject("tags") ?: continue
                    val center = el.optJSONObject("center")
                    val lat = el.optDouble("lat").takeIf { !it.isNaN() }
                        ?: center?.optDouble("lat")?.takeIf { !it.isNaN() }
                    val lon = el.optDouble("lon").takeIf { !it.isNaN() }
                        ?: center?.optDouble("lon")?.takeIf { !it.isNaN() }
                    if (!IntegrityGuard.isValidCoordinate(lat, lon, config.municipalBbox)) continue

                    val amenity = tags.optString("amenity", "")
                    val highway = tags.optString("highway", "")
                    val manMade = tags.optString("man_made", "")
                    val railway = tags.optString("railway", "")
                    val layerType = when {
                        amenity == "school" -> "SCUOLA"
                        amenity == "hospital" || amenity == "clinic" -> "SANITA"
                        amenity == "townhall" || amenity == "police" || amenity == "fire_station" -> "ISTITUZIONE"
                        manMade.isNotBlank() -> "IDRICO"
                        railway == "station" -> "FERROVIA"
                        highway.isNotBlank() -> "STRADA"
                        else -> "TERRITORIO"
                    }
                    val name = IntegrityGuard.sanitizeExternalText(
                        tags.optString("name", "$layerType OSM #${el.optLong("id")}"),
                        120
                    )
                    // Rule 5: 3D ONLY with measured/explicit height; otherwise strictly 2D footprint
                    val measuredHeight = tags.optString("height", "")
                        .replace("m", "", ignoreCase = true)
                        .trim()
                        .toDoubleOrNull()
                    gisFeatures.add(
                        GisFeatureEntity(
                            featureId = "OSM_${el.optString("type")}_${el.optLong("id")}",
                            municipalityCode = config.istatCode,
                            layerType = layerType,
                            name = name,
                            latitude = lat!!,
                            longitude = lon!!,
                            heightMetersVerified = measuredHeight,
                            geometryMode = if (measuredHeight != null) "3D_ALTEZZA_VERIFICATA" else "2D_IMPRONTA",
                            sourceId = sourceId,
                            retrievalDateIso = retrieved
                        )
                    )
                }
            }
            ConnectorResult(
                sourceId = sourceId,
                status = if (gisFeatures.isNotEmpty()) SourceStatus.OPERATIVA else SourceStatus.VERIFICA_NECESSARIA,
                httpCode = code,
                gisFeatures = gisFeatures,
                responseHash = hash
            )
        } catch (e: Exception) {
            ConnectorResult(
                sourceId = sourceId,
                status = SourceStatus.NON_RAGGIUNGIBILE,
                httpCode = null,
                errorMessage = e.localizedMessage ?: "Errore Overpass GIS"
            )
        }
    }

    /**
     * 6. Institutional Portal Reachability Probe + Defensive 2026 Notice Detection
     */
    suspend fun probeInstitutionalPortal(
        source: DataSourceDefinition,
        config: MunicipalityConfig
    ): ConnectorResult {
        return try {
            val req = Request.Builder()
                .url(source.url)
                .header("User-Agent", "XilonCivitasAI-Canicatti-2026/1.0")
                .get()
                .build()
            val (code, body) = executeWithBackoff(req, maxRetries = 1)
            val retrieved = nowRomeIso()
            val hash = body?.let { IntegrityGuard.sha256(it.take(32_000)) }

            when {
                code == 401 || code == 403 -> ConnectorResult(
                    sourceId = source.sourceId,
                    status = SourceStatus.ACCESSO_RISERVATO,
                    httpCode = code,
                    responseHash = hash,
                    errorMessage = "Accesso HTTP $code — richiesto accreditamento o import istituzionale."
                )
                code in 200..299 && !body.isNullOrBlank() -> {
                    ConnectorResult(
                        sourceId = source.sourceId,
                        status = SourceStatus.VERIFICA_NECESSARIA,
                        httpCode = code,
                        responseHash = hash,
                        errorMessage = "Portale raggiungibile; nessun atto 2026 verificato automaticamente."
                    )
                }
                else -> ConnectorResult(
                    sourceId = source.sourceId,
                    status = SourceStatus.NON_RAGGIUNGIBILE,
                    httpCode = code,
                    errorMessage = "HTTP ${code ?: "nessuna risposta"}"
                )
            }
        } catch (e: Exception) {
            ConnectorResult(
                sourceId = source.sourceId,
                status = SourceStatus.NON_RAGGIUNGIBILE,
                httpCode = null,
                errorMessage = e.localizedMessage ?: "Errore rete"
            )
        }
    }
}
