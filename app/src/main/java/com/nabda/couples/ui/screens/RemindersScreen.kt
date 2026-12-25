package com.nabda.couples.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.PingType
import com.nabda.couples.data.model.ReminderItem
import com.nabda.couples.data.model.ReminderTarget
import com.nabda.couples.data.model.RepeatType
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.NabdaTopBar
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.components.SoftChip
import com.nabda.couples.ui.theme.BlushBackground
import com.nabda.couples.ui.theme.BlushTint
import com.nabda.couples.ui.theme.InfoBlue
import com.nabda.couples.ui.theme.InfoBlueSoft
import com.nabda.couples.ui.theme.InkPrimary
import com.nabda.couples.ui.theme.InkSecondary
import com.nabda.couples.ui.theme.LavenderTag
import com.nabda.couples.ui.theme.LavenderTagSoft
import com.nabda.couples.ui.theme.PureCard
import com.nabda.couples.ui.theme.RoseBorder
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.RosePrimaryDark
import com.nabda.couples.util.TimeUtils
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    state: AppState,
    onAddReminder: (ReminderItem) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onTestNotification: () -> Unit
) {
    val s = LocalAppStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BlushBackground,
        topBar = {
            NabdaTopBar(
                trailing = {
                    SoftChip(
                        text = s.testBtn,
                        icon = Icons.Rounded.NotificationsActive,
                        bgColor = BlushTint,
                        contentColor = RosePrimaryDark,
                        onClick = onTestNotification
                    )
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = RosePrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(99.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White) },
                text = { Text(s.createReminderTitle, color = Color.White, fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(title = s.remindersTitle, subtitle = s.remindersSubtitle)
            }

            // Quick templates FlowRow (matching Image 4 of 7)
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cal = Calendar.getInstance()
                    SoftChip(
                        text = "${s.quickWaterSub} (${s.quickEveryHour})",
                        bgColor = BlushTint,
                        contentColor = RosePrimaryDark,
                        onClick = {
                            onAddReminder(
                                ReminderItem(
                                    title = s.pingLabel(PingType.DRINK_WATER),
                                    message = s.pingBody(PingType.DRINK_WATER),
                                    createdBy = state.myStatus.userId,
                                    target = ReminderTarget.BOTH,
                                    repeatType = RepeatType.INTERVAL,
                                    intervalMinutes = 60,
                                    hour = cal.get(Calendar.HOUR_OF_DAY),
                                    minute = cal.get(Calendar.MINUTE),
                                    isEnabled = true
                                )
                            )
                        }
                    )
                    SoftChip(
                        text = "${s.quickCheckinSub} (${s.quickEvery3h})",
                        bgColor = LavenderTagSoft,
                        contentColor = LavenderTag,
                        onClick = {
                            onAddReminder(
                                ReminderItem(
                                    title = s.pingLabel(PingType.MISS_YOU),
                                    message = s.pingBody(PingType.MISS_YOU),
                                    createdBy = state.myStatus.userId,
                                    target = ReminderTarget.ME,
                                    repeatType = RepeatType.INTERVAL,
                                    intervalMinutes = 180,
                                    hour = cal.get(Calendar.HOUR_OF_DAY),
                                    minute = cal.get(Calendar.MINUTE),
                                    isEnabled = true
                                )
                            )
                        }
                    )
                    SoftChip(
                        text = s.pingLabel(PingType.GOOD_NIGHT),
                        bgColor = InfoBlueSoft,
                        contentColor = InfoBlue,
                        onClick = {
                            onAddReminder(
                                ReminderItem(
                                    title = s.pingLabel(PingType.GOOD_NIGHT),
                                    message = s.pingBody(PingType.GOOD_NIGHT),
                                    createdBy = state.myStatus.userId,
                                    target = ReminderTarget.BOTH,
                                    repeatType = RepeatType.DAILY,
                                    intervalMinutes = 1440,
                                    hour = 23,
                                    minute = 0,
                                    isEnabled = true
                                )
                            )
                        }
                    )
                }
            }

            if (state.reminders.isEmpty()) {
                item {
                    NabdaCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(BlushTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(s.emptyRemindersTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(s.emptyRemindersSub, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                items(state.reminders, key = { it.id }) { reminder ->
                    ReminderRowCard(
                        reminder = reminder,
                        onToggle = { enabled -> onToggleReminder(reminder.id, enabled) },
                        onDelete = { onDeleteReminder(reminder.id) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateReminderDialog(
            myUserId = state.myStatus.userId,
            onDismiss = { showCreateDialog = false },
            onSave = { reminder ->
                onAddReminder(reminder)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ReminderRowCard(
    reminder: ReminderItem,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalAppStrings.current
    val timeStr = TimeUtils.formatHourMinute(reminder.hour, reminder.minute, s.lang)
    val scheduleText = when (reminder.repeatType) {
        RepeatType.ONCE -> "${s.repeatLabel(RepeatType.ONCE)} • $timeStr"
        RepeatType.INTERVAL -> "${TimeUtils.formatInterval(reminder.intervalMinutes, s.lang)} • ${s.startingAt} $timeStr"
        RepeatType.DAILY -> "${s.repeatLabel(RepeatType.DAILY)} • $timeStr"
        RepeatType.CUSTOM_DAYS -> {
            val daysLabel = reminder.daysOfWeek.joinToString(", ") { s.dayShort(it) }
            "$timeStr • ($daysLabel)"
        }
    }
    val (chipBg, chipFg) = when (reminder.target) {
        ReminderTarget.BOTH -> BlushTint to RosePrimaryDark
        ReminderTarget.PARTNER -> LavenderTagSoft to LavenderTag
        ReminderTarget.ME -> InfoBlueSoft to InfoBlue
    }

    NabdaCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = scheduleText, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SoftChip(
                        text = s.targetLabel(reminder.target),
                        bgColor = chipBg,
                        contentColor = chipFg
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = s.deleteDesc,
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Switch(
                checked = reminder.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = RosePrimary
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateReminderDialog(
    myUserId: String,
    onDismiss: () -> Unit,
    onSave: (ReminderItem) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val nowCal = remember { Calendar.getInstance() }

    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var repeatType by remember { mutableStateOf(RepeatType.INTERVAL) }
    var target by remember { mutableStateOf(ReminderTarget.BOTH) }
    var selectedHour by remember { mutableIntStateOf(nowCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(nowCal.get(Calendar.MINUTE)) }
    var intervalValueText by remember { mutableStateOf("1") }
    var intervalUnitIsHours by remember { mutableStateOf(true) }
    val selectedDays = remember { mutableStateListOf(1, 2, 3, 4, 5, 6, 7) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureCard,
        title = { Text(s.createReminderTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s.reminderTitleField) },
                    placeholder = { Text(s.reminderTitleHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(s.reminderMsgField) },
                    placeholder = { Text(s.reminderMsgHint) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(s.sendToLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderTarget.entries.forEach { t ->
                        SoftChip(
                            text = s.targetLabel(t),
                            selected = target == t,
                            onClick = { target = t },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(s.repeatTypeLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepeatType.entries.forEach { type ->
                        SoftChip(
                            text = s.repeatLabel(type),
                            selected = repeatType == type,
                            onClick = { repeatType = type }
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                selectedHour = hour
                                selectedMinute = minute
                            },
                            selectedHour,
                            selectedMinute,
                            false
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoseBorder)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "${s.startingAt}: ${TimeUtils.formatHourMinute(selectedHour, selectedMinute, s.lang)}",
                        color = InkPrimary
                    )
                }

                if (repeatType == RepeatType.INTERVAL) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = intervalValueText,
                            onValueChange = { if (it.length <= 3) intervalValueText = it.filter(Char::isDigit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            label = { Text(s.countLabel) },
                            modifier = Modifier.weight(1f)
                        )
                        SoftChip(
                            text = s.hourUnit,
                            selected = intervalUnitIsHours,
                            onClick = { intervalUnitIsHours = true }
                        )
                        SoftChip(
                            text = s.minuteUnit,
                            selected = !intervalUnitIsHours,
                            onClick = { intervalUnitIsHours = false }
                        )
                    }
                }

                if (repeatType == RepeatType.CUSTOM_DAYS) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..7).forEach { day ->
                            val active = selectedDays.contains(day)
                            SoftChip(
                                text = s.dayShort(day),
                                selected = active,
                                onClick = {
                                    if (active && selectedDays.size > 1) selectedDays.remove(day)
                                    else if (!active) selectedDays.add(day)
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = intervalValueText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val intervalMinutes = if (intervalUnitIsHours) value * 60 else value
                    onSave(
                        ReminderItem(
                            title = title.trim().ifBlank { s.appName },
                            message = message.trim(),
                            createdBy = myUserId,
                            target = target,
                            repeatType = repeatType,
                            intervalMinutes = intervalMinutes,
                            hour = selectedHour,
                            minute = selectedMinute,
                            daysOfWeek = selectedDays.sorted(),
                            isEnabled = true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.saveScheduleBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelBtn, color = InkSecondary)
            }
        }
    )
}
