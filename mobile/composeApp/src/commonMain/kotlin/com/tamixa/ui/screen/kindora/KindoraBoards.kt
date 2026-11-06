package com.tamixa.ui.screen.kindora

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.kindora.BudgetEngine
import com.tamixa.game.kindora.BudgetSpec
import com.tamixa.game.kindora.BudgetState
import com.tamixa.game.kindora.ChoiceEngine
import com.tamixa.game.kindora.ChoiceSpec
import com.tamixa.game.kindora.ChoiceState
import com.tamixa.game.kindora.FindEngine
import com.tamixa.game.kindora.FindScene
import com.tamixa.game.kindora.FindSpec
import com.tamixa.game.kindora.FindState
import com.tamixa.game.kindora.KindoraAge
import com.tamixa.game.kindora.KindoraFeedback
import com.tamixa.game.kindora.KindoraGame
import com.tamixa.game.kindora.KindoraPuzzle
import com.tamixa.game.kindora.KindoraState
import com.tamixa.game.kindora.MultiState
import com.tamixa.game.kindora.PathEngine
import com.tamixa.game.kindora.PathSpec
import com.tamixa.game.kindora.PathState
import com.tamixa.game.kindora.PlaceEngine
import com.tamixa.game.kindora.PlaceRule
import com.tamixa.game.kindora.PlaceSpec
import com.tamixa.game.kindora.PlaceState
import com.tamixa.game.kindora.RouteEngine
import com.tamixa.game.kindora.RouteSpec
import com.tamixa.game.kindora.RouteState
import com.tamixa.game.kindora.SequenceEngine
import com.tamixa.game.kindora.SequenceSpec
import com.tamixa.game.kindora.SequenceState
import com.tamixa.game.kindora.SimEngine
import com.tamixa.game.kindora.SimSpec
import com.tamixa.game.kindora.SimState
import com.tamixa.game.kindora.SortEngine
import com.tamixa.game.kindora.SortSpec
import com.tamixa.game.kindora.SortState
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.rhyme.catcher.GlassPanel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Draws the board for any Kindora puzzle and reports every action's new state and feedback. */
@Composable
internal fun PuzzleBoard(
    puzzle: KindoraPuzzle,
    state: KindoraState,
    age: KindoraAge,
    animate: Boolean,
    onResult: (KindoraState, KindoraFeedback) -> Unit,
) {
    when (puzzle) {
        is KindoraPuzzle.Sort -> SortBoard(puzzle.spec, puzzle.scene, state as SortState, age, animate) { t, b ->
            val (n, f) = SortEngine.drop(puzzle.spec, state, t, b); onResult(n, f); f
        }
        is KindoraPuzzle.Match -> MatchBoard(puzzle.spec, state as SortState, age) { t, b ->
            val (n, f) = SortEngine.drop(puzzle.spec, state, t, b); onResult(n, f); f
        }
        is KindoraPuzzle.Find -> (state as FindState).let { s ->
            FindBoard(puzzle.spec, s, age,
                onTap = { id -> FindEngine.tap(puzzle.spec, s, id).let { (n, f) -> onResult(n, f) } },
                onChoose = { i -> FindEngine.choose(puzzle.spec, s, i).let { (n, f) -> onResult(n, f) } },
                onClose = { onResult(FindEngine.close(s), KindoraFeedback.Info("Keep exploring!")) })
        }
        is KindoraPuzzle.Budget -> (state as BudgetState).let { s ->
            BudgetBoard(puzzle.spec, s,
                onToggle = { id -> BudgetEngine.toggle(puzzle.spec, s, id).let { (n, f) -> onResult(n, f) } },
                onCheck = { BudgetEngine.check(puzzle.spec, s).let { (n, f) -> onResult(n, f) } })
        }
        is KindoraPuzzle.Sequence -> (state as SequenceState).let { s ->
            SequenceBoard(puzzle.spec, s) { id -> SequenceEngine.tap(puzzle.spec, s, id).let { (n, f) -> onResult(n, f) } }
        }
        is KindoraPuzzle.Sim -> (state as SimState).let { s ->
            SimBoard(puzzle.spec, s,
                onAdjust = { id, d -> SimEngine.adjust(puzzle.spec, s, id, d).let { (n, f) -> onResult(n, f) } },
                onCheck = { SimEngine.check(puzzle.spec, s).let { (n, f) -> onResult(n, f) } })
        }
        is KindoraPuzzle.Choice -> (state as ChoiceState).let { s ->
            ChoiceBoard(puzzle.spec, s, age) { i -> ChoiceEngine.choose(puzzle.spec, s, i).let { (n, f) -> onResult(n, f) } }
        }
        is KindoraPuzzle.Route -> (state as RouteState).let { s ->
            RouteBoard(puzzle.spec, s, animate,
                onStep = { c -> RouteEngine.step(puzzle.spec, s, c).let { (n, f) -> onResult(n, f) } },
                onWait = { RouteEngine.wait(puzzle.spec, s).let { (n, f) -> onResult(n, f) } })
        }
        is KindoraPuzzle.Path -> (state as PathState).let { s ->
            PathBoard(puzzle.spec, s,
                onToggle = { c -> PathEngine.toggle(puzzle.spec, s, c).let { (n, f) -> onResult(n, f) } },
                onCheck = { PathEngine.check(puzzle.spec, s).let { (n, f) -> onResult(n, f) } })
        }
        is KindoraPuzzle.Place -> (state as PlaceState).let { s ->
            PlaceBoard(puzzle.spec, s,
                onSelect = { id -> PlaceEngine.select(puzzle.spec, s, id).let { (n, f) -> onResult(n, f) } },
                onCell = { c -> PlaceEngine.tapCell(puzzle.spec, s, c).let { (n, f) -> onResult(n, f) } },
                onCheck = { PlaceEngine.check(puzzle.spec, s).let { (n, f) -> onResult(n, f) } })
        }
        is KindoraPuzzle.Multi -> (state as MultiState).let { m ->
            val (title, inner) = puzzle.stages[m.stage]
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    puzzle.stages.indices.forEach { i ->
                        Box(Modifier.padding(end = 6.dp).size(12.dp).background(if (i < m.stage) KindoraPalette.leaf else if (i == m.stage) KindoraPalette.gold else Color.White.copy(alpha = 0.25f), CircleShape))
                    }
                    Text("Stage ${m.stage + 1} of ${puzzle.stages.size}: $title", color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold))
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    PuzzleBoard(inner, m.inner, age, animate) { innerState, feedback ->
                        val (next, f) = KindoraGame.advanceMulti(puzzle, m, innerState, feedback)
                        onResult(next, f)
                    }
                }
            }
        }
    }
}

