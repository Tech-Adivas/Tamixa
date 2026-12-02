package com.tamixa.application.port

import com.tamixa.domain.Quiz
import com.tamixa.domain.QuizResponse

interface QuizRepositoryPort {
    fun findByStoryId(storyId: Long): Quiz?
    fun findById(quizId: Long): Quiz?
    /** Serialises attempts for one quiz and child until the current transaction ends (S-05 / review F3). */
    fun lockAttempts(quizId: Long, childId: Long)
    fun save(quiz: Quiz): Quiz
    fun saveResponse(response: QuizResponse): QuizResponse
    fun findResponsesByChildId(childId: Long, limit: Int = 20): List<QuizResponse>
    fun findResponsesByQuizId(quizId: Long): List<QuizResponse>
}
