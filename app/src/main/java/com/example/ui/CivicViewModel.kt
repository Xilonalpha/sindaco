package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityRegistry
import com.example.data.local.GisFeatureEntity
import com.example.data.local.IngestionJobEntity
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.data.local.SourceStatusEntity
import com.example.data.repository.CivicAiRepository
import com.example.data.repository.CivicCloudRepository
import com.example.data.repository.CivicIngestionRepository
import com.example.data.repository.GroundedContextSnapshot
import com.example.data.repository.ReportExporter
import com.example.data.repository.SyncSummary
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.InterventionDoc
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.ModuleOperationalStatus
import com.example.domain.model.PriorityClass
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.UserProfileDoc
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WorkspaceRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CivicViewModel"

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

data class ExportPayload(
    val fileName: String,
    val mimeType: String,
    val content: String
)

class CivicViewModel(
    private val cloudRepo: CivicCloudRepository,
    private val ingestionRepo: CivicIngestionRepository,
    private val aiRepo: CivicAiRepository,
    val currentUserId: String,
    private val userDisplayName: String
) : ViewModel() {

    val municipalityConfig = MunicipalityRegistry.CANICATTI_084011

    private val _language = MutableStateFlow(AppLanguage.IT)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _workspaceRole = MutableStateFlow(WorkspaceRole.CITTADINO)
    val workspaceRole: StateFlow<WorkspaceRole> = _workspaceRole.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncSummary = MutableStateFlow<SyncSummary?>(null)
    val lastSyncSummary: StateFlow<SyncSummary?> = _lastSyncSummary.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<String?>(null)
    val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    // Local Room real 2026 observations & GIS streams
    val observations: StateFlow<List<ObservationEntity>> = ingestionRepo.observations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sourceStatuses: StateFlow<List<SourceStatusEntity>> = ingestionRepo.sourceStatuses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recentJobs: StateFlow<List<IngestionJobEntity>> = ingestionRepo.recentJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val satelliteProducts: StateFlow<List<SatelliteProductEntity>> = ingestionRepo.satelliteProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val gisFeatures: StateFlow<List<GisFeatureEntity>> = ingestionRepo.gisFeatures
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Cloud Firestore streams with Two-Tier CancellationException unwrapping
    private fun <T> kotlinx.coroutines.flow.Flow<T>.asCloudState(label: String): StateFlow<CloudUiState<T>> =
        this.map<T, CloudUiState<T>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(CloudUiState.Error(rootError.message ?: "Errore caricamento $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudUiState.Loading)

    val profileState: StateFlow<CloudUiState<UserProfileDoc?>> =
        cloudRepo.observeProfile(currentUserId).asCloudState("profilo")

    val problemsState: StateFlow<CloudUiState<List<UrbanProblemDoc>>> =
        cloudRepo.observeProblems(currentUserId).asCloudState("criticità")

    val citizenReportsState: StateFlow<CloudUiState<List<CitizenReportDoc>>> =
        cloudRepo.observeCitizenReports(currentUserId).asCloudState("segnalazioni")

    val interventionsState: StateFlow<CloudUiState<List<InterventionDoc>>> =
        cloudRepo.observeInterventions(currentUserId).asCloudState("interventi")

    val institutionalImportsState: StateFlow<CloudUiState<List<InstitutionalImportDoc>>> =
        cloudRepo.observeInstitutionalImports(currentUserId).asCloudState("import istituzionali")

    val auditLogsState = cloudRepo.observeAuditLogs(currentUserId).asCloudState("audit log")

    val dataQualityIssues: StateFlow<List<DataQualityIssue>> = combine(
        observations,
        sourceStatuses,
        problemsState,
        institutionalImportsState
    ) { obs, srcs, probState, impState ->
        val probs = (probState as? CloudUiState.Success)?.data.orEmpty()
        val imps = (impState as? CloudUiState.Success)?.data.orEmpty()
        ingestionRepo.auditDataQuality(obs, srcs, probs, imps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val moduleStatuses: StateFlow<Map<Int, ModuleOperationalStatus>> = combine(
        observations,
        satelliteProducts,
        gisFeatures,
        sourceStatuses,
        combine(problemsState, citizenReportsState, institutionalImportsState) { p, c, i -> Triple(p, c, i) }
    ) { obs, sats, gis, srcs, triple ->
        val srcMap = srcs.associateBy { it.sourceId }
        val probs = (triple.first as? CloudUiState.Success)?.data.orEmpty()
        val reps = (triple.second as? CloudUiState.Success)?.data.orEmpty()
        val imps = (triple.third as? CloudUiState.Success)?.data.orEmpty()
        ModuleCatalog.allModules.associate { mod ->
            mod.id to ingestionRepo.computeModuleStatus(mod, obs, sats, gis, probs, reps, imps, srcMap)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    init {
        viewModelScope.launch {
            cloudRepo.ensureOrUpdateProfile(
                userId = currentUserId,
                displayName = userDisplayName,
                workspaceRole = _workspaceRole.value.name,
                languageCode = _language.value.code
            )
        }
        // Trigger initial real 2026 open-data verification once per session
        syncReal2026Sources()
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        viewModelScope.launch {
            cloudRepo.ensureOrUpdateProfile(currentUserId, userDisplayName, _workspaceRole.value.name, lang.code)
        }
    }

    fun setWorkspaceRole(role: WorkspaceRole) {
        _workspaceRole.value = role
        viewModelScope.launch {
            cloudRepo.ensureOrUpdateProfile(currentUserId, userDisplayName, role.name, _language.value.code)
        }
    }

    fun clearFeedback() {
        _feedbackBanner.value = null
    }

    fun syncReal2026Sources() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val summary = ingestionRepo.syncAllReal2026Sources()
                _lastSyncSummary.value = summary
                _feedbackBanner.value =
                    "Sincronizzazione 2026 completata: ${summary.operationalSources}/${summary.totalSourcesChecked} fonti operative, " +
                        "${summary.observationsImported} osservazioni, ${summary.satelliteProductsImported} Sentinel-2, ${summary.gisFeaturesImported} elementi GIS OSM."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Sync failed", e)
                _feedbackBanner.value = "Errore sincronizzazione fonti 2026: ${e.localizedMessage ?: "rete non disponibile"}"
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun createProblem(draft: UrbanProblemDoc) {
        viewModelScope.launch {
            val res = cloudRepo.createProblem(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Criticità 2026 registrata nel Registro delle Criticità (ID: ${it.take(8)})." },
                onFailure = { "Errore registrazione criticità: ${it.localizedMessage ?: "verifica i campi"}" }
            )
        }
    }

    fun updateProblemStatus(
        problemId: String,
        status: VerificationStatus,
        priority: PriorityClass,
        recommendation: String?
    ) {
        viewModelScope.launch {
            val res = cloudRepo.updateProblemStatus(currentUserId, problemId, status, priority, recommendation)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Stato criticità aggiornato a ${status.labelIt}." },
                onFailure = { "Aggiornamento bloccato: ${it.localizedMessage ?: "stato terminale o errore"}" }
            )
        }
    }

    fun createCitizenReport(draft: CitizenReportDoc) {
        viewModelScope.launch {
            val res = cloudRepo.createCitizenReport(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Segnalazione inviata in stato SEGNALATO (in attesa di verifica municipale)." },
                onFailure = { "Errore invio segnalazione: ${it.localizedMessage ?: "verifica i campi"}" }
            )
        }
    }

    fun moderateCitizenReport(reportId: String, status: VerificationStatus) {
        viewModelScope.launch {
            val res = cloudRepo.updateCitizenReportStatus(currentUserId, reportId, status)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Moderazione aggiornata: ${status.labelIt}." },
                onFailure = { "Errore moderazione: ${it.localizedMessage ?: "operazione negata"}" }
            )
        }
    }

    fun createIntervention(draft: InterventionDoc) {
        viewModelScope.launch {
            val res = cloudRepo.createIntervention(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Intervento municipale collegato registrato." },
                onFailure = { "Errore registrazione intervento: ${it.localizedMessage ?: "verifica dati"}" }
            )
        }
    }

    fun importInstitutionalDataset(
        moduleId: Int,
        title: String,
        sourceAuthority: String,
        format: String,
        rawContent: String
    ) {
        viewModelScope.launch {
            val res = cloudRepo.importInstitutionalDataset2026(
                userId = currentUserId,
                moduleId = moduleId,
                title = title,
                sourceAuthority = sourceAuthority,
                format = format,
                rawContent = rawContent
            )
            _feedbackBanner.value = res.fold(
                onSuccess = { "Import istituzionale 2026 verificato con SHA-256 e salvato." },
                onFailure = { "Import respinto: ${it.localizedMessage ?: "verificare anno 2026 e formato"}" }
            )
        }
    }

    fun askGroundedAssistant(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank() || _aiBusy.value) return

        val userMsgId = "u_${System.currentTimeMillis()}"
        val aiMsgId = "a_${System.currentTimeMillis() + 1}"
        _aiMessages.value = _aiMessages.value + listOf(
            AiChatMessage(userMsgId, fromUser = true, text = trimmed),
            AiChatMessage(aiMsgId, fromUser = false, text = "", isStreaming = true)
        )

        val snapshot = GroundedContextSnapshot(
            config = municipalityConfig,
            observations = observations.value,
            satellites = satelliteProducts.value,
            sourceStatuses = sourceStatuses.value,
            problems = (problemsState.value as? CloudUiState.Success)?.data.orEmpty(),
            citizenReports = (citizenReportsState.value as? CloudUiState.Success)?.data.orEmpty(),
            interventions = (interventionsState.value as? CloudUiState.Success)?.data.orEmpty(),
            institutionalImports = (institutionalImportsState.value as? CloudUiState.Success)?.data.orEmpty()
        )

        viewModelScope.launch {
            _aiBusy.value = true
            try {
                val fullAnswer = aiRepo.streamGroundedAnswer(trimmed, snapshot) { partial ->
                    _aiMessages.value = _aiMessages.value.map { msg ->
                        if (msg.id == aiMsgId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }
                val finalText = fullAnswer.ifBlank {
                    "${IntegrityGuard.MISSING_DATA_IT} (nessuna risposta generata dal modello)."
                }
                _aiMessages.value = _aiMessages.value.map { msg ->
                    if (msg.id == aiMsgId) msg.copy(text = finalText, isStreaming = false) else msg
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI streaming timed out after fallback", e)
                _aiMessages.value = _aiMessages.value.map { msg ->
                    if (msg.id == aiMsgId) {
                        msg.copy(
                            text = "Timeout risposta AI dopo failover automatico. Riprova tra qualche istante.",
                            isStreaming = false,
                            isError = true
                        )
                    } else msg
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant failed", e)
                _aiMessages.value = _aiMessages.value.map { msg ->
                    if (msg.id == aiMsgId) {
                        msg.copy(
                            text = "Servizio AI non disponibile. Verifica la connessione.",
                            isStreaming = false,
                            isError = true
                        )
                    } else msg
                }
            } finally {
                _aiBusy.value = false
            }
        }
    }

    fun generateExport(format: String): ExportPayload {
        val obs = observations.value
        val sats = satelliteProducts.value
        val srcs = sourceStatuses.value
        val gis = gisFeatures.value
        val probs = (problemsState.value as? CloudUiState.Success)?.data.orEmpty()
        val reps = (citizenReportsState.value as? CloudUiState.Success)?.data.orEmpty()
        val invs = (interventionsState.value as? CloudUiState.Success)?.data.orEmpty()
        val imps = (institutionalImportsState.value as? CloudUiState.Success)?.data.orEmpty()
        val dq = dataQualityIssues.value

        return when (format) {
            "JSON" -> ExportPayload(
                fileName = "VERIFIED_DATASET_2026_canicatti_084011.json",
                mimeType = "application/json",
                content = ReportExporter.buildVerifiedDatasetJson(municipalityConfig, obs, sats, probs, srcs)
            )
            "GEOJSON" -> ExportPayload(
                fileName = "canicatti_084011_2026_gis.geojson",
                mimeType = "application/geo+json",
                content = ReportExporter.buildGeoJsonExport(obs, gis, probs)
            )
            "CSV" -> ExportPayload(
                fileName = "canicatti_084011_2026_criticita.csv",
                mimeType = "text/csv",
                content = ReportExporter.buildProblemsCsv(probs)
            )
            else -> ExportPayload(
                fileName = "dossier_sindaco_canicatti_2026.md",
                mimeType = "text/markdown",
                content = ReportExporter.buildMayorDossierMarkdown(
                    municipalityConfig, obs, sats, srcs, probs, reps, invs, imps, dq
                )
            )
        }
    }
}