// ======================================================================================================= helpers

@Composable
private fun CheckButton(label: String, onClick: () -> Unit) {
    Box(Modifier.widthIn(max = 520.dp).fillMaxWidth()) { Play3DButton(label, KindoraPlayStyle, onClick, showIcon = false) }
}

@Composable
private fun Chip(text: String, on: Boolean, accent: Color = KindoraPalette.leaf) {
    Text(
        text, color = Color.White, style = TextStyle(fontSize = ksp(12), fontWeight = FontWeight.Bold), maxLines = 1,
        modifier = Modifier.background(if (on) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f), RoundedCornerShape(50))
            .border(1.dp, if (on) accent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun rememberShakes(): Pair<MutableMap<String, Animatable<Float, AnimationVector1D>>, (String) -> Unit> {
    val shakes = remember { mutableStateMapOf<String, Animatable<Float, AnimationVector1D>>() }
    val scope = rememberCoroutineScope()
    return shakes to { key: String ->
        scope.launch { val a = shakes.getOrPut(key) { Animatable(0f) }; a.snapTo(0f); a.animateTo(1f, tween(450)) }
        Unit
    }
}

/** A tappable card used by most boards. */
@Composable
private fun OptionCard(
    emoji: String, label: String, modifier: Modifier = Modifier, detail: String? = null, selected: Boolean = false,
    accent: Color = KindoraPalette.cyan, dim: Boolean = false, shake: Float = 0f, onClick: () -> Unit,
) {
    Row(
        modifier
            .graphicsLayer { translationX = shakeOffset(shake, 18f); alpha = if (dim) 0.45f else 1f }
            .background(if (selected) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label + (detail?.let { ", $it" } ?: "") + if (selected) ", selected" else "" }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 26.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Bold, lineHeight = ksp(18)))
            detail?.let { Text(it, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(12))) }
        }
    }
}

