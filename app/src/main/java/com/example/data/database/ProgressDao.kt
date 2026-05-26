package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {

    // User Progress
    @Query("SELECT * FROM user_progress WHERE userId = :userId LIMIT 1")
    fun getUserProgress(userId: String = "default_user"): Flow<UserProgress?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUserProgress(progress: UserProgress)

    @Query("UPDATE user_progress SET starsCount = starsCount + :increment WHERE userId = 'default_user'")
    suspend fun incrementStars(increment: Int)

    @Query("UPDATE user_progress SET quizHighScore = :score WHERE userId = 'default_user' AND quizHighScore < :score")
    suspend fun updateHighScore(score: Int)

    // Letter Progress
    @Query("SELECT * FROM letter_progress")
    fun getAllLetterProgress(): Flow<List<LetterProgress>>

    @Query("SELECT * FROM letter_progress WHERE letterChar = :letterChar LIMIT 1")
    suspend fun getLetterProgress(letterChar: String): LetterProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateLetterProgress(progress: LetterProgress)

    // Number Progress
    @Query("SELECT * FROM number_progress")
    fun getAllNumberProgress(): Flow<List<NumberProgress>>

    @Query("SELECT * FROM number_progress WHERE numberValue = :numValue LIMIT 1")
    suspend fun getNumberProgress(numValue: Int): NumberProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateNumberProgress(progress: NumberProgress)
}
