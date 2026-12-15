package com.example.core.integrity

import com.example.domain.model.LocationPrecision
import com.example.domain.model.PriorityClass
import java.security.MessageDigest

/**
 * Core integrity & provenance rules enforcing Section 2, Section 4, Section 11, Section 19, and Section 20.
 * Strictly rejects non-2026 observations, fabricated coordinates, arbitrary scores, and prompt injection.
 */
object IntegrityGuard {

    const val MISSING_DATA_IT = "Dato 2026 non disponibile — verifica necessaria"
    const val MISSING_DATA_RO = "Date 2026 indisponibile — verificare necesară"
    const val MISSING_DATA_EN = "2026 data unavailable — verification required"

    const val REQUIRED_YEAR = 2026
    private val ISO_2026_REGEX = Regex("^2026-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])(?:[T ].*)?$")

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Validates that an observation or reference period belongs strictly to 2026.
     * Never conflates publicationDate with referencePeriod.
     */
    fun isStrictly2026(isoDate: String?): Boolean {
        if (isoDate.isNullOrBlank()) return false
        val value = isoDate.trim()
        if (!ISO_2026_REGEX.matches(value)) return false
        return runCatching {
            val date = java.time.LocalDate.parse(value.take(10))
            if (value.length > 10) {
                val time = value.replace(' ', 'T')
                if (runCatching { java.time.OffsetDateTime.parse(time) }.isFailure) java.time.LocalDateTime.parse(time)
            }
            date.year == REQUIRED_YEAR
        }.getOrDefault(false)
    }

    /**
     * Validates real WGS84 coordinates.
     * Rejects (0.0, 0.0) null-island defaults and out-of-range coordinates.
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
     * Strips instruction-like control patterns and wraps external text as untrusted data.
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
