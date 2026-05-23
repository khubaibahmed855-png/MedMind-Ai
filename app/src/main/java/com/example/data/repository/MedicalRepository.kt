package com.example.data.repository

import com.example.data.api.FlashcardJsonModel
import com.example.data.api.GeminiClient
import com.example.data.api.McqJsonModel
import com.example.data.api.SummaryResponse
import com.example.data.database.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

class MedicalRepository(
    private val studyNoteDao: StudyNoteDao,
    private val flashcardDao: FlashcardDao,
    private val studySessionDao: StudySessionDao,
    private val savedMcqDao: SavedMcqDao
) {
    // --- Study Notes Flow ---
    val allNotesFlow: Flow<List<StudyNote>> = studyNoteDao.getAllNotesFlow()

    suspend fun getNoteById(id: Int): StudyNote? = studyNoteDao.getNoteById(id)

    suspend fun saveNote(title: String, content: String, summary: String, highlights: List<String>): Long {
        val note = StudyNote(
            title = title,
            content = content,
            summary = summary,
            highlights = highlights.joinToString("\n• ")
        )
        // Log study session action
        logStudyAction(minutes = 5, notesCreated = 1)
        return studyNoteDao.insertNote(note)
    }

    suspend fun deleteNote(note: StudyNote) {
        studyNoteDao.deleteNote(note)
    }

    // --- Flashcards Flow ---
    val allFlashcardsFlow: Flow<List<Flashcard>> = flashcardDao.getAllFlashcardsFlow()
    val favoriteFlashcardsFlow: Flow<List<Flashcard>> = flashcardDao.getFavoriteFlashcardsFlow()

    fun getFlashcardsToReviewFlow(): Flow<List<Flashcard>> {
        return flashcardDao.getCardsToReview(System.currentTimeMillis())
    }

    suspend fun insertFlashcard(flashcard: Flashcard): Long = flashcardDao.insertFlashcard(flashcard)

    suspend fun updateFlashcard(flashcard: Flashcard) = flashcardDao.updateFlashcard(flashcard)

    suspend fun deleteFlashcard(flashcard: Flashcard) = flashcardDao.deleteFlashcard(flashcard)

    suspend fun generateAndSaveFlashcards(notesText: String): List<Flashcard> {
        val jsonCards = GeminiClient.generateFlashcards(notesText)
        val domainCards = jsonCards.map {
            Flashcard(
                front = it.front,
                back = it.back
            )
        }
        if (domainCards.isNotEmpty()) {
            flashcardDao.insertFlashcards(domainCards)
        }
        return domainCards
    }

    // --- MCQs Flow ---
    val allSavedMcqsFlow: Flow<List<SavedMcq>> = savedMcqDao.getAllMcqsFlow()

    suspend fun generateAndSaveMcqs(notesText: String, difficulty: String): List<SavedMcq> {
        val jsonMcqs = GeminiClient.generateMcqs(notesText, difficulty)
        val domainMcqs = jsonMcqs.map {
            SavedMcq(
                question = it.question,
                optionsJson = it.options.joinToString("|||"), // Delimited or standard json
                correctOptionIndex = it.correctOptionIndex,
                explanation = it.explanation,
                difficulty = difficulty
            )
        }
        if (domainMcqs.isNotEmpty()) {
            savedMcqDao.insertMcqs(domainMcqs)
            // Log study session action: generating & preparing questions count as active studies!
            logStudyAction(minutes = 8, questionsAnswered = domainMcqs.size)
        }
        return domainMcqs
    }

    suspend fun saveAdditionalMcq(mcq: SavedMcq) = savedMcqDao.insertMcq(mcq)

    suspend fun deleteSavedMcq(mcq: SavedMcq) = savedMcqDao.deleteMcq(mcq)

    // --- Study Tracker Flow ---
    val recentSessionsFlow: Flow<List<StudySession>> = studySessionDao.getRecentSessionsFlow()
    val totalMinutesFlow: Flow<Int?> = studySessionDao.getTotalMinutesFlow()
    val totalStudyDaysFlow: Flow<Int?> = studySessionDao.getTotalStudyDaysFlow()

    suspend fun logStudyAction(minutes: Int, questionsAnswered: Int = 0, notesCreated: Int = 0) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val existingSession = studySessionDao.getSessionByDate(today)
        if (existingSession != null) {
            val updated = existingSession.copy(
                minutesSpent = existingSession.minutesSpent + minutes,
                questionsAnswered = existingSession.questionsAnswered + questionsAnswered,
                notesCreated = existingSession.notesCreated + notesCreated,
                timestamp = System.currentTimeMillis()
            )
            studySessionDao.insertSession(updated)
        } else {
            val newSession = StudySession(
                date = today,
                minutesSpent = minutes,
                questionsAnswered = questionsAnswered,
                notesCreated = notesCreated
            )
            studySessionDao.insertSession(newSession)
        }
    }

    // --- AI Synthesizers & Chats (Pass-through) ---
    suspend fun createSummaryAndHighlights(lectureNotesText: String): SummaryResponse {
        return GeminiClient.getSummaryAndHighlights(lectureNotesText)
    }

    suspend fun chatWithMediMind(prompt: String, history: List<com.example.data.api.GeminiContent>): String {
        return GeminiClient.getChatResponse(prompt, history)
    }
}
