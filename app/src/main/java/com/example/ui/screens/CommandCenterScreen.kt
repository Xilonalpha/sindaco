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
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Sensors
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.ModuleOperationalStatus
import com.example.domain.model.PriorityClass
import com.example.domain.model.SourceStatus
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.MediterraneanAzure
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningAmber

@Composable
fun CommandCenterScreen(
    labels: LocalizedLabels,
    isSyncing: Boolean,
    lastSyncSummary: SyncSummary?,
    observations: List<ObservationEntity>,
    satellites: List<SatelliteProductEntity>,
    sourceStatuses: List<SourceStatusEntity>,
    problems: List<UrbanProblemDoc>,
    citizenReports: List<CitizenReportDoc>,
    moduleStatuses: Map<Int, ModuleOperationalStatus>,
    dataQualityIssues: List<DataQualityIssue>,
    onSyncNow: () -> Unit,
    onOpenNewProblem: () -> Unit,
    onOpenCitizenReport: () -> Unit,
    onOpenInstitutionalImport: () -> Unit,
    onExportMayorDossier: () -> Unit,
    onOpenAssistant: () -> Unit
) {
    val confirmedCount = problems.count { it.safeVerificationStatus() == VerificationStatus.CONFERMATO }
    val inVerificationCount = problems.count { it.safeVerificationStatus() == VerificationStatus.IN_VERIFICA }
    val emergencyCount = problems.count { it.safePriorityClass() == PriorityClass.EMERGENZA_UFFICIALE }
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
        // Executive Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(CivicNavy, Color(0xFF144272), MediterraneanAzure)),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CENTRO DI COMANDO • CANICATTÌ",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF9ADCF9)
                            )
                            Text(
                                text = "Digital Twin Operativo 2026",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                        }
                        Button(
                            onClick = onSyncNow,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = CivicNavy
                            ),
                            modifier = Modifier.testTag("sync_2026_button")
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CivicNavy
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(labels.syncing, style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(labels.syncNow, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Text(
                        text = labels.noSimulatedDataNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatusMiniBadge(
                            text = "ISTAT 084011",
                            bg = Color.White.copy(alpha = 0.16f),
                            fg = Color.White
                        )
                        StatusMiniBadge(
                            text = "Moduli 2026: $verifiedModulesCount/40",
                            bg = Color.White.copy(alpha = 0.16f),
                            fg = Color.White
                        )
                        if (lastSyncSummary != null) {
                            StatusMiniBadge(
                                text = "Sync: ${lastSyncSummary.finishedAtIso.take(16).replace("T", " ")}",
                                bg = Color.White.copy(alpha = 0.16f),
                                fg = Color(0xFFA7F3D0)
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid (Real Counts Only — Never Fabricated)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = labels.officialEmergencies,
                        value = emergencyCount.toString(),
                        subtitle = "Classe massima",
                        accentColor = StatusEmergencyRed,
                        accentBg = StatusEmergencyBg,
                        icon = Icons.Filled.ErrorOutline,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = labels.confirmedProblems,
                        value = confirmedCount.toString(),
                        subtitle = "In verifica: $inVerificationCount",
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
                        title = labels.realObservations2026,
                        value = observations.size.toString(),
                        subtitle = "Sentinel-2: ${satellites.size}",
                        accentColor = StatusVerifiedGreen,
                        accentBg = StatusVerifiedBg,
                        icon = Icons.Filled.Sensors,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = labels.operationalSources,
                        value = "$operationalSources/${ModuleCatalog.allSources.size}",
                        subtitle = "Segnalazioni: ${citizenReports.size}",
                        accentColor = StatusInfoSlate,
                        accentBg = StatusInfoBg,
                        icon = Icons.Filled.Verified,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Operational Actions
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Azioni Operative Sindaco e Uffici",
                        style = MaterialTheme.typography.titleMedium
                    )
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
                        FilledTonalButton(
                            onClick = onOpenCitizenReport,
                            modifier = Modifier.weight(1f).testTag("quick_citizen_report")
                        ) {
                            Icon(Icons.Filled.ReportProblem, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Segnala", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenInstitutionalImport,
                            modifier = Modifier.weight(1f).testTag("quick_institutional_import")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import 2026", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onExportMayorDossier,
                            modifier = Modifier.weight(1f).testTag("quick_export_dossier")
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dossier", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Live 2026 Verified Telemetry Snapshot (Explicit null handling)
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
                            text = "Osservazioni Reali 2026 — Territorio",
                            style = MaterialTheme.typography.titleMedium
                        )
                        AssistChip(
                            onClick = onOpenAssistant,
                            label = { Text("Analisi AI") }
                        )
                    }

                    ObservationLine(
                        icon = Icons.Filled.Sensors,
                        label = "Meteorologia 2026 (M22)",
                        observation = latestWeather,
                        missingText = labels.missingData2026
                    )
                    ObservationLine(
                        icon = Icons.Filled.WaterDrop,
                        label = "Bilancio idrico climatico ET0 (M20 — Derivato)",
                        observation = latestDrought,
                        missingText = labels.missingData2026
                    )
                    ObservationLine(
                        icon = Icons.Filled.Sensors,
                        label = "Qualità aria Copernicus CAMS (M15 — Derivato)",
                        observation = latestAir,
                        missingText = labels.missingData2026
                    )
                    ObservationLine(
                        icon = Icons.Filled.ErrorOutline,
                        label = "Sismicità INGV 2026 (M26 — Area AG Est)",
                        observation = latestSeismic,
                        missingText = if (sourceStatuses.any { it.sourceId == "SRC_INGV_FDSNWS" && it.status == SourceStatus.OPERATIVA.name }) {
                            "Nessun evento sismico registrato nell'area monitorata nel 2026 (INGV verificato)."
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
                            Text("Copernicus Sentinel-2 2026 (M18/M19)", style = MaterialTheme.typography.titleSmall)
                            val satText = satellites.firstOrNull()?.let {
                                "${it.productId} • ${it.acquisitionDateIso.take(10)} • Nuvole ${it.cloudCoverPercent?.let { c -> "%.1f%%".format(c) } ?: "N/D"} • ${it.resolutionMeters}m"
                            } ?: labels.missingData2026
                            Text(satText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Water & Reservoirs Notice (AICA)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Acqua e Serbatoi AICA — Canicattì (M1–M4)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Serbatoi cittadini noti: Madonna Rocca, Bastianella, Santo Spirito. Pronto intervento AICA h24: 800 600 309.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val aicaObs = observations.firstOrNull { it.sourceId == "SRC_AICA" }
                    Text(
                        text = aicaObs?.evidenceExcerpt ?: "${IntegrityGuard.MISSING_DATA_IT} (nessun feed SCADA/turni strutturato pubblico AICA; utilizzare Import Istituzionale 2026 o registrare atto/avviso nel Registro Criticità).",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (aicaObs != null) MaterialTheme.colorScheme.onSurface else StatusWarningAmber
                    )
                }
            }
        }

        // Data Quality & Gaps Summary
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
                    color = accentColor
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
                    text = "Data: ${observation.observationDate} • SHA-256: ${observation.documentHash.take(10)} • ${observation.observationKind}",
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
