package com.nabda.couples.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.PartnerStatus
import com.nabda.couples.ui.theme.AmberWarning
import com.nabda.couples.ui.theme.CoralAlert
import com.nabda.couples.ui.theme.CyanInfo
import com.nabda.couples.ui.theme.MintSuccess
import com.nabda.couples.ui.theme.PlumBorder
import com.nabda.couples.ui.theme.PlumCard
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.util.TimeUtils

@Composable
fun NabdaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PlumCard,
    borderColor: Color = PlumBorder.copy(alpha = 0.75f),
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun StatusBadge(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 11.sp,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PartnerPhoneStatusCard(
    status: PartnerStatus,
    accentColor: Color,
    isMe: Boolean,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val batteryColor = when {
        status.isCharging -> MintSuccess
        status.batteryLevel <= 20 -> CoralAlert
        status.batteryLevel <= 45 -> AmberWarning
        else -> MintSuccess
    }

    val ringerIcon = when (status.ringerMode) {
        "silent" -> Icons.Rounded.NotificationsOff
        "vibrate" -> Icons.Rounded.Vibration
        else -> Icons.Rounded.NotificationsActive
    }

    val networkIcon = if (status.networkType == "offline") Icons.Rounded.WifiOff else Icons.Rounded.Wifi
    val isOnlineNow = status.networkType != "offline" &&
        (isMe || (System.currentTimeMillis() - status.lastSeenAt) < 120_000L)
    val displayTitle = status.nickname.ifBlank { status.displayName }
    val subtitleText = if (isOnlineNow) {
        "${s.lastSeenLabel}: ${TimeUtils.formatRelative(status.lastSeenAt, s.lang)}"
    } else {
        "${s.netOffline} • ${s.lastSeenLabel}: ${TimeUtils.formatRelative(status.lastSeenAt, s.lang)}"
    }

    NabdaCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f))
                        .border(1.5.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = status.moodEmoji, fontSize = 24.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMe) "$displayTitle ${s.youTag}" else displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOnlineNow) TextSecondary else CoralAlert,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Live Online / Offline indicator dot
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(if (isOnlineNow) MintSuccess else CoralAlert)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    label = s.batteryLabel,
                    value = "${status.batteryLevel}%${if (status.isCharging) " ⚡" else ""}",
                    accentColor = batteryColor,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = batteryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                StatusBadge(
                    label = s.modeLabel,
                    value = s.ringerLabel(status.ringerMode),
                    accentColor = RosePrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = ringerIcon,
                        contentDescription = null,
                        tint = RosePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusBadge(
                    label = s.networkLabel,
                    value = s.networkLabel(status.networkType),
                    accentColor = CyanInfo,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = networkIcon,
                        contentDescription = null,
                        tint = CyanInfo,
                        modifier = Modifier.size(20.dp)
                    )
                }

                StatusBadge(
                    label = s.screenLabel,
                    value = if (status.isScreenOn) s.screenOn else s.screenOff,
                    accentColor = if (status.isScreenOn) MintSuccess else TextSecondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (status.isScreenOn) MintSuccess else TextSecondary)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}
