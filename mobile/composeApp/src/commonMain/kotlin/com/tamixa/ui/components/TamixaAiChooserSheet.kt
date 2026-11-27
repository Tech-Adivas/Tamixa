package com.tamixa.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.ui.strings.TwilightStrings

/**
 * What the centre Tamixa AI star offers: make a new story, or learn a small skill with Tamixa. Shown as a bottom
 * sheet over the current screen; picking one closes it and opens that screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TamixaAiChooserSheet(
    onDismiss: () -> Unit,
    onMakeStory: () -> Unit,
    onLearnWithTamixa: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SheetColors.background,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                TwilightStrings.aiChooserTitle(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = SheetColors.gold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            ChooserOption(
                icon = Icons.Filled.AutoStories,
                title = TwilightStrings.aiMakeStory(),
                colors = listOf(Color(0xFFAE5A32), Color(0xFF963E18)),
                onClick = onMakeStory,
            )
            ChooserOption(
                icon = Icons.Filled.School,
                title = TwilightStrings.learnWithTamixa(),
                colors = listOf(Color(0xFF0C3FA1), Color(0xFF143092)),
                onClick = onLearnWithTamixa,
            )
        }
    }
}

@Composable
private fun ChooserOption(icon: ImageVector, title: String, colors: List<Color>, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = SheetColors.gold, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(22.dp),
        )
    }
}

private object SheetColors {
    val background = Color(0xFF14233F)
    val gold = Color(0xFFF5C24C)
}
