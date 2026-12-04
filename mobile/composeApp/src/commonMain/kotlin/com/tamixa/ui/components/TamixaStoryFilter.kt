package com.tamixa.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaTheme
/**
 * Tamixa filter: minimal segmented control with underline for selected.
 * Distinct from OHO-style horizontal scroll chips.
 */
@Composable
fun TamixaStoryFilter(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TamixaTheme.colors
    val trackShape = RoundedCornerShape(TamixaDesignTokens.inputRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(trackShape)
            .background(c.tabTrackFill)
            .border(1.dp, c.tabTrackBorder, trackShape)
            .horizontalScroll(rememberScrollState())
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        categories.forEach { category ->
            val selected = category == selectedCategory
            TamixaFilterChip(
                label = category,
                selected = selected,
                onClick = { onCategorySelect(category) }
            )
        }
    }
}

@Composable
private fun TamixaFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = TamixaTheme.colors
    val ancient = TamixaTheme.isAncient
    val shape = RoundedCornerShape(50)
    val containerColor by animateColorAsState(
        targetValue = if (selected) c.chipSelectedFill else c.chipFill,
        animationSpec = tween(200),
        label = "filterChipColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) c.chipSelectedText else c.chipText,
        animationSpec = tween(200),
        label = "filterChipContentColor"
    )
    Surface(
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = BorderStroke(if (ancient) 1.5.dp else 1.dp, if (selected) c.chipSelectedBorder else c.chipBorder),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
