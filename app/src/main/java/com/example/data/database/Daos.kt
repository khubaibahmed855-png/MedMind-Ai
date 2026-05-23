package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyNoteDao {
    @Query("SELECT * FROM study_notes ORDER BY timestamp DESC")
    fun getAllNotesFlow(): Flow<List<StudyNote>>

    @Query("SELECT * FROM study_notes WHERE id = :id")
    suspend fun getNoteById(id: Int): StudyNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: StudyNote): Long

    @Delete
    suspend fun deleteNote(note: StudyNote)

    @Query("DELETE FROM study_notes")
    suspend fun deleteAllNotes()
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY timestamp DESC")
    fun getAllFlashcardsFlow(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE isFavorite = 1")
    fun getFavoriteFlashcardsFlow(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE nextReviewTime <= :currentTime ORDER BY box ASC, timestamp DESC")
    fun getCardsToReview(currentTime: Long): Flow<List<Flashcard>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(flashcard: Flashcard): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(flashcards: List<Flashcard>)

    @Update
    suspend fun updateFlashcard(flashcard: Flashcard)

    @Delete
    suspend fun deleteFlashcard(flashcard: Flashcard)
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions ORDER BY date DESC LIMIT 30")
    fun getRecentSessionsFlow(): Flow<List<StudySession>>

    @Query("SELECT * FROM study_sessions WHERE date = :date")
    suspend fun getSessionByDate(date: String): StudySession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: StudySession): Long

    @Query("SELECT SUM(minutesSpent) FROM study_sessions")
    fun getTotalMinutesFlow(): Flow<Int?>

    @Query("SELECT COUNT(DISTINCT date) FROM study_sessions")
    fun getTotalStudyDaysFlow(): Flow<Int?>
}

@Dao
interface SavedMcqDao {
    @Query("SELECT * FROM saved_mcqs ORDER BY timestamp DESC")
    fun getAllMcqsFlow(): Flow<List<SavedMcq>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMcq(mcq: SavedMcq): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMcqs(mcqs: List<SavedMcq>)

    @Delete
    suspend fun deleteMcq(mcq: SavedMcq)
}
