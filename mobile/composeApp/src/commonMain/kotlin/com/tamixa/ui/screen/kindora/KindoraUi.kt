package com.tamixa.ui.screen.kindora

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.game.kindora.KindoraAge
import com.tamixa.game.kindora.KindoraCatalog
import com.tamixa.game.kindora.KindoraLevels
import com.tamixa.game.kindora.KindoraProgressStore
import com.tamixa.game.kindora.KindoraSave
import com.tamixa.game.kindora.KindoraSettings
import com.tamixa.game.memory.MemorySound
import com.tamixa.game.memory.MemoryTone
import com.tamixa.platform.speakPlainText
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.screen.puzzle.GlowProgressBar
import com.tamixa.ui.screen.puzzle.Play3DButton
import com.tamixa.ui.screen.rhyme.catcher.GlassPanel
import com.tamixa.ui.screen.rhyme.catcher.Stars
import kotlinx.coroutines.launch

// ======================================================================================================= shared

/** Text scale for the "easier reading" setting. */
internal val LocalKindoraTextScale = compositionLocalOf { 1f }

@Composable
internal fun ksp(value: Int): TextUnit = (value * LocalKindoraTextScale.current).sp

/** Animations run unless the device or the game's own setting asks for reduced motion. */
@Composable
internal fun kindoraAnimate(settings: KindoraSettings): Boolean = !settings.reducedMotion && !platformIsReduceMotionEnabled()

internal fun playSfx(settings: KindoraSettings, tone: MemoryTone) { if (settings.soundEffects) MemorySound.play(tone) }

internal fun narrate(settings: KindoraSettings, text: String) { if (settings.narration && text.isNotBlank()) speakPlainText(text, "en") }

/** The frame of every Kindora screen: night sky, safe areas, scaled text. */
@Composable
internal fun KindoraFrame(settings: KindoraSettings, world: Int? = null, content: @Composable BoxScope.() -> Unit) {
    CompositionLocalProvider(LocalKindoraTextScale provides if (settings.largeText) 1.18f else 1f) {
        Box(Modifier.fillMaxSize().background(KindoraPalette.navyDeep)) {
            KindoraSky(kindoraAnimate(settings), world = world)
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), content = content)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RoundButton(description: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick, shape = CircleShape, color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
    ) { Box(contentAlignment = Alignment.Center) { content() } }
}

@Composable
internal fun KindoraTopBar(title: String, onBack: () -> Unit, backLabel: String = "Back", actions: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(backLabel, onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
        Spacer(Modifier.width(12.dp))
        Text(title, color = Color.White, style = TextStyle(fontSize = ksp(19), fontWeight = FontWeight.ExtraBold), maxLines = 1, modifier = Modifier.weight(1f).semantics { heading() })
        actions()
    }
}

/** Pip with a speech bubble. */
@Composable
internal fun PipSays(
    mood: PipMood,
    text: String,
    animate: Boolean,
    modifier: Modifier = Modifier,
    pipSize: Dp = 84.dp,
    cosmetics: List<Int> = emptyList(),
    accent: Color = KindoraPalette.cyan,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Pip(mood, pipSize, animate, cosmetics = cosmetics)
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.weight(1f)
                .background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp))
                .border(2.dp, accent, RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { this.contentDescription = "Pip says: $text" },
        ) {
            Text(text, color = Color(0xFF1E1B4B), style = TextStyle(fontSize = ksp(16), lineHeight = ksp(22), fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
internal fun StatTile(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp)).border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp)).padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = accent, style = TextStyle(fontSize = ksp(20), fontWeight = FontWeight.ExtraBold), maxLines = 1)
        Text(label, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(11), fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center, maxLines = 2)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingRow(label: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color.White, style = TextStyle(fontSize = ksp(16), fontWeight = FontWeight.Bold))
            Text(detail, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = KindoraPalette.leaf, checkedThumbColor = Color.White),
        )
    }
}

/** Parent-assisted age choice; changes the real puzzle configuration. */
@Composable
internal fun AgePicker(selected: KindoraAge?, onPick: (KindoraAge) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KindoraAge.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { age ->
                    val on = age == selected
                    Column(
                        Modifier.weight(1f)
                            .background(if (on) KindoraPalette.violet.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                            .border(if (on) 2.dp else 1.dp, if (on) Color.White else Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .clickable(role = Role.RadioButton) { onPick(age) }
                            .padding(10.dp),
                    ) {
                        Text(age.label, color = Color.White, style = TextStyle(fontSize = ksp(15), fontWeight = FontWeight.ExtraBold))
                        Text(age.modeName, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(12)))
                    }
                }
            }
        }
    }
}

