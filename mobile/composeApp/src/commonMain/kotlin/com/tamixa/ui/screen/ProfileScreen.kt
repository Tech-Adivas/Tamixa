package com.tamixa.ui.screen

import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.sp
import com.tamixa.ui.components.ThemedSecondaryButton
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.ThemedIconBadge
import com.tamixa.ui.components.heritageCorners
import com.tamixa.ui.components.HeritageHeaderStyle
import com.tamixa.ui.theme.HeritagePalette
import com.tamixa.ui.theme.TamixaTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Abc
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tamixa.ui.components.ThemedPageHeader
import com.tamixa.ui.components.ThemedScreenBackground
import com.tamixa.ui.theme.TamixaPastel
import com.tamixa.ui.components.TamixaBottomBar
import com.tamixa.ui.components.TamixaTab
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.TamixaCardColors
import com.tamixa.ui.theme.TamixaColors
import com.tamixa.ui.theme.TamixaContentColors
import com.tamixa.ui.theme.TamixaDesignTokens
import com.tamixa.ui.components.TamixaPrimaryButton
import com.tamixa.ui.state.UiState
import com.tamixa.ui.state.dataOrNull
import com.tamixa.domain.CurrentUser
import com.tamixa.network.LifeSkillCountersResponseDto

/**
 * Unified Profile hub per MVP blueprint: My Voices, My Avatars, Favorite Stories,
 * Listening History, Premium Subscription, Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userState: UiState<CurrentUser>,
    onRetryLoadUser: () -> Unit,
    onUpdateProfile: (nickname: String?, displayName: String?) -> Unit,
    onNavigateToMyVoiceAndAvatar: () -> Unit,
    onNavigateToVoiceUpload: () -> Unit,
    onNavigateToAvatarUpload: () -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToListeningHistory: () -> Unit,
    onNavigateToShortContent: () -> Unit,
    onNavigateToSendStory: () -> Unit,
    onNavigateToAchievements: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    /** From a generated story linked to a child; enables reading level, streak, vocabulary, classroom. */
    educationChildId: Long? = null,
    /** Soft pillars from interactive Edu episodes; [lifeSkillChildOptions] from GET /profile + story-linked child. */
    lifeSkillCounters: LifeSkillCountersResponseDto? = null,
    lifeSkillCountersLoading: Boolean = false,
    lifeSkillChildOptions: List<Pair<Long, String>> = emptyList(),
    selectedLifeSkillChildId: Long? = null,
    onLifeSkillChildChange: (Long) -> Unit = {},
    onNavigateToReadingLevel: () -> Unit = {},
    onNavigateToReadingStreak: () -> Unit = {},
    onNavigateToVocabulary: () -> Unit = {},
    onNavigateToClassroom: () -> Unit = {},
    onNavigateToLifeReadiness: () -> Unit = {},
    onBack: () -> Unit
) {
    val user = userState.dataOrNull()
    val displayName = user?.displayNameOrFallback(Strings.profile()) ?: Strings.profile()

    Box(modifier = Modifier.fillMaxSize()) {
    ThemedScreenBackground()
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            ThemedPageHeader(
                heritageStyle = HeritageHeaderStyle.Strip,
                title = Strings.profile(),
                onBack = onBack,
            )
        },
        bottomBar = {
            TamixaBottomBar(
                selectedTab = TamixaTab.Profile,
                onHome = onNavigateToHome,
                onLibrary = onNavigateToLibrary,
                onFunAndLearn = onNavigateToShortContent,
                onProfile = { } // No-op when already on Profile
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = TamixaDesignTokens.screenPadding,
                        top = TamixaDesignTokens.screenPadding,
                        end = TamixaDesignTokens.screenPadding,
                        bottom = 0.dp
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(TamixaDesignTokens.sectionSpacing),
            ) {
                when (userState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary)
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = userState.message.ifBlank { Strings.somethingWentWrong() },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TamixaTheme.colors.textPrimary.copy(alpha = 0.9f)
                        )
                        TextButton(onClick = onRetryLoadUser) {
                            Text(
                                text = Strings.retry(),
                                color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand
                            )
                        }
                    }
                    else -> {
                        // User info section with premium styling
                        user?.let { 
                            ProfileHeaderCard(
                                user = it, 
                                onUpdateProfile = onUpdateProfile
                            ) 
                        }
                    }
                }
                
                // Learning Progress Section
                if (educationChildId != null && educationChildId > 0L) {
                    ProfileSectionCard(
                        title = Strings.profileLearningProgressSection(),
                        icon = Icons.AutoMirrored.Filled.MenuBook
                    ) {
                        ProfileMenuItem(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            label = Strings.readingLevelTitle(),
                            onClick = onNavigateToReadingLevel,
                            compact = true
                        )
                        Divider(
                            modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                            color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                        )
                        ProfileMenuItem(
                            icon = Icons.Filled.LocalFireDepartment,
                            label = Strings.readingStreakTitle(),
                            onClick = onNavigateToReadingStreak,
                            compact = true
                        )
                        Divider(
                            modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                            color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                        )
                        ProfileMenuItem(
                            icon = Icons.Filled.Abc,
                            label = Strings.vocabularyTitle(),
                            onClick = onNavigateToVocabulary,
                            compact = true
                        )
                        Divider(
                            modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                            color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                        )
                        ProfileMenuItem(
                            icon = Icons.Filled.Groups,
                            label = Strings.myClassrooms(),
                            onClick = onNavigateToClassroom,
                            compact = true
                        )
                    }
                }
                
                // Life Skills Practice Section
                if (lifeSkillChildOptions.isNotEmpty() &&
                    selectedLifeSkillChildId != null &&
                    selectedLifeSkillChildId > 0L &&
                    (lifeSkillCountersLoading || lifeSkillCounters != null)
                ) {
                    LifeSkillPracticeCard(
                        loading = lifeSkillCountersLoading,
                        counters = lifeSkillCounters,
                        childOptions = lifeSkillChildOptions,
                        selectedChildId = selectedLifeSkillChildId,
                        onChildSelected = onLifeSkillChildChange,
                    )
                }
                
                // Quick Actions Section
                ProfileSectionCard(
                    title = Strings.quickActions(),
                    icon = Icons.Filled.AutoAwesome
                ) {
                    ProfileMenuItem(
                        icon = Icons.Filled.Mic,
                        label = Strings.tabMyVoiceAndAvatar(),
                        onClick = onNavigateToMyVoiceAndAvatar,
                        compact = true,
                        art = TamixaTheme.assets.actionVoice
                    )
                    Divider(
                        modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                    )
                    ProfileMenuItem(
                        icon = Icons.Filled.Favorite,
                        label = Strings.favorites(),
                        onClick = onNavigateToFavorites,
                        compact = true,
                        art = TamixaTheme.assets.actionFavorites
                    )
                    Divider(
                        modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                    )
                    ProfileMenuItem(
                        icon = Icons.Filled.History,
                        label = Strings.listeningHistory(),
                        onClick = onNavigateToListeningHistory,
                        compact = true,
                        art = TamixaTheme.assets.actionHistory
                    )
                    Divider(
                        modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                    )
                    ProfileMenuItem(
                        icon = Icons.Filled.EmojiEvents,
                        label = Strings.achievements(),
                        onClick = onNavigateToAchievements,
                        compact = true
                    )
                }
                
                // Settings & Subscription Section
                ProfileSectionCard(
                    title = Strings.settingsAndMore(),
                    icon = Icons.Filled.Settings
                ) {
                    ProfileMenuItem(
                        icon = Icons.Filled.WorkspacePremium,
                        label = Strings.premiumSubscription(),
                        onClick = onNavigateToSubscription,
                        compact = true
                    )
                    Divider(
                        modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                    )
                    ProfileMenuItem(
                        icon = Icons.Filled.AutoAwesome,
                        label = Strings.lifeReadinessMenuItem(),
                        onClick = onNavigateToLifeReadiness,
                        compact = true
                    )
                    Divider(
                        modifier = Modifier.padding(horizontal = TamixaDesignTokens.contentPaddingHorizontal),
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.divider else TamixaTheme.colors.textPrimary.copy(alpha = 0.1f)
                    )
                    ProfileMenuItem(
                        icon = Icons.Filled.Settings,
                        label = Strings.settings(),
                        onClick = onNavigateToSettings,
                        compact = true
                    )
                }
                
                Spacer(Modifier.height(TamixaDesignTokens.cardSpacing))
            }
        }
    }
}
    }

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = if (TamixaTheme.isAncient) 2.dp else 1.dp, color = if (TamixaTheme.isAncient) TamixaTheme.colors.cardBorder else Color.White, shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge)).then(if (TamixaTheme.isAncient) Modifier.heritageCorners() else Modifier),
        shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge),
        colors = CardDefaults.cardColors(
            containerColor = TamixaTheme.colors.cardFillStrong,
            contentColor = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Section header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = TamixaDesignTokens.contentPaddingHorizontal,
                        vertical = TamixaDesignTokens.smallSpacing
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing)
            ) {
                if (TamixaTheme.isAncient) {
                    ThemedIconBadge(icon, size = 44.dp)
                } else Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = TamixaTheme.colors.brand.copy(alpha = 0.15f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary
                )
            }
            
            // Section content
            content()
        }
    }
}

