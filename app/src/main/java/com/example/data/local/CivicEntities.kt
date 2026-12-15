package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Full 34-field observational provenance entity (Section 4) for strictly verified 2026 observations.
 * Missing fields are strictly stored as null — never fabricated as zero.
 */
@Entity(tableName = "observations_2026")
data class ObservationEntity(
    @PrimaryKey val recordId: String,
    val municipalityCode: String,
    val moduleId: Int,
    val sourceId: String,
    val sourceUrl: String,
    val sourceDocumentId: String?,
    val documentHash: String,
    val sourcePage: String?,
    val evidenceExcerpt: String,
    val observationDate: String,
    val referencePeriodStart: String?,
    val referencePeriodEnd: String?,
    val publicationDate: String?,
    val retrievalDate: String,
    val lastVerificationDate: String,
    val validFrom: String?,
    val validUntil: String?,
    val latitude: Double?,
    val longitude: Double?,
    val geometry: String?,
    val coordinateReferenceSystem: String,
    val spatialAccuracy: String?,
    val locationPrecision: String,
    val measurementUnit: String?,
    val originalValue: String?,
    val normalizedValue: Double?,
    val extractionMethod: String,
    val verificationStatus: String,
    val evidenceType: String,
    val observationKind: String,
    val uncertaintyDescription: String?,
    val dataLicense: String,
    val responsibleAuthority: String,
    val relatedDocuments: String?,
    val supersededBy: String?,
    val privacyClassification: String
)

@Entity(tableName = "source_registry_status")
data class SourceStatusEntity(
    @PrimaryKey val sourceId: String,
    val status: String,
    val httpCode: Int?,
    val lastCheckIso: String?,
    val lastSuccessIso: String?,
    val nextScheduledIso: String?,
    val eligibleRecordCount: Int,
    val lastError: String?,
    val responseHash: String?
)

@Entity(tableName = "ingestion_jobs")
data class IngestionJobEntity(
    @PrimaryKey val jobId: String,
    val sourceId: String,
    val startedAtIso: String,
    val finishedAtIso: String,
    val status: String,
    val recordsImported: Int,
    val recordsRejectedNon2026: Int,
    val errorMessage: String?
)

@Entity(tableName = "satellite_products_2026")
data class SatelliteProductEntity(
    @PrimaryKey val productId: String,
    val municipalityCode: String,
    val collectionName: String,
    val acquisitionDateIso: String,
    val cloudCoverPercent: Double?,
    val resolutionMeters: Int,
    val processingMethod: String,
    val supportedIndices: String,
    val limitationNotice: String,
    val sourceUrl: String,
    val documentHash: String,
    val retrievalDateIso: String
)

@Entity(tableName = "gis_features_2026")
data class GisFeatureEntity(
    @PrimaryKey val featureId: String,
    val municipalityCode: String,
    val layerType: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val heightMetersVerified: Double?,
    val geometryMode: String,
    val sourceId: String,
    val retrievalDateIso: String
)

/**
 * Local on-device citizen report submitted via Open Citizen Access (no Google account required).
 * Persisted cleanly in Room without unauthenticated Firestore writes; synced to Cloud Firestore
 * once an authorized Mayor/Operator account signs in via Google Sign-In.
 */
@Entity(tableName = "local_citizen_reports_2026")
data class LocalCitizenReportEntity(
    @PrimaryKey val localId: String,
    val category: String,
    val description: String,
    val address: String,
    val locationPrecision: String,
    val latitude: Double?,
    val longitude: Double?,
    val gpsAccuracyMeters: Double?,
    val waterEvidenceClass: String?,
    val privacyAnonymized: Boolean,
    val gpsConsentGranted: Boolean,
    val exifStripped: Boolean,
    val photoUri: String?,
    val photoMetadataHash: String?,
    val mimeType: String?,
    val fileSizeBytes: Long?,
    val aiVisualObservation: String?,
    val aiLimitations: String?,
    val contentHash: String,
    val observationDate: String,
    val observationTimestampRome: String,
    val syncedToCloud: Boolean = false
)

