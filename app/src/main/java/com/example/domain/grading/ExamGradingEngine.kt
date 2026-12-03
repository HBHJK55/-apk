package com.example.domain.grading

import com.example.data.local.ExamAnswerDetailEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.QuestionEntity
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.SyncStatus
import java.util.UUID
import kotlin.math.roundToInt

data class GradedExamResult(
    val attempt: ExamAttemptEntity,
    val answerDetails: List<ExamAnswerDetailEntity>
)

object ExamGradingEngine {

    fun gradeExam(
        childId: String,
        subjectId: String,
        lessonId: String?,
        unitId: String?,
        gradeNumber: Int,
        examTitleAr: String,
        difficultyFilter: String,
        isComprehensive: Boolean = false,
        questions: List<QuestionEntity>,
        selectedAnswers: Map<String, Int>
    ): GradedExamResult {
        val attemptId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        var correctCount = 0
        var easyCorrect = 0
        var easyTotal = 0
        var mediumCorrect = 0
        var mediumTotal = 0
        var hardCorrect = 0
        var hardTotal = 0

        val details = questions.map { q ->
            val selected = selectedAnswers[q.id] ?: -1
            val isCorrect = selected == q.correctOptionIndex
            if (isCorrect) correctCount++

            when (q.difficulty) {
                DifficultyLevel.EASY -> {
                    easyTotal++
                    if (isCorrect) easyCorrect++
                }
                DifficultyLevel.MEDIUM -> {
                    mediumTotal++
                    if (isCorrect) mediumCorrect++
                }
                DifficultyLevel.HARD -> {
                    hardTotal++
                    if (isCorrect) hardCorrect++
                }
            }

            ExamAnswerDetailEntity(
                id = UUID.randomUUID().toString(),
                attemptId = attemptId,
                questionId = q.id,
                questionTextAr = q.questionTextAr,
                selectedIndex = selected,
                correctIndex = q.correctOptionIndex,
                isCorrect = isCorrect,
                difficulty = q.difficulty,
                explanationAr = q.explanationAr
            )
        }

        val total = questions.size
        val scorePercent = if (total > 0) ((correctCount.toDouble() / total) * 100.0).roundToInt() else 0

        val baseStars = when {
            scorePercent >= 90 -> 5
            scorePercent >= 75 -> 3
            scorePercent >= 50 -> 2
            correctCount > 0 -> 1
            else -> 0
        }
        val starsEarned = if (isComprehensive && scorePercent >= 50) baseStars + 2 else baseStars

        val attempt = ExamAttemptEntity(
            id = attemptId,
            childId = childId,
            subjectId = subjectId,
            lessonId = lessonId,
            unitId = unitId,
            gradeNumber = gradeNumber,
            examTitleAr = examTitleAr,
            difficultyFilter = difficultyFilter,
            isComprehensive = isComprehensive,
            totalQuestions = total,
            correctCount = correctCount,
            scorePercent = scorePercent,
            starsEarned = starsEarned,
            easyCorrect = easyCorrect,
            easyTotal = easyTotal,
            mediumCorrect = mediumCorrect,
            mediumTotal = mediumTotal,
            hardCorrect = hardCorrect,
            hardTotal = hardTotal,
            completedAt = now,
            syncStatus = SyncStatus.PENDING_SYNC
        )

        return GradedExamResult(attempt = attempt, answerDetails = details)
    }
}
