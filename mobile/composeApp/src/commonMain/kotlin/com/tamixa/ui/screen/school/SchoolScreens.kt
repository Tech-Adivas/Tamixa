package com.tamixa.ui.screen.school

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.TwilightBackground
import com.tamixa.ui.strings.SchoolStrings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette

/*
 * Home "கற்போம்" → school lessons for Class 1–5. UI only for now: the class dashboard and each class's subjects;
 * lessons themselves are not built yet, so every subject shows "Soon".
 */

const val SCHOOL_MIN_GRADE = 1
const val SCHOOL_MAX_GRADE = 5

private val Gutter = 16.dp

/** One colour family per class, so a child can find "their" card again at a glance. */
private val ClassColors: Map<Int, List<Color>> = mapOf(
    1 to listOf(Color(0xFFFF8A5B), Color(0xFFD9481F)),
    2 to listOf(Color(0xFF4FC3F7), Color(0xFF1565C0)),
    3 to listOf(Color(0xFF81C784), Color(0xFF2E7D32)),
    4 to listOf(Color(0xFFBA68C8), Color(0xFF6A1B9A)),
    5 to listOf(Color(0xFFFFD54F), Color(0xFFE08A00)),
)

private fun classBrush(grade: Int) = Brush.linearGradient(ClassColors[grade] ?: ClassColors.getValue(1))

enum class SchoolSubject { Tamil, English, Maths, Evs, Science, Social }

/** A subject: its glyph is a short text (அ, Aa, 123) or an icon. */
private data class Subject(
    val key: SchoolSubject,
    val name: () -> String,
    val glyph: String? = null,
    val icon: ImageVector? = null,
    val color: Color,
)

/** Subjects that have lessons in the app so far (the rest show "Soon"). */
private fun hasLessons(grade: Int, subject: SchoolSubject): Boolean =
    grade == 1 && (subject == SchoolSubject.Tamil || subject == SchoolSubject.English)

/**
 * Subjects per class, following the Tamil Nadu primary syllabus: Classes 1–2 learn science and social together as
 * EVS (சூழ்நிலையியல்); from Class 3 they are separate.
 */
private fun subjectsFor(grade: Int): List<Subject> {
    val core = listOf(
        Subject(SchoolSubject.Tamil, SchoolStrings::tamil, glyph = "அ", color = Color(0xFFFF8A5B)),
        Subject(SchoolSubject.English, SchoolStrings::english, glyph = "Aa", color = Color(0xFF4FC3F7)),
        Subject(SchoolSubject.Maths, SchoolStrings::maths, glyph = "123", color = Color(0xFFFFD54F)),
    )
    return if (grade <= 2) {
        core + Subject(SchoolSubject.Evs, SchoolStrings::evs, icon = Icons.Filled.Eco, color = Color(0xFF81C784))
    } else {
        core + listOf(
            Subject(SchoolSubject.Science, SchoolStrings::science, icon = Icons.Filled.Science, color = Color(0xFF81C784)),
            Subject(SchoolSubject.Social, SchoolStrings::social, icon = Icons.Filled.Public, color = Color(0xFFBA68C8)),
        )
    }
}

private fun Modifier.glassCard(shape: RoundedCornerShape = RoundedCornerShape(22.dp)): Modifier =
    this
        .shadow(8.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(Brush.verticalGradient(listOf(TwilightPalette.glassStrong, TwilightPalette.glass)))
        .border(1.dp, Brush.verticalGradient(listOf(TwilightPalette.goldBright.copy(alpha = 0.55f), TwilightPalette.gold.copy(alpha = 0.12f))), shape)

@Composable
private fun SchoolScaffold(title: String, subtitle: String?, onBack: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        TwilightBackground()
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, end = Gutter, top = 4.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, TwilightStrings.back(), tint = TwilightPalette.ivory)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold),
                        color = TwilightPalette.ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TwilightPalette.mist)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

// ---------- Class 1–5 dashboard ----------

