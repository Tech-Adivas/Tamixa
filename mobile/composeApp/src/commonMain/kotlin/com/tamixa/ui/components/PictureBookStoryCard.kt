package com.tamixa.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.Story
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import kotlin.math.max
import kotlin.math.roundToInt

/** Action colours by story type; the same hues as the Home toy-block headings. */
private val PlayOrange = Color(0xFFFF8A1F)
private val LearnGreen = Color(0xFF22A866)
private val ListenBlue = Color(0xFF1E8FD0)
private val ChipInk = Color(0xFF2B1A00)
private val CardShadow = Color(0xFF1E5A82)

private class StoryAction(val label: String, val icon: ImageVector, val colour: Color)

/** Play the Story → "Play", other Learn with Tamixa stories → "Learn", plain (moral) stories → "Listen". */
@Composable
private fun storyAction(story: Story): StoryAction = when {
    com.tamixa.ui.isPlayTheStoryStory(story) -> StoryAction(TwilightStrings.play(), Icons.Filled.SportsEsports, PlayOrange)
    com.tamixa.ui.isInteractivePracticeLibraryStory(story) -> StoryAction(TwilightStrings.learn(), Icons.Filled.School, LearnGreen)
    else -> StoryAction(TwilightStrings.listen(), Icons.Filled.Headphones, ListenBlue)
}

/**
 * Home "Picture Book" story card: a white card with the cover on top (white "N நிமி" chip), the title in dark ink on
 * white below it and a small pill coloured by story type (Play / Learn / Listen). The chosen card gets a gold border
 * and a warm glow.
 *
 * [lift] (0 = resting, 1 = fully lifted) is read only while drawing, so a moving carousel can deepen the shadow and
 * the light on this card every frame without recomposing it.
 */
@Composable
fun PictureBookStoryCard(
    story: Story,
    isFront: Boolean,
    apiBaseUrl: String?,
    font: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lift: () -> Float = { if (isFront) 1f else 0f },
    /** Cover clip priority (0 = chosen card, 1 = neighbours); null = still picture with living-photo motion. */
    clipPriority: Int? = if (isFront) 0 else null,
) {
    val title = (story.title ?: story.theme).substringBefore(" — ").removePrefix("[டெமோ]").trim()
    val action = storyAction(story)
    val outer = RoundedCornerShape(20.dp)
    val inner = RoundedCornerShape(15.dp)
    Column(
        modifier
            .fillMaxSize()
            .drawBehind {
                val l = lift().coerceIn(0f, 1f)
                // Soft shadow under the card, wider and darker the higher it is lifted.
                val w = size.width
                val h = size.height
                drawOval(
                    Brush.radialGradient(
                        listOf(CardShadow.copy(alpha = 0.16f + 0.2f * l), Color.Transparent),
                        center = Offset(w / 2f, h * 0.98f + l * 8.dp.toPx()),
                        radius = w * (0.6f + 0.15f * l),
                    ),
                    topLeft = Offset(-w * 0.12f, h * 0.88f + l * 8.dp.toPx()),
                    size = Size(w * 1.24f, h * 0.2f),
                )
                if (isFront) {
                    val r = size.maxDimension * 0.62f
                    drawCircle(Brush.radialGradient(listOf(TwilightPalette.gold.copy(alpha = 0.38f * l), Color.Transparent), center, r), r, center)
                }
            }
            .clip(outer)
            .background(Color.White)
            .then(if (isFront) Modifier.border(3.dp, TwilightPalette.gold, outer) else Modifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "$title, ${action.label}" }
            .drawWithContent {
                drawContent()
                // Resting cards sit in slightly softer light than the lifted one.
                val dim = (1f - lift().coerceIn(0f, 1f)) * 0.12f
                if (dim > 0.01f) drawRect(Color.Black.copy(alpha = dim))
            }
            .padding(5.dp),
    ) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(inner)) {
            // Chosen card and its neighbours play their clips (within the shared budget); the rest gently move.
            StoryCoverImage(story, Modifier.fillMaxSize(), apiBaseUrl = apiBaseUrl, clipPriority = clipPriority, livingPhoto = true)
            Text(
                TwilightStrings.minutes(max(1, story.readingTimeMinutes.roundToInt())),
                style = TextStyle(fontFamily = font, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, color = ChipInk),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.93f))
                    .padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            title,
            style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, lineHeight = 15.sp, color = TwilightPalette.ivory),
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 3.dp),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .padding(start = 3.dp, bottom = 2.dp)
                .drawBehind {
                    // Chunky toy-button edge under the pill (painted, cheaper than a shadow).
                    drawRoundRect(
                        lerpToBlack(action.colour, 0.3f),
                        topLeft = Offset(0f, 2.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
                .clip(RoundedCornerShape(50))
                .background(action.colour)
                .padding(start = 6.dp, end = 9.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(action.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            Text(
                action.label,
                style = TextStyle(fontFamily = font, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = Color.White),
                maxLines = 1,
            )
        }
    }
}

private fun lerpToBlack(c: Color, t: Float): Color =
    Color(red = c.red * (1f - t), green = c.green * (1f - t), blue = c.blue * (1f - t), alpha = 1f)
