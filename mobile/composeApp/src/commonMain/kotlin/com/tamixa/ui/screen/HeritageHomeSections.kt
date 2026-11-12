package com.tamixa.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.HeritageWordmark
import com.tamixa.ui.components.Laurel
import com.tamixa.ui.components.ThemedCircleButton
import com.tamixa.ui.strings.HomeStrings
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.TamixaTheme
import org.jetbrains.compose.resources.painterResource

/*
 * Home sections whose composition differs in the Ancient (Tamil heritage) theme. They consume the same state as the
 * Modern sections in DashboardScreen; only the arrangement differs.
 */

private val Gutter = 16.dp
private val TextShadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 6f)

/** Ancient Home top: gold wordmark + round search/bell, hero characters, and the avatar greeting on the scene. */
@Composable
internal fun HeritageHomeHeader(
    greeting: String,
    childName: String?,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onAvatar: () -> Unit,
) {
    val c = TamixaTheme.colors
    val assets = TamixaTheme.assets
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(228.dp),
    ) {
        // Hero characters, right-aligned so the greeting on the left stays readable.
        Image(
            painter = painterResource(assets.homeHero),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomEnd,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Like the reference, the girl runs slightly off the right edge to leave room for the greeting.
                .offset(x = 30.dp, y = 8.dp)
                .fillMaxWidth(0.5f)
                .height(186.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(start = Gutter, end = Gutter, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeritageWordmark(fontSize = 40.sp)
            Spacer(Modifier.weight(1f))
            ThemedCircleButton(Icons.Outlined.Search, Strings.search(), onSearch)
            Spacer(Modifier.width(12.dp))
            Box {
                ThemedCircleButton(Icons.Outlined.Notifications, HomeStrings.notifications(), onNotifications)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE53935))
                        .border(1.5.dp, HeritagePalette.ivory, CircleShape),
                )
            }
        }
        // Avatar + greeting, straight on the scene.
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = Gutter, bottom = 14.dp)
                .fillMaxWidth(0.66f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(assets.avatarDefault),
                contentDescription = HomeStrings.openProfile(),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(HeritagePalette.parchment)
                    .border(3.dp, Brush.verticalGradient(listOf(Color(0xFFFFE9A0), HeritagePalette.goldDeep)), CircleShape)
                    .clickable(onClick = onAvatar),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .width(2.dp)
                    .height(58.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, HeritagePalette.goldBright, Color.Transparent))),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "$greeting,",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, shadow = TextShadow),
                    color = c.textOnBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!childName.isNullOrBlank()) {
                    Text(
                        "$childName!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold, shadow = TextShadow),
                        color = HeritagePalette.logoGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    HomeStrings.readyForAdventure(),
                    style = MaterialTheme.typography.bodyMedium.copy(shadow = TextShadow, lineHeight = 19.sp),
                    color = c.textOnBackgroundSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Keep learning every day!" on an ivory plaque between gold laurels. */
@Composable
internal fun HeritageKeepLearningPlaque() {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(50)
    Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Laurel(mirrored = false)
            Text(
                HomeStrings.keepLearning(),
                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                color = c.textPrimary,
                maxLines = 1,
                modifier = Modifier
                    .shadow(6.dp, shape)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(c.cardFillStrong, c.cardFill)))
                    .border(2.dp, Brush.verticalGradient(listOf(HeritagePalette.goldBright, HeritagePalette.goldDeep)), shape)
                    .padding(horizontal = 26.dp, vertical = 7.dp),
            )
            Laurel(mirrored = true)
        }
    }
}
