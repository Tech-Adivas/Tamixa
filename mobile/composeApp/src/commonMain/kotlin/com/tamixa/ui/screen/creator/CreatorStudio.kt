package com.tamixa.ui.screen.creator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.tamixa_face
import com.tamixa.domain.Story
import com.tamixa.domain.StoryStatus
import com.tamixa.platform.LocalAvatarImage
import com.tamixa.platform.LocalVoiceRecording
import com.tamixa.ui.components.StoryCoverImage
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import com.tamixa.util.TamixaLog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

/*
 * Tamixa studio (2026-11-30), opened from the Tamixa face in the bottom bar. Four cards:
 *  - உங்க குரல்: record and keep up to [MAX_VOICES] voices (saved on the phone first, then backed up for narration).
 *  - உங்க அவதார்: keep up to [MAX_AVATARS] face photos; the chosen one is the avatar used for narration.
 *  - புதுக் கதை உருவாக்கு: the create-story form (CreateStoryScreen).
 *  - நீங்க உருவாக்கின கதைகள்: the stories this family made.
 * Recording, photo storage and backup reuse the existing local-first media code (PlatformApi + LocalMediaSyncRepository).
 */

const val MAX_VOICES = 3
const val MAX_AVATARS = 2

private const val TAG = "CreatorStudio"

// ---------------------------------------------------------------- shared look

@Composable
private fun StudioScaffold(
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(TwilightPalette.navy, TwilightPalette.night)))) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = if (bottomBar != null) 110.dp else 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = com.tamixa.ui.strings.Strings.back(), tint = TwilightPalette.ivory)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = TextStyle(color = TwilightPalette.goldBright, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        modifier = Modifier.semantics { heading() },
                    )
                    if (subtitle != null) {
                        Text(subtitle, style = TextStyle(color = TwilightPalette.mist, fontSize = 12.sp, lineHeight = 16.sp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
        if (bottomBar != null) Box(Modifier.align(Alignment.BottomCenter)) { bottomBar() }
    }
}

private val cardShape = RoundedCornerShape(18.dp)

private fun Modifier.studioCard(highlight: Boolean = false): Modifier =
    clip(cardShape)
        .background(TwilightPalette.glass.copy(alpha = 0.85f))
        .border(1.dp, (if (highlight) TwilightPalette.goldBright else TwilightPalette.goldLine).copy(alpha = if (highlight) 0.8f else 0.35f), cardShape)

@Composable
private fun GoldPill(text: String, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50))
            .background(
                if (enabled) Brush.horizontalGradient(listOf(Color(0xFFFFE08A), TwilightPalette.goldBright))
                else Brush.horizontalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.navyLight)),
            )
            .semantics { role = Role.Button }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (enabled) TwilightPalette.goldInk else TwilightPalette.mist, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = TextStyle(color = if (enabled) TwilightPalette.goldInk else TwilightPalette.mist, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun ConfirmDelete(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(com.tamixa.ui.strings.Strings.yes(), color = TwilightPalette.coral) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(com.tamixa.ui.strings.Strings.no()) } },
    )
}

// ---------------------------------------------------------------- hub

@Composable
fun CreatorHubScreen(
    voiceCount: Int,
    avatarCount: Int,
    storyCount: Int,
    onVoices: () -> Unit,
    onAvatars: () -> Unit,
    onCreateStory: () -> Unit,
    onMyStories: () -> Unit,
    onBack: () -> Unit,
    bottomBar: (@Composable () -> Unit)? = null,
) {
    StudioScaffold(TwilightStrings.studioTitle(), null, onBack, bottomBar) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(Res.drawable.tamixa_face), contentDescription = null, modifier = Modifier.size(84.dp))
            Text(
                TwilightStrings.studioSubtitle(),
                style = TextStyle(color = TwilightPalette.mist, fontSize = 13.sp, lineHeight = 18.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 18.dp, start = 12.dp, end = 12.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HubCard(Icons.Filled.Mic, TwilightStrings.studioVoiceTitle(), TwilightStrings.studioCount(voiceCount, MAX_VOICES), Color(0xFFFF8FB1), Modifier.weight(1f), onVoices)
            HubCard(Icons.Filled.Face, TwilightStrings.studioAvatarTitle(), TwilightStrings.studioCount(avatarCount, MAX_AVATARS), Color(0xFF5FE3C8), Modifier.weight(1f), onAvatars)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HubCard(Icons.Filled.AutoAwesome, TwilightStrings.studioCreateTitle(), TwilightStrings.studioCreateHint(), Color(0xFFFFE08A), Modifier.weight(1f), onCreateStory)
            HubCard(Icons.AutoMirrored.Filled.MenuBook, TwilightStrings.studioMyStoriesTitle(), TwilightStrings.studioStoriesCount(storyCount), Color(0xFFFFB35C), Modifier.weight(1f), onMyStories)
        }
    }
}

