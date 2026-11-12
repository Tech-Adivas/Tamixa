package com.tamixa.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.tamixa.network.ClassroomDto
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassroomScreen(
    classrooms: List<ClassroomDto>,
    loading: Boolean,
    error: String?,
    joinLoading: Boolean,
    joinError: String?,
    joinSuccess: ClassroomDto?,
    onRetry: () -> Unit,
    onJoin: (code: String) -> Unit,
    onClearJoin: () -> Unit,
    onBack: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }

    // Show success snackbar
    LaunchedEffect(joinSuccess) {
        if (joinSuccess != null) {
            codeInput = ""
            onClearJoin()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.myClassrooms(),
                onBack = onBack,
                useTransparentBackground = true
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(TamixaDesignTokens.screenPadding),
                verticalArrangement = Arrangement.spacedBy(TamixaDesignTokens.cardSpacing),
                contentPadding = PaddingValues(bottom = TamixaDesignTokens.screenPaddingBottomWithNav)
            ) {
                // Join classroom card
                item {
                    Box(modifier = Modifier.fillMaxWidth().themedCard()) {
                        Column(
                            modifier = Modifier.padding(TamixaDesignTokens.cardContentPadding),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(Strings.classroomJoinCardTitle(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TamixaTheme.colors.textPrimary)
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it.uppercase().take(6) },
                                label = { Text(Strings.classroomCodeLabel()) },
                                placeholder = { Text(Strings.classroomCodePlaceholder()) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = {
                                    if (codeInput.length == 6) onJoin(codeInput)
                                }),
                                isError = joinError != null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TamixaTheme.colors.brand,
                                    unfocusedBorderColor = TamixaTheme.colors.inputBorder,
                                    focusedContainerColor = TamixaTheme.colors.inputFill,
                                    unfocusedContainerColor = TamixaTheme.colors.inputFill,
                                    focusedTextColor = TamixaTheme.colors.inputText,
                                    unfocusedTextColor = TamixaTheme.colors.inputText,
                                    focusedLabelColor = TamixaTheme.colors.brand,
                                    unfocusedLabelColor = TamixaTheme.colors.inputLabel,
                                    focusedPlaceholderColor = TamixaTheme.colors.inputLabel,
                                    unfocusedPlaceholderColor = TamixaTheme.colors.inputLabel,
                                    cursorColor = TamixaTheme.colors.inputText,
                                )
                            )
                            joinError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            Button(
                                onClick = { onJoin(codeInput) },
                                enabled = codeInput.length == 6 && !joinLoading,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius)
                            ) {
                                if (joinLoading) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Text(Strings.classroomJoinButton())
                                }
                            }
                        }
                    }
                }

                // Classrooms list
                if (loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = TamixaTheme.colors.textOnBackground)
                        }
                    }
                } else if (error != null) {
                    item {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, modifier = Modifier.themedCard().padding(12.dp))
                            TextButton(onClick = onRetry) { Text(Strings.retry(), color = TamixaTheme.colors.link) }
                        }
                    }
                } else if (classrooms.isEmpty()) {
                    item {
                        Text(
                            Strings.classroomsEmptyMessage(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TamixaTheme.colors.textOnBackgroundSoft,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                } else {
                    item {
                        Text(Strings.myClassrooms(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TamixaTheme.colors.textOnBackground)
                    }
                    items(classrooms) { classroom ->
                        Box(modifier = Modifier.fillMaxWidth().themedCard(RoundedCornerShape(TamixaDesignTokens.cardRadiusMedium))) {
                            Column(modifier = Modifier.padding(TamixaDesignTokens.cardContentPadding), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(classroom.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = TamixaTheme.colors.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    classroom.subject?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = TamixaTheme.colors.textSecondary) }
                                    classroom.gradeLevel?.let {
                                        Text(
                                            "• ${Strings.classroomGradeLabel(it)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TamixaTheme.colors.textSecondary,
                                        )
                                    }
                                }
                                Text(Strings.classroomCodeDisplay(classroom.code), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TamixaTheme.colors.textHighlight)
                            }
                        }
                    }
                }
            }
        }
    }
}
