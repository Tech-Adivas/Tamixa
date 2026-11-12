package com.tamixa.ui.screen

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.TamixaTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** One Categories card as the Ancient layout needs it; built by LibraryCategoriesScreen from shared state. */
internal data class HeritageCategoryCard(
    val title: String,
    val badge: String?,
    val locked: Boolean,
    /** Final rectangular scene art (no text/border/lock), or null while missing. */
    val scene: DrawableResource?,
    /** Shown on a drawn scene while [scene] is missing. */
    val placeholderIcon: DrawableResource,
    val onClick: () -> Unit,
)

/**
 * Ancient Categories: 2-column picture cards (scene on top, ivory caption with a serif title and chip, gold lock badge
 * when locked) and a full-width last card (Rhymes) with a green arrow button.
 */
@Composable
internal fun HeritageCategoryGrid(cards: List<HeritageCategoryCard>, modifier: Modifier = Modifier) {
    val grid = cards.dropLast(1)
    val wide = cards.lastOrNull()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        grid.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { card -> HeritageTallCard(card, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (wide != null) HeritageWideCard(wide)
    }
}

@Composable
private fun HeritageTallCard(card: HeritageCategoryCard, modifier: Modifier) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier
            .aspectRatio(0.84f)
            .themedCard(shape)
            .clickable(role = Role.Button, onClick = card.onClick)
            .semantics { contentDescription = listOfNotNull(card.title, card.badge).joinToString(". ") },
    ) {
        Box(Modifier.fillMaxWidth().weight(1.45f)) {
            SceneArt(card, Modifier.fillMaxSize())
            if (card.locked) LockBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Brush.verticalGradient(listOf(c.cardFillStrong, c.cardFill)))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                card.title,
                // Long titles ("Learn with Tamixa") step down so the whole name stays on one line.
                style = TextStyle(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold, fontSize = if (card.title.length > 14) 16.sp else 20.sp, lineHeight = 23.sp),
                color = c.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (card.badge != null) {
                Spacer(Modifier.height(6.dp))
                ThemedChip(card.badge, muted = card.locked)
            }
        }
    }
}

@Composable
private fun HeritageWideCard(card: HeritageCategoryCard) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .height(196.dp)
            .themedCard(shape)
            .clickable(role = Role.Button, onClick = card.onClick)
            .semantics { contentDescription = listOfNotNull(card.title, card.badge).joinToString(". ") },
    ) {
        Box(Modifier.fillMaxWidth().weight(1.5f)) {
            SceneArt(card, Modifier.fillMaxSize())
        }
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Brush.verticalGradient(listOf(c.cardFillStrong, c.cardFill))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                card.title,
                style = TextStyle(fontFamily = TamixaTheme.fonts.display, fontWeight = FontWeight.Bold, fontSize = 26.sp),
                color = c.textPrimary,
                maxLines = 1,
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp)
                    .size(44.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(c.primaryButton))
                    .border(2.dp, HeritagePalette.goldBright, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = c.primaryButtonText, modifier = Modifier.size(30.dp))
            }
        }
    }
}

/** Final scene artwork, or a drawn sky-and-garden stand-in with the category icon. */
@Composable
private fun SceneArt(card: HeritageCategoryCard, modifier: Modifier) {
    if (card.scene != null) {
        Image(painterResource(card.scene), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
        return
    }
    Box(
        modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF9FD3E8), Color(0xFFCFE9C9), Color(0xFF6FAF6A))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.75f), Color.Transparent))),
        )
        Image(painterResource(card.placeholderIcon), contentDescription = null, modifier = Modifier.size(84.dp))
    }
}

@Composable
private fun LockBadge(modifier: Modifier) {
    val c = TamixaTheme.colors
    Box(
        modifier
            .size(40.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(c.lockBadge)
            .border(2.dp, HeritagePalette.goldBright, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Filled.Lock, null, tint = c.lockIcon, modifier = Modifier.size(20.dp))
    }
}
