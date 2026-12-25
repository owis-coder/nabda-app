package com.nabda.couples.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.PartnerStatus
import com.nabda.couples.ui.theme.AmberTag
import com.nabda.couples.ui.theme.BlushBackground
import com.nabda.couples.ui.theme.BlushTint
import com.nabda.couples.ui.theme.InfoBlue
import com.nabda.couples.ui.theme.InkPrimary
import com.nabda.couples.ui.theme.InkSecondary
import com.nabda.couples.ui.theme.OfflineCoral
import com.nabda.couples.ui.theme.OfflineCoralSoft
import com.nabda.couples.ui.theme.OnlineGreen
import com.nabda.couples.ui.theme.OnlineGreenSoft
import com.nabda.couples.ui.theme.PureCard
import com.nabda.couples.ui.theme.RoseBorder
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.RosePrimaryDark
import com.nabda.couples.util.TimeUtils

@Composable
fun NabdaLogoBadge(size: Int = 34) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(RosePrimary, Color(0xFFFF7A9F)))
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size((size * 0.56f).dp)
        )
    }
}

@Composable
fun NabdaTopBar(
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val s = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(BlushBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NabdaLogoBadge(size = 34)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (s.lang.isRtl) "${s.appName} • Nabda" else "Nabda",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    fontSize = 16.sp
                )
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun ConnectionStatusPill(
    isOnline: Boolean,
    onlineText: String,
    offlineText: String,
    modifier: Modifier = Modifier
) {
    val bg = if (isOnline) OnlineGreenSoft else OfflineCoralSoft
    val fg = if (isOnline) OnlineGreen else OfflineCoral
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isOnline) onlineText else offlineText,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = fg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun NabdaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PureCard,
    borderColor: Color = RoseBorder,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        content()
    }
}

@Composable
fun SoftChip(
    text: String,
    bgColor: Color = BlushTint,
    contentColor: Color = RosePrimaryDark,
    icon: ImageVector? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(99.dp),
        color = if (selected) RosePrimary else bgColor,
        border = if (selected) null else BorderStroke(1.dp, contentColor.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) Color.White else contentColor,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
        }
    }
}

/**
 * Compact 2-column vertical phone status card matching Image 2 of 7.
 */
@Composable
fun CompactPartnerStatusCard(
    status: PartnerStatus,
    accentColor: Color,
    isMe: Boolean,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val isOnlineNow = status.networkType != "offline" &&
        (isMe || (System.currentTimeMillis() - status.lastSeenAt) < 120_000L)
    val displayTitle = status.nickname.ifBlank { status.displayName }.ifBlank { if (isMe) s.youTag else "—" }

    val batteryColor = when {
        status.isCharging -> OnlineGreen
        status.batteryLevel <= 20 -> OfflineCoral
        status.batteryLevel <= 45 -> AmberTag
        else -> OnlineGreen
    }
    val ringerIcon = when (status.ringerMode) {
        "silent" -> Icons.Rounded.NotificationsOff
        "vibrate" -> Icons.Rounded.Vibration
        else -> Icons.Rounded.NotificationsActive
    }
    val netIcon = if (status.networkType == "offline") Icons.Rounded.WifiOff else Icons.Rounded.Wifi

    NabdaCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.5.dp, accentColor.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = status.avatarEmoji.ifBlank { status.moodEmoji }, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMe) "$displayTitle ${s.youTag}" else displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isOnlineNow) {
                            TimeUtils.formatRelative(status.lastSeenAt, s.lang)
                        } else {
                            s.netOffline
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            color = if (isOnlineNow) InkSecondary else OfflineCoral
                        ),
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isOnlineNow) OnlineGreen else OfflineCoral)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            StatusLineRow(
                icon = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                iconTint = batteryColor,
                text = "${status.batteryLevel}%${if (status.isCharging) " ⚡" else ""}"
            )
            StatusLineRow(
                icon = ringerIcon,
                iconTint = RosePrimary,
                text = "${s.modeLabel}: ${s.ringerLabel(status.ringerMode)}"
            )
            StatusLineRow(
                icon = netIcon,
                iconTint = if (status.networkType == "offline") OfflineCoral else InfoBlue,
                text = s.networkLabel(status.networkType)
            )
            StatusLineRow(
                icon = Icons.Rounded.PhoneAndroid,
                iconTint = if (status.isScreenOn) OnlineGreen else InkSecondary,
                text = "${s.screenLabel}: ${if (status.isScreenOn) s.screenOn else s.screenOff}"
            )
        }
    }
}

@Composable
private fun StatusLineRow(
    icon: ImageVector,
    iconTint: Color,
    text: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                color = InkPrimary,
                fontSize = 11.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
            Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp))
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}
