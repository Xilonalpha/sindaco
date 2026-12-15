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
import com.example.data.local.IngestionJobEntity
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.data.local.SourceStatusEntity
import com.example.data.repository.CivicAiRepository
import com.example.data.repository.CivicCloudRepository
import com.example.data.repository.CivicIngestionRepository
import com.example.data.repository.GroundedContextSnapshot
import com.example.data.repository.PhotoVisualAnalysisResult
import com.example.data.repository.ReportExporter
import com.example.data.repository.SyncSummary
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.CollaudoItem
import com.example.domain.model.CollaudoOutcome
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.InterventionDoc
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.ModuleOperationalStatus
import com.example.domain.model.PriorityClass
import com.example.domain.model.SensorConnectorRegistry
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.UserProfileDoc
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WaterEvidenceClass
import com.example.domain.model.WaterRotationNoticeDoc
import com.example.domain.model.WorkspaceRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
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

sealed interface PhotoTriageUiState {
    data object Idle : PhotoTriageUiState
    data object Analyzing : PhotoTriageUiState
    data class Done(val result: PhotoVisualAnalysisResult) : PhotoTriageUiState
    data class Error(val message: String) : PhotoTriageUiState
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
    private val userDisplayName: String,
    private val localDao: CivicDao? = null,
    private val authorizedRole: WorkspaceRole = WorkspaceRole.CITTADINO,
    private val noticePrefs: android.content.SharedPreferences? = null
) : ViewModel() {

    val municipalityConfig = MunicipalityRegistry.CANICATTI_084011

    private val _language = MutableStateFlow(AppLanguage.IT)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _workspaceRole = MutableStateFlow(authorizedRole)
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

    private val _photoTriageState = MutableStateFlow<PhotoTriageUiState>(PhotoTriageUiState.Idle)
    val photoTriageState: StateFlow<PhotoTriageUiState> = _photoTriageState.asStateFlow()

    // 12-point Collaudo 16/12/2026 checklist — ALWAYS starts NON_ESEGUITO (never pre-passed)
    private val _collaudoChecklist = MutableStateFlow<List<CollaudoItem>>(SensorConnectorRegistry.initialCollaudoChecklist)
    val collaudoChecklist: StateFlow<List<CollaudoItem>> = _collaudoChecklist.asStateFlow()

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

    // Reactive operational monitor; no external AI calls or automatic administrative writes.
    val operationalQueue = citizenReportsState
        .map { state ->
            if (state is CloudUiState.Success) {
                val counts = state.data.groupingBy { it.moderationStatus }.eachCount()
                "Da valutare: ${counts["SEGNALATO"] ?: 0} • In verifica: ${counts["IN_VERIFICA"] ?: 0} • Confermate: ${counts["CONFERMATO"] ?: 0}"
            } else "Coda operativa: N/D"
        }.stateIn(viewModelScope, SharingStarted.Eagerly, "Coda operativa: N/D")

    val waterRotationsState: StateFlow<CloudUiState<List<WaterRotationNoticeDoc>>> =
        cloudRepo.observeWaterRotations(currentUserId).asCloudState("turni idrici")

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

    private val _operationalNotice = MutableStateFlow<String?>(null)
    val operationalNotice = _operationalNotice.asStateFlow()

    private fun publishOperationalNotice(message: String) {
        _operationalNotice.value = message
        noticePrefs?.edit()?.putString("last_notice", message)?.putBoolean("unread", true)?.apply()
    }

    private fun startOperationalMonitoring() {
        if (noticePrefs?.getBoolean("unread", false) == true) {
            _operationalNotice.value = noticePrefs.getString("last_notice", null)
        }
        viewModelScope.launch {
            var previous: Map<String, String>? = null
            citizenReportsState.collect { state ->
                if (state is CloudUiState.Success) {
                    val current = state.data.associate { it.id to it.moderationStatus }
                    val old = previous
                    previous = current
                    if (old != null) {
                        val added = current.keys.count { it !in old }
                        val changed = current.count { (id, status) -> id in old && old[id] != status }
                        if (added > 0 || changed > 0) {
                            publishOperationalNotice("Registro: $added nuove segnalazioni, $changed aggiornamenti di stato. Aprire Controllo operativo.")
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            var previousOverdue: Set<String>? = noticePrefs?.getStringSet("overdue_ids", emptySet())?.toSet()
            while (true) {
                val state = interventionsState.value
                if (state is CloudUiState.Success) {
                    val today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome"))
                    val overdue = state.data.filter { item ->
                        item.status != "COMPLETATO" && item.deadlineDate?.let {
                            runCatching { java.time.LocalDate.parse(it).isBefore(today) }.getOrDefault(false)
                        } == true
                    }.map { it.id }.toSet()
                    val newlyOverdue = overdue - previousOverdue.orEmpty()
                    previousOverdue = overdue
                    noticePrefs?.edit()?.putStringSet("overdue_ids", overdue)?.apply()
                    if (newlyOverdue.isNotEmpty()) {
                        publishOperationalNotice("Interventi: ${overdue.size} scadenze superate. Verificare il Registro.")
                    }
                }
                val reports = citizenReportsState.value
                val day = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome")).toString()
                if (reports is CloudUiState.Success && state is CloudUiState.Success && noticePrefs != null &&
                    noticePrefs.getString("briefing_day", "") != day) {
                    val open = reports.data.count { it.moderationStatus in setOf("SEGNALATO", "IN_VERIFICA", "CONFERMATO") }
                    val summary = "Sintesi $day: $open segnalazioni aperte; ${state.data.count { it.status != "COMPLETATO" }} interventi non completati. Dati disponibili, non verifica tecnica."
                    noticePrefs.edit().putString("briefing_day", day).putString("daily_summary", summary).apply()
                    publishOperationalNotice(summary)
                }
                kotlinx.coroutines.delay(60_000L)
            }
        }
    }

    fun clearOperationalNotice() {
        _operationalNotice.value = null
        noticePrefs?.edit()?.putBoolean("unread", false)?.apply()
    }

    init {
        startOperationalMonitoring()
        viewModelScope.launch {
            cloudRepo.ensureOrUpdateProfile(
                userId = currentUserId,
                displayName = userDisplayName,
                workspaceRole = _workspaceRole.value.name,
                languageCode = _language.value.code
            )

            // Local reports remain local pending explicit authorized transfer.

        }
        syncReal2026Sources()
    }

    private suspend fun syncUnsyncedLocalCitizenReports() {
        val dao = localDao ?: return
        val pending = runCatching { dao.getUnsyncedLocalCitizenReports() }.getOrDefault(emptyList())
        if (pending.isEmpty()) return
        var syncedCount = 0
        pending.forEach { local ->
            val res = cloudRepo.createCitizenReport(currentUserId, local.toCitizenReportDoc())
            if (res.isSuccess) {
                dao.markLocalCitizenReportSynced(local.localId)
                syncedCount++
            }
        }
        if (syncedCount > 0) {
            _feedbackBanner.value = "Acquisite $syncedCount segnalazioni inviate dal Portale Cittadini nel Cloud del Sindaco."
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
        viewModelScope.launch {
            cloudRepo.ensureOrUpdateProfile(currentUserId, userDisplayName, _workspaceRole.value.name, lang.code)
        }
    }

    fun setWorkspaceRole(role: WorkspaceRole) {
        if (role != authorizedRole) return
        _workspaceRole.value = role
        viewModelScope.launch {
            cloudRepo.ensureOrUpdateProfile(currentUserId, userDisplayName, role.name, _language.value.code)
        }
    }

    fun cycleCollaudoOutcome(number: Int) {
        _collaudoChecklist.value = _collaudoChecklist.value.map { item ->
            if (item.number == number) {
                val next = when (item.outcome) {
                    CollaudoOutcome.NON_ESEGUITO -> CollaudoOutcome.PASS
                    CollaudoOutcome.PASS -> CollaudoOutcome.FAIL
                    CollaudoOutcome.FAIL -> CollaudoOutcome.NON_ESEGUITO
                }
                item.copy(outcome = next)
            } else item
        }
    }

    fun clearFeedback() {
        _feedbackBanner.value = null
    }

    fun resetPhotoTriage() {
        _photoTriageState.value = PhotoTriageUiState.Idle
    }

    fun analyzePhotoEvidence(bitmap: Bitmap, categoryLabel: String) {
        viewModelScope.launch {
            _photoTriageState.value = PhotoTriageUiState.Analyzing
            try {
                val res = aiRepo.analyzePhotoEvidence(bitmap, categoryLabel)
                _photoTriageState.value = PhotoTriageUiState.Done(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: TimeoutCancellationException) {
                _photoTriageState.value = PhotoTriageUiState.Error("Timeout analisi visiva AI. Puoi comunque inviare la segnalazione manualmente.")
            } catch (e: Exception) {
                Log.e(TAG, "Photo AI analysis failed", e)
                _photoTriageState.value = PhotoTriageUiState.Error("Analisi visiva AI non disponibile: ${e.localizedMessage ?: "verifica connessione/App Check"}")
            }
        }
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
        if (!_workspaceRole.value.canModerate) {
            _feedbackBanner.value = "Ruolo ${_workspaceRole.value.labelIt}: sola segnalazione/lettura. Passa a Operatore/Tecnico per registrare nel Registro Criticità."
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.createProblem(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Criticità 2026 registrata (ID: ${it.take(8)})." },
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
        if (!_workspaceRole.value.canModerate) {
            _feedbackBanner.value = "Operazione negata per ruolo ${_workspaceRole.value.labelIt}."
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.updateProblemStatus(currentUserId, problemId, status, priority, recommendation)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Stato criticità aggiornato a ${status.labelIt}." },
                onFailure = { "Aggiornamento bloccato: ${it.localizedMessage ?: "stato chiuso o errore"}" }
            )
        }
    }

    fun createCitizenReport(draft: CitizenReportDoc) {
        viewModelScope.launch {
            val res = cloudRepo.createCitizenReport(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Segnalazione persistita in Cloud (ID: ${it.take(8)}) in stato SEGNALATO. Notifica interna registrata." },
                onFailure = { "Errore invio segnalazione: ${it.localizedMessage ?: "verifica i campi"}" }
            )
        }
    }

    fun updateCitizenReportWorkflow(
        reportId: String,
        newStatus: VerificationStatus,
        transitionReason: String,
        waterEvidenceClass: WaterEvidenceClass? = null,
        assignedTo: String? = null,
        assignedAuthority: String? = null,
        repairEvidenceNote: String? = null
    ) {
        if (!_workspaceRole.value.canModerate) {
            _feedbackBanner.value = "Separazione ruoli: un ${_workspaceRole.value.labelIt} non può modificare lo stato di una segnalazione."
            return
        }
        if (newStatus == VerificationStatus.ASSEGNATO && !_workspaceRole.value.canAssign) {
            _feedbackBanner.value = "Solo Operatore, Dirigente o Amministratore può assegnare internamente a un tecnico."
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.updateCitizenReportWorkflow(
                userId = currentUserId,
                actorDisplayName = "$userDisplayName (${_workspaceRole.value.labelIt})",
                reportId = reportId,
                newStatus = newStatus,
                transitionReason = transitionReason,
                waterEvidenceClass = waterEvidenceClass,
                assignedTo = assignedTo,
                assignedAuthority = assignedAuthority,
                repairEvidenceNote = repairEvidenceNote
            )
            _feedbackBanner.value = res.fold(
                onSuccess = { "Protocollo aggiornato a ${newStatus.labelIt} (registrato in Audit Log)." },
                onFailure = { "Transizione bloccata: ${it.localizedMessage ?: "verifica motivazione o prova riparazione"}" }
            )
        }
    }

    fun createWaterRotationNotice(draft: WaterRotationNoticeDoc) {
        if (!_workspaceRole.value.canModerate) {
            _feedbackBanner.value = "Ruolo ${_workspaceRole.value.labelIt}: non autorizzato a importare turnazioni."
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.createWaterRotationNotice(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Documento turnazione 2026 importato con hash SHA-256 (ID: ${it.take(8)})." },
                onFailure = { "Import turnazione respinto: ${it.localizedMessage ?: "verifica data 2026 e URL HTTPS"}" }
            )
        }
    }

    fun createIntervention(draft: InterventionDoc) {
        if (!_workspaceRole.value.canModerate) {
            _feedbackBanner.value = "Operazione negata per ruolo ${_workspaceRole.value.labelIt}."
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.createIntervention(currentUserId, draft)
            _feedbackBanner.value = res.fold(
                onSuccess = { "Intervento collegato registrato." },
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
        if (!_workspaceRole.value.canModerate) {
            _feedbackBanner.value = "Operazione negata per ruolo ${_workspaceRole.value.labelIt}."
            return
        }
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
            waterRotations = (waterRotationsState.value as? CloudUiState.Success)?.data.orEmpty(),
            interventions = (interventionsState.value as? CloudUiState.Success)?.data.orEmpty(),
            institutionalImports = (institutionalImportsState.value as? CloudUiState.Success)?.data.orEmpty()
        )

        if (trimmed.lowercase(java.util.Locale.ITALIAN) in setOf("priorità operative", "priorita operative", "priorità")) {
            val state = citizenReportsState.value
            val answer = if (state is CloudUiState.Success) buildString {
                appendLine("CODA OPERATIVA — stato documentato, non gravità stimata")
                for (status in listOf("CONFERMATO", "IN_VERIFICA", "SEGNALATO")) {
                    val group = state.data.filter { it.moderationStatus == status }
                    appendLine("$status: ${group.size}")
                    group.sortedBy { it.observationDate }.take(10).forEach {
                        appendLine("• ${it.observationDate} | ${it.category} | ${it.address}")
                    }
                }
                appendLine("Ordine per stato e data; verificare urgenza e responsabilità nel Registro.")
            } else "N/D — registro segnalazioni non disponibile."
            _aiMessages.value = _aiMessages.value.map { if (it.id == aiMsgId) it.copy(text = answer, isStreaming = false) else it }
            return
        }

        if (trimmed.lowercase(java.util.Locale.ITALIAN) == "controllo operativo") {
            val answer = buildString {
                appendLine("CONTROLLO OPERATIVO — analisi locale dei registri disponibili")
                val reports = citizenReportsState.value
                if (reports is CloudUiState.Success) {
                    val open = reports.data.filter { it.moderationStatus in setOf("SEGNALATO", "IN_VERIFICA", "CONFERMATO") }
                    appendLine("Segnalazioni aperte: ${open.size}")
                    val repeated = open.groupBy { it.category to it.address.trim().lowercase(java.util.Locale.ITALIAN) }
                        .filter { it.key.second.isNotBlank() && it.value.size > 1 }
                        .entries.sortedByDescending { it.value.size }
                    appendLine("Gruppi ricorrenti per categoria e indirizzo: ${repeated.size}")
                    repeated.take(10).forEach { appendLine("• ${it.key.first} | ${it.value.first().address} | ${it.value.size} segnalazioni") }
                    appendLine("Ricorrenza testuale: non prova di duplicazione o causa comune.")
                } else appendLine("Segnalazioni: N/D")
                val works = interventionsState.value
                if (works is CloudUiState.Success) {
                    val today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome"))
                    val active = works.data.filter { it.status != "COMPLETATO" }
                    val dated = active.mapNotNull { item ->
                        item.deadlineDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }?.let { item to it }
                    }
                    appendLine("Interventi non completati: ${active.size}")
                    appendLine("Scadenza assente o non valida: ${active.size - dated.size}")
                    val due = dated.filter { !it.second.isBefore(today) && !it.second.isAfter(today.plusDays(7)) }
                    appendLine("Scadenze nei prossimi 7 giorni (oggi incluso): ${due.size}")
                    due.sortedBy { it.second }.take(10).forEach { appendLine("• ${it.first.title} | ${it.second}") }
                    appendLine("Scadenze superate: ${dated.count { it.second.isBefore(today) }}")
                } else appendLine("Interventi: N/D")
                appendLine("Nessuna azione eseguita; verificare i dati e approvare eventuali interventi.")
            }
            _aiMessages.value = _aiMessages.value.map { if (it.id == aiMsgId) it.copy(text = answer, isStreaming = false) else it }
            return
        }

        if (trimmed.lowercase(java.util.Locale.ITALIAN) == "proposte operative") {
            val answer = buildString {
                appendLine("PROPOSTE OPERATIVE — da approvare nel Registro")
                val reports = citizenReportsState.value
                if (reports is CloudUiState.Success) {
                    val pending = reports.data.filter { it.moderationStatus == "SEGNALATO" }.sortedBy { it.observationDate }
                    appendLine("Da valutare: ${pending.size}")
                    pending.take(10).forEach { appendLine("• Verificare ${it.category} — ${it.address} (${it.observationDate})") }
                    val unassigned = reports.data.filter { it.moderationStatus == "CONFERMATO" && it.assignedAuthority.isNullOrBlank() }
                    appendLine("Confermate senza autorità registrata: ${unassigned.size}")
                    unassigned.take(10).forEach { appendLine("• Individuare ufficio competente: ${it.category} — ${it.address}") }
                } else appendLine("Segnalazioni: N/D")
                val interventions = interventionsState.value
                if (interventions is CloudUiState.Success) {
                    val today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Rome"))
                    val overdue = interventions.data.filter {
                        it.status != "COMPLETATO" && it.deadlineDate?.let { date ->
                            runCatching { java.time.LocalDate.parse(date).isBefore(today) }.getOrDefault(false)
                        } == true
                    }
                    appendLine("Interventi con scadenza superata: ${overdue.size}")
                    overdue.take(10).forEach { appendLine("• Riesaminare ${it.title} — scadenza ${it.deadlineDate}") }
                } else appendLine("Interventi: N/D")
                appendLine("Nessuna modifica automatica. Verificare priorità, competenza e documentazione.")
            }
            _aiMessages.value = _aiMessages.value.map { if (it.id == aiMsgId) it.copy(text = answer, isStreaming = false) else it }
            return
        }

        // Deterministic municipal briefing: no private records leave the device.
        if (trimmed.lowercase(java.util.Locale.ITALIAN).let { it == "briefing" || it == "briefing del sindaco" || it == "situazione comunale" }) {
            val reports = citizenReportsState.value
            val problems = problemsState.value
            val interventions = interventionsState.value
            val briefing = buildString {
                appendLine("BRIEFING OPERATIVO — dati disponibili sul dispositivo")
                if (reports is CloudUiState.Success) {
                    appendLine("Segnalazioni: ${reports.data.size}")
                    reports.data.groupingBy { it.moderationStatus }.eachCount().toSortedMap().forEach { (status, count) ->
                        appendLine("• $status: $count")
                    }
                    appendLine("Categorie più segnalate:")
                    reports.data.groupingBy { it.category }.eachCount().entries.sortedByDescending { it.value }.take(5).forEach {
                        appendLine("• ${it.key}: ${it.value}")
                    }
                } else appendLine("Segnalazioni: N/D — registro non disponibile")
                appendLine("Criticità registrate: ${if (problems is CloudUiState.Success) problems.data.size.toString() else "N/D"}")
                appendLine("Interventi registrati: ${if (interventions is CloudUiState.Success) interventions.data.size.toString() else "N/D"}")
                appendLine("Prossimo passo: verificare le segnalazioni aperte e assegnare gli interventi nel Registro.")
                appendLine("Sintesi automatica locale, non una verifica tecnica né un ordine di intervento.")
            }
            _aiMessages.value = _aiMessages.value.map { if (it.id == aiMsgId) it.copy(text = briefing, isStreaming = false) else it }
            return
        }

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
                            text = "Errore servizio AI: ${e.localizedMessage ?: "verifica connessione o App Check."}",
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
            "DATA_REQUEST" -> ExportPayload(
                fileName = "richiesta_dati_incontro_tecnico_canicatti_2026.txt",
                mimeType = "text/plain",
                content = buildString {
                    appendLine("Oggetto: Richiesta incontro tecnico e disponibilità dati — progetto pilota XILON CIVITAS AI")
                    appendLine("Data documento: ${IntegrityGuard.realTodayRomeIso()} (Europe/Rome)")
                    appendLine("Destinatari: Sig. Sindaco del Comune di Canicattì (ISTAT 084011), Ufficio Tecnico, SITR, Protezione Civile, AICA")
                    appendLine()
                    appendLine("Spett.le Comune di Canicattì,")
                    appendLine("propongo un incontro per valutare una piattaforma di supporto alla gestione delle criticità urbane, con particolare attenzione alle perdite idriche, viabilità, rifiuti e manutenzione.")
                    appendLine()
                    appendLine("Si richiede di individuare un referente tecnico e valutare, nei limiti delle autorizzazioni e delle licenze, la disponibilità in sola lettura dei seguenti dati:")
                    appendLine("- Cartografia SITR e inventari stradali;")
                    appendLine("- Turnazioni idriche ufficiali e avvisi (con coinvolgimento AICA);")
                    appendLine("- Registro guasti e interventi;")
                    appendLine("- Dati aggregati di pressione e portata (sola lettura, nessun controllo valvole);")
                    appendLine("- Inventari illuminazione pubblica e manutenzione;")
                    appendLine("- Documenti, ordinanze e lavori pubblici 2026;")
                    appendLine("- Eventuali interfacce di interoperabilità.")
                    appendLine()
                    appendLine("Prima di qualsiasi integrazione si propone di definire congiuntamente finalità, ruoli privacy (GDPR), sicurezza, conservazione, licenze, frequenza di aggiornamento e modalità di collaudo.")
                    appendLine("Non si richiedono credenziali personali o accessi indiscriminati.")
                    appendLine()
                    appendLine("Cordiali saluti,")
                    appendLine("XilonDev — Proposta Pilota Indipendente XILON CIVITAS AI (Canicattì 2026)")
                }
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
