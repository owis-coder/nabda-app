package com.nabda.couples.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.PingType
import com.nabda.couples.service.LocationTrackingService
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.theme.CyanInfo
import com.nabda.couples.ui.theme.MintSuccess
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.ui.theme.VioletAccent
import com.nabda.couples.util.TimeUtils
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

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

    val subtitle = if (partner != null && state.myStatus.hasLocation && partner.hasLocation) {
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
        if (hasFine) {
            fetchCurrentLocationOnce()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = s.mapTitle, subtitle = subtitle)
        }

        // Map or clean empty state if no GPS coordinates yet
        item {
            if (hasAnyLocation) {
                NabdaCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                MapView(ctx).apply {
                                    setTileSource(TileSourceFactory.MAPNIK)
                                    setMultiTouchControls(true)
                                    controller.setZoom(14.0)
                                }
                            },
                            update = { mapView ->
                                mapView.overlays.clear()
                                val points = mutableListOf<GeoPoint>()
                                if (state.myStatus.hasLocation) {
                                    val myGeo = GeoPoint(state.myStatus.latitude, state.myStatus.longitude)
                                    points.add(myGeo)
                                    val myName = state.myStatus.nickname.ifBlank { state.myStatus.displayName }
                                    mapView.overlays.add(
                                        Marker(mapView).apply {
                                            position = myGeo
                                            title = "$myName ${state.myStatus.moodEmoji}"
                                            snippet = "${state.myStatus.batteryLevel}%"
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
                                            title = "$pName ${partner.moodEmoji}"
                                            snippet = "${partner.batteryLevel}%"
                                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                        }
                                    )
                                }
                                if (points.isNotEmpty()) {
                                    val avgLat = points.map { it.latitude }.average()
                                    val avgLon = points.map { it.longitude }.average()
                                    mapView.controller.setCenter(GeoPoint(avgLat, avgLon))
                                }
                                mapView.invalidate()
                            }
                        )
                    }
                }
            } else {
                NabdaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(CyanInfo.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = CyanInfo,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = s.noLocationYetTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = s.noLocationYetSub, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Controls Card
        item {
            NabdaCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = s.shareLocationTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = s.shareLocationSubtitle(state.profile.locationIntervalMinutes),
                                style = MaterialTheme.typography.bodyMedium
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
                            colors = SwitchDefaults.colors(checkedTrackColor = RosePrimary)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { requestLocationAndUpdate() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.updateMyLocationBtn, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSendArrivedPing,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.pingLabel(PingType.ARRIVED), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Location History
        item {
            SectionHeader(title = s.locationHistoryTitle)
        }

        if (state.locationHistory.isEmpty()) {
            item {
                NabdaCard {
                    Text(
                        text = s.locationHistoryEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(state.locationHistory.take(15), key = { it.id }) { entry ->
                val isMe = entry.userId == state.myStatus.userId
                NabdaCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background((if (isMe) VioletAccent else CyanInfo).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (isMe) VioletAccent else CyanInfo,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.ownerName} • ${entry.label}",
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format("%.4f, %.4f", entry.latitude, entry.longitude),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        Text(
                            text = TimeUtils.formatRelative(entry.timestamp, s.lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MintSuccess
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
