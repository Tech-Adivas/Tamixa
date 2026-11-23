package com.tamixa.ui.screen.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.notes.Note
import com.tamixa.notes.NotesRepository
import com.tamixa.ui.components.BalooThambiFont
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.NotesStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Night palette shared by the Notes screens (matches the Twilight home). */
internal object NotesColors {
    val Top = Color(0xFF1A2A5E)
    val Bottom = Color(0xFF0A1229)
    val Card = Color(0xFF15265A)
    val Line = Color(0x2EAABEF0)
    val Text = Color(0xFFEEF1FB)
    val Muted = Color(0xFFA3AFD2)
    val Gold = Color(0xFFFFC84A)
    val Ink = Color(0xFF2B1A00)
    val Teal = Color(0xFF2EC4B6)
    val Danger = Color(0xFFFF6B6B)
    val WriteCard = listOf(Color(0xFFFFE08A), Color(0xFFFFB84A))
    val DrawCard = listOf(Color(0xFF8FF0E3), Color(0xFF34C6B4))
}

internal fun Modifier.notesBackground() = background(Brush.verticalGradient(listOf(NotesColors.Top, NotesColors.Bottom)))

/** "19/11 · 11:20" in the phone's time zone. */
internal fun formatNoteTime(millis: Long): String {
    if (millis <= 0L) return ""
    val t = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
    fun two(n: Int) = n.toString().padStart(2, '0')
    return "${t.dayOfMonth}/${t.monthNumber} · ${two(t.hour)}:${two(t.minute)}"
}

@Composable
internal fun NotesTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp).heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, NotesStrings.back(), tint = NotesColors.Text) }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title,
            style = TextStyle(fontFamily = BalooThambiFont(), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = NotesColors.Text),
            modifier = Modifier.weight(1f).padding(start = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

@Composable
internal fun NotesConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1B2F6B),
        titleContentColor = NotesColors.Text,
        textContentColor = NotesColors.Muted,
        title = { Text(title, fontFamily = BalooThambiFont(), fontWeight = FontWeight.ExtraBold) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = NotesColors.Danger, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(NotesStrings.cancel(), color = NotesColors.Text) } },
    )
}

@Composable
internal fun NotesFab(label: String, onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = NotesColors.Gold,
        contentColor = NotesColors.Ink,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.navigationBarsPadding(),
    ) { Icon(Icons.Filled.Add, label, modifier = Modifier.size(28.dp)) }
}

/** Notes tab: two big choices (write / draw) and the latest notes. */
@Composable
fun NotesHomeScreen(
    repository: NotesRepository,
    onWrite: () -> Unit,
    onDraw: () -> Unit,
    onOpenNote: (Long) -> Unit,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onFunAndLearn: () -> Unit,
    onProfile: () -> Unit,
) {
    val data by repository.data.collectAsState()
    LaunchedEffect(Unit) { repository.load() }
    Box(Modifier.fillMaxSize().notesBackground()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { NotesTopBar(NotesStrings.title(), onBack = null) },
            bottomBar = {
                TamixaBottomBar(
                    selectedTab = TamixaTab.Notes,
                    onHome = onHome,
                    onLibrary = onLibrary,
                    onFunAndLearn = onFunAndLearn,
                    onProfile = onProfile,
                )
            },
        ) { padding ->
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ChoiceCard(NotesStrings.write(), NotesStrings.writeHint(), NotesStrings.notesCount(data.notes.size), Icons.Filled.EditNote, NotesColors.WriteCard, onWrite)
                }
                item {
                    ChoiceCard(NotesStrings.draw(), NotesStrings.drawHint(), NotesStrings.drawingsCount(data.drawings.size), Icons.Filled.Brush, NotesColors.DrawCard, onDraw)
                }
                val recent = data.notes.sortedByDescending { it.updatedAt }.take(3)
                if (recent.isNotEmpty()) {
                    item {
                        Text(
                            NotesStrings.recent(),
                            color = NotesColors.Muted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 10.dp, start = 2.dp),
                        )
                    }
                    items(recent, key = { it.id }) { note -> NoteRow(note) { onOpenNote(note.id) } }
                }
            }
        }
    }
}

