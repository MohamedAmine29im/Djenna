package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_progress")
data class UserProgress(
    @PrimaryKey val userId: String = "default_user",
    val starsCount: Int = 0,
    val lettersLearned: Int = 0,
    val numbersLearned: Int = 0,
    val quizHighScore: Int = 0
)

@Entity(tableName = "letter_progress")
data class LetterProgress(
    @PrimaryKey val letterChar: String,
    val isMastered: Boolean = false,
    val clickCount: Int = 0,
    val quizCorrectCount: Int = 0
)

@Entity(tableName = "number_progress")
data class NumberProgress(
    @PrimaryKey val numberValue: Int,
    val isMastered: Boolean = false,
    val clickCount: Int = 0,
    val quizCorrectCount: Int = 0
)