@Composable
private fun ProfileHeaderCard(
    user: CurrentUser,
    onUpdateProfile: (nickname: String?, displayName: String?) -> Unit
) {
    val hasProfileData = user.nickname?.trim()?.isNotBlank() == true ||
        user.displayName?.trim()?.isNotBlank() == true
    var isEditing by remember { mutableStateOf(!hasProfileData) }
    var nickname by remember(user.nickname, isEditing) { mutableStateOf(user.nickname ?: "") }
    var displayName by remember(user.displayName, isEditing) { mutableStateOf(user.displayName ?: "") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = if (TamixaTheme.isAncient) 2.dp else 1.dp, color = if (TamixaTheme.isAncient) TamixaTheme.colors.cardBorder else Color.White, shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge)).then(if (TamixaTheme.isAncient) Modifier.heritageCorners() else Modifier),
        shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge),
        colors = CardDefaults.cardColors(
            containerColor = TamixaTheme.colors.cardFillStrong,
            contentColor = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(TamixaDesignTokens.contentPaddingHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing)
        ) {
            Spacer(Modifier.height(4.dp))
            
            // Avatar: in the dev local test, show the active locally saved photo (picked on My voice & Avatar);
            // otherwise, or when no photo is saved, the default person icon.
            val localAvatarUri by androidx.compose.runtime.produceState<String?>(initialValue = null) {
                if (com.tamixa.platform.isLocalVoiceRecordingTestEnabled()) {
                    value = com.tamixa.platform.getActiveLocalAvatarImageUri()
                }
            }
            Box(
                modifier = Modifier
                    .size(if (TamixaTheme.isAncient) 132.dp else 96.dp)
                    .background(
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.brandSoft else TamixaTheme.colors.brandSoft,
                        shape = CircleShape
                    )
                    .border(
                        width = if (TamixaTheme.isAncient) 4.dp else 3.dp,
                        color = if (TamixaTheme.isAncient) HeritagePalette.goldBright else TamixaTheme.colors.brand.copy(alpha = 0.5f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                val photoUri = localAvatarUri
                if (photoUri != null) {
                    coil3.compose.AsyncImage(
                        model = photoUri,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(CircleShape)
                    )
                } else {
                    androidx.compose.foundation.Image(
                        painter = org.jetbrains.compose.resources.painterResource(
                            TamixaTheme.assets.avatarDefault,
                        ),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().padding(3.dp).clip(CircleShape),
                    )
                }
            }
            
            if (isEditing) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(Strings.name()) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputBorder else TamixaTheme.colors.brand,
                        unfocusedBorderColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputBorder else TamixaTheme.colors.brand.copy(alpha = 0.5f),
                        focusedContainerColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputFill else Color.Transparent,
                        unfocusedContainerColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputFill else Color.Transparent,
                        unfocusedLabelColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputLabel else TamixaTheme.colors.textSecondary,
                        focusedLabelColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputLabel else TamixaTheme.colors.brand,
                        cursorColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputText else TamixaTheme.colors.brand,
                        focusedTextColor = TamixaTheme.colors.textPrimary,
                        unfocusedTextColor = TamixaTheme.colors.textPrimary
                    )
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text(Strings.nickname()) },
                    placeholder = { Text(Strings.nicknameHint()) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputBorder else TamixaTheme.colors.brand,
                        unfocusedBorderColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputBorder else TamixaTheme.colors.brand.copy(alpha = 0.5f),
                        focusedContainerColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputFill else Color.Transparent,
                        unfocusedContainerColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputFill else Color.Transparent,
                        unfocusedLabelColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputLabel else TamixaTheme.colors.textSecondary,
                        focusedLabelColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputLabel else TamixaTheme.colors.brand,
                        cursorColor = if (TamixaTheme.isAncient) TamixaTheme.colors.inputText else TamixaTheme.colors.brand,
                        focusedTextColor = TamixaTheme.colors.textPrimary,
                        unfocusedTextColor = TamixaTheme.colors.textPrimary
                    )
                )
                if (TamixaTheme.isAncient) Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ThemedSecondaryButton(
                        text = Strings.cancel(),
                        onClick = { isEditing = false },
                        textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        minHeight = 54.dp,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedPrimaryButton(
                        text = Strings.save(),
                        onClick = {
                            onUpdateProfile(
                                nickname.trim().takeIf { it.isNotBlank() },
                                displayName.trim().takeIf { it.isNotBlank() }
                            )
                            isEditing = false
                        },
                        textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        minHeight = 54.dp,
                        modifier = Modifier.weight(1f),
                    )
                } else Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing)
                ) {
                    OutlinedButton(
                        onClick = { isEditing = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(text = Strings.cancel(), color = TamixaTheme.colors.brand)
                    }
                    TamixaPrimaryButton(
                        onClick = {
                            onUpdateProfile(
                                nickname.trim().takeIf { it.isNotBlank() },
                                displayName.trim().takeIf { it.isNotBlank() }
                            )
                            isEditing = false
                        },
                        text = Strings.save(),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(
                    text = user.displayNameOrFallback(Strings.profile()),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary
                )
                if (user.nickname?.trim()?.isNotBlank() == true) {
                    Text(
                        text = "@${user.nickname}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.textSecondary else TamixaTheme.colors.textSecondary
                    )
                }
                TextButton(onClick = { isEditing = true }) {
                    Text(text = Strings.edit(), color = if (TamixaTheme.isAncient) TamixaTheme.colors.textHighlight else TamixaTheme.colors.brand)
                }
            }
            
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun LifeSkillPracticeCard(
    loading: Boolean,
    counters: LifeSkillCountersResponseDto?,
    childOptions: List<Pair<Long, String>>,
    selectedChildId: Long,
    onChildSelected: (Long) -> Unit,
) {
    var childMenuExpanded by remember { mutableStateOf(false) }
    val selectedLabel = childOptions.find { it.first == selectedChildId }?.second
        ?: Strings.lifeSkillPracticeUnnamedChild()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = if (TamixaTheme.isAncient) 2.dp else 1.dp, color = if (TamixaTheme.isAncient) TamixaTheme.colors.cardBorder else Color.White, shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge)).then(if (TamixaTheme.isAncient) Modifier.heritageCorners() else Modifier),
        shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge),
        colors = CardDefaults.cardColors(
            containerColor = TamixaTheme.colors.cardFillStrong,
            contentColor = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = TamixaDesignTokens.contentPaddingHorizontal,
                    vertical = TamixaDesignTokens.contentPaddingHorizontal,
                ),
            verticalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing),
        ) {
            // Section header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = TamixaTheme.colors.brand.copy(alpha = 0.15f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand
                    )
                }
                Text(
                    text = Strings.lifeSkillPracticeTitle(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary,
                )
            }
            
            if (childOptions.size > 1) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { childMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${Strings.lifeSkillPracticeChooseChild()}: $selectedLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary,
                        )
                    }
                    DropdownMenu(
                        expanded = childMenuExpanded,
                        onDismissRequest = { childMenuExpanded = false },
                    ) {
                        childOptions.forEach { (cid, name) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    onChildSelected(cid)
                                    childMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
            
            Text(
                text = Strings.lifeSkillPracticeDisclaimer(),
                style = MaterialTheme.typography.bodySmall,
                color = TamixaTheme.colors.textPrimary.copy(alpha = 0.75f),
            )
            
            if (loading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand,
                    )
                }
            } else if (counters != null) {
                Spacer(Modifier.height(4.dp))
                LifeSkillPillarRow(Strings.lifeSkillPillarWisdom(), counters.wisdom)
                LifeSkillPillarRow(Strings.lifeSkillPillarSocial(), counters.social)
                LifeSkillPillarRow(Strings.lifeSkillPillarMoney(), counters.money)
                LifeSkillPillarRow(Strings.lifeSkillPillarBalance(), counters.balance)
            }
        }
    }
}

