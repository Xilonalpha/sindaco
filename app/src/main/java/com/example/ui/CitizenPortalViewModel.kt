package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityRegistry
import com.example.data.local.CivicDao
import com.example.data.local.GisFeatureEntity
import com.example.data.local.LocalCitizenReportEntity
import com.example.data.local.ObservationEntity
import com.example.data.repository.CivicAiRepository
import com.example.data.repository.CivicIngestionRepository
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.LocationPrecision
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import com.example.data.repository.CivicCloudRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val CITIZEN_VM_TAG = "CitizenPortalVM"

/**
 * Account-free ViewModel for Canicattì residents (Open Citizen Access).
 * - Requires ZERO Google Sign-In and ZERO app registration.
 * - Never accesses Firestore while unauthenticated (100% Zero-Trust compliant).
 * - Stores citizen reports persistently on-device in Room (with EXIF-stripped photo hash & GPS ±m)
 *   and exposes ONLY public Open Data 2026 (weather, air quality, OSM GIS) + citizen's own reports.
 */
class CitizenPortalViewModel(
    private val dao: CivicDao,
    private val ingestionRepo: CivicIngestionRepository,
    private val aiRepo: CivicAiRepository,
    initialLanguage: AppLanguage = AppLanguage.IT,
    private val cloudRepo: CivicCloudRepository? = null,
    private val scheduleDelivery: (() -> Unit)? = null
) : ViewModel() {

    val municipalityConfig = MunicipalityRegistry.CANICATTI_084011

    private val _language = MutableStateFlow(initialLanguage)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _isRefreshingPublicData = MutableStateFlow(false)
    val isRefreshingPublicData: StateFlow<Boolean> = _isRefreshingPublicData.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _photoTriageState = MutableStateFlow<PhotoTriageUiState>(PhotoTriageUiState.Idle)
    val photoTriageState: StateFlow<PhotoTriageUiState> = _photoTriageState.asStateFlow()

    val publicObservations: StateFlow<List<ObservationEntity>> = dao.observeAllObservations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicGisFeatures: StateFlow<List<GisFeatureEntity>> = dao.observeGisFeatures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myLocalReports: StateFlow<List<LocalCitizenReportEntity>> = dao.observeLocalCitizenReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _municipalReports = MutableStateFlow<List<CitizenReportDoc>>(emptyList())
    val municipalReports = _municipalReports.asStateFlow()
    private var trackingJob: kotlinx.coroutines.Job? = null
    private var trackingUid: String? = null

    private fun trackOwnReports() {
        val repo = cloudRepo ?: return
        val user = Firebase.auth.currentUser ?: return
        if (!user.isAnonymous) return
        if (trackingUid == user.uid && trackingJob?.isActive == true) return
        trackingJob?.cancel()
        _municipalReports.value = emptyList()
        trackingUid = user.uid
        trackingJob = viewModelScope.launch {
            try {
                repo.observeCitizenReports(user.uid).collect { reports ->
                    _municipalReports.value = if (Firebase.auth.currentUser?.uid == user.uid) reports else emptyList()
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _municipalReports.value = emptyList()
                Log.w(CITIZEN_VM_TAG, "Tracking unavailable", e)
            }
        }
    }

    private var lastSubmitMs = 0L
    private val receptionClosedMessage = "Orario ricezione: lun–sab 08:00–20:00. Segnalazione conservata sul dispositivo fino alla riapertura. Per emergenze chiamare il 112."

    fun syncPendingReports() {
        scheduleDelivery?.invoke()
        trackOwnReports()
    }

    init {
        refreshPublicOpenData()
        trackOwnReports()
        syncPendingReports()
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(60_000L)
                trackOwnReports()
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun resetPhotoTriage() {
        _photoTriageState.value = PhotoTriageUiState.Idle
    }

    fun refreshPublicOpenData() {
        if (_isRefreshingPublicData.value) return
        viewModelScope.launch {
            _isRefreshingPublicData.value = true
            try {
                ingestionRepo.syncAllReal2026Sources()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(CITIZEN_VM_TAG, "Public open data refresh failed", e)
            } finally {
                _isRefreshingPublicData.value = false
            }
        }
    }

    fun analyzePhotoEvidence(bitmap: Bitmap, categoryLabel: String) {
        viewModelScope.launch {
            _photoTriageState.value = PhotoTriageUiState.Analyzing
            try {
                val res = aiRepo.analyzePhotoEvidence(bitmap, categoryLabel)
                _photoTriageState.value = PhotoTriageUiState.Done(res)
            } catch (e: TimeoutCancellationException) {
                _photoTriageState.value = PhotoTriageUiState.Error("Timeout analisi visiva AI. Puoi inviare comunque la segnalazione.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(CITIZEN_VM_TAG, "Citizen photo AI analysis failed", e)
                _photoTriageState.value = PhotoTriageUiState.Error("Analisi visiva AI non disponibile al momento: procedi con l'invio.")
            }
        }
    }

    fun submitLocalCitizenReport(draft: CitizenReportDoc) {
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastSubmitMs < 3_000L) {
            _feedback.value = "Attendi qualche secondo prima di inviare un'altra segnalazione."
            return
        }
        viewModelScope.launch {
            try {
                val addr = draft.address.trim()
                val desc = draft.description.trim()
                if (addr.length !in 3..240 || desc.length !in 5..2000) {
                    _feedback.value = "Inserisci via/zona reale e una descrizione di almeno 5 caratteri."
                    return@launch
                }
                if (draft.mimeType != null || draft.fileSizeBytes != null) {
                    if (!IntegrityGuard.isValidMediaUpload(draft.mimeType, draft.fileSizeBytes)) {
                        _feedback.value = "Foto respinta: ammessi solo JPEG/PNG/WebP fino a 5 MB."
                        return@launch
                    }
                }
                val hasGps = draft.gpsConsentGranted && draft.latitude != null && draft.longitude != null
                if (hasGps && !IntegrityGuard.isValidCoordinate(draft.latitude, draft.longitude, municipalityConfig.municipalBbox)) {
                    _feedback.value = "Coordinate GPS fuori dal territorio di Canicattì (084011)."
                    return@launch
                }
                val today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome"))
                val dateRome = draft.observationDate.trim().ifBlank { today.toString() }
                val observed = java.time.LocalDate.parse(dateRome)
                require(observed.year in 2020..2099 && !observed.isAfter(today)) { "Data segnalazione non valida." }
                val tsRome = java.time.ZonedDateTime.now(java.time.ZoneId.of("Europe/Rome")).toOffsetDateTime().toString()
                val localId = "cit_${UUID.randomUUID().toString()}"
                val hash = IntegrityGuard.sha256("${draft.category}|$desc|$addr|$dateRome|$tsRome")

                val entity = LocalCitizenReportEntity(
                    localId = localId,
                    category = draft.category,
                    description = desc,
                    address = addr,
                    locationPrecision = if (hasGps) LocationPrecision.PUNTO.name else LocationPrecision.STRADA.name,
                    latitude = if (hasGps) draft.latitude else null,
                    longitude = if (hasGps) draft.longitude else null,
                    gpsAccuracyMeters = if (hasGps) draft.gpsAccuracyMeters else null,
                    waterEvidenceClass = draft.waterEvidenceClass,
                    privacyAnonymized = draft.privacyAnonymized,
                    gpsConsentGranted = hasGps,
                    exifStripped = draft.exifStripped,
                    photoUri = draft.photoUri,
                    photoMetadataHash = draft.photoMetadataHash,
                    mimeType = draft.mimeType,
                    fileSizeBytes = draft.fileSizeBytes,
                    aiVisualObservation = draft.aiVisualObservation,
                    aiLimitations = draft.aiLimitations,
                    contentHash = hash,
                    observationDate = dateRome,
                    observationTimestampRome = tsRome,
                    syncedToCloud = false
                )
                dao.insertLocalCitizenReport(entity)
                lastSubmitMs = nowMs
                syncPendingReports()
                _feedback.value = if (CitizenReception.isOpen()) "Segnalazione salvata, invio programmato (ID: ${localId.take(8)})." else receptionClosedMessage
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(CITIZEN_VM_TAG, "Failed to save local citizen report", e)
                _feedback.value = "Errore salvataggio segnalazione: ${e.localizedMessage ?: "riprova"}"
            }
        }
    }
}

fun LocalCitizenReportEntity.toCitizenReportDoc(): CitizenReportDoc = CitizenReportDoc(
    id = localId,
    userId = "citizen_local",
    municipalityCode = "084011",
    category = category,
    description = description,
    address = address,
    locationPrecision = locationPrecision,
    latitude = latitude,
    longitude = longitude,
    gpsAccuracyMeters = gpsAccuracyMeters,
    moderationStatus = VerificationStatus.SEGNALATO.name,
    waterEvidenceClass = waterEvidenceClass,
    privacyAnonymized = privacyAnonymized,
    gpsConsentGranted = gpsConsentGranted,
    exifStripped = exifStripped,
    photoUri = photoUri,
    photoMetadataHash = photoMetadataHash,
    mimeType = mimeType,
    fileSizeBytes = fileSizeBytes,
    aiVisualObservation = aiVisualObservation,
    aiLimitations = aiLimitations,
    contentHash = contentHash,
    observationDate = observationDate,
    observationTimestampRome = observationTimestampRome
)
