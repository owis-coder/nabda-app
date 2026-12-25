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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.theme.AmberWarning
import com.nabda.couples.ui.theme.PlumBorder
import com.nabda.couples.ui.theme.PlumCard
import com.nabda.couples.ui.theme.RosePrimary
import com.nabda.couples.ui.theme.RoseSecondary
import com.nabda.couples.ui.theme.TextSecondary
import com.nabda.couples.ui.theme.VioletAccent
import com.nabda.couples.util.TimeUtils

@Composable
fun MomentsScreen(
    state: AppState,
    onAddNote: (String, String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var noteText by remember { mutableStateOf("") }
    var selectedCatKey by remember { mutableStateOf("msg") }
    val catKeys = listOf("msg", "memory", "date", "gentle")

    val hasStartDate = state.profile.relationshipStartDate > 0L
    val daysTogether = if (hasStartDate) TimeUtils.calculateDaysTogether(state.profile.relationshipStartDate) else 0L
    val months = daysTogether / 30
    val years = daysTogether / 365
    val nextMilestone = ((daysTogether / 100) + 1) * 100
    val daysToMilestone = nextMilestone - daysTogether

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF471A4B), Color(0xFF281236))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = RosePrimary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (hasStartDate) "$daysTogether ${s.momentsCounterSuffix}" else "—",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (hasStartDate) {
                            "${s.sincePrefix} ${TimeUtils.formatDate(state.profile.relationshipStartDate, s.lang)}"
                        } else s.tabSettings,
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoseSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniStat(s.yearsLabel, "$years")
                        MiniStat(s.monthsLabel, "$months")
                        MiniStat(s.nextMilestoneLabel(nextMilestone), "$daysToMilestone ${s.daysUnit}")
                    }
                }
            }
        }

        item {
            SectionHeader(title = s.notesTitle, subtitle = s.notesSubtitle)
            Spacer(modifier = Modifier.height(10.dp))
            NabdaCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        catKeys.forEach { key ->
                            val active = selectedCatKey == key
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) RosePrimary.copy(alpha = 0.22f) else PlumCard,
                                border = BorderStroke(1.dp, if (active) RosePrimary else PlumBorder),
                                modifier = Modifier.clickable { selectedCatKey = key }
                            ) {
                                Text(
                                    text = s.categoryLabel(key),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text(s.notePlaceholder) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Button(
                        onClick = {
                            if (noteText.isNotBlank()) {
                                onAddNote(noteText, selectedCatKey)
                                noteText = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.publishNoteBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (state.notes.isEmpty()) {
            item {
                NabdaCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(RosePrimary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NoteAdd,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(s.emptyNotesTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(s.emptyNotesSub, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            items(state.notes, key = { it.id }) { note ->
                NabdaCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = VioletAccent.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = s.categoryLabel(note.categoryKey),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VioletAccent
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = note.authorName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 14.sp
                                )
                            }
                            Row {
                                IconButton(onClick = { onTogglePin(note.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = if (note.isPinned) AmberWarning else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDeleteNote(note.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = s.deleteDesc,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = note.content, style = MaterialTheme.typography.bodyLarge, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = TimeUtils.formatDateTime(note.timestamp, s.lang),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    }
}
