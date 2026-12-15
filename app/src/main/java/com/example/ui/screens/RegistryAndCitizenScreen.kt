package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.integrity.IntegrityGuard
import com.example.domain.model.CitizenCategory
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.EvidenceType
import com.example.domain.model.InterventionDoc
import com.example.domain.model.LocationPrecision
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.PriorityClass
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg
import com.google.android.gms.location.LocationServices
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun RegistryAndCitizenScreen(
    problems: List<UrbanProblemDoc>,
    citizenReports: List<CitizenReportDoc>,
    interventions: List<InterventionDoc>,
    initialTab: Int = 0,
    onCreateProblem: (UrbanProblemDoc) -> Unit,
    onUpdateProblemStatus: (String, VerificationStatus, PriorityClass, String?) -> Unit,
    onCreateCitizenReport: (CitizenReportDoc) -> Unit,
    onModerateCitizenReport: (String, VerificationStatus) -> Unit,
    onCreateIntervention: (InterventionDoc) -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showNewProblemDialog by remember { mutableStateOf(false) }
    var showNewCitizenDialog by remember { mutableStateOf(false) }
    var interventionTargetProblem by remember { mutableStateOf<UrbanProblemDoc?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Registro Criticità (${problems.size})") },
                modifier = Modifier.testTag("tab_problems_registry")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Segnalazioni (${citizenReports.size})") },
                modifier = Modifier.testTag("tab_citizen_reports")
            )
        }

        if (activeTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = { showNewProblemDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("open_new_problem_dialog")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Registra Criticità Verificabile 2026")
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

                            if (!status.isTerminal()) {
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
                                        onClick = { interventionTargetProblem = p },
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
                            } else {
                                Text(
                                    text = "Stato terminale bloccato (${status.labelIt}) ai sensi delle regole di integrità audit.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Button(
                        onClick = { showNewCitizenDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("open_new_citizen_report_dialog")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Nuova Segnalazione Cittadina 2026")
                    }
                }
                item {
                    Text(
                        text = "Nota GDPR & Procedura: Ogni segnalazione nasce in stato SEGNALATO e non è mai incidente confermato fino a verifica municipale.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(citizenReports, key = { it.id }) { rep ->
                    val status = rep.safeModerationStatus()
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
                                StatusMiniBadge(status.labelIt, StatusWarningBg, StatusWarningAmber)
                            }
                            Text(rep.description, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "${rep.address} • Data: ${rep.observationDate} • GPS: ${if (rep.gpsConsentGranted && rep.latitude != null) "${"%.4f".format(rep.latitude)}, ${"%.4f".format(rep.longitude)}" else "Non allegato"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Anonimizzazione volti/targhe dichiarata: ${if (rep.privacyAnonymized) "Sì" else "No"} • SHA256: ${rep.contentHash.take(10)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!status.isTerminal()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { onModerateCitizenReport(rep.id, VerificationStatus.IN_VERIFICA) }) {
                                        Text("In verifica")
                                    }
                                    OutlinedButton(onClick = { onModerateCitizenReport(rep.id, VerificationStatus.CONFERMATO) }) {
                                        Text("Conferma")
                                    }
                                    OutlinedButton(onClick = { onModerateCitizenReport(rep.id, VerificationStatus.SEGNALAZIONE_SMENTITA) }) {
                                        Text("Smentita")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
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

    if (showNewCitizenDialog) {
        NewCitizenReportDialog(
            onDismiss = { showNewCitizenDialog = false },
            onSubmit = {
                onCreateCitizenReport(it)
                showNewCitizenDialog = false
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProblemDialog(
    onDismiss: () -> Unit,
    onSubmit: (UrbanProblemDoc) -> Unit
) {
    val today2026 = remember {
        val d = LocalDate.now(ZoneId.of("Europe/Rome"))
        d.toString()
    }
    var selectedModuleId by remember { mutableIntStateOf(2) }
    var moduleMenuOpen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var authority by remember { mutableStateOf("Comune di Canicattì / AICA") }
    var precision by remember { mutableStateOf(LocationPrecision.STRADA) }
    var evidenceType by remember { mutableStateOf(EvidenceType.CAUSA_RIPORTATA) }
    var sourceUrl by remember { mutableStateOf("") }
    var isOfficialEmergency by remember { mutableStateOf(false) }
    var publicSafetyRisk by remember { mutableStateOf(false) }
    var essentialServiceDown by remember { mutableStateOf(false) }
    var criticalInfra by remember { mutableStateOf(false) }
    var hasLegalDeadline by remember { mutableStateOf(false) }

    val computedPriority = IntegrityGuard.classifyPriority(
        isOfficialEmergency = isOfficialEmergency,
        publicSafetyRisk = publicSafetyRisk,
        essentialServiceInterrupted = essentialServiceDown,
        criticalInfrastructureAffected = criticalInfra,
        hasDocumentedEvidence = description.trim().length >= 5,
        hasLegalDeadline = hasLegalDeadline
    )

    val selectedModule = ModuleCatalog.moduleById(selectedModuleId) ?: ModuleCatalog.allModules.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuova Criticità Verificabile (2026)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = moduleMenuOpen,
                    onExpandedChange = { moduleMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = "M${selectedModule.id} — ${selectedModule.titleIt}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Modulo (1–40)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = moduleMenuOpen) },
                        modifier = Modifier.menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = moduleMenuOpen,
                        onDismissRequest = { moduleMenuOpen = false }
                    ) {
                        ModuleCatalog.allModules.forEach { m ->
                            DropdownMenuItem(
                                text = { Text("M${m.id} — ${m.titleIt}") },
                                onClick = {
                                    selectedModuleId = m.id
                                    authority = m.responsibleAuthority
                                    moduleMenuOpen = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titolo fattuale*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("problem_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrizione documentata 2026*") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("problem_desc_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Indirizzo / Zona a Canicattì*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = authority,
                    onValueChange = { authority = it },
                    label = { Text("Autorità competente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("URL documento / atto (opzionale)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Precisione localizzazione:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(LocationPrecision.STRADA, LocationPrecision.QUARTIERE, LocationPrecision.SCONOSCIUTA).forEach { p ->
                        FilterChip(
                            selected = precision == p,
                            onClick = { precision = p },
                            label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Criteri prioritizzazione deterministica (Sez. 11):", style = MaterialTheme.typography.labelLarge)
                CheckRow("Emergenza ufficiale dichiarata", isOfficialEmergency) { isOfficialEmergency = it }
                CheckRow("Rischio sicurezza pubblica", publicSafetyRisk) { publicSafetyRisk = it }
                CheckRow("Interruzione servizio essenziale", essentialServiceDown) { essentialServiceDown = it }
                CheckRow("Infrastruttura critica coinvolta", criticalInfra) { criticalInfra = it }
                CheckRow("Scadenza legale / PNRR", hasLegalDeadline) { hasLegalDeadline = it }
                Text(
                    text = "Classe determinata: ${computedPriority.labelIt}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        UrbanProblemDoc(
                            moduleId = selectedModuleId.toLong(),
                            category = selectedModule.titleIt,
                            title = title,
                            description = description,
                            address = address.ifBlank { "Canicattì — da verificare" },
                            locationPrecision = precision.name,
                            latitude = null,
                            longitude = null,
                            verificationStatus = VerificationStatus.IN_VERIFICA.name,
                            priorityClass = computedPriority.name,
                            responsibleAuthority = authority,
                            evidenceType = evidenceType.name,
                            observationDate = today2026,
                            sourceUrl = sourceUrl.ifBlank { null }
                        )
                    )
                },
                enabled = title.trim().length >= 3 && description.trim().length >= 5,
                modifier = Modifier.testTag("submit_problem_button")
            ) { Text("Salva 2026") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

@SuppressLint("MissingPermission")
@Composable
fun NewCitizenReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (CitizenReportDoc) -> Unit
) {
    val context = LocalContext.current
    val today2026 = remember {
        val d = LocalDate.now(ZoneId.of("Europe/Rome"))
        d.toString()
    }
    var category by remember { mutableStateOf(CitizenCategory.PERDITE_ACQUA) }
    var address by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var privacyAnonymized by remember { mutableStateOf(false) }
    var gpsConsentGranted by remember { mutableStateOf(false) }
    var capturedLat by remember { mutableStateOf<Double?>(null) }
    var capturedLon by remember { mutableStateOf<Double?>(null) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Play Policy compliant zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        selectedPhotoUri = uri
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            gpsConsentGranted = true
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        capturedLat = loc.latitude
                        capturedLon = loc.longitude
                        gpsStatus = "GPS acquisito: ${"%.5f".format(loc.latitude)}, ${"%.5f".format(loc.longitude)}"
                    } else {
                        gpsStatus = "GPS attivo ma posizione non disponibile — usa indirizzo."
                    }
                }
        } else {
            gpsConsentGranted = false
            gpsStatus = "Permesso posizione negato: invio senza coordinate GPS."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Segnalazione Cittadina 2026") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Categoria:", style = MaterialTheme.typography.labelLarge)
                CitizenCategory.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c.labelIt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Via / Piazza a Canicattì*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrizione osservazione reale*") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("citizen_desc_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (selectedPhotoUri != null) "Foto OK" else "Allega foto")
                    }
                    OutlinedButton(
                        onClick = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                gpsConsentGranted = true
                                LocationServices.getFusedLocationProviderClient(context).lastLocation
                                    .addOnSuccessListener { loc ->
                                        if (loc != null) {
                                            capturedLat = loc.latitude
                                            capturedLon = loc.longitude
                                            gpsStatus = "GPS: ${"%.5f".format(loc.latitude)}, ${"%.5f".format(loc.longitude)}"
                                        } else {
                                            gpsStatus = "Posizione non disponibile ora."
                                        }
                                    }
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("capture_gps_button")
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("GPS (consenso)")
                    }
                }
                gpsStatus?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
                CheckRow(
                    label = "Confermo assenza/anonimizzazione volti e targhe (GDPR)",
                    checked = privacyAnonymized,
                    onChange = { privacyAnonymized = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        CitizenReportDoc(
                            category = category.key,
                            description = description,
                            address = address.ifBlank { "Canicattì" },
                            latitude = capturedLat,
                            longitude = capturedLon,
                            privacyAnonymized = privacyAnonymized,
                            gpsConsentGranted = gpsConsentGranted,
                            photoUri = selectedPhotoUri?.toString(),
                            photoMetadataHash = selectedPhotoUri?.let { IntegrityGuard.sha256(it.toString()) },
                            observationDate = today2026
                        )
                    )
                },
                enabled = description.trim().length >= 5 && address.trim().isNotEmpty(),
                modifier = Modifier.testTag("submit_citizen_report_button")
            ) { Text("Invia (Segnalato)") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

@Composable
private fun NewInterventionDialog(
    problem: UrbanProblemDoc,
    onDismiss: () -> Unit,
    onSubmit: (InterventionDoc) -> Unit
) {
    val today2026 = remember {
        val d = LocalDate.now(ZoneId.of("Europe/Rome"))
        d.toString()
    }
    var title by remember { mutableStateOf("") }
    var cup by remember { mutableStateOf("") }
    var cig by remember { mutableStateOf("") }
    var allocated by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Collega Intervento 2026") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Criticità: ${problem.title}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Titolo intervento*") }, singleLine = true)
                OutlinedTextField(value = cup, onValueChange = { cup = it }, label = { Text("CUP (opzionale)") }, singleLine = true)
                OutlinedTextField(value = cig, onValueChange = { cig = it }, label = { Text("CIG (opzionale)") }, singleLine = true)
                OutlinedTextField(value = allocated, onValueChange = { allocated = it }, label = { Text("Importo stanziato EUR (opz.)") }, singleLine = true)
                OutlinedTextField(value = paid, onValueChange = { paid = it }, label = { Text("Importo pagato EUR — separato (opz.)") }, singleLine = true)
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Scadenza (YYYY-MM-DD)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        InterventionDoc(
                            problemId = problem.id,
                            title = title,
                            responsibleAuthority = problem.responsibleAuthority,
                            status = "PROGRAMMATO",
                            cupCode = cup.ifBlank { null },
                            cigCode = cig.ifBlank { null },
                            deadlineDate = deadline.ifBlank { null },
                            allocatedAmountEur = allocated.toDoubleOrNull(),
                            paidAmountEur = paid.toDoubleOrNull(),
                            observationDate = today2026
                        )
                    )
                },
                enabled = title.trim().length >= 3
            ) { Text("Salva") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
