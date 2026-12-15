package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalizedLabels
import com.example.core.integrity.MunicipalityConfig
import com.example.data.local.GisFeatureEntity
import com.example.data.local.ObservationEntity
import com.example.domain.model.CitizenReportDoc
import com.example.domain.model.CoverageStatus
import com.example.domain.model.LocationPrecision
import com.example.domain.model.UrbanProblemDoc
import com.example.domain.model.VerificationStatus
import com.example.ui.map.MapBasemapStyle
import com.example.ui.map.MapTileRepository
import com.example.ui.map.WebMercator
import com.example.ui.theme.CivicNavy
import com.example.ui.theme.MediterraneanAzure
import com.example.ui.theme.StatusEmergencyBg
import com.example.ui.theme.StatusEmergencyRed
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoSlate
import com.example.ui.theme.StatusVerifiedBg
import com.example.ui.theme.StatusVerifiedGreen
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.StatusWarningBg
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private data class MapPointItem(
    val id: String,
    val badgeLabel: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double,
    val accuracyMeters: Double?,
    val color: Color,
    val precision: LocationPrecision,
    val geometryNote: String
)

/**
 * Full-bleed Real Web Mercator (EPSG:3857) Interactive Street & Satellite Map of Canicattì (084011).
 * - Renders real OpenStreetMap/CARTO Voyager streets, Esri World Imagery satellite orthophotos, and Dark Tactical tiles.
 * - Plots ONLY verified coordinates (OSM Overpass, INGV 2026, UrbanProblems, GPS-consented CitizenReports).
 * - Draws true-to-scale GPS accuracy rings (±m) and never conflates phone position with exact pipe location.
 * - Keeps unlocalized items strictly in the dedicated Coverage & Unlocalized sheet (never placed at city center).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CriticalityMapScreen(
    labels: LocalizedLabels,
    config: MunicipalityConfig,
    gisFeatures: List<GisFeatureEntity>,
    observations: List<ObservationEntity>,
    problems: List<UrbanProblemDoc>,
    citizenReports: List<CitizenReportDoc>
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val tileRepo = remember(context) { MapTileRepository(context) }

    var basemapStyle by remember { mutableStateOf(MapBasemapStyle.STRADALE) }
    var showBasemapPicker by remember { mutableStateOf(false) }
    var showStatusFilters by remember { mutableStateOf(false) }
    var showCoverageSheet by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var showGisLayer by remember { mutableStateOf(true) }
    var showProblemsLayer by remember { mutableStateOf(true) }
    var showObservationsLayer by remember { mutableStateOf(true) }
    var showCitizenLayer by remember { mutableStateOf(true) }
    var statusFilter by remember { mutableStateOf<VerificationStatus?>(null) }

    // Camera centered on Canicattì urban center (37.3596, 13.8485) at crisp street zoom 15.0
    var centerLat by remember { mutableDoubleStateOf(config.centerLat) }
    var centerLon by remember { mutableDoubleStateOf(config.centerLon) }
    var zoom by remember { mutableFloatStateOf(15.0f) }

    var canvasWidth by remember { mutableFloatStateOf(1080f) }
    var canvasHeight by remember { mutableFloatStateOf(1600f) }
    var tileRevision by remember { mutableIntStateOf(0) }
    var selectedItem by remember { mutableStateOf<MapPointItem?>(null) }

    val q = searchQuery.trim().lowercase()
    val bbox = config.municipalBbox

    val geolocatedPoints = remember(
        gisFeatures, observations, problems, citizenReports,
        showGisLayer, showProblemsLayer, showObservationsLayer, showCitizenLayer, statusFilter, q
    ) {
        buildList {
            if (showGisLayer) {
                gisFeatures.filter { q.isBlank() || it.name.lowercase().contains(q) || it.layerType.lowercase().contains(q) }
                    .forEach { f ->
                        val c = when (f.layerType) {
                            "IDRICO" -> MediterraneanAzure
                            "SCUOLA" -> Color(0xFF7C3AED)
                            "SANITA" -> StatusEmergencyRed
                            "ISTITUZIONE" -> CivicNavy
                            else -> StatusInfoSlate
                        }
                        add(
                            MapPointItem(
                                id = f.featureId,
                                badgeLabel = "OSM ${f.layerType}",
                                title = f.name,
                                subtitle = "Elemento cartografico OpenStreetMap • ${f.geometryMode}",
                                lat = f.latitude,
                                lon = f.longitude,
                                accuracyMeters = null,
                                color = c,
                                precision = LocationPrecision.PUNTO,
                                geometryNote = f.heightMetersVerified?.let { "Altezza verificata: ${it} m (3D consentito)" }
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
                                badgeLabel = "Open Data M${o.moduleId}",
                                title = "Osservazione 2026 (${o.observationDate.take(10)})",
                                subtitle = o.evidenceExcerpt,
                                lat = o.latitude!!,
                                lon = o.longitude!!,
                                accuracyMeters = null,
                                color = StatusVerifiedGreen,
                                precision = LocationPrecision.entries.firstOrNull { it.name == o.locationPrecision }
                                    ?: LocationPrecision.QUARTIERE,
                                geometryNote = "${o.coordinateReferenceSystem} • ${o.spatialAccuracy ?: "Precisione dichiarata dalla fonte"}"
                            )
                        )
                    }
            }
            if (showProblemsLayer) {
                problems.filter { it.latitude != null && it.longitude != null && it.safeLocationPrecision() != LocationPrecision.SCONOSCIUTA }
                    .filter { statusFilter == null || it.safeVerificationStatus() == statusFilter }
                    .filter { q.isBlank() || it.title.lowercase().contains(q) || it.address.lowercase().contains(q) }
                    .forEach { p ->
                        add(
                            MapPointItem(
                                id = p.id,
                                badgeLabel = p.safeVerificationStatus().labelIt,
                                title = p.title,
                                subtitle = "${p.address} • ${p.safePriorityClass().labelIt}",
                                lat = p.latitude!!,
                                lon = p.longitude!!,
                                accuracyMeters = null,
                                color = StatusEmergencyRed,
                                precision = p.safeLocationPrecision(),
                                geometryNote = "Autorità: ${p.responsibleAuthority} • Data 2026: ${p.observationDate}"
                            )
                        )
                    }
            }
            if (showCitizenLayer) {
                citizenReports.filter { it.latitude != null && it.longitude != null }
                    .filter { statusFilter == null || it.safeModerationStatus() == statusFilter }
                    .filter { q.isBlank() || it.address.lowercase().contains(q) || it.description.lowercase().contains(q) }
                    .forEach { r ->
                        val accStr = r.gpsAccuracyMeters?.let { "±${"%.0f".format(it)} m" } ?: "precisione N/D"
                        add(
                            MapPointItem(
                                id = r.id,
                                badgeLabel = r.safeModerationStatus().labelIt,
                                title = "${r.safeCategory().labelIt} — ${r.address}",
                                subtitle = "Ora Roma: ${r.observationTimestampRome.take(16).replace("T", " ")} • Assegnato: ${r.assignedTo ?: "non assegnato"}",
                                lat = r.latitude!!,
                                lon = r.longitude!!,
                                accuracyMeters = r.gpsAccuracyMeters,
                                color = if (r.safeModerationStatus() == VerificationStatus.RISOLTO) StatusVerifiedGreen else StatusWarningAmber,
                                precision = LocationPrecision.PUNTO,
                                geometryNote = "Posizione dispositivo GPS ($accStr) — NON indica la posizione esatta della condotta. EXIF rimosso: ${if (r.exifStripped) "Sì" else "No"}."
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
    val unlocalizedTotal = unknownLocationProblems.size + unknownLocationReports.size

    // Compute visible XYZ tile window for current camera
    val tileZ = floor(zoom).toInt().coerceIn(11, 18)
    val scaleFactor = 2.0.pow(zoom.toDouble() - tileZ)
    val tileDrawPx = WebMercator.TILE_SIZE * scaleFactor
    val (centerWx, centerWy) = WebMercator.latLonToWorldPx(centerLat, centerLon, zoom.toDouble())
    val leftWx = centerWx - canvasWidth / 2.0
    val topWx = centerWy - canvasHeight / 2.0
    val maxTileIndex = WebMercator.tileCountForZoom(tileZ) - 1

    val minTx = floor(leftWx / tileDrawPx).toInt().coerceIn(0, maxTileIndex)
    val maxTx = ceil((leftWx + canvasWidth) / tileDrawPx).toInt().coerceIn(0, maxTileIndex)
    val minTy = floor(topWx / tileDrawPx).toInt().coerceIn(0, maxTileIndex)
    val maxTy = ceil((topWx + canvasHeight) / tileDrawPx).toInt().coerceIn(0, maxTileIndex)

    // Preload visible tiles asynchronously whenever viewport or basemap changes
    LaunchedEffect(basemapStyle, tileZ, minTx, maxTx, minTy, maxTy) {
        for (tx in minTx..maxTx) {
            for (ty in minTy..maxTy) {
                if (tileRepo.getMemoryTile(basemapStyle, tileZ, tx, ty) == null) {
                    launch {
                        val loaded = tileRepo.loadTile(basemapStyle, tileZ, tx, ty)
                        if (loaded != null) {
                            tileRevision++
                        }
                    }
                }
            }
        }
    }

    fun projectToScreen(lat: Double, lon: Double, w: Float, h: Float): Offset {
        val (wx, wy) = WebMercator.latLonToWorldPx(lat, lon, zoom.toDouble())
        val (cwx, cwy) = WebMercator.latLonToWorldPx(centerLat, centerLon, zoom.toDouble())
        return Offset(
            x = (w / 2.0 + (wx - cwx)).toFloat(),
            y = (h / 2.0 + (wy - cwy)).toFloat()
        )
    }

    fun clampCamera(lat: Double, lon: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(bbox.minLat - 0.08, bbox.maxLat + 0.08)
        val clampedLon = lon.coerceIn(bbox.minLon - 0.08, bbox.maxLon + 0.08)
        return clampedLat to clampedLon
    }

    val metersPerPx = WebMercator.metersPerPixel(centerLat, zoom.toDouble())
    val (scaleBarPx, scaleBarLabel) = WebMercator.niceScaleBar(metersPerPx, 170f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (basemapStyle.isDark) Color(0xFF0E1621) else Color(0xFFEAECEF))
            .testTag("gis_map_canvas_card")
    ) {
        // 1. FULL-BLEED INTERACTIVE REAL TILE MAP CANVAS
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                        val oldZoom = zoom.toDouble()
                        val newZoom = (oldZoom + ln(gestureZoom.toDouble()) / ln(2.0))
                            .toFloat()
                            .coerceIn(WebMercator.MIN_ZOOM, WebMercator.MAX_ZOOM)

                        val (cwxOld, cwyOld) = WebMercator.latLonToWorldPx(centerLat, centerLon, oldZoom)
                        val anchorWxOld = cwxOld + (centroid.x - canvasWidth / 2.0)
                        val anchorWyOld = cwyOld + (centroid.y - canvasHeight / 2.0)
                        val (anchorLat, anchorLon) = WebMercator.worldPxToLatLon(anchorWxOld, anchorWyOld, oldZoom)

                        val (anchorWxNew, anchorWyNew) = WebMercator.latLonToWorldPx(anchorLat, anchorLon, newZoom.toDouble())
                        val newCwx = anchorWxNew - (centroid.x - canvasWidth / 2.0) - pan.x
                        val newCwy = anchorWyNew - (centroid.y - canvasHeight / 2.0) - pan.y
                        val (nLat, nLon) = WebMercator.worldPxToLatLon(newCwx, newCwy, newZoom.toDouble())
                        val (clampedLat, clampedLon) = clampCamera(nLat, nLon)

                        zoom = newZoom
                        centerLat = clampedLat
                        centerLon = clampedLon
                    }
                }
                .pointerInput(geolocatedPoints, zoom, centerLat, centerLon) {
                    detectTapGestures(
                        onDoubleTap = { tap ->
                            val newZoom = (zoom + 1.25f).coerceAtMost(WebMercator.MAX_ZOOM)
                            val (cwx, cwy) = WebMercator.latLonToWorldPx(centerLat, centerLon, zoom.toDouble())
                            val tapWx = cwx + (tap.x - canvasWidth / 2.0)
                            val tapWy = cwy + (tap.y - canvasHeight / 2.0)
                            val (tLat, tLon) = WebMercator.worldPxToLatLon(tapWx, tapWy, zoom.toDouble())
                            val (cLat, cLon) = clampCamera(tLat, tLon)
                            zoom = newZoom
                            centerLat = cLat
                            centerLon = cLon
                        },
                        onTap = { tap ->
                            showBasemapPicker = false
                            val nearest = geolocatedPoints.minByOrNull { pt ->
                                val p = projectToScreen(pt.lat, pt.lon, canvasWidth, canvasHeight)
                                hypot(p.x - tap.x, (p.y - 22f) - tap.y)
                            }
                            if (nearest != null) {
                                val p = projectToScreen(nearest.lat, nearest.lon, canvasWidth, canvasHeight)
                                if (hypot(p.x - tap.x, (p.y - 22f) - tap.y) <= 64f) {
                                    selectedItem = nearest
                                } else {
                                    selectedItem = null
                                }
                            } else {
                                selectedItem = null
                            }
                        }
                    )
                }
        ) {
            // Read tileRevision so Compose redraws smoothly as tiles arrive
            val rev = tileRevision
            canvasWidth = size.width
            canvasHeight = size.height

            val (cwx, cwy) = WebMercator.latLonToWorldPx(centerLat, centerLon, zoom.toDouble())
            val curLeftWx = cwx - size.width / 2.0
            val curTopWy = cwy - size.height / 2.0
            val curTileZ = floor(zoom).toInt().coerceIn(11, 18)
            val curScale = 2.0.pow(zoom.toDouble() - curTileZ)
            val curTilePx = WebMercator.TILE_SIZE * curScale
            val maxIdx = WebMercator.tileCountForZoom(curTileZ) - 1

            val startX = floor(curLeftWx / curTilePx).toInt().coerceIn(0, maxIdx)
            val endX = ceil((curLeftWx + size.width) / curTilePx).toInt().coerceIn(0, maxIdx)
            val startY = floor(curTopWy / curTilePx).toInt().coerceIn(0, maxIdx)
            val endY = ceil((curTopWy + size.height) / curTilePx).toInt().coerceIn(0, maxIdx)

            // Draw real map tiles (with seamless parent-tile fallback during loading)
            for (tx in startX..endX) {
                for (ty in startY..endY) {
                    val dstX = (tx * curTilePx - curLeftWx).roundToInt()
                    val dstY = (ty * curTilePx - curTopWy).roundToInt()
                    val dstNextX = ((tx + 1) * curTilePx - curLeftWx).roundToInt()
                    val dstNextY = ((ty + 1) * curTilePx - curTopWy).roundToInt()
                    val dstW = (dstNextX - dstX).coerceAtLeast(1)
                    val dstH = (dstNextY - dstY).coerceAtLeast(1)

                    val lookup = tileRepo.getTileOrParentFallback(basemapStyle, curTileZ, tx, ty)
                    if (lookup != null) {
                        val bmp = lookup.bitmap
                        val srcX = (lookup.srcLeftFrac * bmp.width).roundToInt().coerceIn(0, bmp.width - 1)
                        val srcY = (lookup.srcTopFrac * bmp.height).roundToInt().coerceIn(0, bmp.height - 1)
                        val srcW = (lookup.srcSpanFrac * bmp.width).roundToInt().coerceIn(1, bmp.width - srcX)
                        val srcH = (lookup.srcSpanFrac * bmp.height).roundToInt().coerceIn(1, bmp.height - srcY)
                        drawImage(
                            image = bmp,
                            srcOffset = IntOffset(srcX, srcY),
                            srcSize = IntSize(srcW, srcH),
                            dstOffset = IntOffset(dstX, dstY),
                            dstSize = IntSize(dstW, dstH),
                            filterQuality = FilterQuality.Medium
                        )
                    } else {
                        // Subtle cartographic placeholder tile grid while first load arrives
                        drawRect(
                            color = if (basemapStyle.isDark) Color(0xFF142030) else Color(0xFFE3E7EC),
                            topLeft = Offset(dstX.toFloat(), dstY.toFloat()),
                            size = androidx.compose.ui.geometry.Size(dstW.toFloat(), dstH.toFloat())
                        )
                        drawRect(
                            color = if (basemapStyle.isDark) Color(0xFF1D2F45) else Color(0xFFD4DBE3),
                            topLeft = Offset(dstX.toFloat(), dstY.toFloat()),
                            size = androidx.compose.ui.geometry.Size(dstW.toFloat(), dstH.toFloat()),
                            style = Stroke(width = 1f)
                        )
                    }
                }
            }

            // Subtle Canicattì municipal boundary outline (EPSG:4326 bbox)
            val bTl = projectToScreen(bbox.maxLat, bbox.minLon, size.width, size.height)
            val bBr = projectToScreen(bbox.minLat, bbox.maxLon, size.width, size.height)
            drawRect(
                color = MediterraneanAzure.copy(alpha = if (basemapStyle.isDark) 0.55f else 0.45f),
                topLeft = bTl,
                size = androidx.compose.ui.geometry.Size(
                    (bBr.x - bTl.x).coerceAtLeast(10f),
                    (bBr.y - bTl.y).coerceAtLeast(10f)
                ),
                style = Stroke(
                    width = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )

            // Draw geolocated markers (non-selected first, selected on top)
            val mpp = WebMercator.metersPerPixel(centerLat, zoom.toDouble())
            geolocatedPoints
                .sortedBy { it.id == selectedItem?.id }
                .forEach { pt ->
                    val pos = projectToScreen(pt.lat, pt.lon, size.width, size.height)
                    if (pos.x < -80f || pos.x > size.width + 80f || pos.y < -80f || pos.y > size.height + 80f) {
                        return@forEach
                    }
                    val isSelected = selectedItem?.id == pt.id

                    // True-to-scale GPS accuracy circle (±m) when available
                    pt.accuracyMeters?.let { accM ->
                        val radiusPx = (accM / mpp).toFloat().coerceIn(14f, 180f)
                        drawCircle(
                            color = pt.color.copy(alpha = 0.14f),
                            radius = radiusPx,
                            center = pos
                        )
                        drawCircle(
                            color = pt.color.copy(alpha = 0.45f),
                            radius = radiusPx,
                            center = pos,
                            style = Stroke(width = 1.5f)
                        )
                    }

                    when (pt.precision) {
                        LocationPrecision.QUARTIERE -> {
                            drawCircle(color = pt.color.copy(alpha = 0.18f), radius = if (isSelected) 46f else 34f, center = pos)
                            drawCircle(color = Color.White, radius = 9f, center = pos)
                            drawCircle(color = pt.color, radius = 6.5f, center = pos)
                        }
                        else -> {
                            drawMapPin(pos = pos, fill = pt.color, selected = isSelected)
                        }
                    }
                }
            @Suppress("UNUSED_EXPRESSION")
            rev
        }

        // 2. FLOATING TOP SEARCH BAR & FILTER CHIPS OVERLAY
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Pill Search Bar (Google Maps style)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cerca via, segnalazione, scuola a Canicattì...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("map_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Pulisci ricerca", modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(
                        onClick = { showStatusFilters = !showStatusFilters },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("map_toggle_status_filters")
                    ) {
                        Icon(
                            Icons.Filled.Tune,
                            contentDescription = "Filtri stato",
                            tint = if (statusFilter != null || showStatusFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Compact elevated Layer Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MapFloatingChip(
                    selected = showCitizenLayer,
                    label = "Segnalazioni (${citizenReports.count { it.latitude != null }})",
                    dotColor = StatusWarningAmber,
                    onClick = { showCitizenLayer = !showCitizenLayer }
                )
                MapFloatingChip(
                    selected = showProblemsLayer,
                    label = "Criticità (${problems.count { it.latitude != null }})",
                    dotColor = StatusEmergencyRed,
                    onClick = { showProblemsLayer = !showProblemsLayer }
                )
                MapFloatingChip(
                    selected = showGisLayer,
                    label = "OSM GIS (${gisFeatures.size})",
                    dotColor = MediterraneanAzure,
                    onClick = { showGisLayer = !showGisLayer }
                )
                MapFloatingChip(
                    selected = showObservationsLayer,
                    label = "Open Data (${observations.count { it.latitude != null }})",
                    dotColor = StatusVerifiedGreen,
                    onClick = { showObservationsLayer = !showObservationsLayer }
                )
            }

            // Optional Incident Status Filter Strip (animated reveal)
            AnimatedVisibility(visible = showStatusFilters) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Tutti gli stati", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        )
                    )
                    listOf(
                        VerificationStatus.SEGNALATO,
                        VerificationStatus.CONFERMATO,
                        VerificationStatus.ASSEGNATO,
                        VerificationStatus.IN_CORSO,
                        VerificationStatus.RISOLTO
                    ).forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = if (statusFilter == st) null else st },
                            label = { Text(st.labelIt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                            )
                        )
                    }
                }
            }
        }

        // 3. FLOATING RIGHT-SIDE MAP CONTROLS (Basemap, Zoom +/-, Recenter, Coverage & Unlocalized)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Basemap style switcher + floating selector card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = showBasemapPicker,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MapBasemapStyle.entries.forEach { style ->
                                val active = style == basemapStyle
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            basemapStyle = style
                                            showBasemapPicker = false
                                        }
                                ) {
                                    Text(
                                        text = style.labelIt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                MapCircleButton(
                    icon = if (basemapStyle == MapBasemapStyle.SATELLITE) Icons.Filled.SatelliteAlt else Icons.Filled.Layers,
                    contentDescription = "Cambia stile mappa (${basemapStyle.labelIt})",
                    highlighted = showBasemapPicker,
                    testTag = "map_style_button",
                    onClick = { showBasemapPicker = !showBasemapPicker }
                )
            }

            // Zoom + / - stacked pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 5.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { zoom = (zoom + 1f).coerceAtMost(WebMercator.MAX_ZOOM) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("map_zoom_in")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Ingrandisci mappa")
                    }
                    HorizontalDivider(modifier = Modifier.width(28.dp))
                    IconButton(
                        onClick = { zoom = (zoom - 1f).coerceAtLeast(WebMercator.MIN_ZOOM) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("map_zoom_out")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Rimpicciolisci mappa")
                    }
                }
            }

            // Recenter on Canicattì
            MapCircleButton(
                icon = Icons.Filled.CenterFocusStrong,
                contentDescription = "Ricentra su Canicattì",
                testTag = "map_recenter_button",
                onClick = {
                    centerLat = config.centerLat
                    centerLon = config.centerLon
                    zoom = 15.0f
                }
            )

            // P1 Coverage & Unlocalized Records Sheet trigger
            BadgedBox(
                badge = {
                    if (unlocalizedTotal > 0) {
                        Badge(containerColor = StatusWarningAmber, contentColor = Color.White) {
                            Text("$unlocalizedTotal")
                        }
                    }
                }
            ) {
                MapCircleButton(
                    icon = Icons.Filled.Shield,
                    contentDescription = "Copertura P1 e elementi non localizzati",
                    testTag = "map_coverage_sheet_button",
                    onClick = { showCoverageSheet = true }
                )
            }
        }

        // 4. BOTTOM SCALE BAR, ATTRIBUTION & SELECTED POINT INSPECTION SHEET
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Selected marker elevated detail card
            AnimatedVisibility(
                visible = selectedItem != null,
                enter = slideInVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                selectedItem?.let { item ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = item.color.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = item.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = item.color,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { selectedItem = null },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Chiudi dettaglio", modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "WGS84: ${"%.5f".format(item.lat)}, ${"%.5f".format(item.lon)} • ${item.precision.labelIt}",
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
            }

            // Bottom cartographic scale bar + basemap attribution
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // True-to-scale metric bar
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$scaleBarLabel • z${"%.1f".format(zoom)} • ${geolocatedPoints.size} punti",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val barDp = with(density) { scaleBarPx.toDp() }
                        Box(
                            modifier = Modifier
                                .width(barDp.coerceIn(32.dp, 120.dp))
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                        )
                    }
                }

                // Required tile provider attribution
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = "${basemapStyle.labelIt} • ${basemapStyle.attribution}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    // 5. P1 COVERAGE MAP & UNLOCALIZED RECORDS MODAL BOTTOM SHEET
    if (showCoverageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCoverageSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Copertura Reale (P1) & Elementi Non Localizzati",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Separazione trasparente tra aree realmente monitorate, elementi con posizione sconosciuta e infrastrutture non coperte (nessun flusso LIVE simulato).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    StatusMiniBadge(
                        text = "${CoverageStatus.MONITORIZZATO.labelIt}: ${if (observations.isNotEmpty()) "INGV/Meteo/CAMS" else "Nessuno"}",
                        bg = StatusVerifiedBg,
                        fg = StatusVerifiedGreen
                    )
                    StatusMiniBadge(
                        text = "${CoverageStatus.SCONOSCIUTO.labelIt}: $unlocalizedTotal",
                        bg = StatusWarningBg,
                        fg = StatusWarningAmber
                    )
                    StatusMiniBadge(
                        text = "${CoverageStatus.NON_COPERTO.labelIt}: SCADA Acqua / Camere / Condotte",
                        bg = StatusEmergencyBg,
                        fg = StatusEmergencyRed
                    )
                }

                HorizontalDivider()

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LocationOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${labels.unknownLocationTray} ($unlocalizedTotal)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                if (unknownLocationProblems.isEmpty() && unknownLocationReports.isEmpty()) {
                    Text(
                        text = "Nessun elemento privo di coordinate GPS. Gli indirizzi solo manuali o sconosciuti restano qui anziché essere collocati falsamente al centro città.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    unknownLocationProblems.forEach { p ->
                        Text("• [Criticità] ${p.title} — ${p.address}", style = MaterialTheme.typography.bodySmall)
                    }
                    unknownLocationReports.forEach { r ->
                        Text(
                            text = "• [Segnalazione ${r.safeModerationStatus().labelIt}] ${r.safeCategory().labelIt} — ${r.address}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/**
 * Draws a crisp, modern teardrop map pin with ground shadow, white border, and selection halo.
 */