@Composable
private fun HubCard(icon: ImageVector, title: String, line: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.aspectRatio(0.86f)
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(TwilightPalette.navyLight, TwilightPalette.glassStrong)))
            .border(1.dp, accent.copy(alpha = 0.6f), cardShape)
            .semantics { role = Role.Button; contentDescription = title }
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)).border(1.dp, accent.copy(alpha = 0.7f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
        }
        Column {
            Text(title, style = TextStyle(color = TwilightPalette.ivory, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 21.sp), maxLines = 2)
            Text(line, style = TextStyle(color = accent, fontSize = 12.sp), modifier = Modifier.padding(top = 4.dp), maxLines = 2)
        }
    }
}

// ---------------------------------------------------------------- voices

/**
 * Up to [MAX_VOICES] recordings. [canRecord] is false for plans without voice cloning ([onUpgrade] then opens the
 * plans). [withConsent] wraps an action in the voice-cloning consent dialog. [onSync] backs new recordings up and
 * [onDelete] removes one from the phone and the server.
 */
@Composable
fun MyVoicesScreen(
    canRecord: Boolean,
    withConsent: (() -> Unit) -> Unit,
    onUpgrade: () -> Unit,
    onSync: suspend () -> Unit,
    onDelete: suspend (LocalVoiceRecording) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var voices by remember { mutableStateOf<List<LocalVoiceRecording>>(emptyList()) }
    var recording by remember { mutableStateOf(false) }
    var playingUri by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<LocalVoiceRecording?>(null) }
    var syncing by remember { mutableStateOf(false) }

    suspend fun reload() { voices = com.tamixa.platform.listLocalVoiceRecordings() }
    fun sync() {
        if (syncing) return
        scope.launch {
            syncing = true
            try { onSync() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                TamixaLog.w(TAG, "Voice backup failed", e)
            } finally { reload(); syncing = false }
        }
    }
    LaunchedEffect(Unit) { reload(); sync() }
    com.tamixa.platform.rememberLocalFileController(
        fileUri = playingUri,
        storyTitle = TwilightStrings.studioVoiceTitle(),
        storyTheme = "",
        scope = scope,
        onProgressChanged = { if (it >= 1f) playingUri = null },
    )
    if (recording) {
        com.tamixa.platform.FamilyVoiceRecordDialog(
            onDismiss = { recording = false },
            onRecordingComplete = { bytes ->
                recording = false
                scope.launch {
                    val saved = com.tamixa.platform.saveLocalVoiceRecording(bytes)
                    TamixaLog.i(TAG, "Voice ${if (saved != null) "saved" else "save failed"} (${bytes.size} bytes)")
                    reload()
                    if (saved != null) sync()
                }
            },
        )
    }
    toDelete?.let { v ->
        ConfirmDelete(TwilightStrings.studioDeleteVoice(), onConfirm = {
            toDelete = null
            if (playingUri == v.uri) playingUri = null
            scope.launch {
                try { onDelete(v) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                    TamixaLog.w(TAG, "Voice delete failed", e)
                }
                reload()
            }
        }, onDismiss = { toDelete = null })
    }

    StudioScaffold(TwilightStrings.studioVoiceTitle(), TwilightStrings.studioVoiceSubtitle(MAX_VOICES), onBack) {
        // Oldest first, so "குரல் 1" stays the same voice when more are added.
        val ordered = voices.sortedBy { it.createdAtMillis }
        ordered.forEachIndexed { i, v ->
            val playing = playingUri == v.uri
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).studioCard(playing).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(TwilightPalette.goldBright.copy(alpha = if (playing) 1f else 0.18f))
                        .semantics { role = Role.Button; contentDescription = TwilightStrings.studioPlayVoice() }
                        .clickable { playingUri = if (playing) null else v.uri },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null,
                        tint = if (playing) TwilightPalette.goldInk else TwilightPalette.goldBright,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(TwilightStrings.studioVoiceName(i + 1), style = TextStyle(color = TwilightPalette.ivory, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                    Text(
                        when {
                            v.backedUp -> TwilightStrings.studioSaved()
                            syncing -> TwilightStrings.studioSaving()
                            else -> TwilightStrings.studioOnPhoneOnly()
                        },
                        style = TextStyle(color = if (v.backedUp) TwilightPalette.aqua else TwilightPalette.mist, fontSize = 12.sp),
                    )
                }
                IconButton(onClick = { toDelete = v }) {
                    Icon(Icons.Filled.Delete, contentDescription = TwilightStrings.studioDeleteVoice(), tint = TwilightPalette.mist)
                }
            }
        }
        if (ordered.isEmpty()) {
            Text(
                TwilightStrings.studioNoVoices(),
                style = TextStyle(color = TwilightPalette.mist, fontSize = 13.sp),
                modifier = Modifier.padding(vertical = 18.dp).fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(8.dp))
        val full = voices.size >= MAX_VOICES
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GoldPill(
                if (full) TwilightStrings.studioVoicesFull(MAX_VOICES) else TwilightStrings.studioRecordVoice(),
                enabled = !full, icon = Icons.Filled.Mic,
            ) {
                if (canRecord) withConsent { recording = true } else onUpgrade()
            }
        }
    }
}

