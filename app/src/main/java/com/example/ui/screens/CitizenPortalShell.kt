package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.Localization
import com.example.core.integrity.IntegrityGuard
import com.example.data.local.LocalCitizenReportEntity
import com.example.data.local.ObservationEntity
import com.example.domain.model.CitizenCategory
import com.example.domain.model.ModuleCatalog
import com.example.ui.CitizenPortalViewModel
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
import com.example.ui.toCitizenReportDoc

private enum class CitizenTab(val labelIt: String, val icon: ImageVector, val testTag: String) {
    REPORT("Segnala", Icons.Filled.ReportProblem, "citizen_nav_report"),
    MAP("Mappa", Icons.Filled.Map, "citizen_nav_map"),
    INFO("Turni & Info", Icons.Filled.WaterDrop, "citizen_nav_info")
}

/**
 * Open Citizen Portal for Canicattì residents — ZERO Google Account or registration required.
 * Strictly limited to resident-only actions:
 * - Submit real photo (EXIF-stripped + SHA-256) + optional GPS (±m) reports
 * - View only their own reports and public Canicattì street/satellite map + public Open Data
 * - Access public water rotation references & safety/GDPR info
 * Zero access to Mayor dashboard, 40 admin modules, moderation, institutional imports, or Audit Log.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitizenPortalShell(
    viewModel: CitizenPortalViewModel,
    onOpenMayorLogin: () -> Unit
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshingPublicData.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val observations by viewModel.publicObservations.collectAsStateWithLifecycle()
    val gisFeatures by viewModel.publicGisFeatures.collectAsStateWithLifecycle()
    val myReports by viewModel.myLocalReports.collectAsStateWithLifecycle()
    val municipalReports by viewModel.municipalReports.collectAsStateWithLifecycle()
    val photoTriageState by viewModel.photoTriageState.collectAsStateWithLifecycle()

    val labels = Localization.labels(language)
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(CitizenTab.REPORT) }
    var showNewReportDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != CitizenTab.REPORT) {
        activeTab = CitizenTab.REPORT
    }

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        Icon(
                            Icons.Filled.LocationCity,
                            contentDescription = "Portale Cittadini Canicattì",
                            tint = MediterraneanAzure,
                            modifier = Modifier.padding(start = 12.dp).size(24.dp)
                        )
                    },
                    title = {
                        Column {
                            Text(
                                text = "Canicattì • Cittadini",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Accesso libero • Nessun account",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusVerifiedGreen
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val next = when (language) {
                                    AppLanguage.IT -> AppLanguage.RO
                                    AppLanguage.RO -> AppLanguage.EN
                                    AppLanguage.EN -> AppLanguage.IT
                                }
                                viewModel.setLanguage(next)
                            },
                            modifier = Modifier.testTag("citizen_language_button")
                        ) {
                            Text(language.label, style = MaterialTheme.typography.labelLarge)
                        }

                        // Dedicated Mayor / Authorized Staff Google Sign-In Gate
                        FilledTonalButton(
                            onClick = onOpenMayorLogin,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("open_mayor_login_button")
                        ) {
                            Icon(
                                Icons.Filled.AccountBalance,
                                contentDescription = "Accesso riservato al Sindaco",
                                modifier = Modifier.size(16.dp),
                                tint = CivicNavy
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Sindaco",
                                style = MaterialTheme.typography.labelMedium,
                                color = CivicNavy,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        CitizenTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.labelIt) },
                                label = { Text(tab.labelIt, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        CitizenTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.labelIt) },
                                label = { Text(tab.labelIt, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        CitizenTab.REPORT -> CitizenHomeTab(
                            myReports = myReports,
                            municipalReports = municipalReports,
                            observations = observations,
                            isRefreshing = isRefreshing,
                            onRefreshPublicData = viewModel::refreshPublicOpenData,
                            onRetryReports = viewModel::syncPendingReports,
                            onOpenNewReport = { showNewReportDialog = true },
                            onOpenMap = { activeTab = CitizenTab.MAP }
                        )

                        CitizenTab.MAP -> CriticalityMapScreen(
                            labels = labels,
                            config = viewModel.municipalityConfig,
                            gisFeatures = gisFeatures,
                            observations = observations,
                            problems = emptyList(), // Internal municipal problems hidden from public Citizen view
                            citizenReports = myReports.map { it.toCitizenReportDoc() }
                        )

                        CitizenTab.INFO -> CitizenWaterAndInfoTab()
                    }
                }
            }
        }
    }

    if (showNewReportDialog) {
        NewCitizenReportDialog(
            photoTriageState = photoTriageState,
            onAnalyzePhoto = viewModel::analyzePhotoEvidence,
            onResetPhotoTriage = viewModel::resetPhotoTriage,
            onDismiss = { showNewReportDialog = false },
            onSubmit = {
                viewModel.submitLocalCitizenReport(it)
                showNewReportDialog = false
            }
        )
    }
}

@Composable
private fun CitizenHomeTab(
    myReports: List<LocalCitizenReportEntity>,
    municipalReports: List<com.example.domain.model.CitizenReportDoc>,
    observations: List<ObservationEntity>,
    isRefreshing: Boolean,
    onRefreshPublicData: () -> Unit,
    onRetryReports: () -> Unit,
    onOpenNewReport: () -> Unit,
    onOpenMap: () -> Unit
) {
    val latestWeather = observations.firstOrNull { it.moduleId == 22 }
    val latestAir = observations.firstOrNull { it.moduleId == 15 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("citizen_home_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Citizen Welcome Hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(listOf(MediterraneanAzure, Color(0xFF0E4D7A), CivicNavy)),
                        RoundedCornerShape(22.dp)
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PORTALE RESIDENTI • CANICATTÌ",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFCDECFB),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Segnala un problema in città",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Accesso libero senza account Google né registrazione. Puoi segnalare perdite d'acqua, buche, rifiuti o guasti con foto sicura (EXIF rimosso) e GPS facoltativo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenNewReport,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = CivicNavy
                            ),
                            modifier = Modifier.weight(1.3f).testTag("citizen_new_report_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nuova Segnalazione", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onOpenMap,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.9f).testTag("citizen_open_map_button")
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mappa", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Honest Independent Pilot Notice
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = StatusWarningAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${IntegrityGuard.PILOT_DISCLAIMER_IT} Per emergenze immediate chiamare sempre 112 / 115 / Pronto Intervento AICA.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusWarningAmber
                    )
                }
            }
        }

        // Public Weather & Air Quality Card (Real 2026 Open Data)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Sensors, contentDescription = null, tint = MediterraneanAzure, modifier = Modifier.size(18.dp))
                            Text("Meteo & Aria Canicattì (Dati Reali 2026)", style = MaterialTheme.typography.titleSmall)
                        }
                        IconButton(
                            onClick = onRefreshPublicData,
                            enabled = !isRefreshing,
                            modifier = Modifier.size(36.dp)
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = "Aggiorna meteo e aria")
                            }
                        }
                    }
                    Text(
                        text = "Meteo: ${latestWeather?.evidenceExcerpt ?: "N/D — tocca aggiorna"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Qualità aria: ${latestAir?.evidenceExcerpt ?: "N/D — tocca aggiorna"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Resident's Own Reports Section
        if (municipalReports.isNotEmpty()) {
            item { Text("Stato delle segnalazioni presso il Comune", style = MaterialTheme.typography.titleMedium) }
            items(municipalReports, key = { "municipal_" + it.id }) { report ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(report.category + " • " + report.address)
                        Text(report.moderationStatus + " • " + report.observationDate)
                    }
                }
            }
        }
        if (myReports.any { !it.syncedToCloud }) {
            item {
                FilledTonalButton(onClick = onRetryReports, modifier = Modifier.fillMaxWidth()) {
                    Text("Riprova invio segnalazioni")
                }
            }
        }
        item {
            Text(
                text = "Le Mie Segnalazioni su questo dispositivo (${myReports.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (myReports.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Non hai ancora inviato segnalazioni. Tocca 'Nuova Segnalazione' per documentare una perdita d'acqua, una buca o un disservizio a Canicattì.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(myReports, key = { it.localId }) { rep ->
            val catLabel = CitizenCategory.entries.firstOrNull { it.key == rep.category }?.labelIt ?: rep.category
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(catLabel, style = MaterialTheme.typography.titleMedium)
                        StatusMiniBadge("SEGNALATO", StatusWarningBg, StatusWarningAmber)
                    }
                    Text(rep.description, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${rep.address} • ${rep.observationTimestampRome.take(16).replace("T", " ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    val gpsInfo = if (rep.gpsConsentGranted && rep.latitude != null && rep.longitude != null) {
                        val acc = rep.gpsAccuracyMeters?.let { " (±${"%.0f".format(it)} m)" } ?: ""
                        "GPS dispositivo: ${"%.5f".format(rep.latitude)}, ${"%.5f".format(rep.longitude)}$acc"
                    } else "Posizione: indirizzo manuale"
                    Text(gpsInfo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (!rep.photoMetadataHash.isNullOrBlank()) {
                        Text(
                            text = "Foto sicura • EXIF rimosso: ${if (rep.exifStripped) "Sì" else "No"} • SHA-256: ${rep.photoMetadataHash.take(10)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusVerifiedGreen
                        )
                    }
                    if (!rep.aiVisualObservation.isNullOrBlank()) {
                        Text(
                            text = "Nota visiva AI: ${rep.aiVisualObservation} (verifica tecnica necessaria)",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusInfoSlate
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (rep.syncedToCloud) Icons.Filled.CloudDone else Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = if (rep.syncedToCloud) StatusVerifiedGreen else StatusInfoSlate,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (rep.syncedToCloud) "Acquisita nel sistema del Sindaco"
                            else "Non ancora ricevuta dal Comune • Salvata sul dispositivo",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rep.syncedToCloud) StatusVerifiedGreen else StatusInfoSlate
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun CitizenWaterAndInfoTab() {
    val waterSources = remember {
        ModuleCatalog.allSources.filter {
            it.sourceId == "SRC_AICA" ||
                it.sourceId == "SRC_COMUNE_CANICATTI" ||
                it.isSecondaryUnofficial
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StatusInfoBg)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Turni Idrici Canicattì — Fonti Pubbliche",
                        style = MaterialTheme.typography.titleMedium,
                        color = StatusInfoSlate
                    )
                    Text(
                        text = "Le fonti ufficiali (AICA e Comune di Canicattì) sono sempre separate dai calendari civici secondari. Un turno programmato NON dimostra mai erogazione effettiva.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        items(waterSources, key = { it.sourceId }) { src ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(src.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusMiniBadge(
                            text = if (src.isSecondaryUnofficial) "SECONDARIA" else "UFFICIALE",
                            bg = if (src.isSecondaryUnofficial) StatusWarningBg else StatusVerifiedBg,
                            fg = if (src.isSecondaryUnofficial) StatusWarningAmber else StatusVerifiedGreen
                        )
                    }
                    Text(src.url, style = MaterialTheme.typography.labelSmall, color = MediterraneanAzure)
                    Text(src.accessNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StatusEmergencyBg)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusEmergencyRed, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Sicurezza Fisica & Numeri di Emergenza", style = MaterialTheme.typography.titleSmall, color = StatusEmergencyRed)
                        Text(
                            text = "• Non entrare mai in carreggiata per scattare foto e non toccare tombini o impianti.\n• Questa app NON sostituisce il 112 (Emergenze), 115 (Vigili del Fuoco) o il pronto intervento AICA.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusEmergencyRed
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = SicilianGold, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Tutela Privacy Cittadini (GDPR)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "• Nessun account Google o registrazione richiesta ai cittadini.\n• I metadati EXIF delle foto vengono rimossi automaticamente prima del salvataggio.\n• Evita di inquadrare volti di persone e targhe automobilistiche.\n• Le funzioni gestionali, i 40 moduli, l'Audit Log e il Dossier sono riservati esclusivamente al Sindaco e agli operatori autorizzati.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