// ======================================================================================================= MATCH

/** Two columns: tap a thing on the left, then its partner on the right. Matched pairs show their partner. */
@Composable
private fun MatchBoard(spec: SortSpec, state: SortState, age: KindoraAge, onMatch: (String, String) -> KindoraFeedback) {
    var selected by remember { mutableStateOf<String?>(null) }
    val (shakes, shake) = rememberShakes()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tap one on the left, then its match on the right.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                spec.tokens.forEach { t ->
                    val matched = state.placed[t.id]?.let { b -> spec.bins.first { it.id == b } }
                    OptionCard(
                        t.emoji, t.label, Modifier.fillMaxWidth(),
                        detail = matched?.let { "✓ ${it.emoji} ${it.label}" },
                        selected = selected == t.id, accent = if (matched != null) KindoraPalette.leaf else KindoraPalette.gold,
                        shake = shakes[t.id]?.value ?: 0f,
                    ) { if (matched == null) selected = if (selected == t.id) null else t.id }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                spec.bins.forEach { b ->
                    val used = state.placed.values.contains(b.id)
                    OptionCard(b.emoji, b.label, Modifier.fillMaxWidth(), accent = Color(b.colorArgb), selected = used, dim = selected == null && !used) {
                        val t = selected ?: return@OptionCard
                        val f = onMatch(t, b.id)
                        if (f is KindoraFeedback.Incorrect) shake(t)
                        selected = null
                    }
                }
            }
        }
        if (age == KindoraAge.TODDLER) Spacer(Modifier.height(20.dp))
    }
}

// ======================================================================================================= FIND

