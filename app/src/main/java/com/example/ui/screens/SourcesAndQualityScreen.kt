package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.IngestionJobEntity
import com.example.data.local.SourceStatusEntity
import com.example.domain.model.AuditLogDoc
import com.example.domain.model.CivicModuleDefinition
import com.example.domain.model.CollaudoItem
import com.example.domain.model.CollaudoOutcome
import com.example.domain.model.DataQualityIssue
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.SensorConnectorRegistry
import com.example.domain.model.SourceStatus
import com.example.domain.model.WorkspaceRole
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg

@Composable
fun SourcesAndQualityScreen(
    currentRole: WorkspaceRole,
    sourceStatuses: List<SourceStatusEntity>,
    recentJobs: List<IngestionJobEntity>,
    dataQualityIssues: List<DataQualityIssue>,
    institutionalImports: List<InstitutionalImportDoc>,
    auditLogs: List<AuditLogDoc>,
    collaudoChecklist: List<CollaudoItem>,
    onCycleCollaudo: (Int) -> Unit,
    onExport: (String) -> Unit,
    onOpenInstitutionalImport: () -> Unit
) {
    val statusMap = remember(sourceStatuses) { sourceStatuses.associateBy { it.sourceId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("sources_registry_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Export Dossier & Open Data Section
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Esportazione Rapporto Italiano & Dataset 2026", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Esporta file locali verificati con hash SHA-256 (nessuna statistica fittizia; nessuna trasmissione automatica di atti ufficiali senza autorizzazione).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onExport("MD") },
                            modifier = Modifier.weight(1f).testTag("export_dossier_md")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dossier .MD", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onExport("JSON") },
                            modifier = Modifier.weight(1f).testTag("export_dataset_json")
                        ) { Text("Dataset JSON", maxLines = 1) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onExport("CSV") },
                            modifier = Modifier.weight(1f).testTag("export_csv")
                        ) { Text("Criticità CSV", maxLines = 1) }
                        OutlinedButton(
                            onClick = { onExport("GEOJSON") },
                            modifier = Modifier.weight(1f).testTag("export_geojson")
                        ) { Text("GIS GeoJSON", maxLines = 1) }
                    }
                    if (currentRole.canModerate) {
                        FilledTonalButton(
                            onClick = onOpenInstitutionalImport,
                            modifier = Modifier.fillMaxWidth().testTag("open_institutional_import_sources")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Importa Dataset Istituzionale 2026 (CSV / JSON)")
                        }
                    }
                }
            }
        }

        // P1 Modular Sensor & Telemetry Connectors (Strictly Read-Only, Zero Fake Access)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.SensorsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Connettori Modulari P1 (Sola Lettura — Zero Accessi Fittizi)", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(SensorConnectorRegistry.p1Connectors, key = { it.connectorId }) { spec ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(spec.nameIt, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusMiniBadge(spec.status.labelIt, StatusWarningBg, StatusWarningAmber)
                    }
                    Text(
                        text = "Protocollo: ${spec.protocol} • Copertura: ${spec.coverageStatus.labelIt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Vincolo sicurezza: ${spec.securityConstraintIt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Autorizzazione richiesta: ${spec.requiredAuthorizationIt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEmergencyRed
                    )
                }
            }
        }

        // Collaudo 16/12/2026 — 12-Point Field Verification Checklist (Starts strictly NON ESEGUITO)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Checklist Collaudo 16/12/2026 (Stato iniziale: NON ESEGUITO)", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(collaudoChecklist, key = { it.number }) { item ->
            val (cBg, cFg) = when (item.outcome) {
                CollaudoOutcome.PASS -> StatusVerifiedBg to StatusVerifiedGreen
                CollaudoOutcome.FAIL -> StatusEmergencyBg to StatusEmergencyRed
                CollaudoOutcome.NON_ESEGUITO -> StatusWarningBg to StatusWarningAmber
            }
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCycleCollaudo(item.number) }
                    .testTag("collaudo_item_${item.number}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.number}. ${item.descriptionIt}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    StatusMiniBadge(item.outcome.labelIt, cBg, cFg)
                }
            }
        }

        // Source Registry (All Registered Official + Secondary Unofficial Sources)
        item {
            Text(
                text = "Registro Fonti (${ModuleCatalog.allSources.size}) — Ufficiali vs Secondarie",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(ModuleCatalog.allSources, key = { it.sourceId }) { src ->
            val st = statusMap[src.sourceId]
            val statusEnum = SourceStatus.entries.firstOrNull { it.name == st?.status }
                ?: SourceStatus.VERIFICA_NECESSARIA
            val (bg, fg) = when {
                src.isSecondaryUnofficial -> StatusWarningBg to StatusWarningAmber
                statusEnum == SourceStatus.OPERATIVA -> StatusVerifiedBg to StatusVerifiedGreen
                statusEnum == SourceStatus.PARZIALMENTE_DISPONIBILE -> StatusInfoBg to StatusInfoSlate
                statusEnum == SourceStatus.NON_RAGGIUNGIBILE || statusEnum == SourceStatus.ACCESSO_RISERVATO -> StatusEmergencyBg to StatusEmergencyRed
                else -> StatusWarningBg to StatusWarningAmber
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (src.isSecondaryUnofficial) StatusWarningBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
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
                        Text(src.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusMiniBadge(
                            if (src.isSecondaryUnofficial) "SECONDARIA NON UFFICIALE" else statusEnum.labelIt,
                            bg,
                            fg
                        )
                    }
                    Text(
                        text = "${src.institution} • Licenza: ${src.license} • Metodo: ${src.method}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = src.url,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = src.accessNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!src.isSecondaryUnofficial) {
                        Text(
                            text = "HTTP: ${st?.httpCode ?: "N/D"} • Record 2026: ${st?.eligibleRecordCount ?: "N/D"} • Ultima verifica: ${st?.lastCheckIso?.take(19) ?: "Mai"}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    val hash = st?.responseHash
                    if (!hash.isNullOrBlank()) {
                        Text(
                            text = "SHA-256: ${hash.take(24)}...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val err = st?.lastError
                    if (!err.isNullOrBlank()) {
                        Text(
                            text = "Nota/Errore: $err",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusWarningAmber
                        )
                    }
                }
            }
        }

        // Institutional Imports Recorded
        if (institutionalImports.isNotEmpty()) {
            item {
                Text("Import Istituzionali 2026 (${institutionalImports.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(institutionalImports, key = { it.id }) { imp ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${imp.title} (M${imp.moduleId})", style = MaterialTheme.typography.titleSmall)
                        Text("${imp.sourceAuthority} • ${imp.format} • ${imp.recordCount} righe • Anno ${imp.referenceYear}", style = MaterialTheme.typography.labelSmall)
                        Text("SHA-256: ${imp.contentHash.take(20)}...", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Recent Ingestion Jobs
        if (recentJobs.isNotEmpty()) {
            item {
                Text("Log Sincronizzazioni Recenti (${recentJobs.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(recentJobs.take(10), key = { it.jobId }) { job ->
                Text(
                    text = "• ${job.sourceId} [${job.status}] +${job.recordsImported} rec. (scartati !=2026: ${job.recordsRejectedNon2026}) @ ${job.finishedAtIso.take(19)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Immutable Audit Trail
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Audit Log Immutabile Append-Only (${auditLogs.size})", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(auditLogs.take(20), key = { it.id }) { log ->
            Text(
                text = "• [${log.action}] ${log.entityType}#${log.entityId.take(8)} — ${log.details}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun InstitutionalImportDialog(
    initialModule: CivicModuleDefinition?,
    onDismiss: () -> Unit,
    onImport: (Int, String, String, String, String) -> Unit
) {
    var moduleIdText by remember { mutableStateOf((initialModule?.id ?: 35).toString()) }
    var title by remember { mutableStateOf(initialModule?.let { "Dataset Istituzionale 2026 — ${it.titleIt}" } ?: "") }
    var authority by remember { mutableStateOf(initialModule?.responsibleAuthority ?: "Comune di Canicattì") }
    var format by remember { mutableStateOf("CSV") }
    var rawContent by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Istituzionale Verificato 2026") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Carica dati CSV o JSON ufficiali 2026 per moduli non pubblici (es. Bilancio BDAP, OSL, AICA turni, Albo Pretorio). I dati privi di riferimento 2026 vengono respinti.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = moduleIdText,
                    onValueChange = { moduleIdText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Numero Modulo (1–40)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titolo dataset ufficiale*") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = authority,
                    onValueChange = { authority = it },
                    label = { Text("Ente / Ufficio emittente*") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("CSV", "JSON", "GEOJSON").forEach { f ->
                        OutlinedButton(onClick = { format = f }) {
                            Text(if (format == f) "✓ $f" else f)
                        }
                    }
                }
                OutlinedTextField(
                    value = rawContent,
                    onValueChange = { rawContent = it },
                    label = { Text("Incolla righe CSV/JSON con data 2026*") },
                    minLines = 4,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("institutional_import_content")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val modId = (moduleIdText.toIntOrNull() ?: 35).coerceIn(1, 40)
                    onImport(modId, title, authority, format, rawContent)
                },
                enabled = title.trim().length >= 3 && rawContent.contains("2026"),
                modifier = Modifier.testTag("confirm_institutional_import")
            ) { Text("Verifica e Importa") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    )
}
