package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_notes")
data class StudyNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val summary: String,
    val highlights: String, // Stringified list or comma-separated items
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val noteId: Int? = null,
    val front: String,
    val back: String,
    val isFavorite: Boolean = false,
    val box: Int = 1, // Spaced repetition box (1 to 5)
    val nextReviewTime: Long = System.currentTimeMillis(),
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_sessions")
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String, // "yyyy-MM-dd"
    val minutesSpent: Int,
    val questionsAnswered: Int = 0,
    val notesCreated: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_mcqs")
data class SavedMcq(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val question: String,
    val optionsJson: String, // JSON array string of choices
    val correctOptionIndex: Int,
    val explanation: String,
    val difficulty: String, // "Easy", "Medium", "Hard"
    val timestamp: Long = System.currentTimeMillis()
)
