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
import com.example.domain.model.WaterEvidenceClass
import com.example.domain.model.WaterRotationNoticeDoc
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

    private var lastCitizenSubmitMs: Long = 0L

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Autenticazione Google richiesta prima di accedere a Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Utente autenticato cambiato; operazione annullata." }
        }
        return uid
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
        val claims = auth.currentUser?.getIdToken(false)?.await()?.claims.orEmpty()
        val staff = claims["municipalityCode"] == "084011" && claims["municipalRole"] in setOf("SINDACO", "ASSESSORE", "DIRIGENTE", "TECNICO_COMUNALE", "PROTEZIONE_CIVILE", "OPERATORE", "AUDITOR", "AMMINISTRATORE")
        val collection = db.collection("municipalities").document("084011").collection("citizen_reports")
        val query = if (staff) collection else collection.whereEqualTo("userId", uid)
        emitAll(
            query
                .snapshots()
                .map { snap ->
                    snap.toObjects(CitizenReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, path, OperationType.LIST)
        )
    }

    fun observeWaterRotations(userId: String): Flow<List<WaterRotationNoticeDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "municipalities/084011/water_turns"
        emitAll(
            db.collection("municipalities").document("084011").collection("water_turns")
                .snapshots()
                .map { snap ->
                    snap.documents.map { d -> WaterRotationNoticeDoc(id = d.id, userId = d.getString("userId").orEmpty(), zoneOrStreet = d.getString("address").orEmpty(), referenceDate = d.getString("observationDate").orEmpty(), sourceUrl = d.getString("sourceUrl").orEmpty(), documentHash = d.getString("documentHash").orEmpty(), sourceClass = d.getString("sourceClass") ?: "SECONDARIA_CIVICA", scheduleStatus = d.getString("scheduleStatus") ?: "SCONOSCIUTO", scheduledWindowText = d.getString("scheduledWindowText").orEmpty(), sourcePage = d.getString("sourcePage"), createdAt = d.getTimestamp("createdAt")) }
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
                        .take(60)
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
            val safeName = displayName.trim().ifBlank { "Utente Autenticato" }.take(100)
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
            // Real clock ONLY — never substitute a fabricated fallback date!
            val obsDate = draft.observationDate.trim().ifBlank { IntegrityGuard.realTodayRomeIso() }
            require(IntegrityGuard.isStrictly2026(obsDate)) {
                "Data respinta ($obsDate): sono ammesse esclusivamente osservazioni reali dell'anno 2026."
            }
            require(draft.title.trim().length in 3..180) {
                "Il titolo deve contenere tra 3 e 180 caratteri."
            }
            require(draft.description.trim().length in 5..3000) {
                "La descrizione fattuale deve contenere almeno 5 caratteri."
            }
            require(draft.address.trim().isNotEmpty() || draft.safeLocationPrecision() == LocationPrecision.SCONOSCIUTA) {
                "Inserire un indirizzo reale oppure selezionare Localizzazione Sconosciuta (mai coordinate di fallback)."
            }
            val precision = draft.safeLocationPrecision()
            val (safeLat, safeLon) = IntegrityGuard.validatePrecisionAndCoords(
                precision = precision,
                lat = draft.latitude,
                lon = draft.longitude,
                bbox = MunicipalityRegistry.CANICATTI_084011.municipalBbox
            )
            if (draft.latitude != null && draft.longitude != null && safeLat == null && precision != LocationPrecision.SCONOSCIUTA) {
                throw IllegalArgumentException("Coordinate fuori dal limite amministrativo reale del Comune di Canicattì (084011).")
            }
            val finalPrecision = if (safeLat == null && precision == LocationPrecision.PUNTO) {
                LocationPrecision.STRADA
            } else precision

            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                title = draft.title.trim().take(180),
                description = draft.description.trim().take(3000),
                address = draft.address.trim().ifBlank { "Localizzazione sconosciuta" }.take(240),
                locationPrecision = finalPrecision.name,
                latitude = safeLat,
                longitude = safeLon,
                responsibleAuthority = draft.responsibleAuthority.trim().ifBlank { "Verifica competenza necessaria" }.take(160),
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

    /**
     * P0 Vertical Flow Citizen/Field Report persistence with:
     * - Rate limiting (anti-spam / duplicate retry protection)
     * - Real Europe/Rome timestamp + server UTC timestamp
     * - Administrative boundary check (Canicattì 084011 bbox) — rejects out-of-bounds GPS
     * - MIME & <= 5 MB file size validation
     * - Strict SEGNALATO initial status (never auto-confirmed)
     */
    suspend fun createCitizenReport(userId: String, draft: CitizenReportDoc): Result<String> {
        val path = "municipalities/084011/citizen_reports"
        return try {
            val uid = requireUserId(userId)
            val nowMs = System.currentTimeMillis()
            require(nowMs - lastCitizenSubmitMs >= 3_000L) {
                "Attendi almeno 3 secondi prima di inviare un'altra segnalazione (protezione rate-limit)."
            }

            val obsTsRome = draft.observationTimestampRome.trim().ifBlank { IntegrityGuard.realNowRomeIso() }
            val obsDate = draft.observationDate.trim().ifBlank { IntegrityGuard.realTodayRomeIso() }
            val observed = java.time.LocalDate.parse(obsDate)
            require(observed.year in 2020..2099 && !observed.isAfter(java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome")))) {
                "Data segnalazione non valida."
            }
            require(draft.description.trim().length in 5..2000) {
                "La descrizione dell'osservazione reale deve contenere almeno 5 caratteri."
            }

            if (draft.mimeType != null || draft.fileSizeBytes != null) {
                require(IntegrityGuard.isValidMediaUpload(draft.mimeType, draft.fileSizeBytes)) {
                    "Allegato multimediale non valido: ammessi solo JPEG/PNG/WebP fino a 5 MB."
                }
            }

            val (safeLat, safeLon, safeAcc) = if (draft.gpsConsentGranted && draft.latitude != null && draft.longitude != null) {
                val inside = IntegrityGuard.isValidCoordinate(
                    draft.latitude,
                    draft.longitude,
                    MunicipalityRegistry.CANICATTI_084011.municipalBbox
                )
                require(inside) {
                    "Coordinate GPS (${"%.4f".format(draft.latitude)}, ${"%.4f".format(draft.longitude)}) fuori dal limite amministrativo reale del Comune di Canicattì (084011). Usa indirizzo manuale senza GPS o verifica posizione."
                }
                Triple(draft.latitude, draft.longitude, draft.gpsAccuracyMeters)
            } else {
                Triple(null, null, null)
            }

            require(safeLat != null || draft.address.trim().isNotEmpty()) {
                "Fornire consenso GPS valido oppure un indirizzo stradale manuale a Canicattì."
            }

            val precision = when {
                safeLat != null && safeLon != null -> LocationPrecision.PUNTO
                draft.address.trim().isNotEmpty() -> LocationPrecision.STRADA
                else -> LocationPrecision.SCONOSCIUTA
            }

            val contentHash = IntegrityGuard.sha256(
                "${draft.category}|${draft.address.trim().lowercase()}|${draft.description.trim().lowercase()}|$obsDate|${draft.photoMetadataHash ?: ""}"
            )

            val initialWaterEvidence = if (draft.category == "perdite_acqua" && draft.waterEvidenceClass == null) {
                WaterEvidenceClass.ACQUA_VISIBILE.name
            } else draft.waterEvidenceClass

            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                description = draft.description.trim().take(2000),
                address = draft.address.trim().ifBlank { "Solo coordinate GPS dispositivo" }.take(240),
                locationPrecision = precision.name,
                latitude = safeLat,
                longitude = safeLon,
                gpsAccuracyMeters = safeAcc,
                moderationStatus = VerificationStatus.SEGNALATO.name,
                waterEvidenceClass = initialWaterEvidence,
                contentHash = contentHash,
                observationDate = obsDate,
                observationTimestampRome = obsTsRome
            )
            val reportKey = IntegrityGuard.sha256("$uid|$contentHash|${sanitized.latitude}|${sanitized.longitude}|${sanitized.gpsConsentGranted}")
            val docRef = db.collection("municipalities").document("084011").collection("citizen_reports").document(reportKey)
            val photo = draft.photoUri?.takeIf { it.isNotBlank() }?.let {
                PhotoEvidence.uploadSanitized(requireNotNull(context), uid, docRef.id, it, requireNotNull(draft.photoMetadataHash))
            }
            requireUserId(uid)
            val finalReport = sanitized.copy(photoUri = photo?.first, photoMetadataHash = photo?.second)
            val allowed = setOf("userId", "municipalityCode", "category", "description", "address", "locationPrecision", "latitude", "longitude", "moderationStatus", "privacyAnonymized", "gpsConsentGranted", "contentHash", "observationDate", "createdAt", "updatedAt", "photoUri", "photoMetadataHash")
            try {
                docRef.set(finalReport.toCreateMap(uid).filterKeys { it in allowed }).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val existing = docRef.get(com.google.firebase.firestore.Source.SERVER).await()
                require(existing.exists() && existing.getString("userId") == uid &&
                    existing.getString("contentHash") == contentHash &&
                    existing.getString("photoMetadataHash") == photo?.second) { "Invio non confermato" }
                return Result.success(docRef.id)
            }
            lastCitizenSubmitMs = nowMs
            appendAuditLog(
                uid,
                "CREATE_CITIZEN_REPORT",
                "CitizenReport",
                docRef.id,
                "Segnalazione (${sanitized.category}) in stato SEGNALATO • GPS=${safeLat != null} (±${safeAcc?.toInt() ?: "N/D"}m) • EXIF_rimosso=${sanitized.exifStripped}"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * P0 Water & Urban Protocol Transition (05_PROTOCOLLO_ACQUA.txt):
     * Records author, timestamp, mandatory motivation, internal assignment, and required repair evidence before RISOLTO.
     */
    suspend fun updateCitizenReportWorkflow(
        userId: String,
        actorDisplayName: String,
        reportId: String,
        newStatus: VerificationStatus,
        transitionReason: String,
        waterEvidenceClass: WaterEvidenceClass? = null,
        assignedTo: String? = null,
        assignedAuthority: String? = null,
        repairEvidenceNote: String? = null
    ): Result<Unit> {
        val path = "municipalities/084011/citizen_reports/$reportId"
        return try {
            val uid = requireUserId(userId)
            val reasonClean = transitionReason.trim()
            require(reasonClean.length >= 10) {
                "Motivazione obbligatoria (min. 10 caratteri) per ogni transizione di stato."
            }
            if (newStatus == VerificationStatus.RISOLTO) {
                require(!repairEvidenceNote.isNullOrBlank() && repairEvidenceNote.trim().length >= 10) {
                    "Impossibile segnare RISOLTO senza evidenza reale e documentata della riparazione (min. 10 caratteri)."
                }
            }
            val payload = buildMap<String, Any> {
                put("moderationStatus", newStatus.name)
                assignedAuthority?.trim()?.takeIf { it.isNotBlank() }?.let {
                    put("assignedAuthority", it.take(160))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val municipality = db.collection("municipalities").document("084011")
            val reportRef = municipality.collection("citizen_reports").document(reportId)
            val eventRef = municipality.collection("report_workflow").document(reportId).collection("events").document()
            val event = buildMap<String, Any> {
                put("actorUid", uid)
                put("status", newStatus.name)
                put("reason", reasonClean.take(1000))
                put("createdAt", FieldValue.serverTimestamp())
                assignedTo?.trim()?.takeIf { it.isNotBlank() }?.let { put("assignedTo", it.take(160)) }
                assignedAuthority?.trim()?.takeIf { it.isNotBlank() }?.let { put("assignedAuthority", it.take(160)) }
                repairEvidenceNote?.trim()?.takeIf { it.isNotBlank() }?.let { put("repairEvidenceNote", it.take(2000)) }
            }
            db.batch().apply {
                update(reportRef, payload)
                set(eventRef, event)
            }.commit().await()
            appendAuditLog(
                uid,
                "WORKFLOW_${newStatus.name}",
                "CitizenReport",
                reportId,
                "Autore=$actorDisplayName | Stato->${newStatus.name} | Motivazione=${reasonClean.take(180)}" +
                    (assignedTo?.let { " | Assegnato=$it" } ?: "") +
                    (assignedAuthority?.let { " | Autorità=$it" } ?: "") +
                    (waterEvidenceClass?.let { " | Evidenza=${it.name}" } ?: "") +
                    (repairEvidenceNote?.let { " | ProvaRiparazione=${it.take(120)}" } ?: "")
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * P0 Water Distribution Rotation Import/Registration (Official AICA/Comune vs Secondary Civic).
     */
    suspend fun createWaterRotationNotice(userId: String, draft: WaterRotationNoticeDoc): Result<String> {
        val path = "municipalities/084011/water_turns"
        return try {
            val uid = requireUserId(userId)
            val refDate = draft.referenceDate.trim()
            val importDate = IntegrityGuard.realTodayRomeIso()
            require(IntegrityGuard.isStrictly2026(refDate) && IntegrityGuard.isStrictly2026(importDate)) {
                "Solo documenti turnazione idrica con data di riferimento 2026 sono ammessi."
            }
            require(draft.zoneOrStreet.trim().length >= 2) { "Indicare zona o strada reale." }
            require(draft.sourceUrl.trim().startsWith("https://")) { "URL sorgente HTTPS obbligatorio per la provenienza." }
            val hash = draft.documentHash.trim().lowercase()
            require(hash.matches(Regex("[a-f0-9]{64}"))) { "SHA-256 del documento originale obbligatorio (dichiarato, non verificato)." }
            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                zoneOrStreet = draft.zoneOrStreet.trim().take(200),
                scheduledWindowText = draft.scheduledWindowText.trim().take(300),
                sourceUrl = draft.sourceUrl.trim().take(500),
                sourcePage = draft.sourcePage?.trim()?.ifBlank { null }?.take(60),
                documentHash = hash,
                referenceDate = refDate,
                importDate = importDate,
                notes = draft.notes?.trim()?.ifBlank { null }?.take(1000)
            )
            val docRef = db.collection("municipalities").document("084011").collection("water_turns").document()
            docRef.set(mapOf("observationDate" to refDate, "address" to sanitized.zoneOrStreet, "scheduledWindowText" to sanitized.scheduledWindowText, "sourceClass" to sanitized.safeSourceClass().name, "scheduleStatus" to sanitized.safeScheduleStatus().name, "sourcePage" to sanitized.sourcePage, "sourceUrl" to sanitized.sourceUrl, "documentHash" to hash, "userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            appendAuditLog(
                uid,
                "IMPORT_WATER_ROTATION",
                "WaterRotationNotice",
                docRef.id,
                "${sanitized.sourceClass} | ${sanitized.zoneOrStreet} | Stato=${sanitized.scheduleStatus} | Ref=$refDate | SHA256=${hash.take(12)}"
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createIntervention(userId: String, draft: InterventionDoc): Result<String> {
        val path = "municipalities/084011/interventions"
        return try {
            val uid = requireUserId(userId)
            val obsDate = draft.observationDate.trim().ifBlank { IntegrityGuard.realTodayRomeIso() }
            require(IntegrityGuard.isStrictly2026(obsDate)) { "Solo interventi 2026 ammessi." }
            require(draft.problemId.isNotBlank()) { "Intervento deve essere collegato a una criticità." }
            require(draft.title.trim().length in 3..180) { "Titolo intervento non valido." }
            val sanitized = draft.copy(
                municipalityCode = MunicipalityRegistry.CANICATTI_084011.istatCode,
                title = draft.title.trim().take(180),
                responsibleAuthority = draft.responsibleAuthority.trim().ifBlank { "Ufficio Tecnico Comune di Canicattì" }.take(160),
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
                sourceAuthority = sourceAuthority.trim().ifBlank { "Ente da verificare" }.take(160),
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
