package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.integrity.IntegrityGuard
import com.example.core.integrity.MunicipalityRegistry
import com.example.core.media.MediaPrivacyProcessor
import com.example.core.media.SanitizedPhotoResult
import com.example.domain.model.CitizenCategory
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.EvidenceType
import com.example.domain.model.InterventionDoc
import com.example.domain.model.LocationPrecision
import com.example.domain.model.ModuleCatalog
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import com.example.domain.model.WaterEvidenceClass
import com.example.domain.model.WaterRotationNoticeDoc
import com.example.domain.model.WaterScheduleStatus
import com.example.domain.model.WaterSourceClass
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
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
@Composable
fun NewCitizenReportDialog(
    photoTriageState: PhotoTriageUiState,
    onAnalyzePhoto: (Bitmap, String) -> Unit,
    onResetPhotoTriage: () -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (CitizenReportDoc) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayRome = remember { IntegrityGuard.realTodayRomeIso() }
    val bbox = MunicipalityRegistry.CANICATTI_084011.municipalBbox

    DisposableEffect(Unit) {
        onDispose { onResetPhotoTriage() }
    }

    var category by remember { mutableStateOf(CitizenCategory.PERDITE_ACQUA) }
    var address by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var privacyAnonymized by remember { mutableStateOf(false) }
    var gpsConsentGranted by remember { mutableStateOf(false) }
    var capturedLat by remember { mutableStateOf<Double?>(null) }
    var capturedLon by remember { mutableStateOf<Double?>(null) }
    var capturedAccuracyM by remember { mutableStateOf<Double?>(null) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }
    var gpsError by remember { mutableStateOf(false) }

    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var sanitizedPhoto by remember { mutableStateOf<SanitizedPhotoResult?>(null) }
    var photoProcessing by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    fun processSelectedUri(uri: Uri) {
        photoProcessing = true
        photoError = null
        onResetPhotoTriage()
        scope.launch {
            val res = MediaPrivacyProcessor.sanitizeAndHashPhoto(context, uri)
            res.fold(
                onSuccess = {
                    sanitizedPhoto = it
                    photoError = null
                },
                onFailure = {
                    sanitizedPhoto = null
                    photoError = it.localizedMessage ?: "Immagine non valida o superiore a 5 MB."
                }
            )
            photoProcessing = false
        }
    }

    fun captureRealGps() {
        gpsStatus = "Acquisizione GPS ad alta precisione in corso..."
        gpsError = false
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    if (IntegrityGuard.isValidCoordinate(loc.latitude, loc.longitude, bbox)) {
                        capturedLat = loc.latitude
                        capturedLon = loc.longitude
                        capturedAccuracyM = if (loc.hasAccuracy()) loc.accuracy.toDouble() else null
                        val accLabel = capturedAccuracyM?.let { "±${"%.0f".format(it)} m" } ?: "accuratezza N/D"
                        gpsStatus = "GPS dispositivo: ${"%.5f".format(loc.latitude)}, ${"%.5f".format(loc.longitude)} ($accLabel) — NON indica la posizione esatta della condotta."
                        gpsError = false
                    } else {
                        capturedLat = null
                        capturedLon = null
                        capturedAccuracyM = null
                        gpsStatus = "Coordinate GPS rilevate fuori dal territorio comunale di Canicattì (084011): non allegate. Inserisci via/zona manuale."
                        gpsError = true
                    }
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (last != null && IntegrityGuard.isValidCoordinate(last.latitude, last.longitude, bbox)) {
                            capturedLat = last.latitude
                            capturedLon = last.longitude
                            capturedAccuracyM = if (last.hasAccuracy()) last.accuracy.toDouble() else null
                            val accLabel = capturedAccuracyM?.let { "±${"%.0f".format(it)} m" } ?: "accuratezza N/D"
                            gpsStatus = "Ultima posizione dispositivo: ${"%.5f".format(last.latitude)}, ${"%.5f".format(last.longitude)} ($accLabel) — NON posizione esatta condotta."
                            gpsError = false
                        } else {
                            capturedLat = null
                            capturedLon = null
                            capturedAccuracyM = null
                            gpsStatus = "Segnale GPS non disponibile al momento: procedi con indirizzo manuale (coordinate nulle)."
                            gpsError = false
                        }
                    }
                }
            }
            .addOnFailureListener {
                capturedLat = null
                capturedLon = null
                capturedAccuracyM = null
                gpsStatus = "Impossibile acquisire GPS: invio consentito con indirizzo manuale."
                gpsError = false
            }
    }

    // Play Policy compliant zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processSelectedUri(uri)
    }

    // Direct camera capture via app-private FileProvider (no broad storage permission)
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null) {
            processSelectedUri(uri)
        }
        pendingCaptureUri = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = MediaPrivacyProcessor.createPrivateCaptureUri(context)
            pendingCaptureUri = uri
            cameraCaptureLauncher.launch(uri)
        } else {
            photoError = "Permesso fotocamera negato: usa 'Galleria' (Photo Picker) per allegare una foto."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            gpsConsentGranted = true
            captureRealGps()
        } else {
            gpsConsentGranted = false
            capturedLat = null
            capturedLon = null
            capturedAccuracyM = null
            gpsStatus = "Permesso posizione negato: invio senza coordinate GPS (usa indirizzo manuale)."
            gpsError = false
        }
    }

    val triageResult = (photoTriageState as? PhotoTriageUiState.Done)?.result

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Segnalazione — Canicattì (AG)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Physical safety & GDPR warning (05_PROTOCOLLO_ACQUA.txt)
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = "Avviso sicurezza",
                            tint = StatusWarningAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sicurezza e Privacy: NON entrare in carreggiata per fotografare e NON toccare impianti o tombini. Escludi volti e targhe; i metadati EXIF vengono rimossi automaticamente.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarningAmber
                        )
                    }
                }

                Text("Categoria osservazione:", style = MaterialTheme.typography.labelLarge)
                CitizenCategory.entries.chunked(2).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { c ->
                            FilterChip(
                                modifier = Modifier.weight(1f),
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(c.labelIt, style = MaterialTheme.typography.labelSmall, maxLines = 2) }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Via / Piazza / Zona reale a Canicattì*") },
                    placeholder = { Text("Es. Via Vitt. Emanuele incrocio ...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("citizen_address_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrizione fattuale osservata*") },
                    placeholder = { Text("Descrivi ciò che vedi senza supporre cause interne") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("citizen_desc_input")
                )

                // Photo capture / gallery + EXIF strip
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                val (uri, _) = MediaPrivacyProcessor.createPrivateCaptureUri(context)
                                pendingCaptureUri = uri
                                cameraCaptureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("capture_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scatta foto", maxLines = 1)
                    }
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
                        Text("Galleria", maxLines = 1)
                    }
                }

                if (photoProcessing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Rimozione EXIF e calcolo SHA-256...", style = MaterialTheme.typography.labelSmall)
                    }
                }

                photoError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = StatusEmergencyRed)
                }

                sanitizedPhoto?.let { photo ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusVerifiedBg)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                bitmap = photo.bitmap.asImageBitmap(),
                                contentDescription = "Anteprima foto sanitizzata senza EXIF",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "EXIF rimosso • ${photo.mimeType} • ${photo.fileSizeBytes / 1024} KB • SHA-256: ${photo.sha256Hash.take(12)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusVerifiedGreen
                            )
                            FilledTonalButton(
                                onClick = { onAnalyzePhoto(photo.bitmap, category.labelIt) },
                                enabled = photoTriageState !is PhotoTriageUiState.Analyzing,
                                modifier = Modifier.fillMaxWidth().testTag("analyze_photo_ai_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (photoTriageState is PhotoTriageUiState.Analyzing)
                                        "Analisi visiva AI in corso..."
                                    else
                                        "Analisi Visiva AI (solo evidenze foto)"
                                )
                            }
                        }
                    }
                }

                // Gemini multimodal visual-only triage output
                when (photoTriageState) {
                    is PhotoTriageUiState.Idle -> Unit
                    is PhotoTriageUiState.Analyzing -> {
                        Text(
                            text = "Gemini sta analizzando solo gli elementi visibili nella foto (nessuna diagnosi su condotte o portata)...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    is PhotoTriageUiState.Error -> {
                        Text(
                            text = photoTriageState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusEmergencyRed
                        )
                    }
                    is PhotoTriageUiState.Done -> {
                        val r = photoTriageState.result
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = StatusInfoBg)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Triage Visivo AI (${r.waterEvidenceClass.labelIt})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusInfoSlate
                                )
                                Text(
                                    text = "Osservazione visiva: ${r.visualObservationIt}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Limiti: ${r.limitationsIt} • Sopralluogo tecnico: OBBLIGATORIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // GPS capture button (explicit consent + accuracy in meters)
                OutlinedButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            gpsConsentGranted = true
                            captureRealGps()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("capture_gps_button")
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (capturedLat != null) "Aggiorna GPS dispositivo (±m)"
                        else "Acquisisci GPS dispositivo (consenso esplicito)"
                    )
                }

                gpsStatus?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (gpsError) StatusEmergencyRed else MaterialTheme.colorScheme.secondary
                    )
                }

                CheckRow(
                    label = "Confermo assenza/anonimizzazione di volti e targhe (GDPR)",
                    checked = privacyAnonymized,
                    onChange = { privacyAnonymized = it }
                )

                Text(
                    text = "Data/ora locale Europe/Rome: $todayRome • Stato iniziale obbligatorio: SEGNALATO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val photo = sanitizedPhoto
                    val nowRome = IntegrityGuard.realNowRomeIso()
                    val defaultWaterClass = when {
                        triageResult != null -> triageResult.waterEvidenceClass.name
                        category == CitizenCategory.PERDITE_ACQUA && photo != null -> WaterEvidenceClass.ACQUA_VISIBILE.name
                        category == CitizenCategory.PERDITE_ACQUA -> WaterEvidenceClass.POSSIBILE_PERDITA.name
                        else -> null
                    }
                    onSubmit(
                        CitizenReportDoc(
                            category = category.key,
                            description = description.trim(),
                            address = address.trim(),
                            latitude = capturedLat,
                            longitude = capturedLon,
                            gpsAccuracyMeters = capturedAccuracyM,
                            waterEvidenceClass = defaultWaterClass,
                            privacyAnonymized = privacyAnonymized,
                            gpsConsentGranted = gpsConsentGranted && capturedLat != null,
                            exifStripped = photo?.exifStripped ?: false,
                            photoUri = photo?.sanitizedFilePath,
                            photoMetadataHash = photo?.sha256Hash,
                            mimeType = photo?.mimeType,
                            fileSizeBytes = photo?.fileSizeBytes,
                            aiVisualObservation = triageResult?.visualObservationIt,
                            aiLimitations = triageResult?.limitationsIt,
                            observationDate = todayRome,
                            observationTimestampRome = nowRome
                        )
                    )
                },
                enabled = description.trim().length >= 5 && address.trim().length >= 3 && !photoProcessing,
                modifier = Modifier.testTag("submit_citizen_report_button")
            ) { Text("Invia (Segnalato)") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

/**
 * Water & Urban Protocol state transition dialog (05_PROTOCOLLO_ACQUA.txt).
 * Enforces mandatory transitionReason, role-based internal assignment, mandatory repair evidence
 * before RISOLTO, and explicit recurrence reopening (RISOLTO -> IN_VERIFICA).
 */
@Composable
fun WaterWorkflowTransitionDialog(
    report: CitizenReportDoc,
    currentRole: WorkspaceRole,
    isReopenMode: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        newStatus: VerificationStatus,
        reason: String,
        evidenceClass: WaterEvidenceClass?,
        assignedTo: String?,
        assignedAuthority: String?,
        repairEvidenceNote: String?
    ) -> Unit
) {
    val currentStatus = report.safeModerationStatus()
    val allowedTargets = remember(currentStatus, currentRole, isReopenMode) {
        if (isReopenMode) {
            listOf(VerificationStatus.IN_VERIFICA)
        } else {
            buildList {
                add(VerificationStatus.IN_VERIFICA)
                add(VerificationStatus.CONFERMATO)
                if (currentRole.canAssign) add(VerificationStatus.ASSEGNATO)
                add(VerificationStatus.IN_CORSO)
                add(VerificationStatus.RISOLTO)
                add(VerificationStatus.STATO_ATTUALE_NON_VERIFICATO)
                add(VerificationStatus.RESPINTO)
            }.filter { it != currentStatus }
        }
    }

    var targetStatus by remember { mutableStateOf(allowedTargets.firstOrNull() ?: VerificationStatus.IN_VERIFICA) }
    var reason by remember { mutableStateOf("") }
    var evidenceClass by remember { mutableStateOf(report.safeWaterEvidenceClass() ?: WaterEvidenceClass.ACQUA_VISIBILE) }
    var assignedTo by remember { mutableStateOf(report.assignedTo.orEmpty()) }
    var assignedAuthority by remember { mutableStateOf(report.assignedAuthority ?: "Ufficio Tecnico Comune / AICA") }
    var repairEvidence by remember { mutableStateOf(report.repairEvidenceNote.orEmpty()) }

    val minReasonChars = if (isReopenMode || targetStatus == VerificationStatus.RESPINTO) 10 else 5
    val needsRepairEvidence = targetStatus == VerificationStatus.RISOLTO
    val needsAssignment = targetStatus == VerificationStatus.ASSEGNATO

    val isValid = reason.trim().length >= minReasonChars &&
        (!needsRepairEvidence || repairEvidence.trim().length >= 10) &&
        (!needsAssignment || assignedTo.trim().length >= 2)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isReopenMode) "Riapri per Ricomparsa (Protocollo Acqua)"
                else "Transizione Stato (${currentRole.labelIt})"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Segnalazione: ${report.address} • Stato attuale: ${currentStatus.labelIt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                if (isReopenMode) {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusEmergencyBg)
                    ) {
                        Text(
                            text = "Riapertura da RISOLTO -> IN_VERIFICA per ricomparsa dell'acqua o riparazione non risolutiva. L'operazione è registrata nell'Audit Log immutabile.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusEmergencyRed,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text("Nuovo stato operativo:", style = MaterialTheme.typography.labelLarge)
                    allowedTargets.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { st ->
                                FilterChip(
                                    selected = targetStatus == st,
                                    onClick = { targetStatus = st },
                                    label = { Text(st.labelIt, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                if (report.safeCategory() == CitizenCategory.PERDITE_ACQUA) {
                    Text("Classificazione evidenza idrica:", style = MaterialTheme.typography.labelLarge)
                    WaterEvidenceClass.entries.forEach { cls ->
                        FilterChip(
                            selected = evidenceClass == cls,
                            onClick = { evidenceClass = cls },
                            label = { Text(cls.labelIt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motivazione audit obbligatoria (min $minReasonChars car.)*") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("transition_reason_input")
                )

                if (needsAssignment) {
                    OutlinedTextField(
                        value = assignedTo,
                        onValueChange = { assignedTo = it },
                        label = { Text("Tecnico / Squadra interna assegnata*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = assignedAuthority,
                        onValueChange = { assignedAuthority = it },
                        label = { Text("Ente / Ufficio competente") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (needsRepairEvidence) {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = StatusWarningBg)
                    ) {
                        Text(
                            text = "Protocollo Acqua: la chiusura come RISOLTO richiede prova documentata della riparazione (foto post-intervento, verbale tecnico o conferma sopralluogo).",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusWarningAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = repairEvidence,
                        onValueChange = { repairEvidence = it },
                        label = { Text("Prova riparazione obbligatoria (min 10 car.)*") },
                        placeholder = { Text("Es. Sopralluogo tecnico del ..., perdita arrestata, foto post-riparazione") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("repair_evidence_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        targetStatus,
                        reason.trim(),
                        if (report.safeCategory() == CitizenCategory.PERDITE_ACQUA) evidenceClass else null,
                        assignedTo.trim().ifBlank { null },
                        assignedAuthority.trim().ifBlank { null },
                        repairEvidence.trim().ifBlank { null }
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_transition_button")
            ) {
                Text(if (isReopenMode) "Riapri in verifica" else "Registra transizione")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

@Composable
fun NewWaterRotationDialog(
    onDismiss: () -> Unit,
    onSubmit: (WaterRotationNoticeDoc) -> Unit
) {
    val todayRome = remember { IntegrityGuard.realTodayRomeIso() }
    var zoneOrStreet by remember { mutableStateOf("") }
    var sourceClass by remember { mutableStateOf(WaterSourceClass.UFFICIALE_AICA) }
    var scheduleStatus by remember { mutableStateOf(WaterScheduleStatus.PROGRAMMATO) }
    var windowText by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("https://www.aicaonline.it/") }
    var sourcePage by remember { mutableStateOf("") }
    var originalHash by remember { mutableStateOf("") }
    var hashing by remember { mutableStateOf(false) }
    var hashError by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            originalHash = ""
            hashing = true
            hashError = false
            scope.launch {
                try {
                    originalHash = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        require(uri.scheme == "content")
                        requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                            com.example.core.integrity.DocumentArchive.store(java.io.File(context.filesDir, "water_documents"), input)
                        }
                    }
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { hashError = true }
                finally { hashing = false }
            }
        }
    }
    var referenceDate by remember { mutableStateOf(todayRome) }
    var notes by remember { mutableStateOf("") }

    val urlValid = sourceUrl.trim().startsWith("https://") || sourceUrl.trim().startsWith("http://")
    val dateValid = IntegrityGuard.isStrictly2026(referenceDate.trim())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Importa Avviso Turnazione Idrica 2026") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Classifica onestamente la fonte (Ufficiale AICA/Comune vs Secondaria Civica). Il turno programmato NON dimostra erogazione effettiva.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusWarningAmber
                )
                Text("Classe fonte:", style = MaterialTheme.typography.labelLarge)
                WaterSourceClass.entries.forEach { sc ->
                    FilterChip(
                        selected = sourceClass == sc,
                        onClick = { sourceClass = sc },
                        label = { Text(sc.labelIt, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                Text("Stato turnazione:", style = MaterialTheme.typography.labelLarge)
                WaterScheduleStatus.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { st ->
                            FilterChip(
                                selected = scheduleStatus == st,
                                onClick = { scheduleStatus = st },
                                label = { Text(st.labelIt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = zoneOrStreet,
                    onValueChange = { zoneOrStreet = it },
                    label = { Text("Zona / Quartiere / Vie (es. Borgalino, Centro)*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rotation_zone_input")
                )
                OutlinedTextField(
                    value = windowText,
                    onValueChange = { windowText = it },
                    label = { Text("Finestra oraria / dettaglio comunicato*") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("rotation_window_input")
                )
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("URL fonte (https://...)*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(enabled = !hashing, onClick = { documentPicker.launch(arrayOf("application/pdf")) }) { Text("Seleziona PDF originale (max 20 MB)") }
                if (hashing) CircularProgressIndicator()
                if (hashError) Text("Documento non leggibile, vuoto o troppo grande.")
                OutlinedTextField(value = originalHash, onValueChange = {}, readOnly = true, label = { Text("SHA-256 calcolato dal file") }, modifier = Modifier.fillMaxWidth())
                Text("Il digest identifica i byte selezionati; non certifica autenticità o corrispondenza con l’URL.", style = MaterialTheme.typography.labelSmall)
                OutlinedTextField(
                    value = sourcePage,
                    onValueChange = { sourcePage = it },
                    label = { Text("Sezione / Pagina documento (opzionale)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = referenceDate,
                    onValueChange = { referenceDate = it },
                    label = { Text("Data riferimento 2026 (YYYY-MM-DD)*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Note di verifica (opzionale)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        WaterRotationNoticeDoc(
                            zoneOrStreet = zoneOrStreet.trim(),
                            sourceClass = sourceClass.name,
                            scheduleStatus = scheduleStatus.name,
                            scheduledWindowText = windowText.trim(),
                            sourceUrl = sourceUrl.trim(),
                            sourcePage = sourcePage.trim().ifBlank { null },
                            documentHash = originalHash.trim().lowercase(),
                            referenceDate = referenceDate.trim(),
                            importDate = todayRome,
                            notes = notes.trim().ifBlank { null }
                        )
                    )
                },
                enabled = !hashing && zoneOrStreet.trim().length >= 3 && windowText.trim().length >= 3 && urlValid && dateValid && originalHash.trim().matches(Regex("[a-fA-F0-9]{64}")),
                modifier = Modifier.testTag("submit_rotation_button")
            ) { Text("Salva con SHA-256") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProblemDialog(
    onDismiss: () -> Unit,
    onSubmit: (UrbanProblemDoc) -> Unit
) {
    val todayRome = remember { IntegrityGuard.realTodayRomeIso() }
    var selectedModuleId by remember { mutableIntStateOf(2) }
    var moduleMenuOpen by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var authority by remember { mutableStateOf("Comune di Canicattì / AICA") }
    var precision by remember { mutableStateOf(LocationPrecision.STRADA) }
    val evidenceType = EvidenceType.CAUSA_RIPORTATA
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
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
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
                    label = { Text("Indirizzo / Zona reale a Canicattì*") },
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
                            title = title.trim(),
                            description = description.trim(),
                            address = address.trim(),
                            locationPrecision = precision.name,
                            latitude = null,
                            longitude = null,
                            verificationStatus = VerificationStatus.IN_VERIFICA.name,
                            priorityClass = computedPriority.name,
                            responsibleAuthority = authority.trim(),
                            evidenceType = evidenceType.name,
                            observationDate = todayRome,
                            sourceUrl = sourceUrl.trim().ifBlank { null }
                        )
                    )
                },
                enabled = title.trim().length >= 3 && description.trim().length >= 5 && address.trim().length >= 3,
                modifier = Modifier.testTag("submit_problem_button")
            ) { Text("Salva 2026") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annulla") }
        }
    )
}

@Composable
fun NewInterventionDialog(
    problem: UrbanProblemDoc,
    onDismiss: () -> Unit,
    onSubmit: (InterventionDoc) -> Unit
) {
    val todayRome = remember { IntegrityGuard.realTodayRomeIso() }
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
                            title = title.trim(),
                            responsibleAuthority = problem.responsibleAuthority,
                            status = "PROGRAMMATO",
                            cupCode = cup.trim().ifBlank { null },
                            cigCode = cig.trim().ifBlank { null },
                            deadlineDate = deadline.trim().ifBlank { null },
                            allocatedAmountEur = allocated.toDoubleOrNull(),
                            paidAmountEur = paid.toDoubleOrNull(),
                            observationDate = todayRome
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