// ======================================================================================================= facts

/** Short, sourced nature facts for Earth taps (not repeated until all are seen). */
internal data class NatureFact(val id: String, val text: String, val source: String)

internal val NatureFacts = listOf(
    NatureFact("water71", "About 71% of Earth's surface is covered by water.", "U.S. Geological Survey"),
    NatureFact("ocean-oxygen", "At least half of the oxygen we breathe comes from the ocean, made by tiny plants called plankton.", "NOAA"),
    NatureFact("glass", "Glass can be recycled again and again without losing quality.", "U.S. Environmental Protection Agency"),
    NatureFact("bees", "Bees and other pollinators help grow many of the fruits and vegetables we eat.", "Food and Agriculture Organization (FAO)"),
    NatureFact("drip", "A tap that drips once a second can waste more than 11,000 litres of water in a year.", "U.S. EPA WaterSense"),
    NatureFact("compost", "Food scraps and leaves can be composted into rich soil that helps plants grow.", "U.S. Environmental Protection Agency"),
    NatureFact("trees", "Trees take in carbon dioxide from the air and give out oxygen.", "U.S. Forest Service"),
    NatureFact("coral", "Coral reefs cover less than 1% of the ocean floor but are home to about a quarter of all ocean species.", "NOAA"),
)

// ======================================================================================================= Home

