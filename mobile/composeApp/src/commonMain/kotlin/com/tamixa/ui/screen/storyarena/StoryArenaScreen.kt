package com.tamixa.ui.screen.storyarena

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.heritage_obj_decide
import com.tamixa.composeapp.generated.resources.heritage_obj_ludo
import com.tamixa.composeapp.generated.resources.heritage_obj_rashomon
import com.tamixa.composeapp.generated.resources.heritage_obj_thiraiyattam
import com.tamixa.composeapp.generated.resources.heritage_obj_kathai_kelu
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.screen.HeritageFeature
import com.tamixa.ui.screen.HeritageFloatObject
import com.tamixa.ui.screen.HomeDestination
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.TwilightPalette

private val GoldBrush get() = Brush.verticalGradient(listOf(TwilightPalette.goldBright, TwilightPalette.goldInk, TwilightPalette.goldDeep))

private val rashomonOption = HeritageFeature(
    title = Strings::categoryRashomon,
    subtitle = null,
    tag = null,
    // A boy before a three-panel mirror, each panel showing a different person: one event, many views.
    art = Res.drawable.heritage_obj_rashomon,
    artWidth = 150.dp,
    destination = HomeDestination.Rashomon,
)
private val playTheStoryOption = HeritageFeature(
    title = TwilightStrings::playTheStory,
    subtitle = null,
    tag = null,
    // A Ludo board whose pieces are story characters, racing to a gold dice: play inside the story.
    art = Res.drawable.heritage_obj_ludo,
    artWidth = 172.dp,
    destination = HomeDestination.PlayTheStory,
)

private val decisionOption = HeritageFeature(
    title = Strings::categoryPlayTheStory,
    subtitle = null,
    tag = null,
    // A girl at a fork in the path pointing her way past two glowing signs: say your choice, the story follows.
    art = Res.drawable.heritage_obj_decide,
    artWidth = 150.dp,
    destination = HomeDestination.PlayTheStory,
)

private val thiraiyattamOption = HeritageFeature(
    title = Strings::categoryThiraiyattam,
    subtitle = null,
    tag = null,
    // A girl director with a clapperboard inside a looping film strip of story scenes: screenplay-style stories
    // (hyperlink, non-linear, reverse, adaptations).
    art = Res.drawable.heritage_obj_thiraiyattam,
    artWidth = 160.dp,
    destination = HomeDestination.StoryArena,
)

private val kathaiKeluOption = HeritageFeature(
    title = Strings::categoryKathaiKelu,
    subtitle = null,
    tag = null,
    // A girl listening beside a glowing vintage radio, story figures and golden notes floating out of it:
    // Tamixa's storyteller stories.
    art = Res.drawable.heritage_obj_kathai_kelu,
    artWidth = 150.dp,
    destination = HomeDestination.StoryArena,
)

/**
 * கதைக்களம் (opened from the Home object of the same name): a heading and four floating objects in the Home style, two
 * per row — எதிர் புதிர் (Rashomon stories: one event, many views, no decisions), கதையோடு விளையாடு (hands-on stories:
 * fill a form, dial a phone, ...), சொல்லியடி (decision stories: the child decides what happens) and திரையாட்டம்.
 */
@Composable
fun StoryArenaScreen(
    onBack: () -> Unit,
    onOpenRashomon: () -> Unit,
    onOpenPlayTheStory: () -> Unit,
    onOpenDecisions: () -> Unit,
    onOpenThiraiyattam: () -> Unit,
    onOpenKathaiKelu: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ThemedScreenBackground()
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, Strings.back(), tint = TwilightPalette.goldBright)
                }
            }
            Text(
                TwilightStrings.cardStories(),
                style = TextStyle(
                    fontFamily = TamixaTheme.fonts.display,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    brush = GoldBrush,
                ),
                modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeritageFloatObject(rashomonOption, index = 0, modifier = Modifier.weight(1f), onClick = onOpenRashomon)
                HeritageFloatObject(playTheStoryOption, index = 1, modifier = Modifier.weight(1f), onClick = onOpenPlayTheStory)
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeritageFloatObject(decisionOption, index = 2, modifier = Modifier.weight(1f), onClick = onOpenDecisions)
                HeritageFloatObject(thiraiyattamOption, index = 3, modifier = Modifier.weight(1f), onClick = onOpenThiraiyattam)
            }
            // The fifth object (கதை கேளு, Tamixa's storyteller stories) sits centred on its own row, same width.
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Spacer(Modifier.weight(0.5f))
                HeritageFloatObject(kathaiKeluOption, index = 4, modifier = Modifier.weight(1f), onClick = onOpenKathaiKelu)
                Spacer(Modifier.weight(0.5f))
            }
        }
    }
}
