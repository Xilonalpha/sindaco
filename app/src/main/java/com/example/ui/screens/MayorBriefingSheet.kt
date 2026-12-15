package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.integrity.IntegrityGuard
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.SicilianGold
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg

/**
 * Institutional Presentation & Technical Data Request Sheet tailored for the Mayor of Canicattì
 * (aligned verbatim with 02_PRESENTAZIONE_SINDACO.txt and 03_RICHIESTA_DATI.txt).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MayorBriefingSheet(
    onDismiss: () -> Unit,
    onExportMayorDossier: () -> Unit,
    onExportDataRequestLetter: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Filled.AccountBalance,
                    contentDescription = null,
                    tint = CivicNavy,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Proposta Pilota per il Sindaco di Canicattì",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Comune di Canicattì (ISTAT 084011) • 16 dicembre 2026 • XilonDev",
                        style = MaterialTheme.typography.labelSmall,
                        color = SicilianGold
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Presentazione Sindaco") },
                    modifier = Modifier.testTag("briefing_tab_mayor")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Richiesta Dati & AICA") },
                    modifier = Modifier.testTag("briefing_tab_data_request")
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusInfoBg)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Obiettivo Istituzionale",
                                style = MaterialTheme.typography.titleSmall,
                                color = StatusInfoSlate
                            )
                            Text(
                                text = "Fornire al Sindaco e agli uffici comunali un quadro territoriale unico delle criticità documentate a Canicattì, con localizzazione reale, evidenze fotografiche, responsabilità e stato verificabile degli interventi.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    BriefingBullet(
                        title = "Priorità iniziali del pilota",
                        body = "Perdite idriche, viabilità, rifiuti e manutenzione urbana — con acquisizione geolocalizzata, consultazione atti pubblici 2026 e organizzazione del lavoro degli operatori."
                    )
                    BriefingBullet(
                        title = "Garanzie di rigore e trasparenza",
                        body = "Esclusivamente osservazioni reali 2026. Una segnalazione non equivale mai a una diagnosi tecnica della condotta. La copertura in tempo reale dipende solo dai flussi effettivamente collegati."
                    )
                    BriefingBullet(
                        title = "5 Indicatori Misurabili proposti al Sindaco",
                        body = "1) Tempo di acquisizione • 2) Tempo di presa in carico • 3) Qualità della localizzazione (±m) • 4) Percentuale di segnalazioni verificate • 5) Tempo di risoluzione documentata."
                    )

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = StatusWarningAmber, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${IntegrityGuard.PILOT_DISCLAIMER_IT} Nessun accesso a sistemi riservati è presunto e non viene promesso alcun rilevamento universale o risparmio non misurato.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWarningAmber
                            )
                        }
                    }

                    Button(
                        onClick = onExportMayorDossier,
                        modifier = Modifier.fillMaxWidth().testTag("briefing_export_dossier")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Esporta Dossier per il Sindaco (.md)")
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusVerifiedBg)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = StatusVerifiedGreen, modifier = Modifier.size(20.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Tavolo Tecnico Proposto",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StatusVerifiedGreen
                                )
                                Text(
                                    text = "Incontro con Referente Tecnico Comunale, SITR, Ufficio Tecnico, Protezione Civile e gestore idrico AICA.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    Text(
                        text = "Dati richiesti nei limiti di autorizzazioni e licenze (sola lettura):",
                        style = MaterialTheme.typography.titleSmall
                    )
                    listOf(
                        "Cartografia SITR e inventari stradali comunali",
                        "Turnazioni idriche ufficiali e avvisi (coinvolgimento AICA)",
                        "Registro guasti e stato interventi manutentivi",
                        "Dati aggregati di pressione e portata in SOLA LETTURA (nessun controllo valvole)",
                        "Inventari illuminazione pubblica e manutenzione urbana",
                        "Documenti, ordinanze e lavori pubblici 2026",
                        "Interfacce di interoperabilità previa definizione di privacy, ruoli, sicurezza, conservazione e collaudo"
                    ).forEach { line ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Filled.CheckCircleOutline,
                                contentDescription = null,
                                tint = CivicNavy,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Text(line, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Nota di sicurezza: non si richiedono credenziali personali o accessi indiscriminati. Eventuali telemetrie sono esclusivamente in sola lettura per i soggetti autorizzati.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FilledTonalButton(
                        onClick = onExportDataRequestLetter,
                        modifier = Modifier.fillMaxWidth().testTag("briefing_export_data_request")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Esporta Lettera Richiesta Dati & AICA (.txt)")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun BriefingBullet(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = CivicNavy)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
