package com.tamixa.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tamixa.network.QuizDto
import com.tamixa.network.QuizResultDto
import com.tamixa.ui.components.AppScreenBackground
import com.tamixa.ui.components.ThemedPrimaryButton
import com.tamixa.ui.components.themedCard
import com.tamixa.ui.components.TamixaScreenTopBar
import com.tamixa.ui.strings.Strings
import com.tamixa.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    quiz: QuizDto?,
    result: QuizResultDto?,
    loading: Boolean,
    error: String?,
    /** From navigation; must be > 0 to submit answers to the API. */
    quizChildId: Long = 0L,
    onSubmit: (answers: Map<String, String>) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    val answers = remember { mutableStateMapOf<String, String>() }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            TamixaScreenTopBar(
                title = Strings.storyQuiz(),
                onBack = onBack,
                useTransparentBackground = true
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            AppScreenBackground(showStars = true, showClouds = true, animateStars = false)
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TamixaTheme.colors.brand)
                }
                error != null -> Column(
                    Modifier.fillMaxSize().padding(TamixaDesignTokens.screenPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TamixaTheme.colors.textOnBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onBack) { Text(Strings.back(), color = TamixaTheme.colors.link) }
                }
                quiz != null && quizChildId <= 0L -> Column(
                    Modifier.fillMaxSize().padding(TamixaDesignTokens.screenPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        Strings.storyQuizNeedsChildProfile(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TamixaTheme.colors.textOnBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    TextButton(onClick = onBack) { Text(Strings.close(), color = TamixaTheme.colors.link) }
                }
                result != null -> QuizResultView(result = result, onDone = onDone)
                quiz != null -> QuizQuestionsView(
                    quiz = quiz,
                    answers = answers,
                    onSubmit = { onSubmit(answers.toMap()) }
                )
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        Strings.storyQuizNoQuizAvailable(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TamixaTheme.colors.textOnBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(TamixaDesignTokens.screenPadding),
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun QuizQuestionsView(
    quiz: QuizDto,
    answers: MutableMap<String, String>,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(TamixaDesignTokens.screenPadding)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(TamixaDesignTokens.cardSpacing)
    ) {
        Text(
            text = Strings.storyQuizQuestionCount(quiz.questions.size),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = TamixaTheme.colors.textOnBackgroundSoft
        )

        val c = TamixaTheme.colors
        val questionShape = RoundedCornerShape(TamixaTheme.shapes.cardRadius)
        quiz.questions.forEachIndexed { index, question ->
            Card(
                modifier = Modifier.fillMaxWidth().themedCard(questionShape),
                shape = questionShape,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(TamixaDesignTokens.cardContentPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${index + 1}. ${question.text}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = c.textPrimary
                    )
                    if (question.options != null) {
                        question.options.forEach { option ->
                            val selected = answers[question.id] == option
                            OutlinedButton(
                                onClick = { answers[question.id] = option },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(TamixaDesignTokens.buttonRadius),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) c.brandSoft else c.panelFill
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) c.brand else c.chipBorder
                                )
                            ) {
                                Text(
                                    text = option,
                                    color = c.textPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    } else {
                        // Free text answer
                        OutlinedTextField(
                            value = answers[question.id] ?: "",
                            onValueChange = { answers[question.id] = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(Strings.storyQuizYourAnswerPlaceholder()) },
                            singleLine = true
                        )
                    }
                }
            }
        }

        val allAnswered = quiz.questions.all { answers.containsKey(it.id) }
        ThemedPrimaryButton(
            text = Strings.storyQuizSubmit(),
            onClick = onSubmit,
            enabled = allAnswered,
            minHeight = 48.dp,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (allAnswered) 1f else 0.5f)
        )
    }
}

@Composable
private fun QuizResultView(result: QuizResultDto, onDone: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(TamixaDesignTokens.screenPadding),
        contentAlignment = Alignment.Center
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .themedCard()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val emoji = when {
            result.percentage >= 90 -> "🏆"
            result.percentage >= 70 -> "⭐"
            result.percentage >= 50 -> "👍"
            else -> "📚"
        }
        Text(emoji, style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(16.dp))
        Text(
            text = "${result.percentage}%",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = TamixaTheme.colors.brand
        )
        Text(
            text = Strings.storyQuizScoreLine(result.score, result.maxScore),
            style = MaterialTheme.typography.titleMedium,
            color = TamixaTheme.colors.textSecondary
        )
        Spacer(Modifier.height(32.dp))
        ThemedPrimaryButton(
            text = Strings.storyQuizDone(),
            onClick = onDone,
            minHeight = 48.dp
        )
    }
    }
}
