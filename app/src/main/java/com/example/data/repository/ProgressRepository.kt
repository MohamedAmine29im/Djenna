package com.example.data.repository

import com.example.data.database.*
import kotlinx.coroutines.flow.Flow

class ProgressRepository(private val dao: ProgressDao) {

    val userProgress: Flow<UserProgress?> = dao.getUserProgress()
    val allLetters: Flow<List<LetterProgress>> = dao.getAllLetterProgress()
    val allNumbers: Flow<List<NumberProgress>> = dao.getAllNumberProgress()

    suspend fun initializeUserIfNeeded() {
        // We will perform a check if user progress exists inside a coroutine, 
        // the ViewModel or repository can handle insertion. We can insert a default if not present.
        // But since we can query, we'll write:
        dao.insertOrUpdateUserProgress(UserProgress(userId = "default_user", starsCount = 0))
    }

    suspend fun incrementStars(increment: Int) {
        dao.incrementStars(increment)
    }

    suspend fun updateHighScore(score: Int) {
        dao.updateHighScore(score)
    }

    suspend fun incrementLetterClick(letterChar: String) {
        val current = dao.getLetterProgress(letterChar)
        val updated = current?.copy(
            clickCount = current.clickCount + 1,
            isMastered = current.quizCorrectCount >= 3 || current.clickCount >= 5
        ) ?: LetterProgress(letterChar = letterChar, clickCount = 1, isMastered = false)
        dao.insertOrUpdateLetterProgress(updated)
    }

    suspend fun recordLetterQuizCorrect(letterChar: String) {
        val current = dao.getLetterProgress(letterChar)
        val updated = current?.copy(
            quizCorrectCount = current.quizCorrectCount + 1,
            isMastered = (current.quizCorrectCount + 1) >= 2
        ) ?: LetterProgress(letterChar = letterChar, quizCorrectCount = 1, isMastered = false)
        dao.insertOrUpdateLetterProgress(updated)
    }

    suspend fun incrementNumberClick(numberValue: Int) {
        val current = dao.getNumberProgress(numberValue)
        val updated = current?.copy(
            clickCount = current.clickCount + 1,
            isMastered = current.quizCorrectCount >= 3 || current.clickCount >= 5
        ) ?: NumberProgress(numberValue = numberValue, clickCount = 1, isMastered = false)
        dao.insertOrUpdateNumberProgress(updated)
    }

    suspend fun recordNumberQuizCorrect(numberValue: Int) {
        val current = dao.getNumberProgress(numberValue)
        val updated = current?.copy(
            quizCorrectCount = current.quizCorrectCount + 1,
            isMastered = (current.quizCorrectCount + 1) >= 2
        ) ?: NumberProgress(numberValue = numberValue, quizCorrectCount = 1, isMastered = false)
        dao.insertOrUpdateNumberProgress(updated)
    }
}
