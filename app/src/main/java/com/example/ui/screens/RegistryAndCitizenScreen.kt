package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.integrity.IntegrityGuard
import com.example.domain.model.CitizenCategory
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.InterventionDoc
import com.example.domain.model.PriorityClass
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WaterEvidenceClass
import com.example.domain.model.WaterRotationNoticeDoc
import com.example.domain.model.WorkspaceRole
import com.example.ui.PhotoTriageUiState
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg

@Composable
fun RegistryAndCitizenScreen(
    currentRole: WorkspaceRole,
    problems: List<UrbanProblemDoc>,
    citizenReports: List<CitizenReportDoc>,
    waterRotations: List<WaterRotationNoticeDoc>,
    interventions: List<InterventionDoc>,
    photoTriageState: PhotoTriageUiState,
    initialTab: Int = 0,
    onAnalyzePhoto: (Bitmap, String) -> Unit,
    onResetPhotoTriage: () -> Unit,
    onCreateProblem: (UrbanProblemDoc) -> Unit,
    onUpdateProblemStatus: (String, VerificationStatus, PriorityClass, String?) -> Unit,
    onCreateCitizenReport: (CitizenReportDoc) -> Unit,
    onUpdateCitizenWorkflow: (
        reportId: String,
        newStatus: VerificationStatus,
        reason: String,
        evidenceClass: WaterEvidenceClass?,
        assignedTo: String?,
        assignedAuthority: String?,
        repairEvidenceNote: String?
    ) -> Unit,
    onCreateWaterRotation: (WaterRotationNoticeDoc) -> Unit,
    onCreateIntervention: (InterventionDoc) -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var showNewProblemDialog by remember { mutableStateOf(false) }
    var showNewCitizenDialog by remember { mutableStateOf(false) }
    var showNewRotationDialog by remember { mutableStateOf(false) }
    var workflowTarget by remember { mutableStateOf<Pair<CitizenReportDoc, Boolean>?>(null) }
    var interventionTargetProblem by remember { mutableStateOf<UrbanProblemDoc?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Segnalazioni (${citizenReports.size})", maxLines = 1) },
                modifier = Modifier.testTag("tab_citizen_reports")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Turni Acqua (${waterRotations.size})", maxLines = 1) },
                modifier = Modifier.testTag("tab_water_rotations")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("Criticità (${problems.size})", maxLines = 1) },
                modifier = Modifier.testTag("tab_problems_registry")
            )
        }

        when (activeTab) {
            0 -> CitizenReportsTab(
                currentRole = currentRole,
                citizenReports = citizenReports,
                waterRotations = waterRotations,
                onOpenNewDialog = { showNewCitizenDialog = true },
                onOpenTransition = { rep, reopen -> workflowTarget = rep to reopen }
            )

            1 -> WaterRotationsTab(
                currentRole = currentRole,
                waterRotations = waterRotations,
                onOpenNewRotation = { showNewRotationDialog = true }
            )

            2 -> UrbanProblemsTab(
                currentRole = currentRole,
                problems = problems,
                interventions = interventions,
                onOpenNewProblem = { showNewProblemDialog = true },
                onUpdateProblemStatus = onUpdateProblemStatus,
                onOpenIntervention = { interventionTargetProblem = it }
            )
        }
    }

    if (showNewCitizenDialog) {
        NewCitizenReportDialog(
            photoTriageState = photoTriageState,
            onAnalyzePhoto = onAnalyzePhoto,
            onResetPhotoTriage = onResetPhotoTriage,
            onDismiss = { showNewCitizenDialog = false },
            onSubmit = {
                onCreateCitizenReport(it)
                showNewCitizenDialog = false
            }
        )
    }

    workflowTarget?.let { (targetReport, isReopen) ->
        WaterWorkflowTransitionDialog(
            report = targetReport,
            currentRole = currentRole,
            isReopenMode = isReopen,
            onDismiss = { workflowTarget = null },
            onConfirm = { newStatus, reason, evidenceClass, assignedTo, assignedAuthority, repairNote ->
                onUpdateCitizenWorkflow(
                    targetReport.id,
                    newStatus,
                    reason,
                    evidenceClass,
                    assignedTo,
                    assignedAuthority,
                    repairNote
                )
                workflowTarget = null
            }
        )
    }

    if (showNewRotationDialog) {
        NewWaterRotationDialog(
            onDismiss = { showNewRotationDialog = false },
            onSubmit = {
                onCreateWaterRotation(it)
                showNewRotationDialog = false
            }
        )
    }

    if (showNewProblemDialog) {
        NewProblemDialog(
            onDismiss = { showNewProblemDialog = false },
            onSubmit = {
                onCreateProblem(it)
                showNewProblemDialog = false
            }
        )
    }

    interventionTargetProblem?.let { target ->
        NewInterventionDialog(
            problem = target,
            onDismiss = { interventionTargetProblem = null },
            onSubmit = {
                onCreateIntervention(it)
                interventionTargetProblem = null
            }
        )
    }
}

