package com.nabda.couples.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.MoodOption
import com.nabda.couples.data.model.PingType
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.PartnerPhoneStatusCard
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.theme.CyanInfo
import com.nabda.couples.ui.theme.PlumBorder
import com.nabda.couples.ui.theme.PlumCard
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.RoseSecondary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.ui.theme.VioletAccent
import com.nabda.couples.util.TimeUtils

@Composable
fun HomeScreen(
    state: AppState,
    onRefreshStatus: () -> Unit,
    onSelectMood: (MoodOption) -> Unit,
    onSendPing: (PingType) -> Unit,
    onOpenMap: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = LocalAppStrings.current
    val hasStartDate = state.profile.relationshipStartDate > 0L
    val daysTogether = if (hasStartDate) TimeUtils.calculateDaysTogether(state.profile.relationshipStartDate) else 0L
    val partner = state.partnerStatus
    val isPaired = state.profile.isPairedWithCloud && partner != null
    val myDisplay = state.myStatus.nickname.ifBlank { state.myStatus.displayName }
    val partnerDisplay = partner?.nickname?.ifBlank { partner.displayName }
    val distanceText = if (partner != null && state.myStatus.hasLocation && partner.hasLocation) {
        TimeUtils.formatDistance(
            TimeUtils.distanceKm(
                state.myStatus.latitude,
                state.myStatus.longitude,
                partner.latitude,
                partner.longitude
            ),
            s.lang
        )
    } else null
    val nextReminder = state.reminders.filter { it.isEnabled }.minByOrNull { it.nextTriggerAt }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF4A1638), Color(0xFF28123B), Color(0xFF1A1224))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (partnerDisplay != null) "$myDisplay & $partnerDisplay" else myDisplay,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseSecondary
                            )
                        }
                        if (distanceText != null) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.clickable(onClick = onOpenMap)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = CyanInfo,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = distanceText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.clickable { onOpenSettings() }) {
                            Text(
                                text = s.togetherFor,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoseSecondary
                            )
                            Text(
                                text = if (hasStartDate) {
                                    "$daysTogether ${if (daysTogether == 1L) s.daySingle else s.daysUnit}"
                                } else "—",
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
                                color = Color.White
                            )
                            Text(
                                text = if (hasStartDate) {
                                    TimeUtils.formatDate(state.profile.relationshipStartDate, s.lang)
                                } else s.tabSettings,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }

                        Button(
                            onClick = {
                                if (isPaired) onSendPing(PingType.MISS_YOU) else onOpenSettings()
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPaired) RosePrimary else Color.White.copy(alpha = 0.16f)
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaired) Icons.Rounded.Favorite else Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isPaired) s.pingLabel(PingType.MISS_YOU) else s.pairNowBtn,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Phone Status Section (Real device status + clean empty partner state!)
        item {
            SectionHeader(
                title = s.phoneStatusTitle,
                subtitle = s.phoneStatusSubtitle,
                trailing = {
                    IconButton(onClick = onRefreshStatus, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = s.refreshLabel,
                            tint = RosePrimary
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))

            PartnerPhoneStatusCard(
                status = state.myStatus,
                accentColor = VioletAccent,
                isMe = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (partner != null) {
                PartnerPhoneStatusCard(
                    status = partner,
                    accentColor = RosePrimary,
                    isMe = false
                )
            } else {
                NabdaCard(borderColor = RosePrimary.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RosePrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = s.notPairedTitle, style = MaterialTheme.typography.titleMedium)
                            Text(text = s.notPairedSubtitle, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(s.pairNowBtn, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Mood Selector
        item {
            SectionHeader(title = s.myMoodTitle, subtitle = s.myMoodSubtitle)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MoodOption.entries) { mood ->
                    val selected = state.myStatus.moodId == mood.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) RosePrimary.copy(alpha = 0.22f) else PlumCard,
                        border = BorderStroke(1.dp, if (selected) RosePrimary else PlumBorder),
                        modifier = Modifier.clickable { onSelectMood(mood) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = mood.emoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.moodLabel(mood),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Quick Pings Grid (only active once paired with a partner's device!)
        item {
            SectionHeader(
                title = s.quickPingsTitle,
                subtitle = if (isPaired) s.quickPingsSubtitle else s.notPairedTitle
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (!isPaired) {
                NabdaCard(
                    modifier = Modifier.clickable(onClick = onOpenSettings),
                    borderColor = RosePrimary.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(RosePrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = RosePrimary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.notPairedTitle, style = MaterialTheme.typography.titleMedium)
                            Text(s.notPairedSubtitle, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PingType.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { pingType ->
                                NabdaCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSendPing(pingType) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(RosePrimary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = pingType.emoji, fontSize = 18.sp)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = s.pingLabel(pingType),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Next Reminder Banner
        item {
            NabdaCard(
                modifier = Modifier.clickable(onClick = onOpenReminders),
                containerColor = Color(0xFF281736)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VioletAccent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = VioletAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (nextReminder != null) "${s.nextReminderPrefix}: ${nextReminder.title}" else s.noRemindersYet,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (nextReminder != null) {
                                "${TimeUtils.formatCountdown(nextReminder.nextTriggerAt, s.lang)} • ${TimeUtils.formatDateTime(nextReminder.nextTriggerAt, s.lang)}"
                            } else {
                                s.tapToAddReminder
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Recent Activity (only shown when real pings exist!)
        if (state.pings.isNotEmpty()) {
            item { SectionHeader(title = s.recentActivityTitle) }
            items(state.pings.take(5), key = { it.id }) { ping ->
                NabdaCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = ping.emoji, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = ping.title, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                            Text(text = ping.body, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = TimeUtils.formatRelative(ping.timestamp, s.lang),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
