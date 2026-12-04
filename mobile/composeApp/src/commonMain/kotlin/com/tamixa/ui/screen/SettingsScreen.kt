package com.tamixa.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.network.ConsentRecordDto
import com.tamixa.network.ExportJobDto
import com.tamixa.network.ListeningProgressDto
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaLanguageLogo
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.components.ThemedChip
import com.tamixa.ui.components.ThemedIconBadge
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.theme.TamixaDialogDefaults
import com.tamixa.ui.theme.TamixaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    languageCode: String,
    useSystemTheme: Boolean = true,
    darkMode: Boolean,
    preferredVoiceProfile: String = com.tamixa.util.TamixaConstants.VOICE_PROFILE_DEFAULT,
    consentRecords: List<ConsentRecordDto>,
    exportJobs: List<ExportJobDto>,
    listeningProgress: ListeningProgressDto?,
    settingsLoading: Boolean,
    settingsLoadError: String? = null,
    exporting: Boolean,
    onLanguageChange: (String) -> Unit,
    onUseSystemThemeChange: (Boolean) -> Unit = {},
    onDarkModeChange: (Boolean) -> Unit,
    themeMode: com.tamixa.ui.theme.TamixaThemeMode = com.tamixa.ui.theme.TamixaThemeMode.Default,
    onThemeModeChange: (com.tamixa.ui.theme.TamixaThemeMode) -> Unit = {},
    onPreferredVoiceChange: (String) -> Unit = {},
    onLoadSettings: () -> Unit,
    onRequestDataExport: () -> Unit,
    onOpenUrl: (String) -> Unit = {},
    onLogout: () -> Unit,
    onDeleteAccount: (() -> Unit)? = null,
    onBack: () -> Unit,
    onNavigateToVoiceUpload: (() -> Unit)? = null,
    onNavigateToAvatarUpload: (() -> Unit)? = null,
    onNavigateToSubscription: (() -> Unit)? = null,
    isPremiumForAvatar: Boolean = false,
    isPremiumForVoice: Boolean = false,
    onNavigateToHome: () -> Unit = {},
    onNavigateToAvatar: () -> Unit = {},
    onNavigateToVoice: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToMyVoiceAndAvatar: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToShortContent: () -> Unit = {},
    onNavigateToProfile: () -> Unit = {},
    onNavigateToCrisisHelp: (() -> Unit)? = null,
    storyArtPersonalizationOptIn: Boolean = false,
    onStoryArtPersonalizationOptInChange: (Boolean) -> Unit = {},
    voiceAnswersEnabled: Boolean = false,
    onVoiceAnswersEnabledChange: (Boolean) -> Unit = {},
    apiBaseUrlOverride: String = "",
    subscriptionWebUrlOverride: String = "",
    serverEnvironmentMessage: String? = null,
    serverEnvironmentError: String? = null,
    onApiBaseUrlOverrideChange: (String) -> Unit = {},
    onSubscriptionWebUrlOverrideChange: (String) -> Unit = {},
    onSaveServerEnvironment: () -> Unit = {},
    onClearServerEnvironment: () -> Unit = {},
    onDismissServerEnvironmentMessage: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showVoiceAnswersConsent by remember { mutableStateOf(false) }
    val c = TamixaTheme.colors

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            com.tamixa.ui.components.TamixaScreenTopBar(
                title = Strings.settings(),
                onBack = onBack,
                useTransparentBackground = true
            )
        },
        bottomBar = {
            TamixaBottomBar(
                selectedTab = TamixaTab.Settings,
                onHome = onNavigateToHome,
                onLibrary = onNavigateToLibrary,
                onFunAndLearn = onNavigateToShortContent,
                onProfile = onNavigateToProfile
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AppScreenBackground(showClouds = false)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(TamixaDesignTokens.screenPadding)
                    .verticalScroll(scrollState)
                    .padding(bottom = TamixaDesignTokens.screenPaddingBottomWithNav)
            ) {
            if (settingsLoadError != null) {
                SettingsCard {
                    Text(
                        text = settingsLoadError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = onLoadSettings) {
                        Text(Strings.retry(), color = c.brand)
                    }
                }
                Spacer(Modifier.height(TamixaDesignTokens.sectionSpacing))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                TamixaLanguageLogo(
                    languageCode = languageCode,
                    size = 120.dp
                )
            }
            Spacer(Modifier.height(TamixaDesignTokens.sectionSpacing))
            SettingsCard {
                SettingsCardHeader(Strings.selectLanguage(), Icons.Filled.Language)
                Spacer(Modifier.height(TamixaDesignTokens.smallSpacing))
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsChoiceChip(Strings.tamil(), languageCode == "ta") { onLanguageChange("ta") }
                        SettingsChoiceChip(Strings.hindi(), languageCode == "hi") { onLanguageChange("hi") }
                        SettingsChoiceChip(Strings.english(), languageCode == "en") { onLanguageChange("en") }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsChoiceChip(Strings.telugu(), languageCode == "te") { onLanguageChange("te") }
                        SettingsChoiceChip(Strings.kannada(), languageCode == "kn") { onLanguageChange("kn") }
                        SettingsChoiceChip(Strings.malayalam(), languageCode == "ml") { onLanguageChange("ml") }
                    }
                }
            }
            onNavigateToCrisisHelp?.let { go ->
                Spacer(Modifier.height(TamixaDesignTokens.sectionSpacing))
                SettingsCard {
                    SettingsCardHeader(Strings.crisisHelpSettingsTitle(), Icons.Filled.Phone)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        Strings.crisisHelpSettingsSubtitle(),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = c.textSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    ThemedPrimaryButton(
                        text = Strings.crisisHelpOpenDirectory(),
                        onClick = go,
                        minHeight = 48.dp,
                    )
                }
            }
            Spacer(Modifier.height(TamixaDesignTokens.sectionSpacing))
            SettingsCard {
                SettingsCardHeader(Strings.preferredNarrationVoice(), Icons.Filled.RecordVoiceOver)
                Spacer(Modifier.height(4.dp))
                Text(
                    Strings.useVoiceGloballyHint(),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = c.textSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsChoiceChip(
                        Strings.voiceLabel("default", false),
                        preferredVoiceProfile == com.tamixa.util.TamixaConstants.VOICE_PROFILE_DEFAULT
                    ) { onPreferredVoiceChange(com.tamixa.util.TamixaConstants.VOICE_PROFILE_DEFAULT) }
                    SettingsChoiceChip(Strings.voiceLabel("calm", true), preferredVoiceProfile == "calm") {
                        onPreferredVoiceChange("calm")
                    }
                    SettingsChoiceChip(Strings.voiceLabel("family", false), preferredVoiceProfile == "family") {
                        onPreferredVoiceChange("family")
                    }
                }
            }
            Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            SettingsCard {
                SettingsSwitchRow(
                    title = Strings.storyArtPersonalizationSettingTitle(),
                    summary = Strings.storyArtPersonalizationSettingSummary(),
                    checked = storyArtPersonalizationOptIn,
                    onCheckedChange = onStoryArtPersonalizationOptInChange
                )
            }
            Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            SettingsCard {
                SettingsSwitchRow(
                    title = Strings.voiceAnswersSettingTitle(),
                    summary = Strings.voiceAnswersSettingSummary(),
                    checked = voiceAnswersEnabled,
                    onCheckedChange = { on ->
                        // Turning on sends the child's voice to the speech service, so a parent agrees first.
                        if (on) showVoiceAnswersConsent = true else onVoiceAnswersEnabledChange(false)
                    }
                )
            }
            if (showVoiceAnswersConsent) {
                AlertDialog(
                    onDismissRequest = { showVoiceAnswersConsent = false },
                    shape = TamixaDialogDefaults.shape,
                    title = { Text(Strings.voiceAnswersConsentTitle()) },
                    text = { Text(Strings.voiceAnswersConsentMessage()) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showVoiceAnswersConsent = false
                                onVoiceAnswersEnabledChange(true)
                            },
                            shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius)
                        ) {
                            Text(Strings.voiceAnswersConsentAgree())
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showVoiceAnswersConsent = false }) {
                            Text(Strings.cancel())
                        }
                    }
                )
            }
            Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            onNavigateToVoiceUpload?.let { onVoice ->
                SettingsCard(
                    onClick = {
                        if (isPremiumForVoice || onNavigateToSubscription == null) {
                            onVoice()
                        } else {
                            onNavigateToSubscription()
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ThemedIconBadge(Icons.Filled.Mic)
                        Spacer(Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                Strings.voiceUpload(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = c.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                Strings.useVoiceForStories(),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textSecondary
                            )
                        }
                        if (isPremiumForVoice) {
                            TextButton(onClick = { onVoice() }) {
                                Text(
                                    Strings.voiceUpload(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.brand
                                )
                            }
                        } else {
                            TextButton(onClick = { onNavigateToSubscription?.invoke() }) {
                                Text(
                                    Strings.upgrade(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.brand
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            }
            onNavigateToAvatarUpload?.let { onAvatar ->
                // Same behaviour as the voice row: premium (or no subscription route) opens the upload,
                // otherwise the card and its "Upgrade" action open the Subscription screen.
                val onAvatarClick: () -> Unit = {
                    if (isPremiumForAvatar || onNavigateToSubscription == null) {
                        onAvatar()
                    } else {
                        onNavigateToSubscription()
                    }
                }
                SettingsCard(onClick = onAvatarClick) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ThemedIconBadge(Icons.Filled.Face)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            Strings.avatarUpload(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = c.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (!isPremiumForAvatar) {
                            TextButton(onClick = onAvatarClick) {
                                Text(
                                    Strings.upgrade(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.brand
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            }
            com.tamixa.ui.components.ThemeModePicker(
                selected = themeMode,
                onSelect = onThemeModeChange,
                modifier = Modifier.themedCard(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        Strings.useSystemTheme(),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = c.textPrimary,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Switch(
                        checked = useSystemTheme,
                        onCheckedChange = onUseSystemThemeChange,
                        colors = themedSwitchColors()
                    )
                }
                if (!useSystemTheme) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            Strings.darkMode(),
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                            color = c.textSecondary,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Switch(
                            checked = darkMode,
                            onCheckedChange = onDarkModeChange,
                            colors = themedSwitchColors()
                        )
                    }
                }
            }

            if (settingsLoading) {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = c.textOnBackground)
                }
            } else {
                listeningProgress?.let { p ->
                    Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
                    SettingsCard {
                        SettingsCardHeader(Strings.listeningProgress(), Icons.Filled.Headphones)
                        Spacer(Modifier.height(12.dp))
                        Text("${Strings.storiesStarted()}: ${p.storiesStarted}", style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
                        Text("${Strings.storiesCompleted()}: ${p.storiesCompleted}", style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
                        Text("${Strings.completionRate()}: ${(p.completionRate * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
                    }
                }

                Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
                SettingsCard {
                    SettingsCardHeader(Strings.consentHistory(), Icons.Filled.VerifiedUser)
                    Spacer(Modifier.height(12.dp))
                    if (consentRecords.isEmpty()) {
                        Text(Strings.noConsentRecords(), style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    } else {
                        consentRecords.forEachIndexed { i, record ->
                            Text("${record.consentType} (v${record.version}) — ${record.grantedAt}", style = MaterialTheme.typography.bodySmall)
                            if (i < consentRecords.size - 1) Spacer(Modifier.height(4.dp))
                        }
                    }
                }

                Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
                SettingsCard {
                    SettingsCardHeader(Strings.dataExport(), Icons.Filled.Download)
                    Spacer(Modifier.height(12.dp))
                    Text(Strings.dataExportDescription(), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    ThemedPrimaryButton(
                        text = if (exporting) Strings.requesting() else Strings.requestDataExport(),
                        onClick = onRequestDataExport,
                        enabled = !exporting,
                        minHeight = 48.dp,
                    )
                    if (exportJobs.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        exportJobs.forEach { j ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Job #${j.id}: ${j.status} — ${j.requestedAt}", style = MaterialTheme.typography.bodySmall)
                                if (j.downloadUrl != null) {
                                    Spacer(Modifier.padding(8.dp))
                                    TextButton(onClick = { onOpenUrl(j.downloadUrl) }) {
                                        Text(Strings.download(), color = c.brand)
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
            }

            if (onDeleteAccount != null) {
                Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
                SettingsCard {
                    SettingsCardHeader(
                        Strings.deleteAccount(),
                        Icons.Filled.Delete,
                        titleColor = MaterialTheme.colorScheme.error,
                        iconTint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(Strings.deleteAccountDescription(), style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { showDeleteAccountDialog = true },
                        shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(Strings.deleteAccount())
                    }
                }
                if (showDeleteAccountDialog) {
                    AlertDialog(
                        onDismissRequest = { showDeleteAccountDialog = false },
                        shape = TamixaDialogDefaults.shape,
                        title = { Text(Strings.deleteAccount()) },
                        text = { Text(Strings.deleteAccountDescription()) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showDeleteAccountDialog = false
                                    onDeleteAccount()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(Strings.deleteAccountConfirm())
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteAccountDialog = false }) {
                                Text(Strings.cancel())
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(TamixaDesignTokens.sectionSpacing))
            // Drawn on the screen background, so it gets its own card fill to stay readable on both themes.
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(TamixaTheme.shapes.buttonRadius),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = c.cardFillStrong,
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(Strings.logout(), fontWeight = FontWeight.Bold)
            }
            if (showLogoutConfirm) {
                AlertDialog(
                    onDismissRequest = { showLogoutConfirm = false },
                    shape = TamixaDialogDefaults.shape,
                    title = { Text(Strings.logoutConfirmTitle()) },
                    text = { Text(Strings.logoutConfirmMessage()) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showLogoutConfirm = false
                                onLogout()
                            },
                            shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius)
                        ) {
                            Text(Strings.logout())
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showLogoutConfirm = false }) {
                            Text(Strings.cancel())
                        }
                    }
                )
            }
        }
        }
    }
}

/** Settings card: same themed surface as the Me screen cards; untinted text inside defaults to [textPrimary]. */
@Composable
private fun SettingsCard(
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides TamixaTheme.colors.textPrimary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .themedCard()
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(TamixaDesignTokens.cardContentPadding),
            content = content,
        )
    }
}

/** Card title with a themed icon badge, like the section headers on the Me screen. */
@Composable
private fun SettingsCardHeader(
    title: String,
    icon: ImageVector,
    titleColor: Color = TamixaTheme.colors.textPrimary,
    iconTint: Color? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThemedIconBadge(icon, iconTint = iconTint)
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            style = TextStyle(
                fontFamily = TamixaTheme.fonts.display,
                fontWeight = FontWeight.Bold,
                fontSize = MaterialTheme.typography.titleLarge.fontSize,
            ),
            color = titleColor,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
    }
}

/** Pill choice (language / narration voice) using the themed chip; keeps the selected state for screen readers. */
@Composable
private fun SettingsChoiceChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    ThemedChip(
        text = label,
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.semantics { selected = isSelected },
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = TamixaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = c.textPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                color = c.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = themedSwitchColors()
        )
    }
}

/** Switch in the theme's brand colour (violet / emerald) with a soft panel track when off. */
@Composable
private fun themedSwitchColors(): SwitchColors {
    val c = TamixaTheme.colors
    return SwitchDefaults.colors(
        checkedThumbColor = c.chipSelectedText,
        checkedTrackColor = c.brand,
        checkedBorderColor = c.brand,
        uncheckedThumbColor = c.textSecondary,
        uncheckedTrackColor = c.panelFill,
        uncheckedBorderColor = c.textSecondary,
    )
}