@Composable
private fun CitizenReportsTab(
    currentRole: WorkspaceRole,
    citizenReports: List<CitizenReportDoc>,
    waterRotations: List<WaterRotationNoticeDoc>,
    onOpenNewDialog: () -> Unit,
    onOpenTransition: (CitizenReportDoc, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onOpenNewDialog,
                modifier = Modifier.fillMaxWidth().testTag("open_new_citizen_report_dialog")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Nuova Segnalazione con Foto & GPS")
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = StatusInfoBg)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = StatusInfoSlate, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Protocollo Acqua & GDPR: Ogni segnalazione nasce in stato SEGNALATO. Una foto documenta acqua visibile in superficie, NON è una diagnosi della condotta. Chiusura RISOLTO ammessa solo con prova documentata di riparazione.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusInfoSlate
                    )
                }
            }
        }
        if (citizenReports.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = "Nessuna segnalazione reale presente nel database Cloud. Il sistema non inserisce mai segnalazioni demo o simulate.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        items(citizenReports, key = { it.id }) { rep ->
            val status = rep.safeModerationStatus()
            val evidence = rep.safeWaterEvidenceClass()

            // Spatio-temporal proximity duplicate check (< 50 m) — never deletes original evidence
            val nearbyDuplicates = remember(rep, citizenReports) {
                val lat1 = rep.latitude
                val lon1 = rep.longitude
                if (lat1 == null || lon1 == null) emptyList()
                else citizenReports.filter { other ->
                    other.id != rep.id &&
                        other.latitude != null &&
                        other.longitude != null &&
                        IntegrityGuard.haversineMeters(lat1, lon1, other.latitude, other.longitude) <= 50.0
                }
            }

            // Correlate water report with registered rotation zone (without claiming causality)
            val matchedRotation = remember(rep, waterRotations) {
                if (rep.safeCategory() != CitizenCategory.PERDITE_ACQUA) null
                else {
                    val tokens = rep.address.lowercase()
                        .split(Regex("[^a-z0-9àèéìòù]+"))
                        .filter { it.length >= 4 && it != "canicattì" && it != "canicatti" }
                    waterRotations.firstOrNull { rot ->
                        val zoneLower = rot.zoneOrStreet.lowercase()
                        tokens.any { tok -> zoneLower.contains(tok) }
                    }
                }
            }

            val (statusBg, statusFg) = when (status) {
                VerificationStatus.RISOLTO -> StatusVerifiedBg to StatusVerifiedGreen
                VerificationStatus.RESPINTO, VerificationStatus.SEGNALAZIONE_SMENTITA -> StatusEmergencyBg to StatusEmergencyRed
                VerificationStatus.CONFERMATO, VerificationStatus.ASSEGNATO, VerificationStatus.IN_CORSO -> StatusInfoBg to StatusInfoSlate
                else -> StatusWarningBg to StatusWarningAmber
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(rep.safeCategory().labelIt, style = MaterialTheme.typography.titleMedium)
                        StatusMiniBadge(status.labelIt, statusBg, statusFg)
                    }

                    evidence?.let {
                        StatusMiniBadge(it.labelIt, StatusInfoBg, StatusInfoSlate)
                    }

                    Text(rep.description, style = MaterialTheme.typography.bodySmall)

                    val gpsLine = if (rep.gpsConsentGranted && rep.latitude != null && rep.longitude != null) {
                        val acc = rep.gpsAccuracyMeters?.let { " ±${"%.0f".format(it)} m" } ?: ""
                        "GPS dispositivo: ${"%.5f".format(rep.latitude)}, ${"%.5f".format(rep.longitude)}$acc (NON posizione esatta condotta)"
                    } else {
                        "GPS: non allegato (indirizzo manuale)"
                    }
                    Text(
                        text = "${rep.address} • ${rep.observationTimestampRome.ifBlank { rep.observationDate }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = gpsLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!rep.photoMetadataHash.isNullOrBlank()) {
                        val kb = rep.fileSizeBytes?.let { "${it / 1024} KB" } ?: "N/D"
                        Text(
                            text = "Foto allegata • EXIF rimosso: ${if (rep.exifStripped) "Sì" else "No"} • ${rep.mimeType ?: "image/jpeg"} ($kb) • SHA-256: ${rep.photoMetadataHash.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusVerifiedGreen
                        )
                    }

                    if (!rep.aiVisualObservation.isNullOrBlank()) {
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = StatusInfoBg)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Osservazione Visiva AI: ${rep.aiVisualObservation}", style = MaterialTheme.typography.labelSmall, color = StatusInfoSlate)
                                rep.aiLimitations?.let { lim ->
                                    Text("Limiti: $lim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    if (!rep.assignedTo.isNullOrBlank()) {
                        Text(
                            text = "Assegnato a: ${rep.assignedTo} (${rep.assignedAuthority ?: "Ufficio Tecnico"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusInfoSlate
                        )
                    }
                    if (!rep.transitionReason.isNullOrBlank()) {
                        Text(
                            text = "Ultima motivazione audit: ${rep.transitionReason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!rep.repairEvidenceNote.isNullOrBlank()) {
                        Text(
                            text = "Prova riparazione documentata: ${rep.repairEvidenceNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusVerifiedGreen
                        )
                    }

                    if (nearbyDuplicates.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
                        ) {
                            Text(
                                text = "Avviso duplicato spaziale (< 50 m): ${nearbyDuplicates.size} segnalazione/i vicina/e (ID: ${nearbyDuplicates.joinToString { it.id.take(6) }}). Tutte le evidenze restano conservate separatamente.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarningAmber,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    matchedRotation?.let { rot ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = StatusInfoBg)
                        ) {
                            Text(
                                text = "Correlazione con turno idrico registrato (${rot.zoneOrStreet} — ${rot.safeScheduleStatus().labelIt}, ${rot.safeSourceClass().labelIt}): associazione territoriale, NON implica causalità.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusInfoSlate,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    Text(
                        text = "Anonimizzazione GDPR dichiarata: ${if (rep.privacyAnonymized) "Sì" else "No"} • Hash record: ${rep.contentHash.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Strict Role Separation (01_PROMPT_INTEGRARE.txt & 05_PROTOCOLLO_ACQUA.txt)
                    if (!currentRole.canModerate) {
                        Text(
                            text = "Ruolo ${currentRole.labelIt}: sola consultazione/invio (nessun permesso di moderazione o chiusura).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (!status.isClosedState()) {
                        FilledTonalButton(
                            onClick = { onOpenTransition(rep, false) },
                            modifier = Modifier.fillMaxWidth().testTag("manage_workflow_${rep.id}")
                        ) {
                            Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Aggiorna Stato / Protocollo Acqua")
                        }
                    } else if (status == VerificationStatus.RISOLTO) {
                        OutlinedButton(
                            onClick = { onOpenTransition(rep, true) },
                            modifier = Modifier.fillMaxWidth().testTag("reopen_report_${rep.id}")
                        ) {
                            Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Riapri per Ricomparsa (RISOLTO → IN_VERIFICA)")
                        }
                    } else {
                        Text(
                            text = "Stato chiuso immutabile (${status.labelIt}) ai sensi dell'Audit Log.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterRotationsTab(
    currentRole: WorkspaceRole,
    waterRotations: List<WaterRotationNoticeDoc>,
    onOpenNewRotation: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Tracciamento Turni Idrici Canicattì 2026 — Regola Anti-Confusione",
                        style = MaterialTheme.typography.titleSmall,
                        color = StatusWarningAmber
                    )
                    Text(
                        text = "• Fonti ufficiali (AICA / Comune di Canicattì) sempre separate dalle fonti civiche secondarie (es. turniacquacanicatti.it, canicattitoday.it).\n• Un turno PROGRAMMATO o CONFERMATO NON dimostra mai erogazione effettiva ai rubinetti.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarningAmber
                    )
                }
            }
        }
        item {
            if (currentRole.canModerate) {
                Button(
                    onClick = onOpenNewRotation,
                    modifier = Modifier.fillMaxWidth().testTag("open_new_water_rotation_dialog")
                ) {
                    Icon(Icons.Filled.WaterDrop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Importa Comunicato Turnazione 2026")
                }
            } else {
                Text(
                    text = "Ruolo ${currentRole.labelIt}: passa a Operatore/Tecnico per importare nuovi comunicati di turnazione 2026.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (waterRotations.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = "Nessun comunicato di turnazione 2026 importato finora. In attesa di accesso diretto AICA/Comune o importazione manuale verificata con URL e SHA-256.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        items(waterRotations, key = { it.id }) { rot ->
            val srcClass = rot.safeSourceClass()
            val schedStatus = rot.safeScheduleStatus()
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusMiniBadge(
                            text = if (srcClass.isOfficial) srcClass.labelIt else "SECONDARIA NON UFFICIALE",
                            bg = if (srcClass.isOfficial) StatusVerifiedBg else StatusWarningBg,
                            fg = if (srcClass.isOfficial) StatusVerifiedGreen else StatusWarningAmber
                        )
                        StatusMiniBadge(schedStatus.labelIt, StatusInfoBg, StatusInfoSlate)
                    }
                    Text(rot.zoneOrStreet, style = MaterialTheme.typography.titleMedium)
                    Text(rot.scheduledWindowText, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "Data rif.: ${rot.referenceDate} • Import: ${rot.importDate} • SHA-256: ${rot.documentHash.take(12)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Fonte: ${rot.sourceUrl}${rot.sourcePage?.let { " ($it)" } ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    rot.notes?.let { n ->
                        Text("Note: $n", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(
                        text = "Nota operativa: turno pubblicato — NON dimostra erogazione effettiva.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarningAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun UrbanProblemsTab(
    currentRole: WorkspaceRole,
    problems: List<UrbanProblemDoc>,
    interventions: List<InterventionDoc>,
    onOpenNewProblem: () -> Unit,
    onUpdateProblemStatus: (String, VerificationStatus, PriorityClass, String?) -> Unit,
    onOpenIntervention: (UrbanProblemDoc) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            if (currentRole.canModerate) {
                Button(
                    onClick = onOpenNewProblem,
                    modifier = Modifier.fillMaxWidth().testTag("open_new_problem_dialog")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Registra Criticità Verificabile 2026")
                }
            } else {
                Text(
                    text = "Ruolo ${currentRole.labelIt}: sola lettura sul Registro Criticità.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (problems.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(
                        text = "Nessuna criticità registrata nel 2026. Inserire solo segnalazioni, atti o sopralluoghi documentati con data 2026.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        items(problems, key = { it.id }) { p ->
            val linkedInterventions = interventions.filter { it.problemId == p.id }
            val status = p.safeVerificationStatus()
            val priority = p.safePriorityClass()
            val (pBg, pFg) = when (priority) {
                PriorityClass.EMERGENZA_UFFICIALE -> StatusEmergencyBg to StatusEmergencyRed
                PriorityClass.PRIORITA_ALTA_DOCUMENTATA -> StatusWarningBg to StatusWarningAmber
                else -> StatusInfoBg to StatusInfoSlate
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusMiniBadge(priority.labelIt, pBg, pFg)
                        StatusMiniBadge(
                            status.labelIt,
                            if (status == VerificationStatus.RISOLTO) StatusVerifiedBg else StatusInfoBg,
                            if (status == VerificationStatus.RISOLTO) StatusVerifiedGreen else StatusInfoSlate
                        )
                    }
                    Text(p.title, style = MaterialTheme.typography.titleMedium)
                    Text(p.description, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "M${p.moduleId} • ${p.address} (${p.safeLocationPrecision().labelIt}) • Data: ${p.observationDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Autorità: ${p.responsibleAuthority} • Prova: ${p.safeEvidenceType().labelIt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (p.documentedCostEur != null || p.affectedPopulation != null) {
                        Text(
                            text = "Costo doc.: ${p.documentedCostEur?.let { "€%.2f".format(it) } ?: "N/D"} • Pop. doc.: ${p.affectedPopulation ?: "N/D"}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    if (linkedInterventions.isNotEmpty()) {
                        linkedInterventions.forEach { inv ->
                            Text(
                                text = "→ Intervento [${inv.status}]: ${inv.title} | CUP: ${inv.cupCode ?: "N/D"} | Stanziato: ${inv.allocatedAmountEur?.let { "€%.0f".format(it) } ?: "N/D"} | Pagato: ${inv.paidAmountEur?.let { "€%.0f".format(it) } ?: "N/D"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusVerifiedGreen
                            )
                        }
                    }

                    if (!status.isClosedState() && currentRole.canModerate) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (status != VerificationStatus.CONFERMATO) {
                                FilledTonalButton(
                                    onClick = {
                                        onUpdateProblemStatus(
                                            p.id,
                                            VerificationStatus.CONFERMATO,
                                            priority,
                                            p.recommendation
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Conferma", maxLines = 1) }
                            }
                            OutlinedButton(
                                onClick = { onOpenIntervention(p) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Intervento", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    onUpdateProblemStatus(
                                        p.id,
                                        VerificationStatus.RISOLTO,
                                        priority,
                                        p.recommendation
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Risolto", maxLines = 1) }
                        }
                    } else if (status.isClosedState()) {
                        Text(
                            text = "Stato chiuso (${status.labelIt}) ai sensi delle regole di integrità audit.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
