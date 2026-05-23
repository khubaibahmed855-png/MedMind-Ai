package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiContent
import com.example.data.api.GeminiPart
import com.example.data.database.AppDatabase
import com.example.data.database.Flashcard
import com.example.data.database.SavedMcq
import com.example.data.database.StudyNote
import com.example.data.database.StudySession
import com.example.data.repository.MedicalRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MediMindViewModel(
    application: Application,
    private val repository: MedicalRepository
) : AndroidViewModel(application) {

    // --- Study Tracker / Stats Streams ---
    val allNotes = repository.allNotesFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val allFlashcards = repository.allFlashcardsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val favoriteFlashcards = repository.favoriteFlashcardsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val reviewFlashcards = repository.getFlashcardsToReviewFlow().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val recentSessions = repository.recentSessionsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val totalMinutes = repository.totalMinutesFlow.stateIn(viewModelScope, SharingStarted.Lazily, 0)
    val totalStudyDays = repository.totalStudyDaysFlow.stateIn(viewModelScope, SharingStarted.Lazily, 0)
    val savedMcqs = repository.allSavedMcqsFlow.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // --- Daily Goal & Streaks State ---
    private val _studyStreak = MutableStateFlow(0)
    val studyStreak: StateFlow<Int> = _studyStreak.asStateFlow()

    private val _dailyGoalMinutes = MutableStateFlow(30)
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    // --- AI Assistant Chat State ---
    private val _chatHistory = MutableStateFlow<List<GeminiContent>>(emptyList())
    val chatHistory: StateFlow<List<GeminiContent>> = _chatHistory.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatPromptInput = MutableStateFlow("")
    val chatPromptInput: StateFlow<String> = _chatPromptInput.asStateFlow()

    // --- Notes & PDF Scanner State ---
    private val _notesInputText = MutableStateFlow("")
    val notesInputText: StateFlow<String> = _notesInputText.asStateFlow()

    private val _notesInputTitle = MutableStateFlow("")
    val notesInputTitle: StateFlow<String> = _notesInputTitle.asStateFlow()

    private val _currentSummary = MutableStateFlow("")
    val currentSummary: StateFlow<String> = _currentSummary.asStateFlow()

    private val _currentHighlights = MutableStateFlow<List<String>>(emptyList())
    val currentHighlights: StateFlow<List<String>> = _currentHighlights.asStateFlow()

    private val _isNotesLoading = MutableStateFlow(false)
    val isNotesLoading: StateFlow<Boolean> = _isNotesLoading.asStateFlow()

    private val _selectedNote = MutableStateFlow<StudyNote?>(null)
    val selectedNote: StateFlow<StudyNote?> = _selectedNote.asStateFlow()

    // --- MCQ Quiz State ---
    private val _quizDifficulty = MutableStateFlow("Medium")
    val quizDifficulty: StateFlow<String> = _quizDifficulty.asStateFlow()

    private val _generatedMcqs = MutableStateFlow<List<SavedMcq>>(emptyList())
    val generatedMcqs: StateFlow<List<SavedMcq>> = _generatedMcqs.asStateFlow()

    private val _isQuizLoading = MutableStateFlow(false)
    val isQuizLoading: StateFlow<Boolean> = _isQuizLoading.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _selectedAnswerIndex = MutableStateFlow<Int?>(null)
    val selectedAnswerIndex: StateFlow<Int?> = _selectedAnswerIndex.asStateFlow()

    private val _quizAnswersSubmitted = MutableStateFlow(false)
    val quizAnswersSubmitted: StateFlow<Boolean> = _quizAnswersSubmitted.asStateFlow()

    private val _quizScore = MutableStateFlow(0)
    val quizScore: StateFlow<Int> = _quizScore.asStateFlow()

    // --- Anatomy categories & Learning Data ---
    val anatomyBodySystems = listOf(
        AnatomySystem(
            name = "Cardiovascular System",
            description = "Consists of the heart, blood vessels, and blood. Responsible for transporting oxygen, nutrients, hormones, and cellular waste products throughout the body.",
            highYieldFacts = listOf(
                "S1 Sound: Closure of AV valves (mitral and tricuspid) at the start of systole.",
                "S2 Sound: Closure of semilunar valves (aortic and pulmonary) at the start of diastole.",
                "Left ventricle wall is 3x thicker than right ventricle wall to create systemic arterial pressures."
            ),
            terms = listOf(
                AnatomyTerm("Myocardium", "The muscular tissue of the heart responsible for active pumping."),
                AnatomyTerm("Cardiomegaly", "Abnormal enlargement of the heart, often triggered by chronic hypertension."),
                AnatomyTerm("Systole", "The phase of the heartbeat when the heart muscle contracts, pumping blood from chambers into vessels."),
                AnatomyTerm("Atherosclerosis", "Build-up of plaques inside coronary arteries leading to ischemia.")
            )
        ),
        AnatomySystem(
            name = "Nervous System",
            description = "Central and peripheral neural pathways regulating sensory inputs, cognitive execution, motor coordination, and autonomic vitals.",
            highYieldFacts = listOf(
                "The Circle of Willis provides collateral cerebral circulation to safeguard neural blood flow.",
                "Cerebellum controls vestibular balance, skeletal muscle tones, and complex motor coordinates.",
                "Vagus Nerve (CN X) represents 75% of all parasympathetic nervous system action."
            ),
            terms = listOf(
                AnatomyTerm("Neuron", "An electrically excitable cell that processed and transmits signaling pathways."),
                AnatomyTerm("Meninges", "The three membranous layers (dura, arachnoid, and pia mater) protecting spinal and cerebral masses."),
                AnatomyTerm("Myelin Sheath", "An insulating lipid envelope that exponentially accelerates neurological impulse propagation."),
                AnatomyTerm("Synapse", "A biochemical junction facilitating neurotransmitter transduction from pre- to post-synaptic neurons.")
            )
        ),
        AnatomySystem(
            name = "Respiratory System",
            description = "Comprises pulmonary tracts, bronchial trees, lungs, and respiratory muscles facilitating gas trade and systemic blood pH buffer systems.",
            highYieldFacts = listOf(
                "Type II Alveolar Cells secrete Surfactant which decreases surface tensions, preventing lung collapse.",
                "The diaphragm performs 75% of inspiratory volume movements in high-yield respiratory cycles.",
                "Medulla Oblongata houses core respiratory control centers sensitive to hypercapnia (high CO2)."
            ),
            terms = listOf(
                AnatomyTerm("Alveoli", "Microscopic air sacs where capillary gas exchange actively occurs."),
                AnatomyTerm("Dyspnea", "Subjective sensation of labored breathing or sudden air hunger."),
                AnatomyTerm("Pneumothorax", "Accumulation of air in the pleural space leading to localized pulmonary collapse."),
                AnatomyTerm("Surfactant", "A phospholipid mixture that lowers alveolar surface tension.")
            )
        ),
        AnatomySystem(
            name = "Renal System",
            description = "Maintains homeostatic fluid balance, regulates blood pressure via RAAS pathway, filters waste, and manages acid-base concentration.",
            highYieldFacts = listOf(
                "Glomerular Filtration Rate (GFR) is the clinically preferred marker of kidney health.",
                "Loop of Henle operates as a countercurrent multiplier to highly concentrate urinary outputs.",
                "Erythropoietin (EPO) is synthesized by peritubular capillaries to trigger red blood cell production."
            ),
            terms = listOf(
                AnatomyTerm("Nephron", "The functional microscopic unit of the kidney, housing the glomerulus and tubules."),
                AnatomyTerm("Oliguria", "Underproduction of urine, clinically defined as less than 400ml per day in adults."),
                AnatomyTerm("Uremia", "High concentration of nitrogenous wastes in the blood due to kidney failure."),
                AnatomyTerm("Glomerulus", "A tuft of capillaries performing blood filtration under high hydrostatic pressure.")
            )
        )
    )

    init {
        // Calculate Streak based on study history logs
        viewModelScope.launch {
            recentSessions.collect { sessions ->
                _studyStreak.value = calculateStreak(sessions)
            }
        }
    }

    // --- Calculations ---
    private fun calculateStreak(sessions: List<StudySession>): Int {
        if (sessions.isEmpty()) return 0
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val todayStr = sdf.format(Date())
        
        val sortedDates = sessions.map { it.date }.distinct().sortedDescending()
        var streak = 0
        var expectedDate = Date()
        
        // If the student haven't studied today, let's look starting yesterday
        if (sortedDates.firstOrNull() != todayStr) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            expectedDate = cal.time
        }
        
        for (i in 0 until 30) {
            val dateStr = sdf.format(expectedDate)
            if (sortedDates.contains(dateStr)) {
                streak++
                val cal = Calendar.getInstance()
                cal.time = expectedDate
                cal.add(Calendar.DAY_OF_YEAR, -1)
                expectedDate = cal.time
            } else {
                break
            }
        }
        
        // If streak is 0 but they studied today, make it 1
        if (streak == 0 && sortedDates.contains(todayStr)) {
            streak = 1
        }
        return streak
    }

    // --- Input handlers ---
    fun updateChatPromptInput(value: String) {
        _chatPromptInput.value = value
    }

    fun updateNotesInputText(value: String) {
        _notesInputText.value = value
    }

    fun updateNotesInputTitle(value: String) {
        _notesInputTitle.value = value
    }

    fun updateQuizDifficulty(value: String) {
        _quizDifficulty.value = value
    }

    fun setSelectedNote(note: StudyNote?) {
        _selectedNote.value = note
    }

    // --- AI Assistant Chat Operations ---
    fun sendChatMessage() {
        val prompt = _chatPromptInput.value.trim()
        if (prompt.isEmpty() || _isChatLoading.value) return

        // Add user prompt to Chat State
        val userContent = GeminiContent(parts = listOf(GeminiPart(text = prompt)), role = "user")
        val currentHistory = _chatHistory.value.toMutableList()
        currentHistory.add(userContent)
        _chatHistory.value = currentHistory
        _chatPromptInput.value = ""
        _isChatLoading.value = true

        viewModelScope.launch {
            val response = repository.chatWithMediMind(prompt, currentHistory.dropLast(1))
            val aiContent = GeminiContent(parts = listOf(GeminiPart(text = response)), role = "model")
            
            _chatHistory.value = _chatHistory.value + aiContent
            _isChatLoading.value = false
            
            // Auto log study activity (2 minutes per query)
            repository.logStudyAction(minutes = 2)
        }
    }

    fun clearChat() {
        _chatHistory.value = emptyList()
    }

    // --- Notes & Scanner Operations ---
    fun draftSampleMedicalNote(topicIndex: Int) {
        when (topicIndex) {
            1 -> {
                _notesInputTitle.value = "Acute Myocardial Infarction (AMI)"
                _notesInputText.value = """
                    Acute Myocardial Infarction occurs when myocardial blood flow is suddenly interrupted structure leading to ischemic necrosis of cardiac parenchyma. Most commonly triggered by vulnerable plaque rupture with occlusive thrombosis.
                    Clinical Presentation: Substerna crushing chest pressure radiation to left arm or jaw, accompanied by diaphoresis, dyspnea, and nausea.
                    Electrocardiogram Findings: STEMI reveals hyperacute T waves followed by ST elevation in anatomical leads. NSTEMI/UA shows ST-segment dep, T-wave inversion.
                    High Yield Markers: Cardiac Troponin I (cTnI) and Troponin T (cTnT) are specific and sensitive markers, rising within 3-4 hours and remaining elevated for 7-10 days. CK-MB rises in 4-6 hours and normalizes within 48-72 hours, making CK-MB ideal for detecting reinfarction.
                    Immediate therapeutics: Aspirin, oxygen, nitroglycerin, and morphine. Definitive management is primary Percutaneous Coronary Intervention (PCI) if STEMI is diagnosed within 120 minutes of first medical touch.
                """.trimIndent()
            }
            2 -> {
                _notesInputTitle.value = "Pneumonia Classification"
                _notesInputText.value = """
                    Pneumonia is an infection that inflames alveoli, which may fill with fluid or purulent materials. It can be caused by bacterial strains, viral pathogens, or fungi.
                    Anatomical Classifications:
                    1. Lobar Pneumonia: Affects an entire single lobe. Mostly Streptococcus pneumoniae. Show intra-alveolar exudates with neutrophils.
                    2. Bronchopneumonia: Patchy distribution centered around airways in multiple lobes. Staph aureus or Pseudomonas.
                    3. Interstitial (Atypical): Localized to alveolar septae without purulent alveolar fluid. Caused by Mycoplasma pneumoniae, Legionella, or Chlamydophila.
                    Clinical highlights: Rust-colored sputum favors S. pneumoniae. Green sputum often indicates Pseudomonas. Post-influenza secondary bacterial pneumonia usually implicates S. aureus.
                """.trimIndent()
            }
            else -> {
                _notesInputTitle.value = "Diabetes Mellitus Review"
                _notesInputText.value = """
                    Diabetes Mellitus represents a chronic metabolic syndrome of hyperglycemia resulting from defective insulin synthesis, action, or both.
                    Type 1 DM: T-cell mediated autoimmune destruction of pancreatic beta cells in islets of Langerhans, leading to absolute insulin deficiency. Linked to HLA-DR3/DR4. Complication of Diabetic Ketoacidosis (DKA) presenting with Kussmaul respirations and fruity breath.
                    Type 2 DM: Progressive insulin resistance combined with deficient insulin secretory compensation. Associated with obesity, genetic components, and amyloid deposits in islets. Complicated by Hyperosmolar Hyperglycemic State (HHS) with extreme dehydration.
                    Diagnostic criteria: Fasting blood glucose >= 126 mg/dL, HbA1c >= 6.5%, or random plasma glucose >= 200 mg/dL with classical polyuric/polydipsic symptoms.
                """.trimIndent()
            }
        }
    }

    fun summarizeNotesAndGenerateArtifacts() {
        val notes = _notesInputText.value.trim()
        val title = _notesInputTitle.value.trim().ifEmpty { "Medical Lecture Summary" }
        if (notes.isEmpty() || _isNotesLoading.value) return

        _isNotesLoading.value = true
        _currentSummary.value = ""
        _currentHighlights.value = emptyList()

        viewModelScope.launch {
            // Step 1: Remote call to Summarize
            val summaryResponse = repository.createSummaryAndHighlights(notes)
            _currentSummary.value = summaryResponse.summary
            _currentHighlights.value = summaryResponse.highlights

            // Save summarized Note in room database for offline viewing
            repository.saveNote(
                title = title,
                content = notes,
                summary = summaryResponse.summary,
                highlights = summaryResponse.highlights
            )

            // Step 2: Automatically generate Flashcards from notes!
            try {
                repository.generateAndSaveFlashcards(notes)
            } catch (e: Exception) {
                // Keep moving
            }

            // Step 3: Automatically generate MCQs from notes!
            try {
                repository.generateAndSaveMcqs(notes, _quizDifficulty.value)
            } catch (e: Exception) {
                // Keep moving
            }

            _isNotesLoading.value = false
        }
    }

    fun deleteStudyNote(note: StudyNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    // --- MCQ Quiz Review Operations ---
    fun loadSavedMcqsAsQuiz() {
        if (_isQuizLoading.value) return
        _isQuizLoading.value = true
        _currentQuestionIndex.value = 0
        _selectedAnswerIndex.value = null
        _quizAnswersSubmitted.value = false
        _quizScore.value = 0
        
        viewModelScope.launch {
            val mcqs = savedMcqs.value
            if (mcqs.isNotEmpty()) {
                _generatedMcqs.value = mcqs.shuffled().take(5)
            } else {
                _generatedMcqs.value = emptyList()
            }
            _isQuizLoading.value = false
        }
    }

    fun submitQuizAnswer(selectedIndex: Int) {
        if (_quizAnswersSubmitted.value) return
        _selectedAnswerIndex.value = selectedIndex
        _quizAnswersSubmitted.value = true
        
        val currentMcq = _generatedMcqs.value.getOrNull(_currentQuestionIndex.value)
        if (currentMcq != null && selectedIndex == currentMcq.correctOptionIndex) {
            _quizScore.value += 1
        }
        
        // Log study tracker session: 1 question answered, 1 minute spent
        viewModelScope.launch {
            repository.logStudyAction(minutes = 1, questionsAnswered = 1)
        }
    }

    fun advanceQuizQuestion() {
        val nextIndex = _currentQuestionIndex.value + 1
        if (nextIndex < _generatedMcqs.value.size) {
            _currentQuestionIndex.value = nextIndex
            _selectedAnswerIndex.value = null
            _quizAnswersSubmitted.value = false
        }
    }

    fun deleteSavedMcq(mcq: SavedMcq) {
        viewModelScope.launch {
            repository.deleteSavedMcq(mcq)
            // If the deleted MCQ is part of current quiz, filter it out
            _generatedMcqs.value = _generatedMcqs.value.filter { it.id != mcq.id }
        }
    }

    // --- Flashcards Space Repetition & Bookmark ---
    fun toggleFlashcardFavorite(card: Flashcard) {
        viewModelScope.launch {
            val updated = card.copy(isFavorite = !card.isFavorite)
            repository.updateFlashcard(updated)
        }
    }

    fun answerFlashcardReview(card: Flashcard, isCorrect: Boolean) {
        viewModelScope.launch {
            // Spaced repetition scheduling using Box system
            val newBox = if (isCorrect) {
                (card.box + 1).coerceAtMost(5)
            } else {
                1 // Reset to Box 1 if wrong
            }

            // Schedule next review based on Box number
            // Box 1: 30 secs, Box 2: 2 mins, Box 3: 10 mins, Box 4: 1 hour, Box 5: 1 day
            val textDelayMs = when (newBox) {
                1 -> 30 * 1000L
                2 -> 2 * 60 * 1000L
                3 -> 10 * 60 * 1000L
                4 -> 60 * 60 * 1000L
                else -> 24 * 60 * 60 * 1000L
            }

            val nextTime = System.currentTimeMillis() + textDelayMs
            val updated = card.copy(
                box = newBox,
                nextReviewTime = nextTime,
                timestamp = System.currentTimeMillis()
            )
            repository.updateFlashcard(updated)
            
            // Log study session: 1 minute spent
            repository.logStudyAction(minutes = 1)
        }
    }

    fun addNewManualFlashcard(front: String, back: String) {
        if (front.trim().isEmpty() || back.trim().isEmpty()) return
        viewModelScope.launch {
            val newCard = Flashcard(front = front.trim(), back = back.trim())
            repository.insertFlashcard(newCard)
        }
    }

    fun deleteFlashcard(card: Flashcard) {
        viewModelScope.launch {
            repository.deleteFlashcard(card)
        }
    }

    // --- Voice Input Simulation ---
    // Simulate real speech-to-text recording or transcript generation
    fun simulateVoiceToText(onTranscriptReady: (String) -> Unit) {
        val voiceTraniscripts = listOf(
            "What are the diagnostic symptoms and clinical presentation criteria for systemic lupus erythematosus?",
            "Can you explain the detailed mechanism of action of cardiac glycosides like Digoxin on sodium potassium pump?",
            "What is the difference between nephrotic and nephritic syndrome with high yield diagnostic hallmarks?",
            "Explain the pharmacological side effects of aminoglycosides antibiotics simply.",
            "Explain arterial blood gas analysis and how to detect metabolic acidosis with respiratory compensation."
        )
        onTranscriptReady(voiceTraniscripts.random())
    }

    // --- Study Tracker Mock / Boost action (for faster testing or prototyping) ---
    fun simulateStudyMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.logStudyAction(minutes = minutes)
        }
    }

    // Companion Factory to support modern ViewModels
    class Factory(
        private val application: Application,
        private val repository: MedicalRepository
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MediMindViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MediMindViewModel(application, repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}

// Helper structures for Anatomy
data class AnatomySystem(
    val name: String,
    val description: String,
    val highYieldFacts: List<String>,
    val terms: List<AnatomyTerm>
)

data class AnatomyTerm(
    val term: String,
    val definition: String
)
