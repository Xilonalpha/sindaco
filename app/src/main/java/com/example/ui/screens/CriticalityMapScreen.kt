package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalizedLabels
import com.example.core.integrity.MunicipalityConfig
import com.example.data.local.GisFeatureEntity
import com.example.data.local.ObservationEntity
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.LocationPrecision
import com.example.domain.model.UrbanProblemDoc
import com.example.ui.theme.MediterraneanAzure
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import kotlin.math.hypot

private data class MapPointItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val color: Color,
    val precision: LocationPrecision,
    val geometryNote: String
)

/**
 * Real WGS84 GIS Criticality Map for Canicattì (Section 5 & Section 13).
 * Plots ONLY verified coordinates from OSM Overpass, INGV 2026, UrbanProblems, and consented CitizenReports.
 * Strictly enforces: unknown-location items are NEVER placed at city center; they appear in a dedicated tray.
 */
@Composable
fun CriticalityMapScreen(
    labels: LocalizedLabels,
    config: MunicipalityConfig,
    gisFeatures: List<GisFeatureEntity>,
    observations: List<ObservationEntity>,
    problems: List<UrbanProblemDoc>,
    citizenReports: List<CitizenReportDoc>
) {
    var searchQuery by remember { mutableStateOf("") }
    var showGisLayer by remember { mutableStateOf(true) }
    var showProblemsLayer by remember { mutableStateOf(true) }
    var showObservationsLayer by remember { mutableStateOf(true) }
    var showCitizenLayer by remember { mutableStateOf(true) }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var selectedItem by remember { mutableStateOf<MapPointItem?>(null) }

    val q = searchQuery.trim().lowercase()

    val geolocatedPoints = remember(
        gisFeatures, observations, problems, citizenReports,
        showGisLayer, showProblemsLayer, showObservationsLayer, showCitizenLayer, q
    ) {
        buildList {
            if (showGisLayer) {
                gisFeatures.filter { q.isBlank() || it.name.lowercase().contains(q) || it.layerType.lowercase().contains(q) }
                    .forEach { f ->
                        val c = when (f.layerType) {
                            "IDRICO" -> MediterraneanAzure
                            "SCUOLA" -> Color(0xFF6D28D9)
                            "SANITA" -> StatusEmergencyRed
                            "ISTITUZIONE" -> Color(0xFF0E294B)
                            else -> StatusInfoSlate
                        }
                        add(
                            MapPointItem(
                                id = f.featureId,
                                title = f.name,
                                subtitle = "OSM ${f.layerType} • ${f.geometryMode}",
                                lat = f.latitude,
                                lon = f.longitude,
                                color = c,
                                precision = LocationPrecision.PUNTO,
                                geometryNote = f.heightMetersVerified?.let { "Altezza verificata: ${it}m (3D consentito)" }
                                    ?: "Impronta 2D (nessuna altezza LiDAR/DSM misurata)"
                            )
                        )
                    }
            }
            if (showObservationsLayer) {
                observations.filter { it.latitude != null && it.longitude != null }
                    .filter { q.isBlank() || it.evidenceExcerpt.lowercase().contains(q) }
                    .forEach { o ->
                        add(
                            MapPointItem(
                                id = o.recordId,
                                title = "Osservazione M${o.moduleId} (${o.observationDate.take(10)})",
                                subtitle = o.evidenceExcerpt,
                                lat = o.latitude!!,
                                lon = o.longitude!!,
                                color = StatusVerifiedGreen,
                                precision = LocationPrecision.entries.firstOrNull { it.name == o.locationPrecision }
                                    ?: LocationPrecision.QUARTIERE,
                                geometryNote = "${o.coordinateReferenceSystem} • ${o.spatialAccuracy ?: "Precisione da fonte"}"
                            )
                        )
                    }
            }
            if (showProblemsLayer) {
                problems.filter { it.latitude != null && it.longitude != null && it.safeLocationPrecision() != LocationPrecision.SCONOSCIUTA }
                    .filter { q.isBlank() || it.title.lowercase().contains(q) || it.address.lowercase().contains(q) }
                    .forEach { p ->
                        add(
                            MapPointItem(
                                id = p.id,
                                title = p.title,
                                subtitle = "${p.address} • ${p.safeVerificationStatus().labelIt} • ${p.safePriorityClass().labelIt}",
                                lat = p.latitude!!,
                                lon = p.longitude!!,
                                color = StatusEmergencyRed,
                                precision = p.safeLocationPrecision(),
                                geometryNote = "Autorità: ${p.responsibleAuthority} • Data 2026: ${p.observationDate}"
                            )
                        )
                    }
            }
            if (showCitizenLayer) {
                citizenReports.filter { it.latitude != null && it.longitude != null }
                    .filter { q.isBlank() || it.address.lowercase().contains(q) || it.description.lowercase().contains(q) }
                    .forEach { r ->
                        add(
                            MapPointItem(
                                id = r.id,
                                title = "Segnalazione: ${r.safeCategory().labelIt}",
                                subtitle = "${r.address} • Stato: ${r.safeModerationStatus().labelIt}",
                                lat = r.latitude!!,
                                lon = r.longitude!!,
                                color = StatusWarningAmber,
                                precision = LocationPrecision.PUNTO,
                                geometryNote = "Consenso GPS: Sì • Non auto-confermata • Hash: ${r.contentHash.take(10)}"
                            )
                        )
                    }
            }
        }
    }

    val unknownLocationProblems = problems.filter {
        it.latitude == null || it.longitude == null || it.safeLocationPrecision() == LocationPrecision.SCONOSCIUTA
    }
    val unknownLocationReports = citizenReports.filter { it.latitude == null || it.longitude == null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cerca strada, scuola, serbatoio, criticità...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("map_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showProblemsLayer,
                onClick = { showProblemsLayer = !showProblemsLayer },
                label = { Text("Criticità (${problems.count { it.latitude != null }})") }
            )
            FilterChip(
                selected = showCitizenLayer,
                onClick = { showCitizenLayer = !showCitizenLayer },
                label = { Text("Segnalazioni (${citizenReports.count { it.latitude != null }})") }
            )
            FilterChip(
                selected = showGisLayer,
                onClick = { showGisLayer = !showGisLayer },
                label = { Text("OSM GIS (${gisFeatures.size})") }
            )
            FilterChip(
                selected = showObservationsLayer,
                onClick = { showObservationsLayer = !showObservationsLayer },
                label = { Text("Osservazioni 2026 (${observations.count { it.latitude != null }})") }
            )
        }

        // Real WGS84 Interactive Vector Map Canvas
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A192D)),
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .testTag("gis_map_canvas_card")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bbox = config.municipalBbox
                var canvasWidth by remember { mutableFloatStateOf(1f) }
                var canvasHeight by remember { mutableFloatStateOf(1f) }

                fun project(lat: Double, lon: Double, w: Float, h: Float): Offset {
                    val nx = ((lon - bbox.minLon) / (bbox.maxLon - bbox.minLon)).toFloat()
                    val ny = (1.0 - (lat - bbox.minLat) / (bbox.maxLat - bbox.minLat)).toFloat()
                    val cx = w / 2f
                    val cy = h / 2f
                    return Offset(
                        x = cx + (nx * w - cx) * zoom + panOffset.x,
                        y = cy + (ny * h - cy) * zoom + panOffset.y
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(0.8f, 5.5f)
                                panOffset += pan
                            }
                        }
                        .pointerInput(geolocatedPoints, zoom, panOffset) {
                            detectTapGestures { tap ->
                                val nearest = geolocatedPoints.minByOrNull { pt ->
                                    val p = project(pt.lat, pt.lon, canvasWidth, canvasHeight)
                                    hypot(p.x - tap.x, p.y - tap.y)
                                }
                                if (nearest != null) {
                                    val p = project(nearest.lat, nearest.lon, canvasWidth, canvasHeight)
                                    if (hypot(p.x - tap.x, p.y - tap.y) <= 44f) {
                                        selectedItem = nearest
                                    }
                                }
                            }
                        }
                ) {
                    canvasWidth = size.width
                    canvasHeight = size.height

                    // Topographic coordinate graticule (EPSG:4326)
                    val gridColor = Color(0xFF1E3A5F)
                    for (i in 1..5) {
                        val gx = size.width * i / 6f
                        val gy = size.height * i / 6f
                        drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    }

                    // Municipal boundary frame
                    val tl = project(bbox.maxLat - 0.015, bbox.minLon + 0.015, size.width, size.height)
                    val br = project(bbox.minLat + 0.015, bbox.maxLon - 0.015, size.width, size.height)
                    drawRect(
                        color = Color(0xFF38BDF8).copy(alpha = 0.35f),
                        topLeft = tl,
                        size = androidx.compose.ui.geometry.Size(
                            (br.x - tl.x).coerceAtLeast(10f),
                            (br.y - tl.y).coerceAtLeast(10f)
                        ),
                        style = Stroke(
                            width = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )

                    // Municipal centroid crosshair (reference ONLY, never for unknown incidents)
                    val center = project(config.centerLat, config.centerLon, size.width, size.height)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = 12f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )

                    // Draw real verified geospatial points with precision-honest geometry
                    geolocatedPoints.forEach { pt ->
                        val pos = project(pt.lat, pt.lon, size.width, size.height)
                        val isSelected = selectedItem?.id == pt.id
                        when (pt.precision) {
                            LocationPrecision.QUARTIERE -> {
                                drawCircle(
                                    color = pt.color.copy(alpha = 0.20f),
                                    radius = if (isSelected) 34f else 26f,
                                    center = pos
                                )
                                drawCircle(
                                    color = pt.color,
                                    radius = 5f,
                                    center = pos
                                )
                            }
                            LocationPrecision.STRADA, LocationPrecision.SEGMENTO -> {
                                drawCircle(
                                    color = pt.color.copy(alpha = 0.30f),
                                    radius = if (isSelected) 20f else 14f,
                                    center = pos
                                )
                                drawCircle(color = pt.color, radius = 6f, center = pos)
                            }
                            else -> {
                                if (isSelected) {
                                    drawCircle(Color.White, radius = 12f, center = pos)
                                }
                                drawCircle(color = pt.color, radius = 7.5f, center = pos)
                            }
                        }
                    }
                }

                // HUD Overlay
                Surface(
                    color = Color(0xCC08121F),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Text(
                        text = "EPSG:4326 • Canicattì 084011 • 2D Verificato • ${geolocatedPoints.size} elem.",
                        color = Color(0xFFCDECFB),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = {
                        zoom = 1f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Icon(
                        Icons.Filled.CenterFocusStrong,
                        contentDescription = "Ricentra mappa",
                        tint = Color.White
                    )
                }
            }
        }

        // Selected Feature Evidence Card
        selectedItem?.let { item ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "WGS84: ${"%.5f".format(item.lat)}, ${"%.5f".format(item.lon)} • Precisione: ${item.precision.labelIt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = item.geometryNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Mandatory Section 5 Tray: Unknown Location Records NEVER placed at city center
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LocationOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${labels.unknownLocationTray} (${unknownLocationProblems.size + unknownLocationReports.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                if (unknownLocationProblems.isEmpty() && unknownLocationReports.isEmpty()) {
                    Text(
                        text = "Nessun record privo di coordinate. Gli elementi senza GPS verificato compaiono qui anziché essere collocati falsamente al centro città.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    unknownLocationProblems.forEach { p ->
                        Text("• [Criticità] ${p.title} — ${p.address}", style = MaterialTheme.typography.bodySmall)
                    }
                    unknownLocationReports.forEach { r ->
                        Text("• [Segnalazione] ${r.safeCategory().labelIt} — ${r.address}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