@Composable
private fun LifeSkillPillarRow(label: String, value: Int) {
    val frac = (value / 40f).coerceIn(0f, 1f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(TamixaTheme.colors.brand.copy(alpha = 0.15f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(TamixaTheme.colors.brand.copy(alpha = 0.88f)),
            )
        }
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    compact: Boolean = false,
    /** Theme artwork that replaces the icon badge when the active theme supplies one. */
    art: DrawableResource? = null,
) {
    if (compact) {
        // Compact mode for items inside section cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(
                    horizontal = TamixaDesignTokens.contentPaddingHorizontal,
                    vertical = TamixaDesignTokens.smallSpacing,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing)
        ) {
            if (art != null) {
                Image(painterResource(art), contentDescription = null, modifier = Modifier.size(56.dp))
            } else if (TamixaTheme.isAncient) {
                ThemedIconBadge(icon, size = 52.dp)
            } else Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(TamixaTheme.colors.brandSoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (TamixaTheme.isAncient) FontWeight.Bold else FontWeight.SemiBold, fontSize = if (TamixaTheme.isAncient) 19.sp else MaterialTheme.typography.bodyLarge.fontSize),
                color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary.copy(alpha = 0.5f)
            )
        }
    } else {
        // Standalone card mode (not currently used but kept for flexibility)
        Card(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .border(width = if (TamixaTheme.isAncient) 2.dp else 1.dp, color = if (TamixaTheme.isAncient) TamixaTheme.colors.cardBorder else Color.White, shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge)).then(if (TamixaTheme.isAncient) Modifier.heritageCorners() else Modifier),
            shape = RoundedCornerShape(TamixaDesignTokens.cardRadiusLarge),
            colors = CardDefaults.cardColors(
                containerColor = TamixaTheme.colors.cardFillStrong,
                contentColor = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = TamixaDesignTokens.contentPaddingHorizontal,
                        vertical = 14.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TamixaDesignTokens.smallSpacing)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = TamixaTheme.colors.brand.copy(alpha = 0.15f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(24.dp),
                        tint = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.brand
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = if (TamixaTheme.isAncient) TamixaTheme.colors.textPrimary else TamixaTheme.colors.textPrimary.copy(alpha = 0.6f)
                )
            }
        }
    }
}
