package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityRegistry
import com.example.domain.model.AuditLogDoc
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.InterventionDoc
import com.example.domain.model.LocationPrecision
import com.example.domain.model.PriorityClass
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.UserProfileDoc
import com.example.domain.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneId

class CivicCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val context: Context? = null
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ), context = context.applicationContext
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Autenticazione Google richiesta prima di accedere a Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Utente autenticato cambiato; operazione annullata." }
        }
        return uid
    }

    private fun todayRome2026(): String {
        val today = LocalDate.now(ZoneId.of("Europe/Rome"))
        require(today.year == 2026) { "Data fuori dal periodo operativo 2026" }
        return today.toString()
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/profile/info"
        emitAll(
            db.collection("users").document(uid).collection("profile").document("info")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, path, OperationType.GET)
        )
    }

    fun observeProblems(userId: String): Flow<List<UrbanProblemDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "municipalities/084011/problems"
        emitAll(
            db.collection("municipalities").document("084011").collection("problems")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UrbanProblemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeCitizenReports(userId: String): Flow<List<CitizenReportDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "municipalities/084011/citizen_reports"
        val collection = db.collection("municipalities").document("084011").collection("citizen_reports")
        val claims = auth.currentUser!!.getIdToken(false).await().claims
        val staff = claims["municipalityCode"] == "084011" && claims["municipalRole"] in listOf("SINDACO", "ASSESSORE", "DIRIGENTE", "TECNICO_COMUNALE", "PROTEZIONE_CIVILE", "OPERATORE", "AUDITOR", "AMMINISTRATORE")
        emitAll(
            (if (staff) collection else collection.whereEqualTo("userId", uid))
                .snapshots()
                .map { snap ->
                    snap.toObjects(CitizenReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeInterventions(userId: String): Flow<List<InterventionDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "municipalities/084011/interventions"
        emitAll(
            db.collection("municipalities").document("084011").collection("interventions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(InterventionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeInstitutionalImports(userId: String): Flow<List<InstitutionalImportDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "municipalities/084011/institutional_imports"
        emitAll(
            db.collection("municipalities").document("084011").collection("institutional_imports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(InstitutionalImportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLogDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/audit_logs"
        emitAll(
            db.collection("users").document(uid).collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                        .take(50)
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun ensureOrUpdateProfile(
        userId: String,
        displayName: String,
        workspaceRole: String,
        languageCode: String
    ): Result<Unit> {
        val path = "users/$userId/profile/info"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().ifBlank { "Operatore Comune" }.take(100)
            val ref = db.collection("users").document(uid).collection("profile").document("info")
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "workspaceRole" to workspaceRole,
                        "languageCode" to languageCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "workspaceRole" to workspaceRole,
                        "languageCode" to languageCode,
                        "municipalityCode" to MunicipalityRegistry.CANICATTI_084011.istatCode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createProblem(userId: String, draft: UrbanProblemDoc): Result<String> {
        val basePath = "municipalities/084011/problems"
        return try {
            val uid = requireUserId(userId)
            val obsDate = draft.observationDate.trim().ifBlank { todayRome2026() }
            require(IntegrityGuard.isStrictly2026(obsDate)) {
                "La data di osservazione deve appartenere esclusivamente al 2026."
            }
            require(draft.title.trim().length in 3..180) {
                "Il titolo deve contenere tra 3 e 180 caratteri."
            }
            require(draft.description.trim().length in 5..3000) {
                "La descrizione fattuale deve contenere almeno 5 caratteri."
            }
            val precision = draft.safeLocationPrecision()
            val (safeLat, safeLon) = IntegrityGuard.validatePrecisionAndCoords(
                precision = precision,
                lat = draft.latitude,
                lon = draft.longitude,
                bbox = MunicipalityRegistry.CANICATTI_084011.municipalBbox
            )
            val finalPrecision = if (safeLat == null && precision == LocationPrecision.PUNTO) {
                LocationPrecision.STRADA
            } else precision

            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                title = draft.title.trim().take(180),
                description = draft.description.trim().take(3000),
                address = draft.address.trim().ifBlank { "Indirizzo non specificato" }.take(240),
                locationPrecision = finalPrecision.name,
                latitude = safeLat,
                longitude = safeLon,
                responsibleAuthority = draft.responsibleAuthority.trim().ifBlank { "Comune di Canicattì" }.take(160),
                observationDate = obsDate,
                documentHash = draft.documentHash ?: IntegrityGuard.sha256("${draft.title}|${draft.description}|$obsDate")
            )
            val docRef = db.collection("municipalities").document("084011").collection("problems").document()
            docRef.set(sanitized.toCreateMap(uid)).await()
            appendAuditLog(uid, "CREATE_PROBLEM", "UrbanProblem", docRef.id, "Creata criticità M${sanitized.moduleId}: ${sanitized.title.take(80)}")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun updateProblemStatus(
        userId: String,
        problemId: String,
        newStatus: VerificationStatus,
        newPriority: PriorityClass,
        recommendation: String?
    ): Result<Unit> {
        val path = "municipalities/084011/problems/$problemId"
        return try {
            val uid = requireUserId(userId)
            require(problemId.isNotBlank()) { "ID criticità mancante." }
            val payload = buildMap<String, Any> {
                put("verificationStatus", newStatus.name)
                put("priorityClass", newPriority.name)
                if (!recommendation.isNullOrBlank()) {
                    put("recommendation", recommendation.trim().take(1200))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("municipalities").document("084011").collection("problems").document(problemId)
                .update(payload).await()
            appendAuditLog(uid, "UPDATE_PROBLEM_STATUS", "UrbanProblem", problemId, "Stato -> ${newStatus.name}, Priorità -> ${newPriority.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCitizenReport(userId: String, draft: CitizenReportDoc): Result<String> {
        val path = "municipalities/084011/citizen_reports"
        return try {
            val uid = requireUserId(userId)
            val obsDate = draft.observationDate.trim().ifBlank { todayRome2026() }
            require(IntegrityGuard.isStrictly2026(obsDate)) {
                "Solo segnalazioni 2026 sono ammesse."
            }
            require(draft.description.trim().length in 5..2000) {
                "La descrizione deve contenere almeno 5 caratteri."
            }
            val (safeLat, safeLon) = if (draft.gpsConsentGranted) {
                IntegrityGuard.validatePrecisionAndCoords(
                    precision = LocationPrecision.PUNTO,
                    lat = draft.latitude,
                    lon = draft.longitude,
                    bbox = MunicipalityRegistry.CANICATTI_084011.municipalBbox
                )
            } else {
                null to null
            }
            val precision = when {
                safeLat != null && safeLon != null -> LocationPrecision.PUNTO
                draft.address.isNotBlank() -> LocationPrecision.STRADA
                else -> LocationPrecision.SCONOSCIUTA
            }
            val docRef = db.collection("municipalities").document("084011").collection("citizen_reports").document()
            val evidence = draft.photoUri?.takeIf { it.isNotBlank() }?.let {
                PhotoEvidence.upload(requireNotNull(context), uid, docRef.id, it)
            }
            val contentHash = IntegrityGuard.sha256(
                "${draft.category}|${draft.address.trim().lowercase()}|${draft.description.trim().lowercase()}|$obsDate"
            )
            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                description = draft.description.trim().take(2000),
                address = draft.address.trim().ifBlank { "Indirizzo da verificare" }.take(240),
                locationPrecision = precision.name,
                latitude = safeLat,
                longitude = safeLon,
                moderationStatus = VerificationStatus.SEGNALATO.name,
                photoUri = evidence?.first,
                photoMetadataHash = evidence?.second,
                contentHash = contentHash,
                observationDate = obsDate
            )
            docRef.set(sanitized.toCreateMap(uid)).await()
            appendAuditLog(uid, "CREATE_CITIZEN_REPORT", "CitizenReport", docRef.id, "Segnalazione cittadina (${sanitized.category}) in attesa verifica")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCitizenReportStatus(
        userId: String,
        reportId: String,
        newStatus: VerificationStatus
    ): Result<Unit> {
        val path = "municipalities/084011/citizen_reports/$reportId"
        return try {
            val uid = requireUserId(userId)
            db.collection("municipalities").document("084011").collection("citizen_reports").document(reportId)
                .update(
                    mapOf(
                        "moderationStatus" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            appendAuditLog(uid, "MODERATE_CITIZEN_REPORT", "CitizenReport", reportId, "Moderazione -> ${newStatus.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createIntervention(userId: String, draft: InterventionDoc): Result<String> {
        val path = "municipalities/084011/interventions"
        return try {
            val uid = requireUserId(userId)
            val obsDate = draft.observationDate.trim().ifBlank { todayRome2026() }
            require(IntegrityGuard.isStrictly2026(obsDate)) { "Solo interventi 2026 ammessi." }
            require(draft.problemId.isNotBlank()) { "Intervento deve essere collegato a una criticità." }
            require(draft.title.trim().length in 3..180) { "Titolo intervento non valido." }
            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                title = draft.title.trim().take(180),
                responsibleAuthority = draft.responsibleAuthority.trim().ifBlank { "Comune di Canicattì" }.take(160),
                observationDate = obsDate
            )
            val docRef = db.collection("municipalities").document("084011").collection("interventions").document()
            docRef.set(sanitized.toCreateMap(uid)).await()
            appendAuditLog(uid, "CREATE_INTERVENTION", "Intervention", docRef.id, "Intervento collegato a ${sanitized.problemId}")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Authorized institutional 2026 CSV/JSON dataset import for restricted municipal modules (Section 6 & 9).
     */
    suspend fun importInstitutionalDataset2026(
        userId: String,
        moduleId: Int,
        title: String,
        sourceAuthority: String,
        format: String,
        rawContent: String
    ): Result<String> {
        val path = "municipalities/084011/institutional_imports"
        return try {
            val uid = requireUserId(userId)
            val cleaned = rawContent.trim()
            require(cleaned.isNotEmpty()) { "Contenuto CSV/JSON vuoto." }
            require(cleaned.contains("2026")) {
                "Dataset respinto: nessun riferimento verificabile all'anno 2026 nel file importato."
            }
            val lines = cleaned.lines().filter { it.isNotBlank() }
            val recordCount = if (format == "CSV") (lines.size - 1).coerceAtLeast(1) else lines.size.coerceAtLeast(1)
            val hash = IntegrityGuard.sha256(cleaned)
            val doc = InstitutionalImportDoc(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                moduleId = moduleId.toLong(),
                title = title.trim().take(180),
                sourceAuthority = sourceAuthority.trim().ifBlank { "Comune di Canicattì" }.take(160),
                format = format.uppercase(),
                recordCount = recordCount.toLong(),
                contentHash = hash,
                referenceYear = 2026L,
                summaryText = IntegrityGuard.sanitizeExternalText(cleaned, 1600)
            )
            val docRef = db.collection("municipalities").document("084011").collection("institutional_imports").document()
            docRef.set(doc.toCreateMap(uid)).await()
            appendAuditLog(uid, "INSTITUTIONAL_IMPORT_2026", "InstitutionalImport", docRef.id, "Import M$moduleId ($format, $recordCount righe, SHA256=${hash.take(12)})")
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(
        uid: String,
        action: String,
        entityType: String,
        entityId: String,
        details: String
    ) {
        try {
            val docRef = db.collection("users").document(uid).collection("audit_logs").document()
            val entry = AuditLogDoc(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                action = action.take(80),
                entityType = entityType.take(80),
                entityId = entityId.take(128),
                details = details.take(1000)
            )
            docRef.set(entry.toCreateMap(uid)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/audit_logs")
        }
    }
}
