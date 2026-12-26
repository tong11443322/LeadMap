package com.leadmap.app.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.leadmap.app.domain.model.DirectionsResult
import com.leadmap.app.domain.model.LatLng
import com.leadmap.app.domain.model.NormalizedPlace
import com.leadmap.app.domain.model.ProviderType
import com.leadmap.app.ui.theme.LeadStatusClosedColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.tan

private object MapTileCache {
    val cache = LruCache<String, ImageBitmap>(48)
}

private data class MapCluster(
    val id: String,
    val centerLat: Double,
    val centerLng: Double,
    val screenX: Float,
    val screenY: Float,
    val places: List<NormalizedPlace>
)

@Composable
fun InteractiveMapCanvas(
    places: List<NormalizedPlace>,
    selectedPlace: NormalizedPlace?,
    savedLeadIds: Set<String>,
    provider: ProviderType,
    apiKey: String,
    centerLat: Double,
    centerLng: Double,
    radiusKm: Int,
    routePreview: DirectionsResult?,
    onPlaceClick: (NormalizedPlace) -> Unit,
    onRecenter: (Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableDoubleStateOf(13.0) }
    var camLat by remember { mutableDoubleStateOf(centerLat) }
    var camLng by remember { mutableDoubleStateOf(centerLng) }
    var tileRevision by remember { mutableIntStateOf(0) }

    val density = LocalDensity.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f

    // Smoothly snap camera when user picks a place explicitly
    LaunchedEffect(selectedPlace?.id) {
        selectedPlace?.let {
            camLat = it.lat
            camLng = it.lng
        }
    }

    LaunchedEffect(provider, apiKey) {
        tileRevision++
    }

    val tileSizePx = 256.0
    val worldSize = tileSizePx * 2.0.pow(floor(zoom))

    fun projectToWorld(lat: Double, lng: Double, z: Double): Offset {
        val scale = tileSizePx * 2.0.pow(z)
        val x = (lng + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(lat.coerceIn(-85.0511, 85.0511))
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return Offset(x.toFloat(), y.toFloat())
    }

    fun unprojectFromWorld(wx: Double, wy: Double, z: Double): LatLng {
        val scale = tileSizePx * 2.0.pow(z)
        val lng = wx / scale * 360.0 - 180.0
        val n = PI - 2.0 * PI * wy / scale
        val lat = Math.toDegrees(atan(sinh(n)))
        return LatLng(lat.coerceIn(-85.0, 85.0), lng.coerceIn(-180.0, 180.0))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF141E1D) else Color(0xFFE7EFEC))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val newZoom = (zoom + ln(gestureZoom.toDouble()) / ln(2.0)).coerceIn(10.5, 17.5)
                    val curWorld = projectToWorld(camLat, camLng, newZoom)
                    val nextCenter = unprojectFromWorld(
                        (curWorld.x - pan.x).toDouble(),
                        (curWorld.y - pan.y).toDouble(),
                        newZoom
                    )
                    zoom = newZoom
                    camLat = nextCenter.lat
                    camLng = nextCenter.lng
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val centerWorld = projectToWorld(camLat, camLng, zoom)
        val intZoom = floor(zoom).toInt().coerceIn(10, 17)
        val maxTileIndex = (1 shl intZoom) - 1

        // Compute visible tile coordinates for lazy HTTP raster fetch
        val tileCenterWorld = projectToWorld(camLat, camLng, intZoom.toDouble())
        val tileZoomFactor = 2.0.pow(zoom - intZoom)
        val halfW = (widthPx / 2f) / tileZoomFactor
        val halfH = (heightPx / 2f) / tileZoomFactor
        val minTx = floor((tileCenterWorld.x - halfW) / tileSizePx).toInt().coerceIn(0, maxTileIndex)
        val maxTx = floor((tileCenterWorld.x + halfW) / tileSizePx).toInt().coerceIn(0, maxTileIndex)
        val minTy = floor((tileCenterWorld.y - halfH) / tileSizePx).toInt().coerceIn(0, maxTileIndex)
        val maxTy = floor((tileCenterWorld.y + halfH) / tileSizePx).toInt().coerceIn(0, maxTileIndex)

        LaunchedEffect(intZoom, minTx, maxTx, minTy, maxTy, provider, apiKey) {
            val urls = buildList {
                for (tx in minTx..maxTx) {
                    for (ty in minTy..maxTy) {
                        val url = resolveTileUrl(provider, intZoom, tx, ty, apiKey)
                        if (MapTileCache.cache.get(url) == null) {
                            add(url)
                        }
                    }
                }
            }.take(16)
            if (urls.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    urls.forEach { url ->
                        runCatching {
                            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 3500
                                readTimeout = 4000
                                setRequestProperty("User-Agent", "LeadMapApp/1.0")
                            }
                            conn.inputStream.use { stream ->
                                val bmp = BitmapFactory.decodeStream(stream)
                                if (bmp != null) {
                                    MapTileCache.cache.put(url, bmp.asImageBitmap())
                                }
                            }
                            conn.disconnect()
                        }
                    }
                }
                tileRevision++
            }
        }

        // Map background: styled street grid fallback + cached raster tiles overlaid
        val gridLineColor = if (isDark) Color(0xFF21302E) else Color(0xFFD3DFDB)
        val majorRoadColor = if (isDark) Color(0xFF2B3E3B) else Color(0xFFFFFFFF)
        val parkColor = if (isDark) Color(0xFF172B24) else Color(0xFFD4E9DC)
        val waterColor = if (isDark) Color(0xFF132630) else Color(0xFFC5E1F0)
        val primaryColor = MaterialTheme.colorScheme.primary
        val tertiaryColor = MaterialTheme.colorScheme.tertiary

        val currentTileRev = tileRevision
        Canvas(modifier = Modifier.fillMaxSize()) {
            // 1. Offline-friendly vector base map aesthetic
            drawRect(if (isDark) Color(0xFF141E1D) else Color(0xFFE9F0EE))

            val cellStep = (96f * tileZoomFactor).toFloat().coerceIn(56f, 180f)
            val offsetX = (-centerWorld.x % cellStep + cellStep) % cellStep
            val offsetY = (-centerWorld.y % cellStep + cellStep) % cellStep

            // Subtle city blocks & parks
            var gx = offsetX - cellStep
            var ix = 0
            while (gx < size.width + cellStep) {
                var gy = offsetY - cellStep
                var iy = 0
                while (gy < size.height + cellStep) {
                    if ((ix + iy) % 7 == 0) {
                        drawRoundRect(
                            color = parkColor,
                            topLeft = Offset(gx + 6f, gy + 6f),
                            size = Size(cellStep - 12f, cellStep - 12f),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                    gy += cellStep
                    iy++
                }
                gx += cellStep
                ix++
            }

            // Styled river band (Chao Phraya inspiration)
            val riverOrigin = projectToWorld(13.738, 100.506, zoom)
            val rx = size.width / 2f + (riverOrigin.x - centerWorld.x)
            val riverPath = Path().apply {
                moveTo(rx - 40f, -20f)
                cubicTo(rx + 60f, size.height * 0.35f, rx - 90f, size.height * 0.7f, rx + 20f, size.height + 40f)
            }
            drawPath(
                path = riverPath,
                color = waterColor,
                style = Stroke(width = (38f * tileZoomFactor).toFloat().coerceIn(22f, 68f), cap = StrokeCap.Round)
            )

            // Minor & major roads
            var xLine = offsetX
            var colIdx = 0
            while (xLine < size.width) {
                drawLine(
                    color = if (colIdx % 3 == 0) majorRoadColor else gridLineColor,
                    start = Offset(xLine, 0f),
                    end = Offset(xLine, size.height),
                    strokeWidth = if (colIdx % 3 == 0) 6f else 2f
                )
                xLine += cellStep
                colIdx++
            }
            var yLine = offsetY
            var rowIdx = 0
            while (yLine < size.height) {
                drawLine(
                    color = if (rowIdx % 3 == 0) majorRoadColor else gridLineColor,
                    start = Offset(0f, yLine),
                    end = Offset(size.width, yLine),
                    strokeWidth = if (rowIdx % 3 == 0) 6f else 2f
                )
                yLine += cellStep
                rowIdx++
            }

            // 2. Cached raster tiles (drawn whenever loaded from active provider)
            if (currentTileRev >= 0) {
                val drawSize = (tileSizePx * tileZoomFactor).toFloat()
                for (tx in minTx..maxTx) {
                    for (ty in minTy..maxTy) {
                        val url = resolveTileUrl(provider, intZoom, tx, ty, apiKey)
                        val img = MapTileCache.cache.get(url) ?: continue
                        val left = size.width / 2f + (tx * tileSizePx - tileCenterWorld.x) * tileZoomFactor.toFloat()
                        val top = size.height / 2f + (ty * tileSizePx - tileCenterWorld.y) * tileZoomFactor.toFloat()
                        drawImage(
                            image = img,
                            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                            dstSize = IntSize(drawSize.roundToInt() + 1, drawSize.roundToInt() + 1),
                            alpha = if (isDark) 0.72f else 0.96f
                        )
                    }
                }
            }

            // 3. Search radius ring around center
            val centerScreenX = size.width / 2f + (projectToWorld(centerLat, centerLng, zoom).x - centerWorld.x)
            val centerScreenY = size.height / 2f + (projectToWorld(centerLat, centerLng, zoom).y - centerWorld.y)
            val metersPerPixel = 156543.03392 * cos(Math.toRadians(centerLat)) / 2.0.pow(zoom)
            val radiusPx = ((radiusKm * 1000.0) / metersPerPixel).toFloat()
            if (radiusPx in 16f..2200f) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.08f),
                    radius = radiusPx,
                    center = Offset(centerScreenX, centerScreenY)
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.35f),
                    radius = radiusPx,
                    center = Offset(centerScreenX, centerScreenY),
                    style = Stroke(width = 3f)
                )
            }

            // 4. Route polyline overlay when directions requested
            if (routePreview != null && routePreview.polyline.size >= 2) {
                val path = Path()
                routePreview.polyline.forEachIndexed { index, point ->
                    val wPt = projectToWorld(point.lat, point.lng, zoom)
                    val sx = size.width / 2f + (wPt.x - centerWorld.x)
                    val sy = size.height / 2f + (wPt.y - centerWorld.y)
                    if (index == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
                }
                drawPath(
                    path = path,
                    color = primaryColor.copy(alpha = 0.35f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = path,
                    color = tertiaryColor,
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 5. Current user / search center dot
            drawCircle(
                color = primaryColor.copy(alpha = 0.22f),
                radius = 22f,
                center = Offset(centerScreenX, centerScreenY)
            )
            drawCircle(
                color = Color.White,
                radius = 10f,
                center = Offset(centerScreenX, centerScreenY)
            )
            drawCircle(
                color = primaryColor,
                radius = 7f,
                center = Offset(centerScreenX, centerScreenY)
            )
        }

        // Compute spatial marker clusters based on pixel proximity
        val clusterDistancePx = with(density) { 54.dp.toPx() }
        val clusters = remember(places, camLat, camLng, zoom, widthPx, heightPx) {
            buildClusters(
                places = places,
                widthPx = widthPx,
                heightPx = heightPx,
                centerWorld = centerWorld,
                zoom = zoom,
                clusterDistancePx = clusterDistancePx,
                project = ::projectToWorld
            )
        }

        // Render cluster badges and individual place pins
        clusters.forEach { cluster ->
            if (cluster.places.size > 1) {
                ClusterPin(
                    count = cluster.places.size,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (cluster.screenX - with(density) { 22.dp.toPx() }).roundToInt(),
                                (cluster.screenY - with(density) { 22.dp.toPx() }).roundToInt()
                            )
                        }
                        .clickable {
                            camLat = cluster.centerLat
                            camLng = cluster.centerLng
                            zoom = (zoom + 1.4).coerceAtMost(17.0)
                        }
                )
            } else {
                val place = cluster.places.first()
                val isSelected = selectedPlace?.id == place.id
                val isSaved = place.id in savedLeadIds
                val pinSize by animateDpAsState(
                    targetValue = if (isSelected) 46.dp else 36.dp,
                    animationSpec = tween(200),
                    label = "pinSize"
                )
                val halfSizePx = with(density) { (pinSize / 2).toPx() }
                PlacePin(
                    isSelected = isSelected,
                    isSaved = isSaved,
                    pinSize = pinSize,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (cluster.screenX - halfSizePx).roundToInt(),
                                (cluster.screenY - halfSizePx).roundToInt()
                            )
                        }
                        .clickable { onPlaceClick(place) }
                )
            }
        }

        // Subtle provider attribution badge (bottom-left above sheet)
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 148.dp),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(LeadStatusClosedColor)
                )
                Text(
                    text = "${provider.shortName} • ซูม ${String.format("%.1f", zoom)}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Map zoom + recenter controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { zoom = (zoom + 0.8).coerceAtMost(17.5) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "ซูมเข้า")
            }
            SmallFloatingActionButton(
                onClick = { zoom = (zoom - 0.8).coerceAtLeast(10.5) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "ซูมออก")
            }
            SmallFloatingActionButton(
                onClick = {
                    camLat = centerLat
                    camLng = centerLng
                    zoom = 13.0
                    onRecenter(centerLat, centerLng)
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = "กลับจุดศูนย์กลาง")
            }
        }

        // Active route summary pill when directions are loaded
        if (routePreview != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 148.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Directions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = com.leadmap.app.domain.util.GeoMath.formatDistance(routePreview.distanceMeters) +
                            " • " +
                            com.leadmap.app.domain.util.GeoMath.formatDuration(routePreview.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun resolveTileUrl(provider: ProviderType, z: Int, x: Int, y: Int, apiKey: String): String =
    when (provider) {
        ProviderType.MAPBOX -> if (apiKey.isNotBlank()) {
            "https://api.mapbox.com/styles/v1/mapbox/streets-v12/tiles/256/$z/$x/$y?access_token=$apiKey"
        } else {
            "https://tile.openstreetmap.org/$z/$x/$y.png"
        }
        ProviderType.LONGDO -> if (apiKey.isNotBlank()) {
            "https://ms.longdo.com/mmmap/tile.php?zoom=$z&x=$x&y=$y&mode=icons&key=$apiKey"
        } else {
            "https://tile.openstreetmap.org/$z/$x/$y.png"
        }
        ProviderType.OSM, ProviderType.GOOGLE -> "https://tile.openstreetmap.org/$z/$x/$y.png"
    }

private fun buildClusters(
    places: List<NormalizedPlace>,
    widthPx: Float,
    heightPx: Float,
    centerWorld: Offset,
    zoom: Double,
    clusterDistancePx: Float,
    project: (Double, Double, Double) -> Offset
): List<MapCluster> {
    if (widthPx <= 0f || heightPx <= 0f) return emptyList()
    val projected = places.mapNotNull { place ->
        val wPt = project(place.lat, place.lng, zoom)
        val sx = widthPx / 2f + (wPt.x - centerWorld.x)
        val sy = heightPx / 2f + (wPt.y - centerWorld.y)
        if (sx < -64f || sx > widthPx + 64f || sy < -64f || sy > heightPx + 64f) {
            null
        } else {
            Triple(place, sx, sy)
        }
    }

    val used = BooleanArray(projected.size)
    val clusters = mutableListOf<MapCluster>()
    for (i in projected.indices) {
        if (used[i]) continue
        used[i] = true
        val group = mutableListOf(projected[i])
        for (j in i + 1 until projected.size) {
            if (used[j]) continue
            val dist = hypot(projected[i].second - projected[j].second, projected[i].third - projected[j].third)
            if (dist <= clusterDistancePx) {
                used[j] = true
                group.add(projected[j])
            }
        }
        clusters.add(
            MapCluster(
                id = group.joinToString("-") { it.first.id },
                centerLat = group.map { it.first.lat }.average(),
                centerLng = group.map { it.first.lng }.average(),
                screenX = group.map { it.second }.average().toFloat(),
                screenY = group.map { it.third }.average().toFloat(),
                places = group.map { it.first }
            )
        )
    }
    return clusters
}

@Composable
private fun ClusterPin(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .border(3.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun PlacePin(
    isSelected: Boolean,
    isSaved: Boolean,
    pinSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.tertiary
            isSaved -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        label = "pinBg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onTertiary
            isSaved -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.primary
        },
        label = "pinFg"
    )
    Box(
        modifier = modifier
            .size(pinSize)
            .shadow(if (isSelected) 10.dp else 4.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .border(
                width = if (isSelected) 3.dp else 2.dp,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.Storefront,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(if (isSelected) 22.dp else 18.dp)
        )
    }
}