@Composable
private fun FindBoard(spec: FindSpec, state: FindState, age: KindoraAge, onTap: (String) -> Unit, onChoose: (Int) -> Unit, onClose: () -> Unit) {
    val big = age == KindoraAge.TODDLER
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.15f), RoundedCornerShape(24.dp))) {
            Canvas(Modifier.matchParentSize()) { if (spec.scene == FindScene.BEDROOM) drawBedroom() else drawHouse() }
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            spec.spots.forEach { spot ->
                val hiddenNow = spot.hidden && spot.id !in state.discovered
                val done = spot.id in state.resolved
                val size = if (big) 76.dp else if (hiddenNow) 40.dp else 58.dp
                val px = with(density) { size.toPx() }
                Box(
                    Modifier
                        .offset { IntOffset((spot.x * w - px / 2).coerceIn(0f, w - px).roundToInt(), (spot.y * h - px / 2).coerceIn(0f, h - px).roundToInt()) }
                        .size(size)
                        .graphicsLayer { alpha = if (hiddenNow) 0.4f else 1f }
                        .background(if (done) KindoraPalette.leaf.copy(alpha = 0.5f) else Color.White.copy(alpha = if (hiddenNow) 0.15f else 0.85f), CircleShape)
                        .border(if (state.open == spot.id) 3.dp else 1.5.dp, if (state.open == spot.id) KindoraPalette.gold else if (done) KindoraPalette.leaf else Color.White, CircleShape)
                        .clickable(role = Role.Button) { onTap(spot.id) }
                        .semantics { contentDescription = if (hiddenNow) "Something hidden" else spot.label + if (done) ", done" else "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(spot.emoji, fontSize = (size.value * 0.5f).sp)
                    if (done) Text("✓", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.TopEnd))
                }
            }
        }
        // Choices for the open thing.
        val open = spec.spots.firstOrNull { it.id == state.open }
        if (open != null) {
            GlassPanel(Modifier.align(Alignment.BottomCenter).padding(8.dp).fillMaxWidth(), glow = KindoraPalette.gold, corner = 22.dp) {
                Column(Modifier.background(KindoraPalette.navy.copy(alpha = 0.92f)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(open.emoji, fontSize = 30.sp)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(open.label, color = Color.White, style = TextStyle(fontSize = ksp(15), fontWeight = FontWeight.ExtraBold))
                            Text(spec.question, color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(13), fontWeight = FontWeight.Bold))
                        }
                        Text("✕", color = Color.White, fontSize = 22.sp, modifier = Modifier.clickable(role = Role.Button, onClick = onClose).semantics { contentDescription = "Close" }.padding(8.dp))
                    }
                    open.options.forEachIndexed { i, o -> OptionCard(o.emoji, o.label, Modifier.fillMaxWidth()) { onChoose(i) } }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBedroom() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6D28D9).copy(alpha = 0.55f), Color(0xFF4C1D95).copy(alpha = 0.55f)), 0f, h * 0.65f), size = Size(w, h * 0.65f))
    drawRect(Color(0xFF92400E).copy(alpha = 0.75f), topLeft = Offset(0f, h * 0.65f), size = Size(w, h * 0.35f))
    for (i in 0..6) drawLine(Color.Black.copy(alpha = 0.15f), Offset(i * w / 6f, h * 0.65f), Offset(i * w / 6f, h), strokeWidth = 3f)
    // window, bed, shelf, wardrobe
    drawRoundRect(Color(0xFF93C5FD), topLeft = Offset(w * 0.38f, h * 0.08f), size = Size(w * 0.24f, h * 0.2f), cornerRadius = CornerRadius(8f))
    drawLine(Color.White, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, h * 0.28f), strokeWidth = 4f)
    drawRoundRect(Color(0xFFF472B6), topLeft = Offset(w * 0.05f, h * 0.55f), size = Size(w * 0.36f, h * 0.14f), cornerRadius = CornerRadius(14f))
    drawRoundRect(Color.White, topLeft = Offset(w * 0.07f, h * 0.52f), size = Size(w * 0.1f, h * 0.06f), cornerRadius = CornerRadius(10f))
    drawRect(Color(0xFF78350F), topLeft = Offset(w * 0.68f, h * 0.14f), size = Size(w * 0.26f, h * 0.025f))
    drawRect(Color(0xFF78350F), topLeft = Offset(w * 0.68f, h * 0.3f), size = Size(w * 0.26f, h * 0.025f))
    drawRoundRect(Color(0xFFB45309), topLeft = Offset(w * 0.72f, h * 0.4f), size = Size(w * 0.22f, h * 0.3f), cornerRadius = CornerRadius(6f))
    drawLine(Color(0xFF78350F), Offset(w * 0.83f, h * 0.4f), Offset(w * 0.83f, h * 0.7f), strokeWidth = 3f)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHouse() {
    val w = size.width
    val h = size.height
    val rooms = listOf(Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFFF472B6))
    val labels = 2
    for (r in 0 until 2) for (c in 0 until labels) {
        drawRoundRect(rooms[r * 2 + c].copy(alpha = 0.32f), topLeft = Offset(w * (0.02f + c * 0.49f), h * (0.02f + r * 0.49f)), size = Size(w * 0.47f, h * 0.47f), cornerRadius = CornerRadius(18f))
    }
    drawLine(Color.White.copy(alpha = 0.4f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 4f)
    drawLine(Color.White.copy(alpha = 0.4f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 4f)
}

// ======================================================================================================= BUDGET

@Composable
private fun BudgetBoard(spec: BudgetSpec, state: BudgetState, onToggle: (String) -> Unit, onCheck: () -> Unit) {
    val total = BudgetEngine.total(spec, state)
    val covered = BudgetEngine.covered(spec, state)
    val over = total > spec.limit
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassPanel(Modifier.fillMaxWidth(), glow = if (over) KindoraPalette.coral else KindoraPalette.leaf) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${spec.limitLabel}: ", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(14)))
                    Text("$total / ${spec.limit} ${spec.unit}", color = if (over) KindoraPalette.coral else KindoraPalette.leaf, style = TextStyle(fontSize = ksp(18), fontWeight = FontWeight.Black))
                }
                Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                    drawRoundRect(Color.White.copy(alpha = 0.12f), cornerRadius = CornerRadius(12f))
                    val f = (total / (spec.limit * 1.5f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    drawRoundRect(if (over) KindoraPalette.coral else KindoraPalette.leaf, size = Size(size.width * f, size.height), cornerRadius = CornerRadius(12f))
                    val lx = size.width / 1.5f
                    drawLine(Color.White, Offset(lx, -4f), Offset(lx, size.height + 4f), strokeWidth = 3f)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    spec.needs.forEach { n -> Chip("${if (n.id in covered) "✓" else "○"} ${n.emoji} ${n.label}", n.id in covered) }
                }
            }
        }
        spec.options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { o ->
                    val on = o.id in state.selected
                    OptionCard(
                        o.emoji, o.label, Modifier.weight(1f),
                        detail = (if (spec.switchMode) (if (on) "ON · " else "OFF · ") else "") + "${o.cost} ${spec.unit}",
                        selected = on, accent = if (spec.switchMode) KindoraPalette.gold else KindoraPalette.cyan,
                    ) { onToggle(o.id) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        CheckButton(if (spec.switchMode) "Check the energy" else "Check my list", onCheck)
        Spacer(Modifier.height(8.dp))
    }
}