/** Home "கற்போம்": pick a class (1–5). */
@Composable
fun SchoolClassesScreen(onBack: () -> Unit, onOpenClass: (grade: Int) -> Unit) {
    SchoolScaffold(title = SchoolStrings.title(), subtitle = SchoolStrings.chooseClass(), onBack = onBack) {
        Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (grade in SCHOOL_MIN_GRADE..SCHOOL_MAX_GRADE) {
                ClassCard(grade = grade, onClick = { onOpenClass(grade) })
            }
        }
    }
}

@Composable
private fun ClassCard(grade: Int, onClick: () -> Unit) {
    val subjects = subjectsFor(grade)
    val label = SchoolStrings.className(grade)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .glassCard()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$label, ${SchoolStrings.subjectCount(subjects.size)}" }
            .padding(14.dp),
    ) {
        // Big class number in its own colour badge.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
                .shadow(10.dp, RoundedCornerShape(20.dp), spotColor = ClassColors.getValue(grade).first())
                .clip(RoundedCornerShape(20.dp))
                .background(classBrush(grade)),
        ) {
            Text(
                "$grade",
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Black),
                color = Color.White,
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
            )
            Text(
                "${SchoolStrings.ageRange(grade)} · ${SchoolStrings.subjectCount(subjects.size)}",
                style = MaterialTheme.typography.bodySmall,
                color = TwilightPalette.mist,
            )
            Spacer(Modifier.height(8.dp))
            // Small preview of the class's subjects.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                subjects.forEach { SubjectDot(it, size = 26) }
            }
        }
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.gold, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SubjectDot(subject: Subject, size: Int) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(subject.color.copy(alpha = 0.22f))
            .border(1.dp, subject.color.copy(alpha = 0.8f), CircleShape),
    ) {
        SubjectGlyph(subject, size = size * 0.5f)
    }
}

@Composable
private fun SubjectGlyph(subject: Subject, size: Float) {
    if (subject.icon != null) {
        Icon(subject.icon, null, tint = subject.color, modifier = Modifier.size(size.dp))
    } else {
        Text(
            subject.glyph.orEmpty(),
            color = subject.color,
            fontWeight = FontWeight.Black,
            fontSize = (size * 0.8f).sp,
            maxLines = 1,
        )
    }
}

// ---------- One class: its subjects ----------

/** A class's subjects. Subjects with lessons open them; the rest show "Soon" and are not tappable. */
@Composable
fun SchoolClassScreen(grade: Int, onBack: () -> Unit, onOpenSubject: (SchoolSubject) -> Unit) {
    val subjects = subjectsFor(grade)
    SchoolScaffold(title = SchoolStrings.className(grade), subtitle = SchoolStrings.ageRange(grade), onBack = onBack) {
        Column(Modifier.padding(horizontal = Gutter)) {
            // Class banner.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(classBrush(grade))
                    .padding(18.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        SchoolStrings.className(grade),
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Black),
                        color = Color.White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(SchoolStrings.lessonsComingSoon(), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
                }
                Spacer(Modifier.width(12.dp))
                Icon(Icons.Filled.School, null, tint = Color.White, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                SchoolStrings.subjects(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TwilightPalette.ivory,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(12.dp))
            // Two subjects per row.
            subjects.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    row.forEach { subject ->
                        val open = if (hasLessons(grade, subject.key)) ({ onOpenSubject(subject.key) }) else null
                        SubjectCard(subject, open, Modifier.weight(1f))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SubjectCard(subject: Subject, onClick: (() -> Unit)?, modifier: Modifier) {
    val name = subject.name()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .heightIn(min = 150.dp)
            .glassCard()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = if (onClick != null) name else "$name, ${SchoolStrings.comingSoon()}" }
            .padding(14.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(subject.color.copy(alpha = 0.2f))
                .border(2.dp, subject.color, CircleShape),
        ) {
            SubjectGlyph(subject, size = 32f)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = TwilightPalette.ivory,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        if (onClick != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(30.dp).clip(CircleShape).background(TwilightPalette.gold),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = TwilightPalette.goldText, modifier = Modifier.size(18.dp))
            }
        } else {
            Text(
                SchoolStrings.comingSoon(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TwilightPalette.goldBright,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(TwilightPalette.night.copy(alpha = 0.7f))
                    .border(1.dp, TwilightPalette.gold.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}