/** Kindora landing: Pip, Earth, title, live progress from saved data, Play and settings. */
@Composable
fun KindoraHomeScreen(
    store: KindoraProgressStore,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onContinueLevel: (Int) -> Unit,
    onSettings: () -> Unit,
) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    val scope = rememberCoroutineScope()
    val animate = kindoraAnimate(save.settings)
    var mood by remember { mutableStateOf(PipMood.Happy) }
    var line by remember { mutableStateOf("Hi! I'm Pip. Help me make the world wonderful!") }

    KindoraFrame(save.settings) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton("Back to Tamixa", onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White) }
                Spacer(Modifier.weight(1f))
                RoundButton(if (save.settings.soundEffects) "Sound on — tap to mute" else "Sound off — tap to unmute", {
                    scope.launch { store.setSettings(save.settings.copy(soundEffects = !save.settings.soundEffects)) }
                }) { Icon(if (save.settings.soundEffects) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff, null, tint = Color.White) }
                Spacer(Modifier.width(8.dp))
                RoundButton("Settings", onSettings) { Icon(Icons.Filled.Settings, null, tint = Color.White) }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.widthIn(max = 520.dp).fillMaxWidth().height(250.dp)) {
                    GlowingEarth(120.dp, animate, Modifier.align(Alignment.TopEnd), onTap = {
                        val fresh = NatureFacts.firstOrNull { it.id !in save.seenFacts } ?: NatureFacts[(save.seenFacts.size) % NatureFacts.size]
                        mood = PipMood.Discovering
                        line = "${fresh.text} (Source: ${fresh.source})"
                        playSfx(save.settings, MemoryTone.Flip)
                        narrate(save.settings, fresh.text)
                        scope.launch { store.markFactSeen(fresh.id) }
                    })
                    Pip(
                        mood, 200.dp, animate, Modifier.align(Alignment.BottomCenter), cosmetics = save.cosmetics,
                        onTap = {
                            val (m, l) = listOf(
                                PipMood.Excited to "Beep boop! Every helpful choice makes the world brighter!",
                                PipMood.Celebrating to "Woo-hoo! Let's go on an adventure!",
                                PipMood.Curious to "I wonder what we'll discover today…",
                                PipMood.Helping to "I love helping. Do you?",
                                PipMood.Happy to "You make me so happy!",
                            ).random()
                            mood = m; line = l
                            playSfx(save.settings, MemoryTone.Tap)
                            narrate(save.settings, l)
                        },
                        contentDescription = "Pip the robot — tap to say hello",
                    )
                }
                Text(
                    "KINDORA",
                    color = Color.White,
                    style = TextStyle(fontSize = ksp(44), fontWeight = FontWeight.Black, letterSpacing = 6.sp, shadow = Shadow(KindoraPalette.cyan, Offset(0f, 0f), 24f)),
                    modifier = Modifier.semantics { heading() },
                )
                Text("Bot's Better World", color = KindoraPalette.cyan, style = TextStyle(fontSize = ksp(20), fontWeight = FontWeight.ExtraBold))
                Text("Help Pip make the world wonderful!", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(15)))
                Spacer(Modifier.height(12.dp))
                PipSays(mood, line, animate, pipSize = 0.dp)
                Spacer(Modifier.height(14.dp))
                ProgressPanel(save)
                Spacer(Modifier.height(14.dp))
                if (save.ageGroup == null) {
                    GlassPanel(Modifier.widthIn(max = 520.dp).fillMaxWidth(), glow = KindoraPalette.violet) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Grown-ups: how old is your child?", color = Color.White, style = TextStyle(fontSize = ksp(16), fontWeight = FontWeight.ExtraBold))
                            Text("Puzzles change with age. You can change this any time in Settings.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
                            AgePicker(null) { scope.launch { store.setAge(it) } }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                Box(Modifier.widthIn(max = 520.dp)) {
                    Play3DButton("PLAY", KindoraPlayStyle, {
                        playSfx(save.settings, MemoryTone.Tap)
                        if (save.ageGroup == null) scope.launch { store.setAge(KindoraAge.EXPLORER) }
                        onPlay()
                    }, contentDescription = "Play Kindora")
                }
                save.suspended?.let { s ->
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.widthIn(max = 520.dp)) {
                        Play3DButton("Continue Level ${s.level}", KindoraCyanStyle, { onContinueLevel(s.level) })
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ProgressPanel(save: KindoraSave) {
    GlassPanel(Modifier.widthIn(max = 520.dp).fillMaxWidth(), glow = KindoraPalette.cyan) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("${save.completedWorlds}/${KindoraCatalog.WORLD_COUNT}", "Worlds", KindoraPalette.leaf, Modifier.weight(1f))
                StatTile("${save.completedLevels}/${KindoraCatalog.LEVEL_COUNT}", "Levels", KindoraPalette.cyan, Modifier.weight(1f))
                StatTile("${save.totalStars}/${KindoraCatalog.MAX_STARS}", "Stars", KindoraPalette.gold, Modifier.weight(1f))
                StatTile("${save.kindnessKnowledge}", "Kindness & Knowledge", KindoraPalette.coral, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { GlowProgressBar(save.overallFraction, listOf(Color(0xFFA5F3FC), KindoraPalette.leaf), KindoraPalette.leaf) }
                Spacer(Modifier.width(8.dp))
                Text("${(save.overallFraction * 100).toInt()}%", color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold))
            }
        }
    }
}

// ======================================================================================================= Worlds