// ---------------------------------------------------------------- avatars

/** Up to [MAX_AVATARS] face photos; the chosen one is backed up as the narration avatar ([onSync]). */
@Composable
fun MyAvatarsScreen(
    canAdd: Boolean,
    onUpgrade: () -> Unit,
    onSync: suspend () -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var photos by remember { mutableStateOf<List<LocalAvatarImage>>(emptyList()) }
    var activeUri by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<LocalAvatarImage?>(null) }
    var syncing by remember { mutableStateOf(false) }

    suspend fun reload() {
        photos = com.tamixa.platform.listLocalAvatarImages()
        activeUri = com.tamixa.platform.getActiveLocalAvatarImageUri()
    }
    fun sync() {
        if (syncing) return
        scope.launch {
            syncing = true
            try { onSync() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                TamixaLog.w(TAG, "Avatar backup failed", e)
            } finally { reload(); syncing = false }
        }
    }
    LaunchedEffect(Unit) { reload() }
    val pick = com.tamixa.platform.rememberImagePickerLauncher { bytes, contentType ->
        if (bytes == null) return@rememberImagePickerLauncher
        scope.launch {
            val saved = com.tamixa.platform.saveLocalAvatarImage(bytes, contentType)
            if (saved != null) com.tamixa.platform.setActiveLocalAvatarImage(saved.uri)
            TamixaLog.i(TAG, "Avatar photo ${if (saved != null) "saved" else "save failed"} (${bytes.size} bytes)")
            reload()
            if (saved != null) sync()
        }
    }
    toDelete?.let { p ->
        ConfirmDelete(TwilightStrings.studioDeleteAvatar(), onConfirm = {
            toDelete = null
            scope.launch {
                com.tamixa.platform.deleteLocalAvatarImage(p.uri)
                reload()
                sync()
            }
        }, onDismiss = { toDelete = null })
    }

    StudioScaffold(TwilightStrings.studioAvatarTitle(), TwilightStrings.studioAvatarSubtitle(MAX_AVATARS), onBack) {
        val ordered = photos.sortedBy { it.createdAtMillis }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            for (slot in 0 until MAX_AVATARS) {
                val p = ordered.getOrNull(slot)
                val active = p != null && p.uri == activeUri
                Column(
                    Modifier.weight(1f).studioCard(active).padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (p != null) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            coil3.compose.AsyncImage(
                                model = p.uri,
                                contentDescription = TwilightStrings.studioAvatarName(slot + 1),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                    .semantics { role = Role.Button }
                                    .clickable {
                                        activeUri = p.uri
                                        scope.launch { com.tamixa.platform.setActiveLocalAvatarImage(p.uri); sync() }
                                    },
                            )
                            if (active) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TwilightPalette.goldBright, modifier = Modifier.padding(6.dp).size(24.dp))
                            }
                        }
                        Text(TwilightStrings.studioAvatarName(slot + 1), style = TextStyle(color = TwilightPalette.ivory, fontSize = 14.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(top = 8.dp))
                        Text(
                            when {
                                active && p.backedUp -> TwilightStrings.studioAvatarInUse()
                                active && syncing -> TwilightStrings.studioSaving()
                                active -> TwilightStrings.studioOnPhoneOnly()
                                else -> TwilightStrings.studioTapToUse()
                            },
                            style = TextStyle(color = if (active) TwilightPalette.goldBright else TwilightPalette.mist, fontSize = 11.sp),
                            textAlign = TextAlign.Center,
                        )
                        IconButton(onClick = { toDelete = p }) {
                            Icon(Icons.Filled.Delete, contentDescription = TwilightStrings.studioDeleteAvatar(), tint = TwilightPalette.mist)
                        }
                    } else {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                                .background(TwilightPalette.night.copy(alpha = 0.5f))
                                .border(1.dp, TwilightPalette.goldLine.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .semantics { role = Role.Button; contentDescription = TwilightStrings.studioAddPhoto() }
                                .clickable { if (canAdd) pick() else onUpgrade() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = TwilightPalette.goldBright, modifier = Modifier.size(34.dp))
                                Text(TwilightStrings.studioAddPhoto(), style = TextStyle(color = TwilightPalette.goldBright, fontSize = 12.sp))
                            }
                        }
                        Text(TwilightStrings.studioAvatarName(slot + 1), style = TextStyle(color = TwilightPalette.mist, fontSize = 14.sp), modifier = Modifier.padding(top = 8.dp, bottom = 14.dp))
                    }
                }
            }
        }
        Text(
            TwilightStrings.studioAvatarHint(),
            style = TextStyle(color = TwilightPalette.mist, fontSize = 12.sp, lineHeight = 17.sp),
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

// ---------------------------------------------------------------- created stories

@Composable
fun MyCreatedStoriesScreen(
    stories: List<Story>,
    apiBaseUrl: String?,
    onOpen: (Story) -> Unit,
    onCreateNew: () -> Unit,
    onBack: () -> Unit,
) {
    StudioScaffold(TwilightStrings.studioMyStoriesTitle(), TwilightStrings.studioStoriesCount(stories.size), onBack) {
        if (stories.isEmpty()) {
            Text(
                TwilightStrings.studioNoStories(),
                style = TextStyle(color = TwilightPalette.mist, fontSize = 13.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
        }
        stories.forEach { s ->
            val ready = s.status != StoryStatus.PENDING && s.status != StoryStatus.GENERATING
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp).studioCard()
                    .semantics { role = Role.Button }
                    .clickable { onOpen(s) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(TwilightPalette.navyMid)) {
                    StoryCoverImage(s, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = null)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        s.title?.takeIf { it.isNotBlank() } ?: s.theme,
                        style = TextStyle(color = TwilightPalette.ivory, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (ready) TwilightStrings.studioStoryMinutes(s.readingTimeMinutes.toInt().coerceAtLeast(1)) else TwilightStrings.studioStoryMaking(),
                        style = TextStyle(color = if (ready) TwilightPalette.mist else TwilightPalette.goldBright, fontSize = 12.sp),
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TwilightPalette.goldBright)
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GoldPill(TwilightStrings.studioCreateTitle(), icon = Icons.Filled.AutoAwesome, onClick = onCreateNew)
        }
    }
}
