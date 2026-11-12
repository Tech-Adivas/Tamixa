package com.tamixa.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.components.ThemedSecondaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.safety.CrisisHelpline
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaTheme
import kotlinx.coroutines.launch

private fun digitsForTel(raw: String): String {
    val t = raw.trim()
    if (t.startsWith("+")) return "+" + t.drop(1).filter { it.isDigit() }
    return t.filter { it.isDigit() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrisisHelpScreen(
    initialVaultText: String,
    onSaveVault: suspend (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onBack: () -> Unit,
    onNavigateToCrisisNavigator: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    var vault by remember { mutableStateOf(initialVaultText) }
    var saveHint by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(initialVaultText) { vault = initialVaultText }
    val scroll = rememberScrollState()
    val c = TamixaTheme.colors

    Box(modifier = Modifier.fillMaxSize()) {
    ThemedScreenBackground(textScrim = true)
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.crisisHelpTitle(),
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
                text = Strings.crisisHelpIntro(),
                style = MaterialTheme.typography.bodyMedium,
                color = c.textOnBackgroundSoft,
            )
            onNavigateToCrisisNavigator?.let { go ->
                Spacer(Modifier.height(14.dp))
                ThemedSecondaryButton(
                    text = Strings.crisisNavigatorEntryFromHelp(),
                    onClick = go,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 48.dp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().themedCard()) {
                Column(Modifier.padding(TamixaDesignTokens.cardContentPadding)) {
                    Text(
                        Strings.crisisHelp1930Title(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = c.textHighlight,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        Strings.crisisHelpCyberFirstHourSteps(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textPrimary,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Strings.crisisHelpDirectorySections().forEach { section ->
                Text(
                    text = section.sectionTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = c.textOnBackground,
                    modifier = Modifier.padding(bottom = 8.dp).semantics { heading() },
                )
                section.lines.forEach { line ->
                    HelplineCard(line = line, onOpenUrl = onOpenUrl)
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            Text(
                Strings.crisisHelpVaultTitle(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textOnBackground,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                Strings.crisisHelpVaultHint(),
                style = MaterialTheme.typography.bodySmall,
                color = c.textOnBackgroundSoft,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = vault,
                onValueChange = { vault = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                placeholder = { Text(Strings.crisisHelpVaultPlaceholder()) },
                shape = RoundedCornerShape(TamixaDesignTokens.inputRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.brand,
                    unfocusedBorderColor = c.inputBorder,
                    focusedContainerColor = c.inputFill,
                    unfocusedContainerColor = c.inputFill,
                    focusedTextColor = c.inputText,
                    unfocusedTextColor = c.inputText,
                    focusedPlaceholderColor = c.inputLabel,
                    unfocusedPlaceholderColor = c.inputLabel,
                    cursorColor = c.inputText,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemedPrimaryButton(
                    text = Strings.crisisHelpVaultSave(),
                    onClick = {
                        scope.launch {
                            onSaveVault(vault.trim())
                            saveHint = Strings.crisisHelpVaultSaved()
                        }
                    },
                    minHeight = 48.dp,
                )
                saveHint?.let { h ->
                    Text(h, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = c.textOnBackground)
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                Strings.crisisHelpDisclaimer(),
                style = MaterialTheme.typography.labelSmall,
                color = c.textOnBackgroundSoft,
            )
        }
    }
    }
}

@Composable
private fun HelplineCard(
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
            line.note?.takeIf { it.isNotBlank() }?.let { n ->
                Spacer(Modifier.height(6.dp))
                Text(n, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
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
            line.smsNumber?.takeIf { it.isNotBlank() }?.let { sms ->
                val dest = digitsForTel(sms)
                if (dest.isNotEmpty()) {
                    TextButton(onClick = { onOpenUrl("sms:$dest") }) {
                        Text(Strings.crisisHelpSms(sms), color = c.brand, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
