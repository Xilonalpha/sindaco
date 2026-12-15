package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val workspaceRole: String = WorkspaceRole.OPERATORE.name,
    val languageCode: String = "it",
    val municipalityCode: String = "084011",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UrbanProblemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val moduleId: Long = 1L,
    val category: String = "",
    val title: String = "",
    val description: String = "",
    val address: String = "",
    val locationPrecision: String = LocationPrecision.SCONOSCIUTA.name,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val verificationStatus: String = VerificationStatus.IN_VERIFICA.name,
    val priorityClass: String = PriorityClass.VERIFICA_TECNICA_NECESSARIA.name,
    val responsibleAuthority: String = "",
    val evidenceType: String = EvidenceType.CAUSA_RIPORTATA.name,
    val observationDate: String = "",
    val sourceUrl: String? = null,
    val documentHash: String? = null,
    val affectedPopulation: Long? = null,
    val documentedCostEur: Double? = null,
    val deadlineDate: String? = null,
    val recommendation: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun safeVerificationStatus(): VerificationStatus =
        VerificationStatus.entries.firstOrNull { it.name == verificationStatus }
            ?: VerificationStatus.STATO_ATTUALE_NON_VERIFICATO

    fun safePriorityClass(): PriorityClass =
        PriorityClass.entries.firstOrNull { it.name == priorityClass }
            ?: PriorityClass.DATI_INSUFFICIENTI

    fun safeLocationPrecision(): LocationPrecision =
        LocationPrecision.entries.firstOrNull { it.name == locationPrecision }
            ?: LocationPrecision.SCONOSCIUTA

    fun safeEvidenceType(): EvidenceType =
        EvidenceType.entries.firstOrNull { it.name == evidenceType }
            ?: EvidenceType.IPOTESI

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("municipalityCode", municipalityCode)
        put("moduleId", moduleId)
        put("category", category)
        put("title", title)
        put("description", description)
        put("address", address)
        put("locationPrecision", locationPrecision)
        if (latitude != null) put("latitude", latitude)
        if (longitude != null) put("longitude", longitude)
        put("verificationStatus", verificationStatus)
        put("priorityClass", priorityClass)
        put("responsibleAuthority", responsibleAuthority)
        put("evidenceType", evidenceType)
        put("observationDate", observationDate)
        if (!sourceUrl.isNullOrBlank()) put("sourceUrl", sourceUrl)
        if (!documentHash.isNullOrBlank()) put("documentHash", documentHash)
        if (affectedPopulation != null) put("affectedPopulation", affectedPopulation)
        if (documentedCostEur != null) put("documentedCostEur", documentedCostEur)
        if (!deadlineDate.isNullOrBlank()) put("deadlineDate", deadlineDate)
        if (!recommendation.isNullOrBlank()) put("recommendation", recommendation)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

/**
 * P0 Vertical Flow Citizen/Field Report Document (01_PROMPT_INTEGRARE.txt & 05_PROTOCOLLO_ACQUA.txt).
 * Stores real GPS accuracy (meters), Europe/Rome observation timestamp + server UTC timestamps,
 * EXIF-stripped photo MIME/size/SHA-256, AI visual-only evidence notes, internal assignment,
 * mandatory transition motivation, and documented repair evidence required before RISOLTO.
 */
@Keep
@IgnoreExtraProperties
data class CitizenReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val category: String = CitizenCategory.PERDITE_ACQUA.key,
    val description: String = "",
    val address: String = "",
    val locationPrecision: String = LocationPrecision.SCONOSCIUTA.name,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val gpsAccuracyMeters: Double? = null,
    val moderationStatus: String = VerificationStatus.SEGNALATO.name,
    val waterEvidenceClass: String? = null,
    val privacyAnonymized: Boolean = false,
    val gpsConsentGranted: Boolean = false,
    val exifStripped: Boolean = false,
    val photoUri: String? = null,
    val photoMetadataHash: String? = null,
    val mimeType: String? = null,
    val fileSizeBytes: Long? = null,
    val aiVisualObservation: String? = null,
    val aiLimitations: String? = null,
    val assignedTo: String? = null,
    val assignedAuthority: String? = null,
    val transitionReason: String? = null,
    val repairEvidenceNote: String? = null,
    val contentHash: String = "",
    val observationDate: String = "",
    val observationTimestampRome: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun safeModerationStatus(): VerificationStatus =
        VerificationStatus.entries.firstOrNull { it.name == moderationStatus }
            ?: VerificationStatus.SEGNALATO

    fun safeCategory(): CitizenCategory =
        CitizenCategory.entries.firstOrNull { it.key == category } ?: CitizenCategory.PERDITE_ACQUA

    fun safeWaterEvidenceClass(): WaterEvidenceClass? =
        WaterEvidenceClass.entries.firstOrNull { it.name == waterEvidenceClass }

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("municipalityCode", municipalityCode)
        put("category", category)
        put("description", description)
        put("address", address)
        put("locationPrecision", locationPrecision)
        if (latitude != null) put("latitude", latitude)
        if (longitude != null) put("longitude", longitude)
        if (gpsAccuracyMeters != null) put("gpsAccuracyMeters", gpsAccuracyMeters)
        put("moderationStatus", VerificationStatus.SEGNALATO.name)
        if (!waterEvidenceClass.isNullOrBlank()) put("waterEvidenceClass", waterEvidenceClass)
        put("privacyAnonymized", privacyAnonymized)
        put("gpsConsentGranted", gpsConsentGranted)
        put("exifStripped", exifStripped)
        if (!photoUri.isNullOrBlank()) put("photoUri", photoUri)
        if (!photoMetadataHash.isNullOrBlank()) put("photoMetadataHash", photoMetadataHash)
        if (!mimeType.isNullOrBlank()) put("mimeType", mimeType)
        if (fileSizeBytes != null) put("fileSizeBytes", fileSizeBytes)
        if (!aiVisualObservation.isNullOrBlank()) put("aiVisualObservation", aiVisualObservation)
        if (!aiLimitations.isNullOrBlank()) put("aiLimitations", aiLimitations)
        put("contentHash", contentHash)
        put("observationDate", observationDate)
        put("observationTimestampRome", observationTimestampRome)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

