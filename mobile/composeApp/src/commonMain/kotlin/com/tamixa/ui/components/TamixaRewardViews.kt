package com.tamixa.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.domain.RewardBalance
import com.tamixa.game.rewards.RewardOutcome
import com.tamixa.ui.strings.RewardStrings
import com.tamixa.ui.theme.TamixaTheme

/**
 * Shared Tamixa reward display, used by every game: the same star ⭐ and coin 🪙, the same wording, and only
 * server-confirmed amounts (see [com.tamixa.game.rewards.TamixaRewardRepository]).
 */
object TamixaRewardIcons {
    const val STAR = "⭐"
    const val COIN = "🪙"
}

/*
 * These views sit on very different backgrounds (light pastel screens, painted Ancient scenes, dark game boards),
 * so they carry their own opaque themed surface (chip / card fill + dark text) and read on all of them.
 */

/** The family's one Tamixa balance. Shows nothing until it is known. */
@Composable
fun RewardBalanceChip(balance: RewardBalance?, modifier: Modifier = Modifier, language: String? = null) {
    if (balance == null) return
    val c = TamixaTheme.colors
    Text(
        "${TamixaRewardIcons.STAR} ${balance.stars}   ${TamixaRewardIcons.COIN} ${balance.coins}",
        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold),
        color = c.textPrimary,
        maxLines = 1,
        modifier = modifier
            .background(c.cardFillStrong, RoundedCornerShape(50))
            .border(1.5.dp, c.chipBorder, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/**
 * What a finished level earned. [outcome] null = still being confirmed. Pending = saved on the device and sent
 * when online (nothing is shown as earned until the server confirms it).
 */
@Composable
fun RewardEarnedPanel(outcome: RewardOutcome?, modifier: Modifier = Modifier, language: String? = null) {
    val lang = language ?: com.tamixa.ui.strings.Strings.languageCode
    val c = TamixaTheme.colors
    val panelShape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .background(c.cardFillStrong, panelShape)
            .border(TamixaTheme.shapes.tileBorderWidth, c.cardBorder, panelShape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (outcome) {
            null -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = c.brand, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(RewardStrings.saving(lang), color = c.textPrimary, style = TextStyle(fontSize = 14.sp))
            }
            RewardOutcome.Pending -> Text(
                RewardStrings.pending(lang), color = c.textPrimary, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center,
            )
            RewardOutcome.Rejected -> Text(
                RewardStrings.notCounted(lang), color = c.textSecondary, style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center,
            )
            is RewardOutcome.Confirmed -> {
                val r = outcome.result
                if (r.starsEarned > 0 || r.coinsEarned > 0) {
                    Text(RewardStrings.earned(lang), color = c.textSecondary, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (r.starsEarned > 0) Text("+${r.starsEarned} ${TamixaRewardIcons.STAR}", color = c.textHighlight, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
                        if (r.coinsEarned > 0) Text("+${r.coinsEarned} ${TamixaRewardIcons.COIN}", color = c.textHighlight, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
                    }
                } else {
                    Text(RewardStrings.alreadyEarned(lang), color = c.textPrimary, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center)
                }
                r.newAchievements.forEach { a ->
                    Text("🏅 ${RewardStrings.achievement(a.type, a.title, lang)}", color = c.textPrimary, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold))
                }
                RewardBalanceChip(r.balance, language = lang)
            }
        }
    }
}
