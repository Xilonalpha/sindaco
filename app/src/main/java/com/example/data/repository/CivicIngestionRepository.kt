package com.example.data.repository

import com.example.core.integrity.MunicipalityConfig
import com.example.core.integrity.MunicipalityRegistry
import com.example.data.local.CivicDao
import com.example.data.local.GisFeatureEntity
import com.example.data.local.IngestionJobEntity
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.data.local.SourceStatusEntity
import com.example.data.remote.ConnectorResult
import com.example.data.remote.RealCivicConnectors
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.CivicModuleDefinition
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.LocationPrecision
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.ModuleOperationalStatus
import com.example.domain.model.SourceStatus
import com.example.domain.model.UrbanProblemDoc
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class CivicIngestionRepository(
    private val dao: CivicDao,
    private val connectors: RealCivicConnectors = RealCivicConnectors(),
    val config: MunicipalityConfig = MunicipalityRegistry.CANICATTI_084011
) {
    private val romeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        .withZone(ZoneId.of(config.timeZoneId))

    val observations: Flow<List<ObservationEntity>> = dao.observeAllObservations()
    val sourceStatuses: Flow<List<SourceStatusEntity>> = dao.observeSourceStatuses()
    val recentJobs: Flow<List<IngestionJobEntity>> = dao.observeRecentJobs()
    val satelliteProducts: Flow<List<SatelliteProductEntity>> = dao.observeSatelliteProducts()
    val gisFeatures: Flow<List<GisFeatureEntity>> = dao.observeGisFeatures()

    /**
     * Executes real 2026 online ingestion across open APIs & Italian institutional portals.
     * Persists verified 2026 observations, provenance hashes, job logs, and honest source states.
     */
    suspend fun syncAllReal2026Sources(): SyncSummary = coroutineScope {
        val startedIso = romeFormatter.format(Instant.now())

        val primaryJobs = listOf(
            async { connectors.fetchIngvSeismic2026(config) },
            async { connectors.fetchOpenMeteoWeather2026(config) },
            async { connectors.fetchAirQuality2026(config) },
            async { connectors.fetchCopernicusSentinel2026(config) },
            async { connectors.fetchOverpassGisFeatures(config) }
        )

        val portalSources = ModuleCatalog.allSources.filter {
            it.sourceId !in setOf(
                "SRC_INGV_FDSNWS",
                "SRC_OPENMETEO_WEATHER",
                "SRC_OPENMETEO_AQ",
                "SRC_COPERNICUS_CDSE",
                "SRC_OSM_OVERPASS",
                "SRC_CITIZEN_PORTAL"
            )
        }
        val portalJobs = portalSources.map { src ->
            async { connectors.probeInstitutionalPortal(src, config) }
        }

        val allResults = (primaryJobs + portalJobs).awaitAll()
        val finishedIso = romeFormatter.format(Instant.now())

        var importedObs = 0
        var importedSat = 0
        var importedGis = 0
        var rejectedTotal = 0
        var operationalCount = 0

        for (res in allResults) {
            persistResult(res, startedIso, finishedIso)
            importedObs += res.observations.size
            importedSat += res.satelliteProducts.size
            importedGis += res.gisFeatures.size
            rejectedTotal += res.rejectedNon2026Count
            if (res.status == SourceStatus.OPERATIVA) operationalCount++
        }

        // Citizen portal is always backed by authenticated Firestore
        dao.upsertSourceStatus(
            SourceStatusEntity(
                sourceId = "SRC_CITIZEN_PORTAL",
                status = SourceStatus.VERIFICA_NECESSARIA.name,
                httpCode = null,
                lastCheckIso = finishedIso,
                lastSuccessIso = null,
                nextScheduledIso = romeFormatter.format(Instant.now().plusSeconds(3600)),
                eligibleRecordCount = 0,
                lastError = null,
                responseHash = null
            )
        )

        SyncSummary(
            finishedAtIso = finishedIso,
            operationalSources = operationalCount,
            totalSourcesChecked = allResults.size + 1,
            observationsImported = importedObs,
            satelliteProductsImported = importedSat,
            gisFeaturesImported = importedGis,
            rejectedNon2026 = rejectedTotal
        )
    }

    private suspend fun persistResult(
        res: ConnectorResult,
        startedIso: String,
        finishedIso: String
    ) {
        if (res.observations.isNotEmpty()) {
            dao.upsertObservations(res.observations)
        }
        if (res.satelliteProducts.isNotEmpty()) {
            dao.upsertSatelliteProducts(res.satelliteProducts)
        }
        if (res.gisFeatures.isNotEmpty()) {
            dao.upsertGisFeatures(res.gisFeatures)
        }
        val sourceDef = ModuleCatalog.sourceById(res.sourceId)
        val freqMin = sourceDef?.allowedFrequencyMinutes ?: 360
        val nextIso = romeFormatter.format(Instant.now().plusSeconds(freqMin * 60L))
        val count = res.observations.size + res.satelliteProducts.size + res.gisFeatures.size

        dao.upsertSourceStatus(
            SourceStatusEntity(
                sourceId = res.sourceId,
                status = res.status.name,
                httpCode = res.httpCode,
                lastCheckIso = finishedIso,
                lastSuccessIso = if (res.status == SourceStatus.OPERATIVA || res.status == SourceStatus.PARZIALMENTE_DISPONIBILE) finishedIso else null,
                nextScheduledIso = nextIso,
                eligibleRecordCount = count,
                lastError = res.errorMessage,
                responseHash = res.responseHash
            )
        )

        dao.insertJob(
            IngestionJobEntity(
                jobId = "JOB_${res.sourceId}_${UUID.randomUUID().toString().take(8)}",
                sourceId = res.sourceId,
                startedAtIso = startedIso,
                finishedAtIso = finishedIso,
                status = res.status.name,
                recordsImported = count,
                recordsRejectedNon2026 = res.rejectedNon2026Count,
                errorMessage = res.errorMessage
            )
        )
    }

    /**
     * Computes honest operational status for each of the 40 modules from real 2026 evidence.
     */
    fun computeModuleStatus(
        module: CivicModuleDefinition,
        observations: List<ObservationEntity>,
        satellites: List<SatelliteProductEntity>,
        gisFeatures: List<GisFeatureEntity>,
        problems: List<UrbanProblemDoc>,
        citizenReports: List<CitizenReportDoc>,
        imports: List<InstitutionalImportDoc>,
        statuses: Map<String, SourceStatusEntity>
    ): ModuleOperationalStatus {
        val modObs = observations.count { it.moduleId == module.id && it.municipalityCode == config.istatCode && it.sourceId in module.sourceIds && com.example.core.integrity.IntegrityGuard.isStrictly2026(it.observationDate) }
        val confirmed = observations.any { it.moduleId == module.id && it.municipalityCode == config.istatCode && it.sourceId in module.sourceIds && com.example.core.integrity.IntegrityGuard.isStrictly2026(it.observationDate) && it.verificationStatus == "CONFERMATO" && it.observationKind == "MISURAZIONE_DIRETTA" && it.documentHash.matches(Regex("[a-fA-F0-9]{64}")) && it.supersededBy == null }
        val modImports = imports.count { it.moduleId.toInt() == module.id }
        val modProblems = problems.count { it.moduleId.toInt() == module.id }
        val hasSat = module.sourceIds.contains("SRC_COPERNICUS_CDSE") && satellites.isNotEmpty()
        val hasGis = module.sourceIds.contains("SRC_OSM_OVERPASS") && gisFeatures.isNotEmpty()
        val hasCitizen = module.id == 39 && citizenReports.isNotEmpty()
        val anyOperational = module.sourceIds.any { statuses[it]?.status == SourceStatus.OPERATIVA.name }
        val anyPartial = module.sourceIds.any { statuses[it]?.status == SourceStatus.PARZIALMENTE_DISPONIBILE.name }

        return when {
            confirmed ->
                ModuleOperationalStatus.VERIFICATO_CON_DATI_REALI_2026
            modObs > 0 || modImports > 0 || hasSat || hasCitizen || hasGis || modProblems > 0 || anyOperational || anyPartial ->
                ModuleOperationalStatus.PARZIALMENTE_OPERATIVO
            statuses.isEmpty() ->
                ModuleOperationalStatus.IMPLEMENTATO
            else ->
                ModuleOperationalStatus.IN_ATTESA_DI_ACCESSO_AI_DATI
        }
    }

    /**
     * Deterministic Data Quality & Gaps Auditor (Section 13 & Section 20).
     */
    fun auditDataQuality(
        observations: List<ObservationEntity>,
        sourceStatuses: List<SourceStatusEntity>,
        problems: List<UrbanProblemDoc>,
        imports: List<InstitutionalImportDoc>
    ): List<DataQualityIssue> {
        val nowIso = romeFormatter.format(Instant.now())
        val issues = mutableListOf<DataQualityIssue>()

        if (sourceStatuses.isEmpty()) {
            issues.add(
                DataQualityIssue(
                    id = "DQ_NO_SYNC",
                    severity = "ALTA",
                    moduleId = null,
                    sourceId = null,
                    title = "Sincronizzazione fonti 2026 non ancora eseguita",
                    description = "Avviare 'Sincronizza 2026' per interrogare in tempo reale INGV, Open-Meteo, Copernicus CDSE, Overpass OSM e portali istituzionali.",
                    detectedAtIso = nowIso
                )
            )
        }

        sourceStatuses.filter {
            it.status == SourceStatus.NON_RAGGIUNGIBILE.name ||
                it.status == SourceStatus.ACCESSO_RISERVATO.name ||
                it.status == SourceStatus.DATI_2026_ASSENTI.name
        }.forEach { src ->
            val def = ModuleCatalog.sourceById(src.sourceId)
            issues.add(
                DataQualityIssue(
                    id = "DQ_SRC_${src.sourceId}",
                    severity = if (src.status == SourceStatus.ACCESSO_RISERVATO.name) "MEDIA" else "ALTA",
                    moduleId = def?.moduleIds?.firstOrNull(),
                    sourceId = src.sourceId,
                    title = "${def?.name ?: src.sourceId}: ${src.status.replace('_', ' ')}",
                    description = src.lastError ?: "Dato 2026 non disponibile — verifica necessaria o import istituzionale CSV/JSON.",
                    detectedAtIso = src.lastCheckIso ?: nowIso
                )
            )
        }

        val unknownGeo = problems.count { it.safeLocationPrecision() == LocationPrecision.SCONOSCIUTA }
        if (unknownGeo > 0) {
            issues.add(
                DataQualityIssue(
                    id = "DQ_UNKNOWN_GEO",
                    severity = "MEDIA",
                    moduleId = null,
                    sourceId = null,
                    title = "$unknownGeo criticità senza coordinate verificate",
                    description = "Conformemente alla Regola 5, gli incidenti a localizzazione sconosciuta non vengono collocati al centro città e richiedono sopralluogo/georeferenziazione.",
                    detectedAtIso = nowIso
                )
            )
        }

        val modulesWithNo2026Records = ModuleCatalog.allModules.count { m ->
            observations.none { it.moduleId == m.id } && imports.none { it.moduleId.toInt() == m.id }
        }
        if (modulesWithNo2026Records > 0) {
            issues.add(
                DataQualityIssue(
                    id = "DQ_COVERAGE_GAPS",
                    severity = "MEDIA",
                    moduleId = null,
                    sourceId = null,
                    title = "$modulesWithNo2026Records / 40 moduli in attesa di dati o import istituzionale 2026",
                    description = "I moduli con accesso non pubblico (es. SCADA AICA, Bilancio BDAP analitico, OSL, Catasto, Anagrafe) richiedono import autorizzato CSV/JSON o credenziali ente.",
                    detectedAtIso = nowIso
                )
            )
        }

        return issues
    }
}

data class SyncSummary(
    val finishedAtIso: String,
    val operationalSources: Int,
    val totalSourcesChecked: Int,
    val observationsImported: Int,
    val satelliteProductsImported: Int,
    val gisFeaturesImported: Int,
    val rejectedNon2026: Int
)