/**
 * P0 Water Distribution Rotation Notice (01_PROMPT_INTEGRARE.txt & 06_FONTI.txt).
 * Explicitly separates Official AICA/Comune documents from secondary civic calendars.
 * Scheduled rotation NEVER proves actual water flow.
 */
@Keep
@IgnoreExtraProperties
data class WaterRotationNoticeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val zoneOrStreet: String = "",
    val sourceClass: String = WaterSourceClass.UFFICIALE_AICA.name,
    val scheduleStatus: String = WaterScheduleStatus.PROGRAMMATO.name,
    val scheduledWindowText: String = "",
    val sourceUrl: String = "",
    val sourcePage: String? = null,
    val documentHash: String = "",
    val referenceDate: String = "",
    val importDate: String = "",
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun safeSourceClass(): WaterSourceClass =
        WaterSourceClass.entries.firstOrNull { it.name == sourceClass }
            ?: WaterSourceClass.SECONDARIA_CIVICA

    fun safeScheduleStatus(): WaterScheduleStatus =
        WaterScheduleStatus.entries.firstOrNull { it.name == scheduleStatus }
            ?: WaterScheduleStatus.SCONOSCIUTO

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("municipalityCode", municipalityCode)
        put("zoneOrStreet", zoneOrStreet)
        put("sourceClass", sourceClass)
        put("scheduleStatus", scheduleStatus)
        put("scheduledWindowText", scheduledWindowText)
        put("sourceUrl", sourceUrl)
        if (!sourcePage.isNullOrBlank()) put("sourcePage", sourcePage)
        put("documentHash", documentHash)
        put("referenceDate", referenceDate)
        put("importDate", importDate)
        if (!notes.isNullOrBlank()) put("notes", notes)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class InterventionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val problemId: String = "",
    val title: String = "",
    val responsibleAuthority: String = "",
    val status: String = "PROGRAMMATO",
    val cupCode: String? = null,
    val cigCode: String? = null,
    val deadlineDate: String? = null,
    val allocatedAmountEur: Double? = null,
    val paidAmountEur: Double? = null,
    val notes: String? = null,
    val observationDate: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("municipalityCode", municipalityCode)
        put("problemId", problemId)
        put("title", title)
        put("responsibleAuthority", responsibleAuthority)
        put("status", status)
        if (!cupCode.isNullOrBlank()) put("cupCode", cupCode)
        if (!cigCode.isNullOrBlank()) put("cigCode", cigCode)
        if (!deadlineDate.isNullOrBlank()) put("deadlineDate", deadlineDate)
        if (allocatedAmountEur != null) put("allocatedAmountEur", allocatedAmountEur)
        if (paidAmountEur != null) put("paidAmountEur", paidAmountEur)
        if (!notes.isNullOrBlank()) put("notes", notes)
        put("observationDate", observationDate)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class InstitutionalImportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val moduleId: Long = 35L,
    val title: String = "",
    val sourceAuthority: String = "",
    val format: String = "CSV",
    val recordCount: Long = 0L,
    val contentHash: String = "",
    val referenceYear: Long = 2026L,
    val summaryText: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "municipalityCode" to municipalityCode,
        "moduleId" to moduleId,
        "title" to title,
        "sourceAuthority" to sourceAuthority,
        "format" to format,
        "recordCount" to recordCount,
        "contentHash" to contentHash,
        "referenceYear" to referenceYear,
        "summaryText" to summaryText,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AuditLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val details: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "municipalityCode" to municipalityCode,
        "action" to action,
        "entityType" to entityType,
        "entityId" to entityId,
        "details" to details,
        "createdAt" to FieldValue.serverTimestamp()
    )
}
