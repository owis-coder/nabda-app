package com.nabda.couples.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.DashPathEffect
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.service.LocationTrackingService
import com.nabda.couples.ui.components.ConnectionStatusPill
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.NabdaTopBar
import com.nabda.couples.ui.theme.BlushBackground
import com.nabda.couples.ui.theme.InkPrimary
import com.nabda.couples.ui.theme.InkSecondary
import com.nabda.couples.ui.theme.PureCard
import com.nabda.couples.ui.theme.RoseBorder
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.util.TimeUtils
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Full-bleed Map Screen with floating top distance card, side zoom/GPS controls,
 * dashed connecting line between partners, and floating bottom history sheet (Image 3 of 7).
 */
@SuppressLint("MissingPermission")
@Composable
fun MapScreen(
    state: AppState,
    onToggleSharing: (Boolean) -> Unit,
    onUpdateMyLocation: (Double, Double, Float) -> Unit,
    onSendArrivedPing: () -> Unit,
    onMessage: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val partner = state.partnerStatus
    val hasAnyLocation = state.myStatus.hasLocation || (partner?.hasLocation == true)
    var mapRef by remember { mutableStateOf<MapView?>(null) }

    val distanceText = if (partner != null && state.myStatus.hasLocation && partner.hasLocation) {
        val km = TimeUtils.distanceKm(
            state.myStatus.latitude,
            state.myStatus.longitude,
            partner.latitude,
            partner.longitude
        )
        "${s.distanceLabel}: ${TimeUtils.formatDistance(km, s.lang)}"
    } else {
        s.distanceNeedBoth
    }

    fun fetchCurrentLocationOnce() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onUpdateMyLocation(loc.latitude, loc.longitude, loc.accuracy)
                mapRef?.controller?.animateTo(GeoPoint(loc.latitude, loc.longitude))
                onMessage(s.locUpdatedMsg)
            } else {
                onMessage(s.gpsNeededMsg)
            }
        }.addOnFailureListener {
            onMessage(s.gpsNeededMsg)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val fine = granted[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            fetchCurrentLocationOnce()
            LocationTrackingService.start(context)
        } else {
            onMessage(s.locPermissionMsg)
        }
    }

    fun requestLocationAndUpdate() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine) fetchCurrentLocationOnce()
        else permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BlushBackground)
    ) {
        NabdaTopBar(
            trailing = {
                ConnectionStatusPill(
                    isOnline = state.myStatus.locationSharingEnabled,
                    onlineText = when (s.lang) {
                        AppLanguage.EN -> "GPS Live"
                        AppLanguage.ID -> "GPS Aktif"
                        else -> "مشاركة الموقع حية • GPS"
                    },
                    offlineText = when (s.lang) {
                        AppLanguage.EN -> "GPS Off"
                        AppLanguage.ID -> "GPS Mati"
                        else -> "الموقع متوقف"
                    }
                )
            }
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Full-bleed OpenStreetMap
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(13.5)
                        controller.setCenter(GeoPoint(24.7136, 46.6753))
                        mapRef = this
                    }
                },
                update = { mapView ->
                    mapRef = mapView
                    mapView.overlays.clear()
                    val points = mutableListOf<GeoPoint>()
                    if (state.myStatus.hasLocation) {
                        val myGeo = GeoPoint(state.myStatus.latitude, state.myStatus.longitude)
                        points.add(myGeo)
                        val myName = state.myStatus.nickname.ifBlank { state.myStatus.displayName }
                        mapView.overlays.add(
                            Marker(mapView).apply {
                                position = myGeo
                                title = "$myName • ${TimeUtils.formatRelative(state.myStatus.lastSeenAt, s.lang)}"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                        )
                    }
                    if (partner != null && partner.hasLocation) {
                        val pGeo = GeoPoint(partner.latitude, partner.longitude)
                        points.add(pGeo)
                        val pName = partner.nickname.ifBlank { partner.displayName }
                        mapView.overlays.add(
                            Marker(mapView).apply {
                                position = pGeo
                                title = "$pName • ${TimeUtils.formatRelative(partner.lastSeenAt, s.lang)}"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                        )
                    }
                    if (points.size == 2) {
                        val line = Polyline(mapView).apply {
                            setPoints(points)
                            outlinePaint.color = android.graphics.Color.parseColor("#E84D76")
                            outlinePaint.strokeWidth = 6f
                            outlinePaint.pathEffect = DashPathEffect(floatArrayOf(14f, 12f), 0f)
                        }
                        mapView.overlays.add(0, line)
                    }
                    if (hasAnyLocation && points.isNotEmpty()) {
                        val avgLat = points.map { it.latitude }.average()
                        val avgLon = points.map { it.longitude }.average()
                        mapView.controller.setCenter(GeoPoint(avgLat, avgLon))
                    }
                    mapView.invalidate()
                }
            )

            // Floating Top Distance & Live Share Switch Card
            NabdaCard(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = distanceText,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = s.shareLocationTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }
                    Switch(
                        checked = state.myStatus.locationSharingEnabled,
                        onCheckedChange = { enabled ->
                            onToggleSharing(enabled)
                            if (enabled) {
                                requestLocationAndUpdate()
                                LocationTrackingService.start(context)
                            } else {
                                LocationTrackingService.stop(context)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = RosePrimary
                        )
                    )
                }
            }

            // Floating Side Controls (GPS Recenter, Zoom +, Zoom -)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MapControlButton(icon = Icons.Rounded.MyLocation) {
                    requestLocationAndUpdate()
                }
                MapControlButton(icon = Icons.Rounded.Add) {
                    mapRef?.controller?.zoomIn()
                }
                MapControlButton(icon = Icons.Rounded.Remove) {
                    mapRef?.controller?.zoomOut()
                }
            }

            // Floating Bottom Location History Sheet
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = PureCard,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Sheet drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(RoseBorder)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = s.locationHistoryTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.locationHistory.isEmpty()) {
                        Text(
                            text = s.locationHistoryEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.locationHistory.take(6), key = { it.id }) { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(RosePrimary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = RosePrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${entry.ownerName} • ${entry.label}",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = InkPrimary,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = TimeUtils.formatRelative(entry.timestamp, s.lang),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = PureCard,
        shadowElevation = 3.dp,
        modifier = Modifier.size(42.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(20.dp))
        }
    }
}
