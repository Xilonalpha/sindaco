package com.example.core.integrity

/**
 * Multi-municipality configuration decoupled by ISTAT code (Section 22).
 * No street names, incidents, or municipality constants are hardcoded into the analytical engine.
 */
data class GeoBoundingBox(
    val minLat: Double,
    val maxLat: Double,
    val minLon: Double,
    val maxLon: Double
) {
    fun contains(lat: Double, lon: Double): Boolean =
        lat in minLat..maxLat && lon in minLon..maxLon

    fun toWktPolygon(): String =
        "POLYGON(($minLon $minLat,$maxLon $minLat,$maxLon $maxLat,$minLon $maxLat,$minLon $minLat))"
}

data class MunicipalityConfig(
    val istatCode: String,
    val name: String,
    val province: String,
    val region: String,
    val country: String,
    val timeZoneId: String,
    val referenceYear: Int,
    val centerLat: Double,
    val centerLon: Double,
    val municipalBbox: GeoBoundingBox,
    val seismicMonitorBbox: GeoBoundingBox,
    val officialPortalUrl: String,
    val alboPretorioUrl: String,
    val waterUtilityName: String,
    val waterUtilityUrl: String,
    val waterEmergencyPhone: String,
    val knownReservoirs: List<String>,
    val wasteAuthority: String,
    val provincialAuthority: String,
    val healthAuthority: String,
    val basinAuthority: String
)

object MunicipalityRegistry {
    val CANICATTI_084011 = MunicipalityConfig(
        istatCode = "084011",
        name = "Canicattì",
        province = "Agrigento",
        region = "Sicilia",
        country = "Italia",
        timeZoneId = "Europe/Rome",
        referenceYear = 2026,
        centerLat = 37.3596,
        centerLon = 13.8485,
        municipalBbox = GeoBoundingBox(
            minLat = 37.2700,
            maxLat = 37.4350,
            minLon = 13.7550,
            maxLon = 13.9450
        ),
        seismicMonitorBbox = GeoBoundingBox(
            minLat = 37.1500,
            maxLat = 37.5800,
            minLon = 13.5500,
            maxLon = 14.1500
        ),
        officialPortalUrl = "https://www.comune.canicatti.ag.it/it",
        alboPretorioUrl = "https://www.comune.canicatti.ag.it/it/page/documento-albo-pretorio",
        waterUtilityName = "AICA — Azienda Idrica Comuni Agrigentini",
        waterUtilityUrl = "https://www.aicaonline.it/",
        waterEmergencyPhone = "800 600 309",
        knownReservoirs = listOf("Madonna Rocca", "Bastianella", "Santo Spirito"),
        wasteAuthority = "SRR ATO 4 Agrigento Est",
        provincialAuthority = "Libero Consorzio Comunale di Agrigento",
        healthAuthority = "ASP Agrigento",
        basinAuthority = "Autorità di Bacino del Distretto Idrografico della Sicilia"
    )
}
