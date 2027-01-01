package com.nabda.couples.ui.screens

import android.app.DatePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.BuildConfig
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.ui.components.ConnectionStatusPill
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.NabdaTopBar
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.components.SoftChip
import com.nabda.couples.ui.theme.BlushBackground
import com.nabda.couples.ui.theme.BlushTint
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
import com.nabda.couples.util.BackgroundPowerHelper
import com.nabda.couples.util.InAppUpdater
import com.nabda.couples.util.TimeUtils
import java.util.Calendar

/**
 * Grouped Settings Screen matching Image 6 of 7:
 * - Version pill badge in top bar
 * - Grouped Language & Identity card
 * - Pairing code & partner status card
 * - Location & Background sync card
 * - Soft blush Auto-Update (GitHub Releases) card
 * - Reset Data card with confirmation dialog
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onUpdateStartDate: (Long) -> Unit,
    onUpdateSettings: (Int, Int) -> Unit,
    onToggleLocationSharing: (Boolean) -> Unit,
    onRegeneratePairCode: () -> String,
    onPairWithCloud: (String, Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onTestNotification: () -> Unit,
    onResetAllData: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val currentLang = AppLanguage.fromCode(state.profile.languageCode)

    var showLangDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    var firstName by remember(state.myStatus.displayName) { mutableStateOf(state.myStatus.displayName) }
    var nickname by remember(state.myStatus.nickname) { mutableStateOf(state.myStatus.nickname) }
    var joinCode by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BlushBackground)
    ) {
        NabdaTopBar(
            trailing = {
                SoftChip(
                    text = "v${BuildConfig.VERSION_NAME}",
                    bgColor = BlushTint,
                    contentColor = RosePrimaryDark
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(title = s.settingsTitle, subtitle = s.settingsSubtitle)
            }

            // 1. Language & Identity Group Card (Image 6)
            item {
                Text(
                    text = when (s.lang) {
                        AppLanguage.EN -> "Language & Identity"
                        AppLanguage.ID -> "Bahasa & Identitas"
                        else -> "اللغة والهوية"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                NabdaCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRow(
                            label = s.languageSectionTitle,
                            value = currentLang.displayName,
                            trailingIcon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            onClick = { showLangDialog = true }
                        )
                        HorizontalDivider(color = RoseBorder, thickness = 0.8.dp)
                        SettingsRow(
                            label = s.firstNameLabel,
                            value = state.myStatus.displayName.ifBlank { "—" },
                            trailingIcon = Icons.Rounded.Edit,
                            onClick = { showProfileDialog = true }
                        )
                        HorizontalDivider(color = RoseBorder, thickness = 0.8.dp)
                        SettingsRow(
                            label = s.nicknameLabel,
                            value = state.myStatus.nickname.ifBlank { "—" },
                            trailingIcon = Icons.Rounded.Edit,
                            onClick = { showProfileDialog = true }
                        )
                        HorizontalDivider(color = RoseBorder, thickness = 0.8.dp)
                        val hasDate = state.profile.relationshipStartDate > 0L
                        SettingsRow(
                            label = s.sincePrefix,
                            value = if (hasDate) TimeUtils.formatDate(state.profile.relationshipStartDate, s.lang) else "—",
                            trailingIcon = Icons.Rounded.CalendarMonth,
                            onClick = {
                                val cal = Calendar.getInstance().apply {
                                    if (hasDate) timeInMillis = state.profile.relationshipStartDate
                                }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, day ->
                                        val picked = Calendar.getInstance().apply {
                                            set(year, month, day, 0, 0, 0)
                                        }
                                        onUpdateStartDate(picked.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).apply {
                                    datePicker.maxDate = System.currentTimeMillis()
                                }.show()
                            }
                        )
                    }
                }
            }

            // 2. Pairing Code & Partner Card (Image 6)
            item {
                Text(text = s.pairCodeTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(6.dp))
                NabdaCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(s.pairCodeTitle, style = MaterialTheme.typography.labelMedium)
                                val code = state.profile.pairCode
                                val spaced = if (code.length == 6) "${code.substring(0, 3)} ${code.substring(3, 6)}" else code
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = "\u2066$spaced\u2069",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            letterSpacing = 2.sp,
                                            color = InkPrimary
                                        )
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ConnectionStatusPill(
                                    isOnline = state.partnerStatus != null,
                                    onlineText = state.partnerStatus?.nickname ?: s.firebaseReadyTitle,
                                    offlineText = s.notPairedTitle
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Nabda Code", state.profile.pairCode))
                                    }
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (!state.profile.isPairedWithCloud) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { if (it.length <= 6) joinCode = it.filter(Char::isDigit) },
                                label = { Text(s.joinCodeLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                enabled = joinCode.length == 6,
                                onClick = { onPairWithCloud(joinCode, false) },
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(46.dp)
                            ) {
                                Text(s.joinPartnerBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 3. Location, Unrestricted Battery & Background Run Card (All phones + Huawei Nova 3i)
            item {
                val isUnrestricted = BackgroundPowerHelper.isIgnoringBatteryOptimizations(context)
                Text(text = s.locBatterySectionTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Spacer(modifier = Modifier.height(6.dp))
                NabdaCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.shareLocationTitle, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(s.locIntervalLabel(state.profile.locationIntervalMinutes), style = MaterialTheme.typography.labelMedium)
                            }
                            Switch(
                                checked = state.myStatus.locationSharingEnabled,
                                onCheckedChange = onToggleLocationSharing,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = RosePrimary
                                )
                            )
                        }

                        HorizontalDivider(color = RoseBorder, thickness = 0.8.dp)

                        // Unrestricted Battery & Huawei / OEM Background App Launch Controls
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isUnrestricted) OnlineGreenSoft else OfflineCoralSoft,
                            border = BorderStroke(
                                1.dp,
                                (if (isUnrestricted) OnlineGreen else OfflineCoral).copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { BackgroundPowerHelper.requestUnrestrictedBattery(context) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatterySaver,
                                        contentDescription = null,
                                        tint = if (isUnrestricted) OnlineGreen else OfflineCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.bgCardTitle,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = InkPrimary
                                            )
                                        )
                                        Text(
                                            text = if (isUnrestricted) s.bgCardSubtitleActive else s.bgCardSubtitleRestricted,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (isUnrestricted) OnlineGreen else OfflineCoral
                                            )
                                        )
                                    }
                                }

                                Text(
                                    text = s.bgHuaweiGuideText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.sp,
                                        color = InkSecondary
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { BackgroundPowerHelper.requestUnrestrictedBattery(context) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(s.bgAllowUnrestrictedBtn, fontSize = 11.sp, color = Color.White, maxLines = 1)
                                    }
                                    Button(
                                        onClick = { BackgroundPowerHelper.openOemBackgroundSettings(context) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimaryDark),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.SettingsSuggest, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.bgOpenHuaweiAutoStartBtn, fontSize = 11.sp, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Auto-Update (GitHub Releases) Soft Blush Card (Image 6!)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = BlushTint,
                    border = BorderStroke(1.dp, RoseBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when (s.lang) {
                                AppLanguage.EN -> "Auto-Update (GitHub Releases)"
                                AppLanguage.ID -> "Update Otomatis (GitHub Releases)"
                                else -> "التحديث التلقائي (GitHub Releases)"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = InkPrimary)
                        )
                        Text(
                            text = "${InAppUpdater.GITHUB_OWNER}/${InAppUpdater.GITHUB_REPO} • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelMedium,
                            color = RosePrimaryDark
                        )
                        Button(
                            onClick = onCheckForUpdates,
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (s.lang) {
                                    AppLanguage.EN -> "Check for Updates"
                                    AppLanguage.ID -> "Cek Update"
                                    else -> "فحص التحديثات"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 5. Reset Data Card (Image 6)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showResetConfirm = true },
                    shape = RoundedCornerShape(18.dp),
                    color = OfflineCoralSoft,
                    border = BorderStroke(1.dp, OfflineCoral.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = OfflineCoral)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = s.resetDataBtn,
                                style = MaterialTheme.typography.titleMedium.copy(color = OfflineCoral, fontSize = 14.sp)
                            )
                            Text(
                                text = s.resetConfirmBody,
                                style = MaterialTheme.typography.labelMedium,
                                color = InkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            containerColor = PureCard,
            title = { Text(s.languageSectionTitle) },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        SoftChip(
                            text = lang.displayName,
                            selected = currentLang == lang,
                            onClick = {
                                onSelectLanguage(lang)
                                showLangDialog = false
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLangDialog = false }) { Text(s.cancelBtn) }
            }
        )
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = PureCard,
            title = { Text(s.profileSectionTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text(s.firstNameLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text(s.nicknameLabel) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (firstName.isNotBlank() && nickname.isNotBlank()) {
                            onUpdateProfile(firstName, nickname)
                            showProfileDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                ) { Text(s.saveProfileBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text(s.cancelBtn) }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = PureCard,
            title = { Text(s.resetConfirmTitle) },
            text = { Text(s.resetConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OfflineCoral)
                ) {
                    Text(s.resetConfirmYes, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(s.cancelBtn)
                }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    label: String,
    value: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, color = InkPrimary)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = RosePrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