// ======================================================================================================= SEQUENCE

@Composable
private fun SequenceBoard(spec: SequenceSpec, state: SequenceState, onTap: (String) -> Unit) {
    val (shakes, shake) = rememberShakes()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        spec.steps.forEachIndexed { i, _ ->
            val placed = state.placed.getOrNull(i)?.let { id -> spec.steps.first { it.id == id } }
            Row(
                Modifier.fillMaxWidth()
                    .background(if (placed != null) KindoraPalette.leaf.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                    .border(if (i == state.placed.size) 2.dp else 1.dp, if (i == state.placed.size) KindoraPalette.gold else Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${i + 1}", color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(18), fontWeight = FontWeight.Black), modifier = Modifier.width(28.dp))
                Text(placed?.let { "${it.emoji}  ${it.label}" } ?: if (i == state.placed.size) "Which step comes next?" else "…", color = if (placed != null) Color.White else KindoraPalette.textSoft,
                    style = TextStyle(fontSize = ksp(14), fontWeight = if (placed != null) FontWeight.Bold else FontWeight.Normal))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Step cards", color = KindoraPalette.cyan, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold))
        SequenceEngine.deck(spec).filter { it.id !in state.placed }.forEach { step ->
            OptionCard(step.emoji, step.label, Modifier.fillMaxWidth(), shake = shakes[step.id]?.value ?: 0f) {
                val expected = spec.steps.getOrNull(state.placed.size)
                if (expected?.id != step.id) shake(step.id)
                onTap(step.id)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ======================================================================================================= SIMULATION

@Composable
private fun SimBoard(spec: SimSpec, state: SimState, onAdjust: (String, Int) -> Unit, onCheck: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.cyan) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                spec.meters.forEach { m ->
                    val v = SimEngine.meter(spec, state, m)
                    val ok = v in m.targetMin..m.targetMax
                    Column(Modifier.semantics { contentDescription = "${m.label}: $v, healthy from ${m.targetMin} to ${m.targetMax}" }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${m.emoji} ${m.label}", color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                            Text(if (ok) "✓ $v" else "$v", color = if (ok) KindoraPalette.leaf else KindoraPalette.orange, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Black))
                        }
                        Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                            val scale = m.scaleMax.toFloat().coerceAtLeast(1f)
                            drawRoundRect(Color.White.copy(alpha = 0.1f), cornerRadius = CornerRadius(14f))
                            val zx = size.width * (m.targetMin / scale).coerceIn(0f, 1f)
                            val zw = size.width * ((m.targetMax - m.targetMin) / scale).coerceIn(0f, 1f)
                            drawRoundRect(KindoraPalette.leaf.copy(alpha = 0.3f), topLeft = Offset(zx, 0f), size = Size(zw.coerceAtMost(size.width - zx), size.height), cornerRadius = CornerRadius(8f))
                            val f = (v / scale).coerceIn(0f, 1f)
                            drawCircle(if (ok) KindoraPalette.leaf else KindoraPalette.orange, size.height * 0.6f, Offset(size.width * f, size.height / 2))
                            drawCircle(Color.White, size.height * 0.6f, Offset(size.width * f, size.height / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
                        }
                    }
                }
            }
        }
        spec.controls.forEach { c ->
            val v = state.values[c.id] ?: c.initial
            Row(
                Modifier.fillMaxWidth().background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(c.emoji, fontSize = 26.sp)
                Spacer(Modifier.width(8.dp))
                Text(c.label, color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                StepButton("−", "Less ${c.label}") { onAdjust(c.id, -1) }
                Text("$v", color = Color.White, style = TextStyle(fontSize = ksp(18), fontWeight = FontWeight.Black), textAlign = TextAlign.Center, modifier = Modifier.width(40.dp))
                StepButton("+", "More ${c.label}") { onAdjust(c.id, 1) }
            }
        }
        CheckButton(spec.checkLabel, onCheck)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StepButton(text: String, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).background(Brush.verticalGradient(listOf(Color(0xFFA5F3FC), Color(0xFF06B6D4))), CircleShape)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black) }
}

// ======================================================================================================= CHOICE

@Composable
private fun ChoiceBoard(spec: ChoiceSpec, state: ChoiceState, age: KindoraAge, onChoose: (Int) -> Unit) {
    val scene = spec.scene(state.current)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.violet, corner = 24.dp) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(scene.emoji, fontSize = 40.sp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(scene.title, color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(16), fontWeight = FontWeight.ExtraBold))
                        Text("Part ${state.done.size + 1}", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(12)))
                    }
                }
                Text(scene.prompt, color = Color.White, style = TextStyle(fontSize = ksp(17), fontWeight = FontWeight.Bold, lineHeight = ksp(23)))
                if (scene.clues.isNotEmpty()) {
                    Text("🔎 Clues", color = KindoraPalette.cyan, style = TextStyle(fontSize = ksp(13), fontWeight = FontWeight.ExtraBold))
                    scene.clues.forEach { Text("• $it", color = Color.White, style = TextStyle(fontSize = ksp(14), lineHeight = ksp(19))) }
                }
            }
        }
        scene.options.forEachIndexed { i, o ->
            val wrong = i in state.wrongPicks
            OptionCard(if (wrong) "✗" else "👉", o.text, Modifier.fillMaxWidth(), dim = wrong, accent = KindoraPalette.violet) { if (!wrong) onChoose(i) }
        }
        if (age == KindoraAge.TODDLER) Text("Grown-ups: read the story and choices aloud together.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(12)))
        Spacer(Modifier.height(8.dp))
    }
}

