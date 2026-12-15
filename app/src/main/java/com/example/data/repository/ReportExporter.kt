package com.example.data.repository

import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityConfig
import com.example.data.local.GisFeatureEntity
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.data.local.SourceStatusEntity
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.InterventionDoc
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Generates verifiable Italian Mayor Dossiers and open data exports (Section 16):
 * Markdown Dossier, VERIFIED_DATASET_2026 JSON, CSV, and GeoJSON.
 * Never fabricates missing numbers or transmits official acts without authorization.
 */
object ReportExporter {

    private val romeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        .withZone(ZoneId.of("Europe/Rome"))

    private fun jStr(v: String?): String {
        if (v == null) return "null"
        val escaped = buildString(v.length + 2) {
            append('"')
            for (ch in v) {
                when (ch) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\b' -> append("\\b")
                    '\u000C' -> append("\\f")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
                }
            }
            append('"')
        }
        return escaped
    }

    private fun jNum(v: Number?): String = v?.toString() ?: "null"

    fun buildMayorDossierMarkdown(
        config: MunicipalityConfig,
        observations: List<ObservationEntity>,
        satellites: List<SatelliteProductEntity>,
        sourceStatuses: List<SourceStatusEntity>,
        problems: List<UrbanProblemDoc>,
        citizenReports: List<CitizenReportDoc>,
        interventions: List<InterventionDoc>,
        imports: List<InstitutionalImportDoc>,
        dataQualityIssues: List<DataQualityIssue>
    ): String {
        val nowIso = romeFormatter.format(Instant.now())
        val confirmed = problems.filter { it.safeVerificationStatus() == VerificationStatus.CONFERMATO }
        val inVer = problems.filter { it.safeVerificationStatus() == VerificationStatus.IN_VERIFICA }
        val sb = StringBuilder()
        sb.appendLine("# XILON CIVITAS AI — Dossier Operativo per il Sindaco (2026)")
        sb.appendLine("**Ente:** Comune di ${config.name} (${config.province}, ${config.region}) — Codice ISTAT `${config.istatCode}`")
        sb.appendLine("**Generato il:** `$nowIso` (`${config.timeZoneId}`)")
        sb.appendLine("**Principio metodologico:** Esclusivamente dati reali 2026; nessuna simulazione; dati mancanti indicati esplicitamente come *«${IntegrityGuard.MISSING_DATA_IT}»*.")
        sb.appendLine()
        sb.appendLine("## 1. Sintesi Esecutiva 2026")
        sb.appendLine("- Osservazioni reali 2026 ingestite: **${observations.size}**")
        sb.appendLine("- Acquisizioni satellitari Copernicus Sentinel-2 2026: **${satellites.size}**")
        sb.appendLine("- Criticità confermate: **${confirmed.size}** | In verifica: **${inVer.size}** | Totale registro: **${problems.size}**")
        sb.appendLine("- Segnalazioni cittadine registrate (non auto-confermate): **${citizenReports.size}**")
        sb.appendLine("- Interventi tracciati: **${interventions.size}** | Import istituzionali 2026: **${imports.size}**")
        sb.appendLine()
        sb.appendLine("## 2. Criticità Confermate e Priorità Documentate")
        if (problems.isEmpty()) {
            sb.appendLine("_Nessuna criticità registrata nel periodo 2026 — ${IntegrityGuard.MISSING_DATA_IT}._")
        } else {
            problems.forEach { p ->
                sb.appendLine("- **[${p.safePriorityClass().labelIt}]** ${p.title} — Stato: `${p.safeVerificationStatus().labelIt}` | Indirizzo: ${p.address} (`${p.safeLocationPrecision().labelIt}`) | Data: `${p.observationDate}` | Autorità: ${p.responsibleAuthority} | Costo doc.: ${p.documentedCostEur?.let { "€%.2f".format(it) } ?: "N/D"}")
            }
        }
        sb.appendLine()
        sb.appendLine("## 3. Ultime Osservazioni Reali 2026 (Provenienza SHA-256)")
        if (observations.isEmpty()) {
            sb.appendLine("_${IntegrityGuard.MISSING_DATA_IT}_")
        } else {
            observations.take(20).forEach { obs ->
                sb.appendLine("- `[M${obs.moduleId}]` `${obs.observationDate}` **${obs.responsibleAuthority}**: ${obs.evidenceExcerpt} (SHA-256: `${obs.documentHash.take(12)}` | URL: ${obs.sourceUrl})")
            }
        }
        sb.appendLine()
        sb.appendLine("## 4. Qualità dei Dati, Lacune e Accessi Istituzionali Necessari")
        dataQualityIssues.forEach { issue ->
            sb.appendLine("- **[${issue.severity}]** ${issue.title}: ${issue.description}")
        }
        sb.appendLine()
        sb.appendLine("## 5. Registro delle Fonti Verificate")
        sourceStatuses.forEach { s ->
            val def = ModuleCatalog.sourceById(s.sourceId)
            sb.appendLine("- **${def?.name ?: s.sourceId}** (`${s.status}`) — HTTP `${s.httpCode ?: "N/D"}` — Record 2026: `${s.eligibleRecordCount}` — Ultima verifica: `${s.lastCheckIso ?: "N/D"}`")
        }
        sb.appendLine()
        sb.appendLine("_Avvertenza: Documento di supporto decisionale. Non costituisce atto amministrativo ufficiale e non viene trasmesso automaticamente senza autorizzazione._")
        return sb.toString()
    }

    fun buildVerifiedDatasetJson(
        config: MunicipalityConfig,
        observations: List<ObservationEntity>,
        satellites: List<SatelliteProductEntity>,
        problems: List<UrbanProblemDoc>,
        sourceStatuses: List<SourceStatusEntity>
    ): String {
        val obsJson = observations.joinToString(",\n") { o ->
            """    {
      "recordId": ${jStr(o.recordId)},
      "moduleId": ${o.moduleId},
      "sourceId": ${jStr(o.sourceId)},
      "sourceUrl": ${jStr(o.sourceUrl)},
      "documentHash": ${jStr(o.documentHash)},
      "observationDate": ${jStr(o.observationDate)},
      "locationPrecision": ${jStr(o.locationPrecision)},
      "latitude": ${jNum(o.latitude)},
      "longitude": ${jNum(o.longitude)},
      "originalValue": ${jStr(o.originalValue)},
      "measurementUnit": ${jStr(o.measurementUnit)},
      "verificationStatus": ${jStr(o.verificationStatus)},
      "evidenceExcerpt": ${jStr(o.evidenceExcerpt)},
      "responsibleAuthority": ${jStr(o.responsibleAuthority)}
    }"""
        }

        val satJson = satellites.joinToString(",\n") { s ->
            """    {
      "productId": ${jStr(s.productId)},
      "collection": ${jStr(s.collectionName)},
      "acquisitionDate": ${jStr(s.acquisitionDateIso)},
      "cloudCoverPercent": ${jNum(s.cloudCoverPercent)},
      "resolutionMeters": ${s.resolutionMeters},
      "processingMethod": ${jStr(s.processingMethod)}
    }"""
        }

        val probJson = problems.joinToString(",\n") { p ->
            """    {
      "id": ${jStr(p.id)},
      "moduleId": ${p.moduleId},
      "title": ${jStr(p.title)},
      "address": ${jStr(p.address)},
      "locationPrecision": ${jStr(p.locationPrecision)},
      "latitude": ${jNum(p.latitude)},
      "longitude": ${jNum(p.longitude)},
      "verificationStatus": ${jStr(p.verificationStatus)},
      "priorityClass": ${jStr(p.priorityClass)},
      "observationDate": ${jStr(p.observationDate)},
      "responsibleAuthority": ${jStr(p.responsibleAuthority)}
    }"""
        }

        val srcJson = sourceStatuses.joinToString(",\n") { s ->
            """    {
      "sourceId": ${jStr(s.sourceId)},
      "status": ${jStr(s.status)},
      "httpCode": ${jNum(s.httpCode)},
      "eligibleRecordCount": ${s.eligibleRecordCount},
      "lastCheckIso": ${jStr(s.lastCheckIso)}
    }"""
        }

        return """{
  "platform": "XILON CIVITAS AI — Canicattì Digital Twin 2026",
  "municipalityCode": ${jStr(config.istatCode)},
  "municipalityName": ${jStr(config.name)},
  "referenceYear": 2026,
  "generatedAt": ${jStr(romeFormatter.format(Instant.now()))},
  "simulatedDataIncluded": false,
  "observations2026": [
$obsJson
  ],
  "satelliteProducts2026": [
$satJson
  ],
  "urbanProblems2026": [
$probJson
  ],
  "sourceRegistryStatus": [
$srcJson
  ]
}"""
    }

    fun buildGeoJsonExport(
        observations: List<ObservationEntity>,
        gisFeatures: List<GisFeatureEntity>,
        problems: List<UrbanProblemDoc>
    ): String {
        val features = mutableListOf<String>()
        problems.filter { it.latitude != null && it.longitude != null }.forEach { p ->
            features += """    {
      "type": "Feature",
      "geometry": { "type": "Point", "coordinates": [${p.longitude}, ${p.latitude}] },
      "properties": {
        "kind": "urban_problem",
        "id": ${jStr(p.id)},
        "title": ${jStr(p.title)},
        "status": ${jStr(p.verificationStatus)},
        "priority": ${jStr(p.priorityClass)},
        "precision": ${jStr(p.locationPrecision)},
        "observationDate": ${jStr(p.observationDate)}
      }
    }"""
        }
        observations.filter { it.latitude != null && it.longitude != null }.forEach { o ->
            features += """    {
      "type": "Feature",
      "geometry": { "type": "Point", "coordinates": [${o.longitude}, ${o.latitude}] },
      "properties": {
        "kind": "observation_2026",
        "recordId": ${jStr(o.recordId)},
        "moduleId": ${o.moduleId},
        "sourceId": ${jStr(o.sourceId)},
        "observationDate": ${jStr(o.observationDate)},
        "excerpt": ${jStr(o.evidenceExcerpt)}
      }
    }"""
        }
        gisFeatures.forEach { g ->
            features += """    {
      "type": "Feature",
      "geometry": { "type": "Point", "coordinates": [${g.longitude}, ${g.latitude}] },
      "properties": {
        "kind": "gis_feature",
        "layer": ${jStr(g.layerType)},
        "name": ${jStr(g.name)},
        "geometryMode": ${jStr(g.geometryMode)},
        "heightMetersVerified": ${jNum(g.heightMetersVerified)}
      }
    }"""
        }
        return """{
  "type": "FeatureCollection",
  "crs": "EPSG:4326",
  "features": [
${features.joinToString(",\n")}
  ]
}"""
    }

    fun buildProblemsCsv(problems: List<UrbanProblemDoc>): String {
        val sb = StringBuilder()
        sb.appendLine("id,municipalityCode,moduleId,title,address,locationPrecision,latitude,longitude,verificationStatus,priorityClass,responsibleAuthority,observationDate,documentedCostEur,affectedPopulation")
        problems.forEach { p ->
            fun esc(v: String?) = "\"${(v ?: "").replace("\"", "\"\"")}\""
            sb.appendLine(
                listOf(
                    esc(p.id),
                    esc(p.municipalityCode),
                    p.moduleId.toString(),
                    esc(p.title),
                    esc(p.address),
                    esc(p.locationPrecision),
                    p.latitude?.toString() ?: "",
                    p.longitude?.toString() ?: "",
                    esc(p.verificationStatus),
                    esc(p.priorityClass),
                    esc(p.responsibleAuthority),
                    esc(p.observationDate),
                    p.documentedCostEur?.toString() ?: "",
                    p.affectedPopulation?.toString() ?: ""
                ).joinToString(",")
            )
        }
        return sb.toString()
    }
}
