package com.nabda.couples.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nabda.couples.data.i18n.LocalAppStrings
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.SharedNote
import com.nabda.couples.ui.components.NabdaCard
import com.nabda.couples.ui.components.NabdaTopBar
import com.nabda.couples.ui.components.SectionHeader
import com.nabda.couples.ui.components.SoftChip
import com.nabda.couples.ui.theme.AmberTag
import com.nabda.couples.ui.theme.AmberTagSoft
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

/**
 * Moments & Shared Notes Screen matching Image 5 of 7:
 * - Search + Quick Compose icons in top bar
 * - Soft blush Stats card with 3 white mini stat tiles
 * - Pinned notes rendered as a 2-column grid
 * - All notes list + Add Note Dialog (Title, Body, Category, Pin)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MomentsScreen(
    state: AppState,
    onAddNote: (content: String, categoryKey: String, title: String, isPinned: Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    val s = LocalAppStrings.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val hasStartDate = state.profile.relationshipStartDate > 0L
    val daysTogether = if (hasStartDate) TimeUtils.calculateDaysTogether(state.profile.relationshipStartDate) else 0L

    val filteredNotes = remember(state.notes, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.notes
        else state.notes.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
    }
    val pinnedNotes = filteredNotes.filter { it.isPinned }
    val regularNotes = filteredNotes.filterNot { it.isPinned }

    Scaffold(
        containerColor = BlushBackground,
        topBar = {
            NabdaTopBar(
                trailing = {
                    Row {
                        IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }) {
                            Icon(
                                imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        }
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = null,
                                tint = RosePrimary
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = RosePrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(99.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White) },
                text = {
                    Text(
                        text = when (s.lang) {
                            AppLanguage.EN -> "New Note"
                            AppLanguage.ID -> "Catatan Baru"
                            else -> "ملاحظة جديدة"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (showSearch) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                when (s.lang) {
                                    AppLanguage.EN -> "Search notes..."
                                    AppLanguage.ID -> "Cari catatan..."
                                    else -> "ابحث في الملاحظات..."
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                SectionHeader(title = s.notesTitle, subtitle = s.notesSubtitle)
            }

            // Soft Blush Stats Card with 3 white mini stat boxes (Image 5)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = BlushTint,
                    border = BorderStroke(1.dp, RoseBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (hasStartDate) {
                                "${s.togetherFor}: $daysTogether ${s.daysUnit} ❤️"
                            } else {
                                "${s.togetherFor}: —"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = RosePrimaryDark,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WhiteStatTile(
                                value = "${state.notes.size}",
                                label = when (s.lang) {
                                    AppLanguage.EN -> "Total"
                                    AppLanguage.ID -> "Total"
                                    else -> "لحظة مسجلة"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WhiteStatTile(
                                value = "${state.notes.count { it.isPinned }}",
                                label = when (s.lang) {
                                    AppLanguage.EN -> "Pinned"
                                    AppLanguage.ID -> "Disematkan"
                                    else -> "مثبتة"
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WhiteStatTile(
                                value = "${state.reminders.size}",
                                label = s.tabReminders,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Pinned Notes — 2-column grid (Image 5!)
            if (pinnedNotes.isNotEmpty()) {
                item {
                    Text(
                        text = when (s.lang) {
                            AppLanguage.EN -> "Pinned Notes"
                            AppLanguage.ID -> "Catatan Disematkan"
                            else -> "الملاحظات المثبتة"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                pinnedNotes.chunked(2).forEach { pair ->
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { note ->
                                NoteCardItem(
                                    note = note,
                                    compact = true,
                                    onTogglePin = { onTogglePin(note.id) },
                                    onDelete = { onDeleteNote(note.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // All other notes
            if (regularNotes.isNotEmpty()) {
                item {
                    Text(
                        text = when (s.lang) {
                            AppLanguage.EN -> "All Notes"
                            AppLanguage.ID -> "Semua Catatan"
                            else -> "كل الملاحظات"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                items(regularNotes, key = { it.id }) { note ->
                    NoteCardItem(
                        note = note,
                        compact = false,
                        onTogglePin = { onTogglePin(note.id) },
                        onDelete = { onDeleteNote(note.id) }
                    )
                }
            }

            if (filteredNotes.isEmpty()) {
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
                                Icon(
                                    Icons.AutoMirrored.Rounded.NoteAdd,
                                    contentDescription = null,
                                    tint = RosePrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(s.emptyNotesTitle, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(s.emptyNotesSub, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddNoteDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, content, catKey, pinned ->
                onAddNote(content, catKey, title, pinned)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun WhiteStatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureCard,
        border = BorderStroke(1.dp, RoseBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = InkPrimary,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NoteCardItem(
    note: SharedNote,
    compact: Boolean,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val (chipBg, chipFg) = when (note.categoryKey) {
        "memory" -> BlushTint to RosePrimaryDark
        "date" -> LavenderTagSoft to LavenderTag
        "gentle" -> AmberTagSoft to AmberTag
        else -> InfoBlueSoft to InfoBlue
    }

    NabdaCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (note.title.isNotBlank()) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 13.sp else 14.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = "${note.authorName} • ${TimeUtils.formatRelative(note.timestamp, s.lang)}",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.5.sp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.sp),
                maxLines = if (compact) 4 else 10,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SoftChip(
                    text = s.categoryLabel(note.categoryKey),
                    bgColor = chipBg,
                    contentColor = chipFg
                )
                Row {
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (note.isPinned) RosePrimary else InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = s.deleteDesc,
                            tint = InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddNoteDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, categoryKey: String, isPinned: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("msg") }
    var isPinned by remember { mutableStateOf(false) }
    val catKeys = listOf("msg", "memory", "date", "gentle")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureCard,
        title = {
            Text(
                text = when (s.lang) {
                    AppLanguage.EN -> "Add Shared Note"
                    AppLanguage.ID -> "Tambah Catatan Bareng"
                    else -> "إضافة ملاحظة مشتركة"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            when (s.lang) {
                                AppLanguage.EN -> "Title (optional)"
                                AppLanguage.ID -> "Judul (opsional)"
                                else -> "عنوان الملاحظة (اختياري)"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text(s.notePlaceholder) },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    catKeys.forEach { key ->
                        SoftChip(
                            text = s.categoryLabel(key),
                            selected = categoryKey == key,
                            onClick = { categoryKey = key }
                        )
                    }
                    SoftChip(
                        text = when (s.lang) {
                            AppLanguage.EN -> "Pin"
                            AppLanguage.ID -> "Sematkan"
                            else -> "تثبيت في الأعلى"
                        },
                        icon = Icons.Rounded.PushPin,
                        selected = isPinned,
                        onClick = { isPinned = !isPinned }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = content.isNotBlank(),
                onClick = { onSave(title, content, categoryKey, isPinned) },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(s.publishNoteBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancelBtn, color = InkSecondary)
            }
        }
    )
}
