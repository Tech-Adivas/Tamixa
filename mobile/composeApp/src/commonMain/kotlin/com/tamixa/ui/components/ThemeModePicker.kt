package com.tamixa.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamixa.ui.strings.AppearanceStrings
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.GoldenColors
import com.tamixa.ui.theme.MaruthamColors
import com.tamixa.ui.theme.TamixaPastel
import com.tamixa.ui.theme.TamixaThemeMode

/**
 * Settings → Appearance: three preview cards (Modern / Ancient / Twilight). Selecting one applies the theme to the whole app at
 * once and persists it. The previews show each theme's own colours regardless of the active theme.
 */
@Composable
fun ThemeModePicker(
    selected: TamixaThemeMode,
    onSelect: (TamixaThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Text(
            AppearanceStrings.appearance(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeOption(
                    title = AppearanceStrings.golden(),
                    hint = AppearanceStrings.goldenHint(),
                    selected = selected == TamixaThemeMode.GOLDEN,
                    previewBackground = Brush.verticalGradient(listOf(GoldenColors.goldDeep, GoldenColors.navy)),
                    previewCard = GoldenColors.glassStrong,
                    previewAccent = GoldenColors.gold,
                    previewBorder = GoldenColors.gold,
                    accent = GoldenColors.gold,
                    onClick = { onSelect(TamixaThemeMode.GOLDEN) },
                    modifier = Modifier.weight(1f),
                )
                ThemeOption(
                    title = AppearanceStrings.twilight(),
                    hint = AppearanceStrings.twilightHint(),
                    selected = selected == TamixaThemeMode.TWILIGHT,
                    previewBackground = Brush.verticalGradient(listOf(MaruthamColors.night, MaruthamColors.navyMid)),
                    previewCard = MaruthamColors.glassStrong,
                    previewAccent = MaruthamColors.gold,
                    previewBorder = MaruthamColors.gold,
                    accent = MaruthamColors.gold,
                    onClick = { onSelect(TamixaThemeMode.TWILIGHT) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeOption(
                    title = AppearanceStrings.modern(),
                    hint = AppearanceStrings.modernHint(),
                    selected = selected == TamixaThemeMode.MODERN,
                    previewBackground = TamixaPastel.skyBrush(),
                    previewCard = Color.White.copy(alpha = 0.9f),
                    previewAccent = TamixaPastel.violet,
                    previewBorder = Color.White,
                    accent = TamixaPastel.violet,
                    onClick = { onSelect(TamixaThemeMode.MODERN) },
                    modifier = Modifier.weight(1f),
                )
                ThemeOption(
                    title = AppearanceStrings.ancient(),
                    hint = AppearanceStrings.ancientHint(),
                    selected = selected == TamixaThemeMode.ANCIENT,
                    previewBackground = Brush.verticalGradient(listOf(HeritagePalette.emeraldDeep, HeritagePalette.emerald)),
                    previewCard = HeritagePalette.cream,
                    previewAccent = HeritagePalette.green,
                    previewBorder = HeritagePalette.gold,
                    accent = HeritagePalette.green,
                    onClick = { onSelect(TamixaThemeMode.ANCIENT) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ThemeOption(
    title: String,
    hint: String,
    selected: Boolean,
    previewBackground: Brush,
    previewCard: Color,
    previewAccent: Color,
    previewBorder: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.background)
            .border(if (selected) 3.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
    ) {
        // Mini preview: background, a card and a primary pill.
        Box(
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(previewBackground),
        ) {
            Canvas(Modifier.fillMaxWidth().height(76.dp)) {
                val cardTop = size.height * 0.22f
                drawRoundRect(
                    previewCard,
                    topLeft = Offset(size.width * 0.1f, cardTop),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height * 0.56f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                )
                drawRoundRect(
                    previewBorder,
                    topLeft = Offset(size.width * 0.1f, cardTop),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height * 0.56f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()),
                )
                drawRoundRect(
                    previewAccent,
                    topLeft = Offset(size.width * 0.18f, cardTop + size.height * 0.32f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.34f, size.height * 0.16f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()),
                )
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.CheckCircle, AppearanceStrings.selected(), tint = accent, modifier = Modifier.size(22.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