@Composable
fun KindoraWorldsScreen(store: KindoraProgressStore, onBack: () -> Unit, onOpenWorld: (Int) -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    val animate = kindoraAnimate(save.settings)
    var message by remember { mutableStateOf<String?>(null) }
    KindoraFrame(save.settings) {
        Column(Modifier.fillMaxSize()) {
            KindoraTopBar("Choose a world", onBack)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                message?.let { PipSays(PipMood.Teaching, it, animate, Modifier.widthIn(max = 560.dp), pipSize = 64.dp) }
                KindoraCatalog.worlds.forEach { world ->
                    val unlocked = save.worldUnlocked(world.number)
                    val done = save.worldLevelsDone(world.number)
                    val completed = save.worldCompleted(world.number)
                    val accent = worldAccent(world.number)
                    GlassPanel(Modifier.widthIn(max = 560.dp).fillMaxWidth(), glow = accent, corner = 28.dp) {
                        Column {
                            Box(Modifier.fillMaxWidth().height(150.dp)) {
                                WorldScene(world.number, animate && unlocked, Modifier.fillMaxSize(), healed = if (completed) 1f else 0.6f)
                                if (!unlocked) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(40.dp))
                                }
                                Text(
                                    "World ${world.number}", color = Color.White,
                                    style = TextStyle(fontSize = ksp(13), fontWeight = FontWeight.ExtraBold),
                                    modifier = Modifier.padding(12.dp).background(accent.copy(alpha = 0.85f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${world.emoji} ${world.title}", color = Color.White, style = TextStyle(fontSize = ksp(21), fontWeight = FontWeight.ExtraBold))
                                Text(world.intro, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(14), lineHeight = ksp(19)))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(KindoraCatalog.LEVELS_PER_WORLD) { i ->
                                        Box(Modifier.padding(end = 6.dp).size(14.dp).background(if (i < done) accent else Color.White.copy(alpha = 0.2f), CircleShape))
                                    }
                                    Text("$done/4 levels", color = Color.White, style = TextStyle(fontSize = ksp(13), fontWeight = FontWeight.Bold))
                                    Spacer(Modifier.weight(1f))
                                    Text("⭐ ${save.worldStars(world.number)}/12", color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(13), fontWeight = FontWeight.Bold))
                                }
                                Text(
                                    when { completed -> "✓ Completed · ${world.cosmeticName} earned"; !unlocked -> "🔒 Finish World ${world.number - 1} to unlock"; done > 0 -> "In progress"; else -> "Ready to explore" },
                                    color = if (completed) KindoraPalette.leaf else KindoraPalette.textSoft,
                                    style = TextStyle(fontSize = ksp(13), fontWeight = FontWeight.Bold),
                                )
                                Play3DButton(
                                    when { !unlocked -> "🔒 Locked"; completed -> "Replay"; done > 0 -> "Continue"; else -> "Play" },
                                    if (unlocked) KindoraPlayStyle else KindoraVioletStyle,
                                    {
                                        if (unlocked) onOpenWorld(world.number)
                                        else message = "World ${world.number} opens when you finish all four levels of World ${world.number - 1}."
                                    },
                                    contentDescription = "World ${world.number}, ${world.title}. $done of 4 levels done." + if (!unlocked) " Locked." else "",
                                    showIcon = unlocked,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// ======================================================================================================= Levels

@Composable
fun KindoraLevelsScreen(store: KindoraProgressStore, world: Int, onBack: () -> Unit, onOpenLevel: (Int) -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    val animate = kindoraAnimate(save.settings)
    val info = KindoraCatalog.world(world)
    val accent = worldAccent(world)
    var pipLine by remember(world) { mutableStateOf(info.intro) }
    var pipMood by remember(world) { mutableStateOf(PipMood.Happy) }
    KindoraFrame(save.settings, world) {
        Column(Modifier.fillMaxSize()) {
            KindoraTopBar("World $world · ${info.title}", onBack)
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(170.dp)) { WorldScene(world, animate, Modifier.fillMaxSize(), healed = if (save.worldCompleted(world)) 1f else 0.6f) }
                PipSays(pipMood, pipLine, animate, Modifier.widthIn(max = 560.dp), pipSize = 64.dp, cosmetics = save.cosmetics, accent = accent)
                Spacer(Modifier.height(10.dp))
                // Four nodes on a winding path.
                val levels = KindoraCatalog.levelsOf(world)
                Box(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    Canvas(Modifier.matchParentSize()) {
                        val path = Path()
                        val n = levels.size
                        for (i in 0 until n) {
                            val x = if (i % 2 == 0) size.width * 0.3f else size.width * 0.7f
                            val y = size.height * (i + 0.5f) / n
                            if (i == 0) path.moveTo(x, y) else {
                                val px = if ((i - 1) % 2 == 0) size.width * 0.3f else size.width * 0.7f
                                val py = size.height * (i - 0.5f) / n
                                path.cubicTo(px, py + (y - py) * 0.6f, x, y - (y - py) * 0.6f, x, y)
                            }
                        }
                        drawPath(path, accent.copy(alpha = 0.6f), style = Stroke(10f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f))))
                    }
                    Column(Modifier.fillMaxWidth()) {
                        levels.forEachIndexed { i, level ->
                            val unlocked = save.isUnlocked(level.number)
                            val stars = save.starsOf(level.number)
                            val built = KindoraLevels.isBuilt(level.number)
                            Row(Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (i % 2 == 1) Spacer(Modifier.weight(0.4f))
                                LevelNode(
                                    number = level.number, title = level.title, emoji = level.emoji, stars = stars,
                                    unlocked = unlocked, completed = save.isCompleted(level.number), accent = accent,
                                    modifier = Modifier.weight(0.6f),
                                    onClick = {
                                        when {
                                            !unlocked -> { pipMood = PipMood.Teaching; pipLine = "Finish Level ${level.number - 1} first to open “${level.title}”." }
                                            !built -> { pipMood = PipMood.Thinking; pipLine = "I'm still building “${level.title}”. It will be ready soon!" }
                                            else -> onOpenLevel(level.number)
                                        }
                                    },
                                )
                                if (i % 2 == 0) Spacer(Modifier.weight(0.4f))
                            }
                        }
                    }
                }
                if (save.worldCompleted(world)) {
                    GlassPanel(Modifier.widthIn(max = 560.dp).fillMaxWidth(), glow = KindoraPalette.gold) {
                        Column(Modifier.padding(14.dp)) {
                            Text("🏆 World complete! ${info.cosmeticName} earned", color = KindoraPalette.gold, style = TextStyle(fontSize = ksp(16), fontWeight = FontWeight.ExtraBold))
                            Text(info.summary, color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun LevelNode(
    number: Int, title: String, emoji: String, stars: Int, unlocked: Boolean, completed: Boolean, accent: Color,
    modifier: Modifier, onClick: () -> Unit,
) {
    Column(
        modifier.clickable(role = Role.Button, onClick = onClick).semantics {
            contentDescription = "Level $number, $title. " + when { completed -> "$stars stars. Tap to replay."; unlocked -> "Unlocked."; else -> "Locked." }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(84.dp)
                    .background(
                        if (unlocked) Brush.radialGradient(listOf(Color.White, accent, accent.copy(alpha = 0.7f))) else Brush.radialGradient(listOf(Color(0xFF64748B), Color(0xFF334155))),
                        CircleShape,
                    )
                    .border(3.dp, if (completed) KindoraPalette.gold else Color.White.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (unlocked) Text(emoji, fontSize = 36.sp) else Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Text(
                "$number", color = Color.White, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Black),
                modifier = Modifier.align(Alignment.TopEnd).background(KindoraPalette.violet, CircleShape).border(2.dp, Color.White, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(title, color = Color.White, style = TextStyle(fontSize = ksp(14), fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, maxLines = 2)
        Stars(stars, 16.dp)
    }
}

// ======================================================================================================= Settings

@Composable
fun KindoraSettingsScreen(store: KindoraProgressStore, onBack: () -> Unit) {
    val save by store.save.collectAsState()
    LaunchedEffect(Unit) { store.load() }
    val scope = rememberCoroutineScope()
    val s = save.settings
    fun set(n: KindoraSettings) { scope.launch { store.setSettings(n) } }
    KindoraFrame(s) {
        Column(Modifier.fillMaxSize()) {
            KindoraTopBar("Kindora settings", onBack)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.cyan) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Sound", color = KindoraPalette.cyan, style = TextStyle(fontSize = ksp(15), fontWeight = FontWeight.ExtraBold))
                        SettingRow("Sound effects", "Soft chimes for taps, correct answers and rewards", s.soundEffects) { set(s.copy(soundEffects = it)) }
                        SettingRow("Narration", "Pip reads stories, instructions and feedback aloud", s.narration) { set(s.copy(narration = it)) }
                    }
                }
                GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.violet) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Accessibility", color = KindoraPalette.violet, style = TextStyle(fontSize = ksp(15), fontWeight = FontWeight.ExtraBold))
                        SettingRow("Reduced motion", "Stops floating, sparkles and moving backgrounds", s.reducedMotion) { set(s.copy(reducedMotion = it)) }
                        SettingRow("Easier reading", "Larger text throughout the game", s.largeText) { set(s.copy(largeText = it)) }
                    }
                }
                GlassPanel(Modifier.fillMaxWidth(), glow = KindoraPalette.leaf) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Child's age (for grown-ups)", color = KindoraPalette.leaf, style = TextStyle(fontSize = ksp(15), fontWeight = FontWeight.ExtraBold))
                        Text("Changes how big and how tricky every puzzle is. Stars already earned stay.", color = KindoraPalette.textSoft, style = TextStyle(fontSize = ksp(13)))
                        AgePicker(save.ageGroup) { scope.launch { store.setAge(it) } }
                    }
                }
            }
        }
    }
}