// ======================================================================================================= ROUTE

@Composable
private fun RouteBoard(spec: RouteSpec, state: RouteState, animate: Boolean, onStep: (Int) -> Unit, onWait: () -> Unit) {
    val green = RouteEngine.green(spec, state)
    val hasSignal = spec.rows.any { 's' in it }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Tap the square next to Pip to walk. Reach the 📚 library safely!", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)), textAlign = TextAlign.Center)
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().aspectRatio(spec.width / spec.height.toFloat())) {
            for (y in 0 until spec.height) Row(Modifier.weight(1f)) {
                for (x in 0 until spec.width) {
                    val i = y * spec.width + x
                    val c = spec.at(i)
                    val onPath = i in state.path
                    // Footpaths are light stone (safe), roads dark asphalt with a yellow line (danger).
                    val bg = when (c) {
                        '#' -> Color(0xFF1F2937)
                        '=' -> Color(0xFF1F2937)
                        's' -> Color(0xFF1F2937)
                        'B' -> Color(0xFF7C3AED).copy(alpha = 0.7f)
                        'T' -> Color(0xFF15803D)
                        'G' -> Color(0xFFFBBF24)
                        else -> if (onPath) Color(0xFFA7F3D0) else Color(0xFFD6C7A1)
                    }
                    Box(
                        Modifier.weight(1f).fillMaxSize().padding(1.dp).background(bg, RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { onStep(i) }
                            .semantics { contentDescription = cellName(c) + if (i == state.position) ", Pip is here" else "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (c == '#') Canvas(Modifier.fillMaxSize()) { drawLine(Color(0xFFFACC15), Offset(size.width * 0.15f, size.height / 2), Offset(size.width * 0.45f, size.height / 2), strokeWidth = 5f); drawLine(Color(0xFFFACC15), Offset(size.width * 0.6f, size.height / 2), Offset(size.width * 0.9f, size.height / 2), strokeWidth = 5f) }
                        if (c == '=') Canvas(Modifier.fillMaxSize()) { for (k in 0 until 4) drawRect(Color.White, topLeft = Offset(size.width * (0.1f + k * 0.22f), size.height * 0.15f), size = Size(size.width * 0.1f, size.height * 0.7f)) }
                        if (c == 's') Text(if (green) "🟢" else "🔴", fontSize = 16.sp)
                        when (c) { 'B' -> Text("🏢", fontSize = 18.sp); 'T' -> Text("🌳", fontSize = 18.sp); 'G' -> Text("📚", fontSize = 18.sp); else -> Unit }
                        if (i == state.position) Pip(PipMood.Helping, 40.dp, animate)
                    }
                }
            }
        }
        if (hasSignal) Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (green) "🚶 Walking light: GREEN" else "✋ Walking light: RED", color = if (green) KindoraPalette.leaf else KindoraPalette.coral, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width(130.dp)) { Play3DButton("⏳ Wait", KindoraCyanStyle, onWait, showIcon = false) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun cellName(c: Char) = when (c) {
    '#' -> "Road"; '=' -> "Zebra crossing"; 's' -> "Traffic signal crossing"; 'B' -> "Building"; 'T' -> "Trees"; 'G' -> "Library"; 'S' -> "Start"; else -> "Footpath"
}

// ======================================================================================================= PATH

@Composable
private fun PathBoard(spec: PathSpec, state: PathState, onToggle: (Int) -> Unit, onCheck: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Tap squares to lay water channels from the 🛢️ tank to every 🥬 bed.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)), textAlign = TextAlign.Center)
        spec.maxPieces?.let { Chip("Channel pieces: ${state.pipes.size}/$it", state.pipes.size <= it, KindoraPalette.cyan) }
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().aspectRatio(spec.width / spec.height.toFloat())) {
            for (y in 0 until spec.height) Row(Modifier.weight(1f)) {
                for (x in 0 until spec.width) {
                    val i = y * spec.width + x
                    val c = spec.at(i)
                    val pipe = i in state.pipes
                    val wet = i in state.wet
                    val bg = when {
                        c == 'R' -> Color(0xFF57534E)
                        c == 'T' -> Color(0xFF0EA5E9)
                        c == 'B' -> if (wet) Color(0xFF16A34A) else Color(0xFF854D0E)
                        pipe -> if (wet) Color(0xFF38BDF8) else Color(0xFF7DD3FC).copy(alpha = 0.7f)
                        else -> Color(0xFF65A30D).copy(alpha = 0.35f)
                    }
                    Box(
                        Modifier.weight(1f).fillMaxSize().padding(2.dp).background(bg, RoundedCornerShape(8.dp))
                            .border(if (pipe) 2.dp else 0.dp, Color.White.copy(alpha = if (pipe) 0.7f else 0f), RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { onToggle(i) }
                            .semantics { contentDescription = when { c == 'R' -> "Rock"; c == 'T' -> "Water tank"; c == 'B' -> "Garden bed" + if (wet) ", watered" else ", dry"; pipe -> "Channel"; else -> "Ground" } },
                        contentAlignment = Alignment.Center,
                    ) {
                        when { c == 'R' -> Text("🪨", fontSize = 18.sp); c == 'T' -> Text("🛢️", fontSize = 18.sp); c == 'B' -> Text(if (wet) "🥬" else "🟫", fontSize = 18.sp); pipe -> Text("💧", fontSize = 14.sp) }
                    }
                }
            }
        }
        CheckButton("Open the tank 💧", onCheck)
        Spacer(Modifier.height(8.dp))
    }
}

