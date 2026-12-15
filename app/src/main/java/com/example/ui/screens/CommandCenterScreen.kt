package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalizedLabels
import com.example.core.integrity.IntegrityGuard
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.data.local.SourceStatusEntity
import com.example.data.repository.SyncSummary
import com.example.domain.model.CitizenCategory
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.ModuleOperationalStatus
import com.example.domain.model.PriorityClass
import com.example.domain.model.SourceStatus
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WaterRotationNoticeDoc
import com.example.domain.model.WorkspaceRole
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.MediterraneanAzure
import com.example.ui.theme.SicilianGold
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg

@Composable
fun CommandCenterScreen(
    labels: LocalizedLabels,
    currentRole: WorkspaceRole,
    isSyncing: Boolean,
    lastSyncSummary: SyncSummary?,
    observations: List<ObservationEntity>,
    satellites: List<SatelliteProductEntity>,
    sourceStatuses: List<SourceStatusEntity>,
    problems: List<UrbanProblemDoc>,
    citizenReports: List<CitizenReportDoc>,
    waterRotations: List<WaterRotationNoticeDoc>,
    moduleStatuses: Map<Int, ModuleOperationalStatus>,
    dataQualityIssues: List<DataQualityIssue>,
    onSyncNow: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenMayorBriefing: () -> Unit,
    onSwitchToOperator: () -> Unit,
    onOpenNewProblem: () -> Unit,
    onOpenCitizenReport: () -> Unit,
    onOpenInstitutionalImport: () -> Unit,
    onExportMayorDossier: () -> Unit,
    onOpenAssistant: () -> Unit
) {
    val hasSynced = sourceStatuses.isNotEmpty()
    val confirmedProblems = problems.count { it.safeVerificationStatus() == VerificationStatus.CONFERMATO }
    val inVerificationProblems = problems.count { it.safeVerificationStatus() == VerificationStatus.IN_VERIFICA }
    val waterReports = citizenReports.filter { it.safeCategory() == CitizenCategory.PERDITE_ACQUA }
    val openCitizenReports = citizenReports.count { !it.safeModerationStatus().isClosedState() }
    val verifiedCitizenReports = citizenReports.count {
        val s = it.safeModerationStatus()
        s == VerificationStatus.CONFERMATO || s == VerificationStatus.ASSEGNATO || s == VerificationStatus.IN_CORSO || s == VerificationStatus.RISOLTO
    }
    val resolvedCitizenReports = citizenReports.count { it.safeModerationStatus() == VerificationStatus.RISOLTO }
    val gpsAccuracies = citizenReports.mapNotNull { it.gpsAccuracyMeters }
    val avgGpsAccuracyM = if (gpsAccuracies.isNotEmpty()) gpsAccuracies.average() else null

    val operationalSources = sourceStatuses.count { it.status == SourceStatus.OPERATIVA.name }
    val verifiedModulesCount = moduleStatuses.values.count { it == ModuleOperationalStatus.VERIFICATO_CON_DATI_REALI_2026 }

    val latestWeather = observations.firstOrNull { it.moduleId == 22 }
    val latestDrought = observations.firstOrNull { it.moduleId == 20 }
    val latestAir = observations.firstOrNull { it.moduleId == 15 }
    val latestSeismic = observations.firstOrNull { it.moduleId == 26 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("command_center_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. MAYOR OF CANICATTÌ EXECUTIVE HERO CARD (Mediterranean Civic Navy + Sicilian Gold Trim)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column {
                    // Sicilian Gold Institutional Top Accent Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .background(Brush.horizontalGradient(listOf(SicilianGold, Color(0xFFD99B26), SicilianGold)))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(CivicNavy, Color(0xFF10345B), MediterraneanAzure))
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.AccountBalance,
                                            contentDescription = null,
                                            tint = Color(0xFFF5C469),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "CITTÀ DI CANICATTÌ • ISTAT 084011",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFF5C469),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Cruscotto del Sindaco",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Quadro territoriale unico 2026 — perdite idriche, viabilità, rifiuti e manutenzione.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }

                            // Primary Mayor Executive Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenMap,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = CivicNavy
                                    ),
                                    modifier = Modifier.weight(1f).testTag("mayor_open_map_button")
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mappa Città", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = onOpenMayorBriefing,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD99B26),
                                        contentColor = CivicNavy
                                    ),
                                    modifier = Modifier.weight(1f).testTag("mayor_open_briefing_button")
                                ) {
                                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tavolo Sindaco", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusMiniBadge(
                                    text = if (lastSyncSummary != null) {
                                        "Fonti 2026: ${lastSyncSummary.operationalSources}/${lastSyncSummary.totalSourcesChecked} • ${lastSyncSummary.finishedAtIso.take(16).replace("T", " ")}"
                                    } else "Moduli con dati 2026: $verifiedModulesCount/40",
                                    bg = Color.White.copy(alpha = 0.16f),
                                    fg = Color.White
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.18f),
                                    onClick = { if (!isSyncing) onSyncNow() },
                                    modifier = Modifier.testTag("sync_2026_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isSyncing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Text("Sync...", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        } else {
                                            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Text("Aggiorna", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. HONEST INDEPENDENT PILOT NOTICE (02_PRESENTAZIONE_SINDACO.txt — NEVER claim official status yet)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = StatusWarningAmber,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Text(
                        text = IntegrityGuard.PILOT_DISCLAIMER_IT,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarningAmber,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 3. MAYOR'S 4 TERRITORIAL PRIORITIES KPI GRID (STRICTLY "N/D" when no real data exists)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Priorità Territoriali Reali — Canicattì",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Perdite Idriche",
                        value = if (waterReports.isEmpty()) "N/D" else waterReports.size.toString(),
                        subtitle = if (waterReports.isEmpty()) "Nessuna segnalazione reale" else "Aperte: ${waterReports.count { !it.safeModerationStatus().isClosedState() }}",
                        accentColor = MediterraneanAzure,
                        accentBg = StatusInfoBg,
                        icon = Icons.Filled.WaterDrop,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Segnalazioni Aperte",
                        value = if (citizenReports.isEmpty()) "N/D" else openCitizenReports.toString(),
                        subtitle = if (citizenReports.isEmpty()) "Zero dati simulati" else "Totali: ${citizenReports.size} • Risolte: $resolvedCitizenReports",
                        accentColor = StatusWarningAmber,
                        accentBg = StatusWarningBg,
                        icon = Icons.Filled.ReportProblem,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = labels.confirmedProblems,
                        value = if (problems.isEmpty()) "N/D" else confirmedProblems.toString(),
                        subtitle = if (problems.isEmpty()) "Nessuna criticità registrata" else "In verifica: $inVerificationProblems",
                        accentColor = StatusEmergencyRed,
                        accentBg = StatusEmergencyBg,
                        icon = Icons.Filled.ErrorOutline,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = labels.operationalSources,
                        value = if (!hasSynced) "N/D" else "$operationalSources/${ModuleCatalog.allSources.size}",
                        subtitle = if (!hasSynced && observations.isEmpty()) "Osservazioni 2026: N/D" else "Osservazioni 2026: ${observations.size}",
                        accentColor = StatusVerifiedGreen,
                        accentBg = StatusVerifiedBg,
                        icon = Icons.Filled.Verified,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. 5 MEASURABLE PILOT INDICATORS FOR THE MAYOR (02_PRESENTAZIONE_SINDACO.txt — Zero fake numbers!)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Indicatori Misurabili del Pilota (Proposta Sindaco)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Calcolati esclusivamente da segnalazioni reali registrate. Nessuna stima o numero fittizio.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    val verifiedPct = if (citizenReports.isEmpty()) "N/D (nessuna segnalazione)"
                    else "${(verifiedCitizenReports * 100) / citizenReports.size}% ($verifiedCitizenReports/${citizenReports.size})"
                    val gpsQual = avgGpsAccuracyM?.let { "±${"%.1f".format(it)} m (media su ${gpsAccuracies.size} rilievi GPS)" }
                        ?: "N/D (nessun rilievo GPS acquisito)"
                    val resolutionStr = if (resolvedCitizenReports == 0) "N/D (nessuna chiusura con prova riparazione)"
                    else "$resolvedCitizenReports casi chiusi con prova documentata"

                    MetricRow("1. Qualità localizzazione GPS", gpsQual)
                    MetricRow("2. Segnalazioni verificate", verifiedPct)
                    MetricRow("3. Risoluzioni documentate", resolutionStr)
                    MetricRow("4. Tempo acquisizione / presa in carico", "N/D — misurato su collaudo operativo")
                }
            }
        }

        // 5. EXECUTIVE & OPERATIONAL ACTIONS (with transparent Role Separation + 1-tap Demo Operator switch)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Azioni (${currentRole.labelIt})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (!currentRole.canModerate) {
                            AssistChip(
                                onClick = onSwitchToOperator,
                                leadingIcon = { Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Vista Operatore") },
                                modifier = Modifier.testTag("switch_to_operator_chip")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenCitizenReport,
                            modifier = Modifier.weight(1f).testTag("quick_citizen_report")
                        ) {
                            Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Segnala + Foto", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onExportMayorDossier,
                            modifier = Modifier.weight(1f).testTag("quick_export_dossier")
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dossier Sindaco", maxLines = 1)
                        }
                    }

                    if (currentRole.canModerate) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenNewProblem,
                                modifier = Modifier.weight(1f).testTag("quick_new_problem")
                            ) {
                                Icon(Icons.Filled.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(labels.newProblem, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenInstitutionalImport,
                                modifier = Modifier.weight(1f).testTag("quick_institutional_import")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import 2026", maxLines = 1)
                            }
                        }
                    } else {
                        Text(
                            text = "In vista esecutiva Sindaco i dati operativi sono in sola lettura per separazione dei ruoli. Passa a 'Vista Operatore' per collaudare la presa in carico e le transizioni di stato.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 6. WATER & ROTATIONS EXECUTIVE CARD (Zero fabricated reservoir or SCADA claims)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Acqua & Turnazioni Canicattì 2026 (M1–M4)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Telemetria SCADA / portata / pressione: NON COLLEGATA (in attesa di convenzione tecnica con AICA in sola lettura). Nessuna portata viene dedotta da fotografie o calendari.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val officialCount = waterRotations.count { it.safeSourceClass().isOfficial }
                    val secondaryCount = waterRotations.size - officialCount
                    Text(
                        text = if (waterRotations.isEmpty()) {
                            "${IntegrityGuard.MISSING_DATA_IT} (nessun comunicato turnazione 2026 importato; usa Registro → Turni Acqua)."
                        } else {
                            "Documenti turnazione 2026 importati: $officialCount ufficiali (AICA/Comune), $secondaryCount secondari civici (non ufficiali). Il turno programmato non dimostra erogazione effettiva."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (waterRotations.isNotEmpty()) MaterialTheme.colorScheme.onSurface else StatusWarningAmber
                    )
                }
            }
        }

        // 7. OPEN DATA 2026 ENVIRONMENTAL SNAPSHOT
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quadro Ambientale Open Data 2026",
                            style = MaterialTheme.typography.titleMedium
                        )
                        AssistChip(
                            onClick = onOpenAssistant,
                            label = { Text("Chiedi all'AI") }
                        )
                    }

                    ObservationLine(
                        icon = Icons.Filled.Sensors,
                        label = "Meteorologia 2026 (Open-Meteo)",
                        observation = latestWeather,
                        missingText = labels.missingData2026
                    )
                    ObservationLine(
                        icon = Icons.Filled.WaterDrop,
                        label = "Bilancio idrico climatico ET0 (Derivato)",
                        observation = latestDrought,
                        missingText = labels.missingData2026
                    )
                    ObservationLine(
                        icon = Icons.Filled.Sensors,
                        label = "Qualità aria Copernicus CAMS (Derivato)",
                        observation = latestAir,
                        missingText = labels.missingData2026
                    )
                    ObservationLine(
                        icon = Icons.Filled.ErrorOutline,
                        label = "Sismicità INGV 2026 (Area Agrigento Est)",
                        observation = latestSeismic,
                        missingText = if (sourceStatuses.any { it.sourceId == "SRC_INGV_FDSNWS" && it.status == SourceStatus.OPERATIVA.name }) {
                            "Nessun evento sismico registrato nell'area monitorata nel 2026 (query INGV verificata)."
                        } else labels.missingData2026
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.SatelliteAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text("Copernicus Sentinel-2 2026", style = MaterialTheme.typography.titleSmall)
                            val satText = satellites.firstOrNull()?.let {
                                "${it.productId} • ${it.acquisitionDateIso.take(10)} • Nuvole ${it.cloudCoverPercent?.let { c -> "%.1f%%".format(c) } ?: "N/D"} • ${it.resolutionMeters}m"
                            } ?: labels.missingData2026
                            Text(satText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 8. DATA QUALITY & GAPS SUMMARY
        item {
            Text(
                text = labels.dataQualityTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(dataQualityIssues.take(5), key = { it.id }) { issue ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (issue.severity == "ALTA") StatusWarningBg else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(issue.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusMiniBadge(
                            text = issue.severity,
                            bg = if (issue.severity == "ALTA") StatusEmergencyBg else StatusInfoBg,
                            fg = if (issue.severity == "ALTA") StatusEmergencyRed else StatusInfoSlate
                        )
                    }
                    Text(issue.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    accentBg: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentBg,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ObservationLine(
    icon: ImageVector,
    label: String,
    observation: ObservationEntity?,
    missingText: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (observation != null) StatusVerifiedGreen else StatusWarningAmber,
            modifier = Modifier.size(18.dp).padding(top = 2.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = observation?.evidenceExcerpt ?: missingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (observation != null) MaterialTheme.colorScheme.onSurface else StatusWarningAmber
            )
            if (observation != null) {
                Text(
                    text = "Data: ${observation.observationDate} • SHA-256: ${observation.documentHash.take(10)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StatusMiniBadge(text: String, bg: Color, fg: Color) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
