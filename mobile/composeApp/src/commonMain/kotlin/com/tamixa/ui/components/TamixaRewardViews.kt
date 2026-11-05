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
import androidx.compose.ui.graphics.Color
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

/**
 * Shared Tamixa reward display, used by every game: the same star ⭐ and coin 🪙, the same wording, and only
 * server-confirmed amounts (see [com.tamixa.game.rewards.TamixaRewardRepository]).
 */
object TamixaRewardIcons {
    const val STAR = "⭐"
    const val COIN = "🪙"
}

private val Gold = Color(0xFFFFC857)

/** The family's one Tamixa balance. Shows nothing until it is known. */
@Composable
fun RewardBalanceChip(balance: RewardBalance?, modifier: Modifier = Modifier, language: String? = null) {
    if (balance == null) return
    Text(
        "${TamixaRewardIcons.STAR} ${balance.stars}   ${TamixaRewardIcons.COIN} ${balance.coins}",
        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.ExtraBold),
        color = Color.White,
        maxLines = 1,
        modifier = modifier
            .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .border(1.dp, Gold.copy(alpha = 0.6f), RoundedCornerShape(50))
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
    Column(
        modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .border(1.dp, Gold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (outcome) {
            null -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = Gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(RewardStrings.saving(lang), color = Color.White, style = TextStyle(fontSize = 14.sp))
            }
            RewardOutcome.Pending -> Text(
                RewardStrings.pending(lang), color = Color.White, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center,
            )
            RewardOutcome.Rejected -> Text(
                RewardStrings.notCounted(lang), color = Color.White.copy(alpha = 0.8f), style = TextStyle(fontSize = 13.sp), textAlign = TextAlign.Center,
            )
            is RewardOutcome.Confirmed -> {
                val r = outcome.result
                if (r.starsEarned > 0 || r.coinsEarned > 0) {
                    Text(RewardStrings.earned(lang), color = Color.White.copy(alpha = 0.85f), style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (r.starsEarned > 0) Text("+${r.starsEarned} ${TamixaRewardIcons.STAR}", color = Gold, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
                        if (r.coinsEarned > 0) Text("+${r.coinsEarned} ${TamixaRewardIcons.COIN}", color = Gold, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold))
                    }
                } else {
                    Text(RewardStrings.alreadyEarned(lang), color = Color.White, style = TextStyle(fontSize = 14.sp), textAlign = TextAlign.Center)
                }
                r.newAchievements.forEach { a ->
                    Text("🏅 ${RewardStrings.achievement(a.type, a.title, lang)}", color = Color.White, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold))
                }
                RewardBalanceChip(r.balance, language = lang)
            }
        }
    }
}