// ======================================================================================================= PLACE

@Composable
private fun PlaceBoard(spec: PlaceSpec, state: PlaceState, onSelect: (String) -> Unit, onCell: (Int) -> Unit, onCheck: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Choose from the tray, then tap a square. Tap a placed piece to pick it up.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)), textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spec.palette.forEach { item ->
                val on = state.selected == item.id
                Column(
                    Modifier.width(78.dp)
                        .background(if (on) KindoraPalette.gold.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                        .border(if (on) 2.dp else 1.dp, if (on) KindoraPalette.gold else Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { onSelect(item.id) }
                        .semantics { contentDescription = item.label + if (on) ", selected" else "" }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(item.emoji, fontSize = 28.sp)
                    Text(item.label, color = Color.White, style = TextStyle(fontSize = ksp(11), fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
        Column(Modifier.widthIn(max = (spec.cols * 84).dp).fillMaxWidth().aspectRatio(spec.cols / spec.rows.toFloat())) {
            for (y in 0 until spec.rows) Row(Modifier.weight(1f)) {
                for (x in 0 until spec.cols) {
                    val i = y * spec.cols + x
                    val item = state.cells[i]?.let { id -> spec.palette.first { it.id == id } }
                    Box(
                        Modifier.weight(1f).fillMaxSize().padding(3.dp)
                            .background(if (item != null) Color(0xFF166534).copy(alpha = 0.6f) else Color(0xFF65A30D).copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .border(1.5.dp, if (state.selected != null && item == null) KindoraPalette.gold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { onCell(i) }
                            .semantics { contentDescription = item?.label ?: "Empty square" },
                        contentAlignment = Alignment.Center,
                    ) { item?.let { Text(it.emoji, fontSize = 28.sp) } }
                }
            }
        }
        GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.leaf) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Checklist", color = KindoraPalette.leaf, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold))
                spec.rules.forEach { r ->
                    val met = PlaceEngine.ruleMet(spec, state, r)
                    val show = met && (r is PlaceRule.Need || r is PlaceRule.Next || state.cells.isNotEmpty())
                    Text("${if (show) "✅" else "⬜"} ${r.label}", color = Color.White, style = TextStyle(fontSize = ksp(13)))
                }
            }
        }
        CheckButton("Check my design", onCheck)
        Spacer(Modifier.height(8.dp))
    }
}
