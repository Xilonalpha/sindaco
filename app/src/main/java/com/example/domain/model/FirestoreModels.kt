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
    val workspaceRole: String = WorkspaceRole.SINDACO.name,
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
    val observationDate: String = "2026-01-01",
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

@Keep
@IgnoreExtraProperties
data class CitizenReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val municipalityCode: String = "084011",
    val category: String = CitizenCategory.BUCHE.key,
    val description: String = "",
    val address: String = "",
    val locationPrecision: String = LocationPrecision.SCONOSCIUTA.name,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val moderationStatus: String = VerificationStatus.SEGNALATO.name,
    val privacyAnonymized: Boolean = false,
    val gpsConsentGranted: Boolean = false,
    val photoUri: String? = null,
    val photoMetadataHash: String? = null,
    val contentHash: String = "",
    val observationDate: String = "2026-01-01",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun safeModerationStatus(): VerificationStatus =
        VerificationStatus.entries.firstOrNull { it.name == moderationStatus }
            ?: VerificationStatus.SEGNALATO

    fun safeCategory(): CitizenCategory =
        CitizenCategory.entries.firstOrNull { it.key == category } ?: CitizenCategory.BUCHE

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        put("municipalityCode", municipalityCode)
        put("category", category)
        put("description", description)
        put("address", address)
        put("locationPrecision", locationPrecision)
        if (latitude != null) put("latitude", latitude)
        if (longitude != null) put("longitude", longitude)
        put("moderationStatus", VerificationStatus.SEGNALATO.name)
        put("privacyAnonymized", privacyAnonymized)
        put("gpsConsentGranted", gpsConsentGranted)
        if (!photoUri.isNullOrBlank()) put("photoUri", photoUri)
        if (!photoMetadataHash.isNullOrBlank()) put("photoMetadataHash", photoMetadataHash)
        put("contentHash", contentHash)
        put("observationDate", observationDate)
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
    val observationDate: String = "2026-01-01",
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