@Composable
private fun ChoiceCard(title: String, hint: String, count: String, icon: ImageVector, colors: List<Color>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(70.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = NotesColors.Ink, modifier = Modifier.size(40.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontFamily = BalooThambiFont(), fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = NotesColors.Ink)
            Text(hint, fontSize = 13.sp, lineHeight = 18.sp, color = NotesColors.Ink.copy(alpha = 0.8f))
            Spacer(Modifier.height(6.dp))
            Text(
                count,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = NotesColors.Ink,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun NoteRow(note: Note, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NotesColors.Card)
            .border(1.dp, NotesColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            note.title.ifBlank { NotesStrings.untitled() },
            fontFamily = BalooThambiFont(),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            color = NotesColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (note.body.isNotBlank()) {
            Text(note.body, fontSize = 14.sp, lineHeight = 19.sp, color = NotesColors.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text(formatNoteTime(note.updatedAt), fontSize = 11.sp, color = NotesColors.Muted.copy(alpha = 0.7f), modifier = Modifier.padding(top = 4.dp))
    }
}

/** All typed notes, newest first, with + for a new note. */
@Composable
fun NotesListScreen(repository: NotesRepository, onBack: () -> Unit, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val data by repository.data.collectAsState()
    LaunchedEffect(Unit) { repository.load() }
    Box(Modifier.fillMaxSize().notesBackground()) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = { NotesTopBar(NotesStrings.write(), onBack) },
            floatingActionButton = { NotesFab(NotesStrings.newNote(), onNew) },
        ) { padding ->
            val notes = data.notes.sortedByDescending { it.updatedAt }
            if (notes.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(NotesStrings.noNotes(), color = NotesColors.Muted, textAlign = TextAlign.Center, lineHeight = 22.sp)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(notes, key = { it.id }) { note -> NoteRow(note) { onOpen(note.id) } }
                }
            }
        }
    }
}

/**
 * Write or edit one note ([noteId] 0 = new). Saves by itself half a second after typing stops, and again when the
 * screen closes, so nothing typed is lost. An empty note is not kept.
 */
@Composable
fun NoteEditorScreen(repository: NotesRepository, noteId: Long, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val id = remember { if (noteId > 0L) noteId else repository.newId() }
    var loaded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var edited by remember { mutableStateOf(false) }
    var savedShown by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    val exists = noteId > 0L
    LaunchedEffect(Unit) {
        repository.load()
        repository.note(id)?.let { title = it.title; body = it.body }
        loaded = true
    }
    // Autosave after a short pause in typing.
    LaunchedEffect(title, body, edited) {
        if (!edited) return@LaunchedEffect
        savedShown = false
        delay(500)
        repository.saveNote(Note(id, title.trim(), body.trim()))
        edited = false
        savedShown = true
    }
    val latest by rememberUpdatedState(Triple(title, body, edited))
    DisposableEffect(Unit) {
        onDispose {
            val (t, b, dirty) = latest
            if (dirty) repository.saveNoteLater(Note(id, t.trim(), b.trim()))
        }
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = NotesColors.Text,
        unfocusedTextColor = NotesColors.Text,
        focusedContainerColor = NotesColors.Card,
        unfocusedContainerColor = NotesColors.Card,
        focusedBorderColor = NotesColors.Gold,
        unfocusedBorderColor = NotesColors.Line,
        cursorColor = NotesColors.Gold,
        focusedPlaceholderColor = NotesColors.Muted,
        unfocusedPlaceholderColor = NotesColors.Muted,
    )
    Box(Modifier.fillMaxSize().notesBackground()) {
        Column(Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
            NotesTopBar(if (exists) NotesStrings.note() else NotesStrings.newNote(), onBack = {
                scope.launch {
                    if (edited) { repository.saveNote(Note(id, title.trim(), body.trim())); edited = false }
                    onBack()
                }
            }) {
                if (exists) {
                    IconButton(onClick = { askDelete = true }) { Icon(Icons.Filled.Delete, NotesStrings.delete(), tint = NotesColors.Text) }
                }
            }
            if (loaded) {
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80); edited = true },
                        placeholder = { Text(NotesStrings.titleHint()) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = BalooThambiFont(), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it; edited = true },
                        placeholder = { Text(NotesStrings.bodyHint()) },
                        textStyle = TextStyle(fontSize = 17.sp, lineHeight = 26.sp),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                    Text(
                        if (savedShown) NotesStrings.saved() else " ",
                        color = NotesColors.Teal,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }
    if (askDelete) {
        NotesConfirmDialog(
            title = NotesStrings.deleteNoteTitle(),
            text = NotesStrings.cannotUndo(),
            confirm = NotesStrings.delete(),
            onConfirm = {
                askDelete = false
                edited = false
                scope.launch { repository.deleteNote(id); onBack() }
            },
            onDismiss = { askDelete = false },
        )
    }
}
