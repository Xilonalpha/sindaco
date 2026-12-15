package com.example.core.integrity

import com.example.domain.model.LocationPrecision
import com.example.domain.model.PriorityClass
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Core integrity & provenance rules enforcing strict 2026 non-simulation guarantees.
 * Strictly rejects non-2026 observations, fabricated dates, fabricated coordinates,
 * invalid media uploads, arbitrary scores, and prompt injection.
 */
object IntegrityGuard {

    const val MISSING_DATA_IT = "Dato 2026 non disponibile — verifica necessaria"
    const val MISSING_DATA_RO = "Date 2026 indisponibile — verificare necesară"
    const val MISSING_DATA_EN = "2026 data unavailable — verification required"

    const val PILOT_DISCLAIMER_IT =
        "Progetto pilota indipendente XilonDev — NON è un servizio ufficiale del Comune di Canicattì né integrato con sistemi AICA senza autorizzazione formale."

    const val REQUIRED_YEAR = 2026
    const val MAX_MEDIA_BYTES: Long = 5L * 1024L * 1024L // 5 MB strict server & client cap
    val ALLOWED_IMAGE_MIMES = setOf("image/jpeg", "image/png", "image/webp")

    private val ISO_2026_REGEX = Regex("^2026-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])(?:[T ].*)?$")
    private val ROME_ZONE: ZoneId = ZoneId.of("Europe/Rome")

    /**
     * Real device clock date in Europe/Rome — NEVER substitutes a fabricated fallback date.
     */
    fun realTodayRomeIso(): String = LocalDate.now(ROME_ZONE).toString()

    /**
     * Real device timestamp in Europe/Rome (ISO-8601 offset) — NEVER fabricated.
     */
    fun realNowRomeIso(): String =
        ZonedDateTime.now(ROME_ZONE).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

    /**
     * Real UTC timestamp (ISO-8601 instant).
     */
    fun realNowUtcIso(): String = Instant.now().toString()

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Validates that an observation or reference period belongs strictly to 2026.
     * Never conflates publicationDate with referencePeriod.
     */
    fun isStrictly2026(isoDate: String?): Boolean {
        if (isoDate.isNullOrBlank()) return false
        return ISO_2026_REGEX.matches(isoDate.trim())
    }

    /**
     * Validates real WGS84 coordinates.
     * Rejects (0.0, 0.0) null-island defaults and coordinates outside the allowed municipal boundary.
     */
    fun isValidCoordinate(
        lat: Double?,
        lon: Double?,
        allowedBbox: GeoBoundingBox? = null
    ): Boolean {
        if (lat == null || lon == null) return false
        if (lat.isNaN() || lon.isNaN() || lat.isInfinite() || lon.isInfinite()) return false
        if (lat == 0.0 && lon == 0.0) return false
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return false
        if (allowedBbox != null && !allowedBbox.contains(lat, lon)) return false
        return true
    }

    /**
     * Ensures unknown-location incidents are never placed at city-center fallback coordinates.
     */
    fun validatePrecisionAndCoords(
        precision: LocationPrecision,
        lat: Double?,
        lon: Double?,
        bbox: GeoBoundingBox
    ): Pair<Double?, Double?> {
        if (precision == LocationPrecision.SCONOSCIUTA) {
            return null to null
        }
        return if (isValidCoordinate(lat, lon, bbox)) lat to lon else null to null
    }

    /**
     * Validates MIME type and maximum byte size for uploaded/attached evidence photos.
     */
    fun isValidMediaUpload(mimeType: String?, fileSizeBytes: Long?): Boolean {
        if (mimeType == null || fileSizeBytes == null) return false
        return mimeType.lowercase() in ALLOWED_IMAGE_MIMES && fileSizeBytes in 1L..MAX_MEDIA_BYTES
    }

    /**
     * Haversine distance in meters between two WGS84 coordinates for spatio-temporal duplicate detection.
     */
    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusM = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * earthRadiusM * atan2(sqrt(a), sqrt(1 - a))
    }

    /**
     * Deterministic municipal prioritization (Section 11).
     * Uses documented factual criteria ONLY — zero arbitrary numeric scores.
     */
    fun classifyPriority(
        isOfficialEmergency: Boolean,
        publicSafetyRisk: Boolean,
        essentialServiceInterrupted: Boolean,
        criticalInfrastructureAffected: Boolean,
        hasDocumentedEvidence: Boolean,
        hasLegalDeadline: Boolean
    ): PriorityClass = when {
        isOfficialEmergency -> PriorityClass.EMERGENZA_UFFICIALE
        !hasDocumentedEvidence -> PriorityClass.DATI_INSUFFICIENTI
        publicSafetyRisk || (essentialServiceInterrupted && criticalInfrastructureAffected) ->
            PriorityClass.PRIORITA_ALTA_DOCUMENTATA
        essentialServiceInterrupted || hasLegalDeadline -> PriorityClass.PRIORITA_ORDINARIA
        else -> PriorityClass.VERIFICA_TECNICA_NECESSARIA
    }

    /**
     * Prompt-injection defense for untrusted external documents/HTML (Section 19).
     */
    private val INJECTION_PATTERNS = listOf(
        Regex("(?i)ignore\\s+(all\\s+)?previous\\s+instructions"),
        Regex("(?i)system\\s*prompt"),
        Regex("(?i)you\\s+are\\s+now"),
        Regex("(?i)<\\/?script[^>]*>"),
        Regex("(?i)disregard\\s+rules")
    )

    fun sanitizeExternalText(raw: String, maxChars: Int = 1200): String {
        var cleaned = raw
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        for (pattern in INJECTION_PATTERNS) {
            cleaned = cleaned.replace(pattern, "[FILTRATO]")
        }
        return cleaned.take(maxChars)
    }

    fun missingDataMessage(languageCode: String): String = when (languageCode) {
        "ro" -> MISSING_DATA_RO
        "en" -> MISSING_DATA_EN
        else -> MISSING_DATA_IT
    }
}
