package com.nabda.couples.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.theme.AmberWarning
import com.nabda.couples.ui.theme.CoralAlert
import com.nabda.couples.ui.theme.CyanInfo
import com.nabda.couples.ui.theme.MintSuccess
import com.nabda.couples.ui.theme.PlumBorder
import com.nabda.couples.ui.theme.PlumCard
import com.nabda.couples.ui.theme.PlumCardElevated
import com.nabda.couples.ui.theme.PlumSurface
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.util.TimeUtils
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppState,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onUpdateStartDate: (Long) -> Unit,
    onUpdateSettings: (Int, Int) -> Unit,
    onRegeneratePairCode: () -> String,
    onPairWithCloud: (String, Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onResetAllData: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val currentLang = AppLanguage.fromCode(state.profile.languageCode)

    var firstName by remember(state.myStatus.displayName) { mutableStateOf(state.myStatus.displayName) }
    var nickname by remember(state.myStatus.nickname) { mutableStateOf(state.myStatus.nickname) }
    var joinCode by remember { mutableStateOf("") }
    var locInterval by remember(state.profile.locationIntervalMinutes) {
        mutableFloatStateOf(state.profile.locationIntervalMinutes.toFloat())
    }
    var lowBattery by remember(state.profile.lowBatteryAlertThreshold) {
        mutableFloatStateOf(state.profile.lowBatteryAlertThreshold.toFloat())
    }
    var showResetConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = s.settingsTitle, subtitle = s.settingsSubtitle)
        }

        // Language & Dialect Switcher
        item {
            NabdaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = RosePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.languageSectionTitle, style = MaterialTheme.typography.titleMedium)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val active = currentLang == lang
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) RosePrimary.copy(alpha = 0.22f) else PlumCard,
                                border = BorderStroke(1.dp, if (active) RosePrimary else PlumBorder),
                                modifier = Modifier.clickable { onSelectLanguage(lang) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (active) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = RosePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (active) Color.White else TextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Firebase Cloud Status
        item {
            val isReady = state.isFirebaseReady
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = (if (isReady) MintSuccess else AmberWarning).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, (if (isReady) MintSuccess else AmberWarning).copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isReady) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (isReady) MintSuccess else AmberWarning,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isReady) s.firebaseReadyTitle else s.firebaseMissingTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isReady) MintSuccess else AmberWarning
                        )
                        Text(
                            text = if (isReady) s.firebaseReadySub else s.firebaseMissingSub,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Pairing Card
        item {
            NabdaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(s.pairCodeTitle, style = MaterialTheme.typography.titleMedium)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(PlumCardElevated)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.profile.pairCode,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                letterSpacing = 6.sp,
                                color = RosePrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onRegeneratePairCode() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.newCodeBtn, maxLines = 1)
                        }
                        Button(
                            onClick = { onPairWithCloud(state.profile.pairCode, true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.createRoomBtn, maxLines = 1)
                        }
                    }

                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { if (it.length <= 6) joinCode = it.filter(Char::isDigit) },
                        label = { Text(s.joinCodeLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { if (joinCode.length == 6) onPairWithCloud(joinCode, false) },
                        enabled = joinCode.length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(s.joinPartnerBtn)
                    }
                }
            }
        }

        // Profile (Name & Nickname + Start Date)
        item {
            NabdaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.profileSectionTitle, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text(s.firstNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text(s.nicknameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (firstName.isNotBlank() && nickname.isNotBlank()) {
                                onUpdateProfile(firstName, nickname)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                    ) {
                        Text(s.saveProfileBtn, fontWeight = FontWeight.Bold)
                    }

                    val hasDate = state.profile.relationshipStartDate > 0L
                    OutlinedButton(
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
                                // Only allow today or past dates — never future dates!
                                datePicker.maxDate = System.currentTimeMillis()
                            }.show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasDate) {
                                "${s.sincePrefix}: ${TimeUtils.formatDate(state.profile.relationshipStartDate, s.lang)}"
                            } else {
                                "${s.sincePrefix}: —"
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Location & Battery settings
        item {
            NabdaCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.locBatterySectionTitle, style = MaterialTheme.typography.titleMedium)

                    Text(
                        text = s.locIntervalLabel(locInterval.toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyanInfo
                    )
                    Slider(
                        value = locInterval,
                        onValueChange = { locInterval = it },
                        valueRange = 1f..30f,
                        steps = 28,
                        colors = SliderDefaults.colors(thumbColor = RosePrimary, activeTrackColor = RosePrimary)
                    )

                    Text(
                        text = s.lowBatteryLabel(lowBattery.toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Slider(
                        value = lowBattery,
                        onValueChange = { lowBattery = it },
                        valueRange = 10f..40f,
                        steps = 5,
                        colors = SliderDefaults.colors(thumbColor = RosePrimary, activeTrackColor = RosePrimary)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateSettings(locInterval.toInt(), lowBattery.toInt()) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                        ) {
                            Text(s.saveSettingsBtn, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onTestNotification,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.testNotifBtn, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Reset Data button
        item {
            OutlinedButton(
                onClick = { showResetConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.6f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = CoralAlert,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.resetDataBtn, color = CoralAlert)
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = PlumSurface,
            title = { Text(s.resetConfirmTitle) },
            text = { Text(s.resetConfirmBody) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert)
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
