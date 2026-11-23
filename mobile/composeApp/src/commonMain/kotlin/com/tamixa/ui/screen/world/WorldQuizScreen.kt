package com.tamixa.ui.screen.world

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.platform.speakPlainText
import com.tamixa.platform.stopPlainTextSpeech
import com.tamixa.ui.strings.WorldStrings
import com.tamixa.world.Continent
import com.tamixa.world.WorldQuestion
import com.tamixa.world.WorldQuizRepository
import kotlinx.coroutines.launch

private val Night = Color(0xFF0B1430)
private val Night2 = Color(0xFF1A2A58)
private val Gold = Color(0xFFE9C46A)
private val Paper = Color(0xFFFBF4E2)
private val Ink = Color(0xFF3B2A12)
private val AnswerInk = Color(0xFF1F6B45)
private val Muted = Color(0xFFA3B3D4)

/**
 * One continent's question-and-answer cards to read (no quiz, no score): swipe or use Previous / Next; each card can
 * be read aloud. Opens at the first unread card; how far the child has read is saved and shown on the globe.
 */
@Composable
fun WorldQuizScreen(continentId: String, repository: WorldQuizRepository, onBack: () -> Unit) {
    val continent = Continent.byId(continentId)
    val lang = WorldStrings.lang
    var cards by remember { mutableStateOf<List<WorldQuestion>?>(null) }
    var startAt by remember { mutableStateOf(0) }
    LaunchedEffect(continent) {
        val list = continent?.let { repository.questions(it) }.orEmpty()
        val read = continent?.let { repository.loadProgress().readFor(it) } ?: 0
        // Continue where the child stopped; after finishing, start again from the first card.
        startAt = if (read in 1 until list.size) read else 0
        cards = list
    }
    DisposableEffect(Unit) { onDispose { stopPlainTextSpeech() } }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Night2)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, WorldStrings.back(), tint = Color.White) }
                Text(continent?.name(lang) ?: WorldStrings.title(), color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
            val list = cards
            when {
                list == null -> Text(WorldStrings.loading(), color = Muted, modifier = Modifier.padding(24.dp))
                continent == null || list.isEmpty() -> Text(WorldStrings.comingSoon(), color = Muted, fontSize = 18.sp, modifier = Modifier.padding(24.dp))
                else -> CardPager(continent, list, startAt, lang, repository, onBack)
            }
        }
    }
}

@Composable
private fun CardPager(
    continent: Continent,
    cards: List<WorldQuestion>,
    startAt: Int,
    lang: String,
    repository: WorldQuizRepository,
    onDone: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = startAt) { cards.size }
    val scope = rememberCoroutineScope()
    // Save how far the child has read; a soft page swish when the card changes.
    LaunchedEffect(pager) {
        var first = true
        snapshotFlow { pager.currentPage }.collect { page ->
            stopPlainTextSpeech()
            if (!first) MemorySound.play(MemoryTone.PageTurn)
            first = false
            repository.saveRead(continent, page + 1)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(WorldStrings.cardOf(pager.currentPage + 1, cards.size), color = Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { (pager.currentPage + 1) / cards.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Gold, trackColor = Color.White.copy(alpha = 0.12f),
            )
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), pageSpacing = 12.dp) { page ->
            QaCard(cards[page], lang)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                enabled = pager.currentPage > 0,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp),
            ) { Text(WorldStrings.previous(), color = if (pager.currentPage > 0) Color.White else Muted, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            val last = pager.currentPage == cards.size - 1
            Button(
                onClick = {
                    if (last) {
                        MemorySound.play(MemoryTone.Complete)
                        onDone()
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Color(0xFF2A1B05)),
            ) { Text(if (last) WorldStrings.done() else WorldStrings.next(), fontSize = 17.sp, fontWeight = FontWeight.Black) }
        }
    }
}

/** A cream "book page" card: the question, then the answer and a short explanation. */
@Composable
private fun QaCard(card: WorldQuestion, lang: String) {
    val question = card.q.resolve(lang)
    val answer = card.options.getOrNull(card.answer)?.resolve(lang).orEmpty()
    val explain = card.explain.resolve(lang)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Paper, RoundedCornerShape(22.dp))
                .border(2.dp, Gold, RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(WorldStrings.questionLabel(), color = Ink.copy(alpha = 0.6f), fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { speakPlainText("$question. ${WorldStrings.answerLabel()} $answer. $explain", lang) }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, WorldStrings.readAloud(), tint = Ink)
                }
            }
            Text(question, color = Ink, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold)
            HorizontalDivider(color = Gold, thickness = 1.5.dp)
            Text(WorldStrings.answerLabel(), color = Ink.copy(alpha = 0.6f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(answer, color = AnswerInk, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(explain, color = Ink, fontSize = 17.sp, lineHeight = 25.sp)
        }
        Spacer(Modifier.height(12.dp))
    }
}
