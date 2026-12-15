package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizedLabels
import com.example.data.local.ObservationEntity
import com.example.data.local.SatelliteProductEntity
import com.example.domain.model.CivicModuleDefinition
import com.example.domain.model.InstitutionalImportDoc
import com.example.domain.model.MacroDomain
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.ModuleOperationalStatus
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg

@Composable
fun Modules40Screen(
    language: AppLanguage,
    labels: LocalizedLabels,
    moduleStatuses: Map<Int, ModuleOperationalStatus>,
    observations: List<ObservationEntity>,
    satellites: List<SatelliteProductEntity>,
    institutionalImports: List<InstitutionalImportDoc>,
    onRequestInstitutionalImport: (CivicModuleDefinition) -> Unit
) {
    var selectedDomain by remember { mutableStateOf<MacroDomain?>(null) }
    var query by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<Int?>(null) }

    val filtered = remember(selectedDomain, query, language) {
        val q = query.trim().lowercase()
        ModuleCatalog.allModules.filter { m ->
            val domainOk = selectedDomain == null || m.domain == selectedDomain
            val textOk = q.isBlank() ||
                m.titleIt.lowercase().contains(q) ||
                m.titleRo.lowercase().contains(q) ||
                m.titleEn.lowercase().contains(q) ||
                m.responsibleAuthority.lowercase().contains(q) ||
                m.id.toString() == q
            domainOk && textOk
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cerca tra i 40 moduli (es. acqua, strade, bilancio, sismi)...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("modules_search_input")
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedDomain == null,
                    onClick = { selectedDomain = null },
                    label = { Text("Tutti (40)") }
                )
                MacroDomain.entries.forEach { domain ->
                    val label = when (language) {
                        AppLanguage.RO -> domain.labelRo
                        AppLanguage.EN -> domain.labelEn
                        AppLanguage.IT -> domain.labelIt
                    }
                    FilterChip(
                        selected = selectedDomain == domain,
                        onClick = { selectedDomain = if (selectedDomain == domain) null else domain },
                        label = { Text(label) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("modules_40_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { mod ->
                val status = moduleStatuses[mod.id] ?: ModuleOperationalStatus.IMPLEMENTATO
                val modObs = observations.filter { it.moduleId == mod.id }
                val modImps = institutionalImports.filter { it.moduleId.toInt() == mod.id }
                val isExpanded = expandedId == mod.id
                val title = when (language) {
                    AppLanguage.RO -> mod.titleRo
                    AppLanguage.EN -> mod.titleEn
                    AppLanguage.IT -> mod.titleIt
                }
                val (badgeBg, badgeFg) = when (status) {
                    ModuleOperationalStatus.VERIFICATO_CON_DATI_REALI_2026 -> StatusVerifiedBg to StatusVerifiedGreen
                    ModuleOperationalStatus.PARZIALMENTE_OPERATIVO -> StatusInfoBg to StatusInfoSlate
                    else -> StatusWarningBg to StatusWarningAmber
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedId = if (isExpanded) null else mod.id }
                        .testTag("module_card_${mod.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MODULO ${mod.id.toString().padStart(2, '0')} • ${mod.domain.labelIt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(title, style = MaterialTheme.typography.titleMedium)
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Espandi modulo ${mod.id}"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusMiniBadge(text = status.labelIt, bg = badgeBg, fg = badgeFg)
                            Text(
                                text = "Oss. 2026: ${modObs.size} • Import: ${modImps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (isExpanded) {
                            HorizontalDivider()
                            Text(
                                text = "Autorità competente: ${mod.responsibleAuthority}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "Nota scientifica e metodologica: ${mod.scientificNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (modObs.isEmpty() && modImps.isEmpty()) {
                                Text(
                                    text = labels.missingData2026,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarningAmber
                                )
                            } else {
                                modObs.take(4).forEach { obs ->
                                    Text(
                                        text = "• [${obs.observationDate.take(10)}] ${obs.evidenceExcerpt} (SHA256: ${obs.documentHash.take(8)})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                modImps.take(3).forEach { imp ->
                                    Text(
                                        text = "• [Import ${imp.format} 2026] ${imp.title} — ${imp.recordCount} righe (${imp.sourceAuthority})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusVerifiedGreen
                                    )
                                }
                            }

                            if (mod.sourceIds.contains("SRC_COPERNICUS_CDSE") && satellites.isNotEmpty()) {
                                Text(
                                    text = "Prodotti Copernicus Sentinel-2 2026 (${satellites.size}): ${satellites.first().productId} (${satellites.first().acquisitionDateIso.take(10)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }

                            if (mod.supportsInstitutionalImport) {
                                FilledTonalButton(
                                    onClick = { onRequestInstitutionalImport(mod) },
                                    modifier = Modifier.testTag("import_module_${mod.id}")
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Import Istituzionale 2026 (CSV/JSON)")
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
