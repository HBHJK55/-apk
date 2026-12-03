package com.example

import com.example.data.local.QuestionEntity
import com.example.domain.grading.ExamGradingEngine
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.VerificationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    private fun sampleQuestion(
        id: String,
        difficulty: DifficultyLevel,
        type: QuestionType,
        correctIdx: Int
    ) = QuestionEntity(
        id = id,
        lessonId = "l1",
        unitId = "u1",
        subjectId = "g4_math",
        gradeNumber = 4,
        semester = 1,
        questionTextAr = "سؤال تجريبي $id",
        questionType = type,
        difficulty = difficulty,
        optionA = "أ",
        optionB = "ب",
        optionC = "ج",
        optionD = "د",
        correctOptionIndex = correctIdx,
        explanationAr = "تفسير تجريبي",
        officialSourceRef = "مسودة غير معتمدة",
        verificationStatus = VerificationStatus.DRAFT,
        updatedAt = 0L
    )

    @Test
    fun gradingEngine_computesScoreBreakdownAndStarsCorrectly() {
        val questions = listOf(
            sampleQuestion("q1", DifficultyLevel.EASY, QuestionType.MULTIPLE_CHOICE, 1),
            sampleQuestion("q2", DifficultyLevel.MEDIUM, QuestionType.TRUE_FALSE, 0),
            sampleQuestion("q3", DifficultyLevel.HARD, QuestionType.MULTIPLE_CHOICE, 2),
            sampleQuestion("q4", DifficultyLevel.HARD, QuestionType.TRUE_FALSE, 1)
        )

        val selectedAnswers = mapOf(
            "q1" to 1,
            "q2" to 0,
            "q3" to 2,
            "q4" to 0
        )

        val result = ExamGradingEngine.gradeExam(
            childId = "c1",
            subjectId = "g4_math",
            lessonId = "l1",
            unitId = "u1",
            gradeNumber = 4,
            examTitleAr = "اختبار تجريبي",
            difficultyFilter = "ALL",
            isComprehensive = false,
            questions = questions,
            selectedAnswers = selectedAnswers
        )

        assertEquals(4, result.attempt.totalQuestions)
        assertEquals(3, result.attempt.correctCount)
        assertEquals(75, result.attempt.scorePercent)
        assertEquals(3, result.attempt.starsEarned)
        assertEquals(1, result.attempt.easyCorrect)
        assertEquals(1, result.attempt.easyTotal)
        assertEquals(1, result.attempt.mediumCorrect)
        assertEquals(1, result.attempt.mediumTotal)
        assertEquals(1, result.attempt.hardCorrect)
        assertEquals(2, result.attempt.hardTotal)
        assertTrue(result.answerDetails[0].isCorrect)
        assertFalse(result.answerDetails[3].isCorrect)
    }

    @Test
    fun gradingEngine_addsComprehensiveBonusStarsOnPass() {
        val questions = listOf(
            sampleQuestion("q1", DifficultyLevel.EASY, QuestionType.MULTIPLE_CHOICE, 0),
            sampleQuestion("q2", DifficultyLevel.MEDIUM, QuestionType.TRUE_FALSE, 1)
        )
        val result = ExamGradingEngine.gradeExam(
            childId = "c1",
            subjectId = "g4_math",
            lessonId = null,
            unitId = null,
            gradeNumber = 4,
            examTitleAr = "الاختبار الشامل",
            difficultyFilter = "ALL",
            isComprehensive = true,
            questions = questions,
            selectedAnswers = mapOf("q1" to 0, "q2" to 1)
        )
        assertTrue(result.attempt.isComprehensive)
        assertEquals(100, result.attempt.scorePercent)
        assertEquals(7, result.attempt.starsEarned)
    }
}
