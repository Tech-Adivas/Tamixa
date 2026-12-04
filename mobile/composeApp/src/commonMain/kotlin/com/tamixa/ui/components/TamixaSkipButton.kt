package com.tamixa.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Secondary / skip CTA (onboarding footers). Follows the active theme: white pill with violet text (Modern)
 * or ivory pill with a gold rim and brown text (Ancient).
 */
@Composable
fun TamixaSkipButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier
) {
    ThemedSecondaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        minHeight = 56.dp,
    )
}