private fun DrawScope.drawMapPin(pos: Offset, fill: Color, selected: Boolean) {
    val scale = if (selected) 1.32f else 1.0f
    val r = 13f * scale
    val tipY = pos.y
    val headCenter = Offset(pos.x, pos.y - r * 1.9f)

    // Selection halo
    if (selected) {
        drawCircle(
            color = fill.copy(alpha = 0.25f),
            radius = r * 2.1f,
            center = headCenter
        )
    }

    // Soft ground anchor shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(pos.x - 10f * scale, tipY - 3.5f * scale),
        size = androidx.compose.ui.geometry.Size(20f * scale, 7f * scale)
    )

    // Teardrop silhouette
    val pinPath = Path().apply {
        moveTo(pos.x, tipY)
        cubicTo(
            pos.x - r * 1.15f, tipY - r * 0.85f,
            pos.x - r * 1.25f, headCenter.y + r * 0.45f,
            headCenter.x, headCenter.y - r
        )
        cubicTo(
            pos.x + r * 1.25f, headCenter.y + r * 0.45f,
            pos.x + r * 1.15f, tipY - r * 0.85f,
            pos.x, tipY
        )
        close()
    }

    drawPath(path = pinPath, color = Color.White, style = Stroke(width = 5f * scale))
    drawPath(path = pinPath, color = fill)

    // Crisp head circle & inner white core
    drawCircle(color = Color.White, radius = r + 2.5f, center = headCenter)
    drawCircle(color = fill, radius = r, center = headCenter)
    drawCircle(color = Color.White, radius = r * 0.42f, center = headCenter)
}

@Composable
private fun MapFloatingChip(
    selected: Boolean,
    label: String,
    dotColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.86f),
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(if (selected) dotColor else Color.Gray.copy(alpha = 0.5f), CircleShape)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MapCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = 5.dp,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
