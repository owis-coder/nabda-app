package com.nabda.couples.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.MoodOption
import com.nabda.couples.data.model.PingType
import com.nabda.couples.ui.components.CompactPartnerStatusCard
import com.nabda.couples.ui.components.ConnectionStatusPill
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.NabdaTopBar
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.theme.BlushBackground
import com.nabda.couples.ui.theme.BlushTint
import com.nabda.couples.ui.theme.BlushTintStrong
import com.nabda.couples.ui.theme.InfoBlue
import com.nabda.couples.ui.theme.InkPrimary
import com.nabda.couples.ui.theme.InkSecondary
import com.nabda.couples.ui.theme.PureCard
import com.nabda.couples.ui.theme.RoseBorder
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.RosePrimaryDark
import com.nabda.couples.util.TimeUtils

@OptIn(ExperimentalLayoutApi::class)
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
    val isMeOnline = state.myStatus.networkType != "offline"
    var showMoodPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BlushBackground)
    ) {
        NabdaTopBar(
            trailing = {
                ConnectionStatusPill(
                    isOnline = isMeOnline,
                    onlineText = when (s.lang) {
                        AppLanguage.EN -> "Online • Live sync"
                        AppLanguage.ID -> "Online • Sinkron"
                        else -> "متصل • مزامنة فورية"
                    },
                    offlineText = s.netOffline,
                    modifier = Modifier.clickable { onRefreshStatus() }
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Soft Blush Hero Relationship Counter Card (matching Image 2)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(listOf(BlushTint, BlushTintStrong))
                        )
                        .clickable { onOpenSettings() }
                ) {
                    // Subtle decorative floating translucent circles/hearts backdrop
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = size.height * 0.45f,
                            center = Offset(size.width * 0.14f, size.height * 0.25f)
                        )
                        drawCircle(
                            color = RosePrimary.copy(alpha = 0.08f),
                            radius = size.height * 0.38f,
                            center = Offset(size.width * 0.88f, size.height * 0.78f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = s.togetherFor,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = RosePrimaryDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (hasStartDate) {
                                    "$daysTogether ${if (daysTogether == 1L) s.daySingle else s.daysUnit}"
                                } else "—",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 36.sp,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasStartDate) {
                                "${s.sincePrefix}: ${TimeUtils.formatDate(state.profile.relationshipStartDate, s.lang)}"
                            } else {
                                s.tabSettings
                            },
                            style = MaterialTheme.typography.labelMedium.copy(color = InkSecondary)
                        )
                    }
                }
            }

            // 2. Live Phone Status — 2 Side-by-Side Compact Cards (matching Image 2!)
            item {
                SectionHeader(title = s.phoneStatusTitle)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactPartnerStatusCard(
                        status = state.myStatus,
                        accentColor = InfoBlue,
                        isMe = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (partner != null) {
                        CompactPartnerStatusCard(
                            status = partner,
                            accentColor = RosePrimary,
                            isMe = false,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        NabdaCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenSettings() },
                            borderColor = RosePrimary.copy(alpha = 0.35f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = RosePrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = s.pairNowBtn,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = RosePrimaryDark,
                                        fontSize = 13.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = s.notPairedTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            // 3. Mood & Status Pills (matching Image 2)
            item {
                SectionHeader(
                    title = s.myMoodTitle,
                    trailing = {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = BlushTint,
                            modifier = Modifier.clickable { showMoodPicker = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = RosePrimaryDark,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (s.lang) {
                                        AppLanguage.EN -> "Update mood"
                                        AppLanguage.ID -> "Ubah mood"
                                        else -> "تحديث مزاجك"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = RosePrimaryDark,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val myMood = MoodOption.fromId(state.myStatus.moodId)
                    val myName = state.myStatus.nickname.ifBlank { state.myStatus.displayName }
                    MoodPillCard(
                        emoji = myMood.emoji,
                        label = "$myName: ${s.moodLabel(myMood)}",
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showMoodPicker = true }
                    )
                    if (partner != null) {
                        val pMood = MoodOption.fromId(partner.moodId)
                        val pName = partner.nickname.ifBlank { partner.displayName }
                        MoodPillCard(
                            emoji = pMood.emoji,
                            label = "$pName: ${s.moodLabel(pMood)}",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        MoodPillCard(
                            emoji = "💞",
                            label = s.notPairedTitle,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenSettings() }
                        )
                    }
                }
            }

            // 4. Quick Love Pings — Compact 3×2 Grid (matching Image 2!)
            item {
                SectionHeader(
                    title = s.quickPingsTitle,
                    subtitle = if (isPaired) s.quickPingsSubtitle else s.notPairedTitle
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (!isPaired) {
                    NabdaCard(
                        modifier = Modifier.clickable { onOpenSettings() },
                        borderColor = RosePrimary.copy(alpha = 0.3f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = RosePrimary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = s.notPairedSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PingType.entries.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { pingType ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clickable { onSendPing(pingType) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = BlushTint.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, RoseBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Text(text = pingType.emoji, fontSize = 15.sp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = s.pingLabel(pingType),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = InkPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }

    if (showMoodPicker) {
        AlertDialog(
            onDismissRequest = { showMoodPicker = false },
            containerColor = PureCard,
            title = { Text(s.myMoodTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MoodOption.entries.forEach { mood ->
                        val active = state.myStatus.moodId == mood.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) RosePrimary else BlushTint.copy(alpha = 0.6f),
                            modifier = Modifier.clickable {
                                onSelectMood(mood)
                                showMoodPicker = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = mood.emoji, fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = s.moodLabel(mood),
                                    color = if (active) Color.White else InkPrimary,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoodPicker = false }) {
                    Text(s.cancelBtn, color = RosePrimary)
                }
            }
        )
    }
}

@Composable
private fun MoodPillCard(
    emoji: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureCard,
        border = BorderStroke(1.dp, RoseBorder),
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
