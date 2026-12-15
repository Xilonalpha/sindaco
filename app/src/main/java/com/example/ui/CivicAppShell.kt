package com.example.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.signOutUser
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.Localization
import com.example.domain.model.CivicModuleDefinition
import com.example.domain.model.WorkspaceRole
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CommandCenterScreen
import com.example.ui.screens.CriticalityMapScreen
import com.example.ui.screens.InstitutionalImportDialog
import com.example.ui.screens.MayorBriefingSheet
import com.example.ui.screens.Modules40Screen
import com.example.ui.screens.NewCitizenReportDialog
import com.example.ui.screens.NewProblemDialog
import com.example.ui.screens.RegistryAndCitizenScreen
import com.example.ui.screens.SourcesAndQualityScreen

enum class CivicTab(val icon: ImageVector, val testTag: String) {
    COMMAND(Icons.Filled.Dashboard, "nav_command"),
    MAP(Icons.Filled.Map, "nav_map"),
    MODULES(Icons.Filled.Apps, "nav_modules"),
    REGISTRY(Icons.Filled.ReportProblem, "nav_registry"),
    ASSISTANT(Icons.Filled.AutoAwesome, "nav_assistant"),
    SOURCES(Icons.Filled.CloudQueue, "nav_sources")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CivicAppShell(
    viewModel: CivicViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val role by viewModel.workspaceRole.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val lastSyncSummary by viewModel.lastSyncSummary.collectAsStateWithLifecycle()
    val feedbackBanner by viewModel.feedbackBanner.collectAsStateWithLifecycle()
    val observations by viewModel.observations.collectAsStateWithLifecycle()
    val sourceStatuses by viewModel.sourceStatuses.collectAsStateWithLifecycle()
    val recentJobs by viewModel.recentJobs.collectAsStateWithLifecycle()
    val satellites by viewModel.satelliteProducts.collectAsStateWithLifecycle()
    val gisFeatures by viewModel.gisFeatures.collectAsStateWithLifecycle()
    val problemsState by viewModel.problemsState.collectAsStateWithLifecycle()
    val citizenReportsState by viewModel.citizenReportsState.collectAsStateWithLifecycle()
    val waterRotationsState by viewModel.waterRotationsState.collectAsStateWithLifecycle()
    val interventionsState by viewModel.interventionsState.collectAsStateWithLifecycle()
    val importsState by viewModel.institutionalImportsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val dataQualityIssues by viewModel.dataQualityIssues.collectAsStateWithLifecycle()
    val moduleStatuses by viewModel.moduleStatuses.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val operationalQueue by viewModel.operationalQueue.collectAsStateWithLifecycle()
    val aiBusy by viewModel.aiBusy.collectAsStateWithLifecycle()
    val photoTriageState by viewModel.photoTriageState.collectAsStateWithLifecycle()
    val collaudoChecklist by viewModel.collaudoChecklist.collectAsStateWithLifecycle()

    val problems = (problemsState as? CloudUiState.Success)?.data.orEmpty()
    val citizenReports = (citizenReportsState as? CloudUiState.Success)?.data.orEmpty()
    val waterRotations = (waterRotationsState as? CloudUiState.Success)?.data.orEmpty()
    val interventions = (interventionsState as? CloudUiState.Success)?.data.orEmpty()
    val institutionalImports = (importsState as? CloudUiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? CloudUiState.Success)?.data.orEmpty()

    val labels = Localization.labels(language)
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(CivicTab.COMMAND) }
    var registryInitialSubTab by remember { mutableIntStateOf(0) }
    var showMunicipalServices by remember { mutableStateOf(false) }
    var showRoleMenu by remember { mutableStateOf(false) }
    var showQuickProblemDialog by remember { mutableStateOf(false) }
    var showQuickCitizenDialog by remember { mutableStateOf(false) }
    var showMayorBriefing by remember { mutableStateOf(false) }
    var importDialogModule by remember { mutableStateOf<CivicModuleDefinition?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<ExportPayload?>(null) }

    // Android Storage Access Framework document export (zero storage permissions needed)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val payload = pendingExport
        if (uri != null && payload != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.content.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Esportato: ${payload.fileName}", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Errore esportazione: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
        pendingExport = null
    }

    fun triggerExport(format: String) {
        val payload = viewModel.generateExport(format)
        pendingExport = payload
        exportLauncher.launch(payload.fileName)
    }

    // Back navigation from non-Command tabs returns cleanly to Command Center
    BackHandler(enabled = activeTab != CivicTab.COMMAND) {
        activeTab = CivicTab.COMMAND
    }

