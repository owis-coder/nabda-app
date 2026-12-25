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
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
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
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.PingType
import com.nabda.couples.data.model.ReminderItem
import com.nabda.couples.data.model.ReminderTarget
import com.nabda.couples.data.model.RepeatType
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.theme.CyanInfo
import com.nabda.couples.ui.theme.MintSuccess
import com.nabda.couples.ui.theme.PlumBackground
import com.nabda.couples.ui.theme.PlumBorder
import com.nabda.couples.ui.theme.PlumCard
import com.nabda.couples.ui.theme.PlumSurface
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.ui.theme.VioletAccent
import com.nabda.couples.util.TimeUtils
import java.util.Calendar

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
        containerColor = PlumBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = RosePrimary,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.createReminderTitle)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = s.remindersTitle,
                    subtitle = s.remindersSubtitle,
                    trailing = {
                        OutlinedButton(
                            onClick = onTestNotification,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = RosePrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.testBtn, fontSize = 12.sp)
                        }
                    }
                )
            }

            // Quick template cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickTemplateCard(
                        title = s.quickEveryHour,
                        subtitle = s.quickWaterSub,
                        modifier = Modifier.weight(1f)
                    ) {
                        val cal = Calendar.getInstance()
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
                    QuickTemplateCard(
                        title = s.quickEvery3h,
                        subtitle = s.quickCheckinSub,
                        modifier = Modifier.weight(1f)
                    ) {
                        val cal = Calendar.getInstance()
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
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(VioletAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(30.dp)
                                )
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
private fun QuickTemplateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = PlumCard,
        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = null,
                tint = RosePrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp)
                Text(text = subtitle, style = MaterialTheme.typography.labelMedium)
            }
        }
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

    NabdaCard {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (reminder.isEnabled) RosePrimary.copy(alpha = 0.18f)
                            else PlumBorder.copy(alpha = 0.4f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = if (reminder.isEnabled) RosePrimary else TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = reminder.title, style = MaterialTheme.typography.titleMedium)
                    if (reminder.message.isNotBlank()) {
                        Text(
                            text = reminder.message,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2
                        )
                    }
                }
                Switch(
                    checked = reminder.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(checkedTrackColor = RosePrimary)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scheduleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanInfo
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${s.recipientLabel}: ${s.targetLabel(reminder.target)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VioletAccent
                        )
                        if (reminder.isEnabled) {
                            Text(
                                text = " • ${TimeUtils.formatCountdown(reminder.nextTriggerAt, s.lang)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MintSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = s.deleteDesc,
                        tint = TextSecondary
                    )
                }
            }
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

    fun openTimePicker() {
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
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PlumSurface,
        title = { Text(s.createReminderTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(s.reminderTitleField) },
                    placeholder = { Text(s.reminderTitleHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(s.reminderMsgField) },
                    placeholder = { Text(s.reminderMsgHint) },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(s.repeatTypeLabel, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepeatType.entries.forEach { type ->
                        val active = repeatType == type
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) RosePrimary.copy(alpha = 0.25f) else PlumCard,
                            border = BorderStroke(1.dp, if (active) RosePrimary else PlumBorder),
                            modifier = Modifier.clickable { repeatType = type }
                        ) {
                            Text(
                                text = s.repeatLabel(type),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else TextSecondary
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { openTimePicker() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (repeatType == RepeatType.INTERVAL) {
                            "${s.startingAt}: ${TimeUtils.formatHourMinute(selectedHour, selectedMinute, s.lang)}"
                        } else {
                            "${s.reminderTimeLabel}: ${TimeUtils.formatHourMinute(selectedHour, selectedMinute, s.lang)}"
                        }
                    )
                }

                if (repeatType == RepeatType.INTERVAL) {
                    Text(s.repeatEveryLabel, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = intervalValueText,
                            onValueChange = { if (it.length <= 3) intervalValueText = it.filter(Char::isDigit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            label = { Text(s.countLabel) }
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (intervalUnitIsHours) RosePrimary.copy(alpha = 0.25f) else PlumCard,
                            border = BorderStroke(1.dp, if (intervalUnitIsHours) RosePrimary else PlumBorder),
                            modifier = Modifier.clickable { intervalUnitIsHours = true }
                        ) {
                            Text(
                                text = s.hourUnit,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                color = if (intervalUnitIsHours) Color.White else TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (!intervalUnitIsHours) RosePrimary.copy(alpha = 0.25f) else PlumCard,
                            border = BorderStroke(1.dp, if (!intervalUnitIsHours) RosePrimary else PlumBorder),
                            modifier = Modifier.clickable { intervalUnitIsHours = false }
                        ) {
                            Text(
                                text = s.minuteUnit,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                color = if (!intervalUnitIsHours) Color.White else TextSecondary
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "15 ${s.minuteUnit}" to (15 to false),
                            "30 ${s.minuteUnit}" to (30 to false),
                            "1 ${s.hourUnit}" to (1 to true),
                            "2 ${s.hourUnit}" to (2 to true),
                            "4 ${s.hourUnit}" to (4 to true)
                        ).forEach { (label, pair) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PlumCard,
                                border = BorderStroke(1.dp, PlumBorder),
                                modifier = Modifier.clickable {
                                    intervalValueText = pair.first.toString()
                                    intervalUnitIsHours = pair.second
                                }
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                if (repeatType == RepeatType.CUSTOM_DAYS) {
                    Text(s.pickDaysLabel, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..7).forEach { day ->
                            val active = selectedDays.contains(day)
                            Surface(
                                shape = CircleShape,
                                color = if (active) RosePrimary else PlumCard,
                                border = BorderStroke(1.dp, if (active) RosePrimary else PlumBorder),
                                modifier = Modifier.clickable {
                                    if (active && selectedDays.size > 1) selectedDays.remove(day)
                                    else if (!active) selectedDays.add(day)
                                }
                            ) {
                                Text(
                                    text = s.dayShort(day),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                }

                Text(s.sendToLabel, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderTarget.entries.forEach { t ->
                        val active = target == t
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { target = t },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) VioletAccent.copy(alpha = 0.25f) else PlumCard,
                            border = BorderStroke(1.dp, if (active) VioletAccent else PlumBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = s.targetLabel(t),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else TextSecondary,
                                    maxLines = 1
                                )
                            }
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
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
            ) {
                Text(s.saveScheduleBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelBtn)
            }
        }
    )
}
