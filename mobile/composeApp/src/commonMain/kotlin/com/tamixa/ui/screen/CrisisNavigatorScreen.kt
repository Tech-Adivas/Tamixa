package com.tamixa.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamixa.platform.speakPlainText
import com.tamixa.platform.stopPlainTextSpeech
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.ThemedSecondaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.safety.CrisisHelpline
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaTheme
import com.tamixa.ui.theme.verticalBrush

private enum class CrisisWorkflow {
    MoneyCyber,
    Police,
    Medical,
}

private fun spokenScriptFor(workflow: CrisisWorkflow): String {
    val titleBody = when (workflow) {
        CrisisWorkflow.MoneyCyber ->
            Strings.crisisNavigatorScriptMoneyTitle() + ". " + Strings.crisisNavigatorScriptMoneyBody()
        CrisisWorkflow.Police ->
            Strings.crisisNavigatorScriptPoliceTitle() + ". " + Strings.crisisNavigatorScriptPoliceBody()
        CrisisWorkflow.Medical ->
            Strings.crisisNavigatorScriptMedicalTitle() + ". " + Strings.crisisNavigatorScriptMedicalBody()
    }
    return titleBody.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
}

private fun digitsForTel(raw: String): String {
    val t = raw.trim()
    if (t.startsWith("+")) return "+" + t.drop(1).filter { it.isDigit() }
    return t.filter { it.isDigit() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrisisNavigatorScreen(
    onBack: () -> Unit,
    onOpenFullDirectory: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onTrackScreenView: () -> Unit = {},
) {
    LaunchedEffect(Unit) { onTrackScreenView() }
    var selected by remember { mutableStateOf<CrisisWorkflow?>(null) }
    val scroll = rememberScrollState()
    DisposableEffect(Unit) {
        onDispose { stopPlainTextSpeech() }
    }
    val c = TamixaTheme.colors

    Box(modifier = Modifier.fillMaxSize()) {
    ThemedScreenBackground(textScrim = true)
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.crisisNavigatorTitle(),
                onBack = onBack,
                useTransparentBackground = true,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = TamixaDesignTokens.screenPadding)
                .verticalScroll(scroll)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = Strings.crisisNavigatorIntro(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textOnBackgroundSoft,
            )
            Spacer(Modifier.height(16.dp))
            ThemedSecondaryButton(
                text = Strings.crisisNavigatorOpenHelplines(),
                onClick = onOpenFullDirectory,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = Strings.crisisNavigatorChoosePrompt(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textOnBackground,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(10.dp))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkflowChoice(
                    label = Strings.crisisNavigatorWorkflowMoney(),
                    isSelected = selected == CrisisWorkflow.MoneyCyber,
                    onClick = { selected = CrisisWorkflow.MoneyCyber },
                )
                WorkflowChoice(
                    label = Strings.crisisNavigatorWorkflowPolice(),
                    isSelected = selected == CrisisWorkflow.Police,
                    onClick = { selected = CrisisWorkflow.Police },
                )
                WorkflowChoice(
                    label = Strings.crisisNavigatorWorkflowMedical(),
                    isSelected = selected == CrisisWorkflow.Medical,
                    onClick = { selected = CrisisWorkflow.Medical },
                )
            }
            Spacer(Modifier.height(18.dp))
            when (selected) {
                CrisisWorkflow.MoneyCyber -> WorkflowScriptCard(
                    title = Strings.crisisNavigatorScriptMoneyTitle(),
                    body = Strings.crisisNavigatorScriptMoneyBody(),
                )
                CrisisWorkflow.Police -> WorkflowScriptCard(
                    title = Strings.crisisNavigatorScriptPoliceTitle(),
                    body = Strings.crisisNavigatorScriptPoliceBody(),
                )
                CrisisWorkflow.Medical -> WorkflowScriptCard(
                    title = Strings.crisisNavigatorScriptMedicalTitle(),
                    body = Strings.crisisNavigatorScriptMedicalBody(),
                )
                null -> { }
            }
            if (selected != null) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ThemedSecondaryButton(
                        text = Strings.crisisNavigatorListenAloud(),
                        onClick = {
                            val w = selected ?: return@ThemedSecondaryButton
                            val script = spokenScriptFor(w).trim()
                            if (script.isNotEmpty()) {
                                speakPlainText(script, Strings.languageCode)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        minHeight = 48.dp,
                    )
                    ThemedSecondaryButton(
                        text = Strings.crisisNavigatorStopSpeaking(),
                        onClick = { stopPlainTextSpeech() },
                        minHeight = 48.dp,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = Strings.crisisHelpDisclaimer(),
                style = MaterialTheme.typography.labelSmall,
                color = c.textOnBackgroundSoft,
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = Strings.crisisNavigatorExpertsTitle(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textOnBackground,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = Strings.crisisNavigatorExpertsIntro(),
                style = MaterialTheme.typography.bodySmall,
                color = c.textOnBackgroundSoft,
            )
            Spacer(Modifier.height(12.dp))
            Strings.crisisNavigatorExpertResources().forEach { line ->
                ExpertHelplineCard(line = line, onOpenUrl = onOpenUrl)
                Spacer(Modifier.height(10.dp))
            }
        }
    }
    }
}

/** Full-width single-choice pill in the theme's chip colours (replaces the Material FilterChip). */
@Composable
private fun WorkflowChoice(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val c = TamixaTheme.colors
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .then(
                if (isSelected) Modifier.background(c.primaryButton.verticalBrush())
                else Modifier.background(c.chipFill)
            )
            .border(1.5.dp, if (isSelected) c.chipSelectedBorder else c.chipBorder, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (isSelected) c.chipSelectedText else c.chipText,
        )
    }
}

@Composable
private fun WorkflowScriptCard(title: String, body: String) {
    val c = TamixaTheme.colors
    Box(modifier = Modifier.fillMaxWidth().themedCard()) {
        Column(Modifier.padding(TamixaDesignTokens.cardContentPadding)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textHighlight,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = c.textPrimary,
            )
        }
    }
}

@Composable
private fun ExpertHelplineCard(
    line: CrisisHelpline,
    onOpenUrl: (String) -> Unit,
) {
    val c = TamixaTheme.colors
    Box(modifier = Modifier.fillMaxWidth().themedCard(RoundedCornerShape(TamixaTheme.shapes.tileRadius))) {
        Column(Modifier.padding(14.dp)) {
            Text(
                line.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary,
            )
            line.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                Spacer(Modifier.height(4.dp))
                Text(sub, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
            }
            Spacer(Modifier.height(10.dp))
            line.websiteUrl?.takeIf { it.isNotBlank() }?.let { url ->
                TextButton(onClick = { onOpenUrl(url) }) {
                    Text(Strings.crisisHelpOpenWebsite(), color = c.brand, fontWeight = FontWeight.Bold)
                }
            }
            line.phoneNumbers.forEach { raw ->
                val d = digitsForTel(raw)
                if (d.isNotEmpty()) {
                    TextButton(onClick = { onOpenUrl("tel:$d") }) {
                        Text(Strings.crisisHelpCall(raw), color = c.brand, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