    val operationalNotice by viewModel.operationalNotice.collectAsStateWithLifecycle()
    LaunchedEffect(operationalNotice) {
        operationalNotice?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearOperationalNotice()
        }
    }

    LaunchedEffect(feedbackBanner) {
        val msg = feedbackBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Surface Firestore cloud error states transparently in snackbar
    LaunchedEffect(problemsState, citizenReportsState, waterRotationsState) {
        val err = (problemsState as? CloudUiState.Error)?.message
            ?: (citizenReportsState as? CloudUiState.Error)?.message
            ?: (waterRotationsState as? CloudUiState.Error)?.message
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar("Errore cloud Firestore: $err")
        }
    }

    fun tabLabel(tab: CivicTab): String = when (tab) {
        CivicTab.COMMAND -> labels.navCommand
        CivicTab.MAP -> labels.navMap
        CivicTab.MODULES -> labels.navModules
        CivicTab.REGISTRY -> labels.navRegistry
        CivicTab.ASSISTANT -> labels.navAssistant
        CivicTab.SOURCES -> labels.navSources
    }

    if (showMunicipalServices) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showMunicipalServices = false },
            title = { Text("Uffici e servizi comunali") },
            text = { Column {
                Text("Aree amministrative da verificare con il Comune:")
                Text("1. Affari Generali e Istituzionali", modifier = Modifier.padding(vertical = 4.dp))
                Text("2. Tributi e Servizi Finanziari", modifier = Modifier.padding(vertical = 4.dp))
                Text("3. Servizi Tecnici Territoriali", modifier = Modifier.padding(vertical = 4.dp))
                Text("4. Servizi alla Città e Tutela Ambientale", modifier = Modifier.padding(vertical = 4.dp))
                Text("5. Polizia Municipale e Sicurezza Urbana", modifier = Modifier.padding(vertical = 4.dp))
                TextButton(onClick = {
                    try {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.comune.canicatti.ag.it/it")))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Browser non disponibile", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Apri il sito del Comune") }
            } },
            confirmButton = { TextButton(onClick = { showMunicipalServices = false }) { Text("Chiudi") } }
        )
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
                    title = {
                        Column {
                            Text(
                                text = "Comune di Canicattì",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Sindaco • ${role.labelIt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = "Stemma Comune di Canicattì",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 12.dp).size(24.dp)
                        )
                    },
                    actions = {
                        TextButton(onClick = { showMunicipalServices = true }) { Text("Uffici") }
                        // Language quick cycle IT -> RO -> EN
                        TextButton(
                            onClick = {
                                val next = when (language) {
                                    AppLanguage.IT -> AppLanguage.RO
                                    AppLanguage.RO -> AppLanguage.EN
                                    AppLanguage.EN -> AppLanguage.IT
                                }
                                viewModel.setLanguage(next)
                            },
                            modifier = Modifier.testTag("language_switch_button")
                        ) {
                            Text(language.label, style = MaterialTheme.typography.labelLarge)
                        }

                        // Workspace role lens selector (enforces real role separation)
                        Box {
                            TextButton(
                                onClick = { showRoleMenu = true },
                                modifier = Modifier.testTag("role_switch_button")
                            ) {
                                Text(role.labelIt.take(9), style = MaterialTheme.typography.labelSmall)
                            }
                            DropdownMenu(
                                expanded = showRoleMenu,
                                onDismissRequest = { showRoleMenu = false }
                            ) {
                                listOf(role).forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.labelIt) },
                                        onClick = {
                                            viewModel.setWorkspaceRole(r)
                                            showRoleMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { signOutUser(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = labels.signOut
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        CivicTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tabLabel(tab)) },
                                label = { Text(tabLabel(tab), maxLines = 1, style = MaterialTheme.typography.labelSmall) },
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
                        CivicTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tabLabel(tab)) },
                                label = { Text(tabLabel(tab), maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        CivicTab.COMMAND -> CommandCenterScreen(
                            labels = labels,
                            currentRole = role,
                            isSyncing = isSyncing,
                            lastSyncSummary = lastSyncSummary,
                            observations = observations,
                            satellites = satellites,
                            sourceStatuses = sourceStatuses,
                            problems = problems,
                            citizenReports = citizenReports,
                            waterRotations = waterRotations,
                            moduleStatuses = moduleStatuses,
                            dataQualityIssues = dataQualityIssues,
                            onSyncNow = viewModel::syncReal2026Sources,
                            onOpenMap = { activeTab = CivicTab.MAP },
                            onOpenMayorBriefing = { showMayorBriefing = true },
                            onSwitchToOperator = { viewModel.setWorkspaceRole(WorkspaceRole.OPERATORE) },
                            onOpenNewProblem = { showQuickProblemDialog = true },
                            onOpenCitizenReport = { showQuickCitizenDialog = true },
                            onOpenInstitutionalImport = {
                                importDialogModule = null
                                showImportDialog = true
                            },
                            onExportMayorDossier = { triggerExport("MD") },
                            onOpenAssistant = { activeTab = CivicTab.ASSISTANT }
                        )

                        CivicTab.MAP -> CriticalityMapScreen(
                            labels = labels,
                            config = viewModel.municipalityConfig,
                            gisFeatures = gisFeatures,
                            observations = observations,
                            problems = problems,
                            citizenReports = citizenReports
                        )

                        CivicTab.MODULES -> Modules40Screen(
                            language = language,
                            labels = labels,
                            moduleStatuses = moduleStatuses,
                            observations = observations,
                            satellites = satellites,
                            institutionalImports = institutionalImports,
                            onRequestInstitutionalImport = { mod ->
                                importDialogModule = mod
                                showImportDialog = true
                            }
                        )

                        CivicTab.REGISTRY -> RegistryAndCitizenScreen(
                            currentRole = role,
                            problems = problems,
                            citizenReports = citizenReports,
                            waterRotations = waterRotations,
                            interventions = interventions,
                            photoTriageState = photoTriageState,
                            initialTab = registryInitialSubTab,
                            onAnalyzePhoto = viewModel::analyzePhotoEvidence,
                            onResetPhotoTriage = viewModel::resetPhotoTriage,
                            onCreateProblem = viewModel::createProblem,
                            onUpdateProblemStatus = viewModel::updateProblemStatus,
                            onCreateCitizenReport = viewModel::createCitizenReport,
                            onUpdateCitizenWorkflow = viewModel::updateCitizenReportWorkflow,
                            onCreateWaterRotation = viewModel::createWaterRotationNotice,
                            onCreateIntervention = viewModel::createIntervention
                        )

                        CivicTab.ASSISTANT -> AssistantScreen(
                            labels = labels,
                            messages = aiMessages,
                            isBusy = aiBusy,
                            observationsCount = observations.size,
                            problemsCount = problems.size,
                            onAskQuestion = viewModel::askGroundedAssistant,
                            operationalQueue = operationalQueue
                        )

                        CivicTab.SOURCES -> SourcesAndQualityScreen(
                            currentRole = role,
                            sourceStatuses = sourceStatuses,
                            recentJobs = recentJobs,
                            dataQualityIssues = dataQualityIssues,
                            institutionalImports = institutionalImports,
                            auditLogs = auditLogs,
                            collaudoChecklist = collaudoChecklist,
                            onCycleCollaudo = viewModel::cycleCollaudoOutcome,
                            onExport = ::triggerExport,
                            onOpenInstitutionalImport = {
                                importDialogModule = null
                                showImportDialog = true
                            }
                        )
                    }
                }
            }
        }
    }

    if (showQuickProblemDialog) {
        NewProblemDialog(
            onDismiss = { showQuickProblemDialog = false },
            onSubmit = {
                viewModel.createProblem(it)
                showQuickProblemDialog = false
            }
        )
    }

    if (showQuickCitizenDialog) {
        NewCitizenReportDialog(
            photoTriageState = photoTriageState,
            onAnalyzePhoto = viewModel::analyzePhotoEvidence,
            onResetPhotoTriage = viewModel::resetPhotoTriage,
            onDismiss = { showQuickCitizenDialog = false },
            onSubmit = {
                viewModel.createCitizenReport(it)
                showQuickCitizenDialog = false
            }
        )
    }

    if (showImportDialog) {
        InstitutionalImportDialog(
            initialModule = importDialogModule,
            onDismiss = { showImportDialog = false },
            onImport = { modId, title, authority, format, content ->
                viewModel.importInstitutionalDataset(modId, title, authority, format, content)
                showImportDialog = false
            }
        )
    }

    if (showMayorBriefing) {
        MayorBriefingSheet(
            onDismiss = { showMayorBriefing = false },
            onExportMayorDossier = {
                showMayorBriefing = false
                triggerExport("MD")
            },
            onExportDataRequestLetter = {
                showMayorBriefing = false
                triggerExport("DATA_REQUEST")
            }
        )
    }
}
