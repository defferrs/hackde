package com.example.lab.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiProvider
import com.example.lab.data.LabAchievement
import com.example.lab.data.LabAchievementsCatalog
import com.example.lab.data.LabAttempt
import com.example.lab.data.LabChallengeCatalog
import com.example.lab.data.LabCurriculumCatalog
import com.example.lab.data.LabEvaluationResult
import com.example.lab.data.LabEvaluationStatus
import com.example.lab.data.LabExerciseMode
import com.example.lab.data.LabInvestigationSubmission
import com.example.lab.data.LabLesson
import com.example.lab.data.LabLevel
import com.example.lab.data.LabProgress
import com.example.lab.data.LabRepository
import com.example.lab.data.LabScenarioCatalog
import com.example.lab.data.LabSection
import com.example.lab.data.LabTutorMode
import com.example.lab.engine.LabEvaluationEngine
import com.example.lab.engine.LabSandboxTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SecurityLabViewModel(
    private val repository: LabRepository,
    private val aiEngine: AiProvider,
    private val currentUserId: String,
    private val selectedModelProvider: () -> String,
    private val languageCodeProvider: () -> String
) : ViewModel() {

    companion object {
        private const val TAG = "SecurityLabViewModel"

        fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun computeNextStreak(lastStudyDate: String, todayDate: String, currentStreak: Long): Long {
            if (lastStudyDate == todayDate) return currentStreak.coerceAtLeast(1L)
            if (lastStudyDate.isBlank()) return 1L
            return try {
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val last = fmt.parse(lastStudyDate) ?: return 1L
                val cal = Calendar.getInstance().apply {
                    time = last
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                if (fmt.format(cal.time) == todayDate) currentStreak + 1L else 1L
            } catch (_: Exception) {
                1L
            }
        }

        fun determineUnlockedBadges(
            progress: LabProgress,
            existingKeys: Set<String>,
            justSolvedIndependentLowHint: Boolean
        ): List<String> {
            val earned = mutableListOf<String>()
            if (progress.lessonsCompleted.isNotEmpty()) earned += "first_lesson"
            val beginnerIds = LabCurriculumCatalog.lessonsByLevel(LabLevel.BEGINNER).map { it.id }.toSet()
            if (beginnerIds.isNotEmpty() && beginnerIds.all { it in progress.lessonsCompleted }) {
                earned += "beginner_graduate"
            }
            if (progress.correctCount >= 3L) earned += "careful_investigator"
            if (justSolvedIndependentLowHint) earned += "hint_wise"
            if (progress.challengesCompleted.size >= 3) earned += "challenge_solver"
            if (progress.streakDays >= 3L) earned += "streak_3"
            return earned.distinct().filter { it !in existingKeys }
        }
    }

    private val _activeSection = MutableStateFlow(LabSection.DASHBOARD)
    val activeSection: StateFlow<LabSection> = _activeSection.asStateFlow()

    private val _sandboxTab = MutableStateFlow(LabSandboxTab.BROWSER)
    val sandboxTab: StateFlow<LabSandboxTab> = _sandboxTab.asStateFlow()

    private val _selectedLevel = MutableStateFlow(LabLevel.BEGINNER)
    val selectedLevel: StateFlow<LabLevel> = _selectedLevel.asStateFlow()

    private val _activeLessonId = MutableStateFlow<String?>(null)
    val activeLessonId: StateFlow<String?> = _activeLessonId.asStateFlow()

    private val _activeScenarioId = MutableStateFlow(LabScenarioCatalog.scenarios.first().id)
    val activeScenarioId: StateFlow<String> = _activeScenarioId.asStateFlow()

    private val _activeChallengeId = MutableStateFlow<String?>(null)
    val activeChallengeId: StateFlow<String?> = _activeChallengeId.asStateFlow()

    private val _exerciseMode = MutableStateFlow(LabExerciseMode.GUIDED)
    val exerciseMode: StateFlow<LabExerciseMode> = _exerciseMode.asStateFlow()

    private val _hintsRevealed = MutableStateFlow(0)
    val hintsRevealed: StateFlow<Int> = _hintsRevealed.asStateFlow()

    private val _showSolution = MutableStateFlow(false)
    val showSolution: StateFlow<Boolean> = _showSolution.asStateFlow()

    private val _lastEvaluation = MutableStateFlow<LabEvaluationResult?>(null)
    val lastEvaluation: StateFlow<LabEvaluationResult?> = _lastEvaluation.asStateFlow()

    private val _tutorMode = MutableStateFlow(LabTutorMode.HINT)
    val tutorMode: StateFlow<LabTutorMode> = _tutorMode.asStateFlow()

    private val _tutorOutput = MutableStateFlow("")
    val tutorOutput: StateFlow<String> = _tutorOutput.asStateFlow()

    private val _tutorBusy = MutableStateFlow(false)
    val tutorBusy: StateFlow<Boolean> = _tutorBusy.asStateFlow()

    private val _progress = MutableStateFlow(LabProgress(userId = currentUserId))
    val progress: StateFlow<LabProgress> = _progress.asStateFlow()

    private val _attempts = MutableStateFlow<List<LabAttempt>>(emptyList())
    val attempts: StateFlow<List<LabAttempt>> = _attempts.asStateFlow()

    private val _achievements = MutableStateFlow<List<LabAchievement>>(emptyList())
    val achievements: StateFlow<List<LabAchievement>> = _achievements.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _lastKnowledgeCheckResult = MutableStateFlow<Pair<String, Boolean>?>(null)
    val lastKnowledgeCheckResult: StateFlow<Pair<String, Boolean>?> = _lastKnowledgeCheckResult.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.observeProgress(currentUserId).collect { _progress.value = it }
            } catch (e: Exception) {
                Log.w(TAG, "Failed observing lab progress", e)
            }
        }
        viewModelScope.launch {
            try {
                repository.observeAttempts(currentUserId).collect { _attempts.value = it }
            } catch (e: Exception) {
                Log.w(TAG, "Failed observing lab attempts", e)
            }
        }
        viewModelScope.launch {
            try {
                repository.observeAchievements(currentUserId).collect { _achievements.value = it }
            } catch (e: Exception) {
                Log.w(TAG, "Failed observing lab achievements", e)
            }
        }
    }

    private fun isEnglish(): Boolean = languageCodeProvider() == "en"

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun openSection(section: LabSection) {
        _activeSection.value = section
    }

    fun setSandboxTab(tab: LabSandboxTab) {
        _sandboxTab.value = tab
    }

    fun openSandbox(scenarioId: String? = null, tab: LabSandboxTab = LabSandboxTab.BROWSER) {
        if (scenarioId != null && LabScenarioCatalog.scenarios.any { it.id == scenarioId }) {
            _activeScenarioId.value = scenarioId
            _hintsRevealed.value = 0
            _showSolution.value = false
            _lastEvaluation.value = null
        }
        _sandboxTab.value = tab
        _activeSection.value = LabSection.SANDBOX
    }

    fun selectLevel(level: LabLevel) {
        _selectedLevel.value = level
    }

    fun openLesson(lessonId: String) {
        val lesson = LabCurriculumCatalog.lessonById(lessonId) ?: return
        _selectedLevel.value = lesson.level
        _activeLessonId.value = lesson.id
        _activeSection.value = LabSection.LEARNING_CENTER
        _lastKnowledgeCheckResult.value = null

        val cur = _progress.value
        if (lesson.id !in cur.lessonsStarted) {
            val today = todayIso()
            val updated = cur.copy(
                userId = currentUserId,
                lessonsStarted = (cur.lessonsStarted + lesson.id).distinct(),
                streakDays = computeNextStreak(cur.lastStudyDate, today, cur.streakDays),
                lastStudyDate = today
            )
            _progress.value = updated
            viewModelScope.launch {
                repository.saveProgress(updated)
            }
        }
    }

    fun closeLessonDetail() {
        _activeLessonId.value = null
        _lastKnowledgeCheckResult.value = null
    }

    fun openLessonForFinding(cweId: String, category: String, title: String) {
        val matched = LabCurriculumCatalog.recommendLessonForFinding(cweId, category, title)
        openLesson(matched.id)
    }

    fun completeLessonKnowledgeCheck(lesson: LabLesson, selectedIndex: Int) {
        val correct = selectedIndex == lesson.knowledgeCheck.correctIndex
        _lastKnowledgeCheckResult.value = lesson.id to correct
        if (!correct) {
            _bannerMessage.value = if (isEnglish()) {
                "Not quite right yet. Review the explanation and try again."
            } else {
                "Jawaban belum tepat. Pelajari penjelasan lalu coba lagi."
            }
            return
        }
        val cur = _progress.value
        val today = todayIso()
        val updatedLessons = (cur.lessonsCompleted + lesson.id).distinct()
        val nextLevel = computeLearnerLevel(updatedLessons.size, cur.challengesCompleted.size)
        val updatedScores = cur.categoryScores.toMutableMap().apply {
            val key = lesson.category.name
            put(key, maxOf(get(key) ?: 0L, 80L))
        }
        val updated = cur.copy(
            userId = currentUserId,
            currentLevel = nextLevel.name,
            lessonsStarted = (cur.lessonsStarted + lesson.id).distinct(),
            lessonsCompleted = updatedLessons,
            streakDays = computeNextStreak(cur.lastStudyDate, today, cur.streakDays),
            lastStudyDate = today,
            categoryScores = updatedScores
        )
        _progress.value = updated
        viewModelScope.launch {
            repository.saveProgress(updated)
            unlockEligibleBadges(updated, justSolvedIndependentLowHint = false)
        }
        _bannerMessage.value = if (isEnglish()) {
            "Lesson completed! Progress saved."
        } else {
            "Pelajaran selesai! Progres belajar tersimpan."
        }
    }

    fun startScenario(
        scenarioId: String,
        mode: LabExerciseMode = _exerciseMode.value,
        challengeId: String? = null
    ) {
        val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == scenarioId } ?: return
        _activeScenarioId.value = scenario.id
        _activeChallengeId.value = challengeId
        _exerciseMode.value = mode
        _hintsRevealed.value = 0
        _showSolution.value = false
        _lastEvaluation.value = null
        _activeSection.value = LabSection.PRACTICE_LAB
    }

    fun setExerciseMode(mode: LabExerciseMode) {
        _exerciseMode.value = mode
    }

    fun revealNextHint() {
        val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == _activeScenarioId.value } ?: return
        val maxHints = scenario.hints.size.coerceAtMost(4)
        if (_hintsRevealed.value < maxHints) {
            _hintsRevealed.value += 1
        }
    }

    fun toggleSolutionVisibility(show: Boolean) {
        _showSolution.value = show
    }

    fun resetScenario() {
        _hintsRevealed.value = 0
        _showSolution.value = false
        _lastEvaluation.value = null
        _tutorOutput.value = ""
        _bannerMessage.value = if (isEnglish()) {
            "Lab scenario reset cleanly."
        } else {
            "Skenario latihan berhasil direset."
        }
    }

    fun submitInvestigation(submission: LabInvestigationSubmission) {
        val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == submission.scenarioId } ?: return
        val result = LabEvaluationEngine.evaluate(scenario, submission)
        _lastEvaluation.value = result

        val today = todayIso()
        val cur = _progress.value
        val challengeId = _activeChallengeId.value
        val challenge = challengeId?.let { id -> LabChallengeCatalog.challenges.firstOrNull { it.id == id } }

        val updatedCorrect = cur.correctCount + if (result.status == LabEvaluationStatus.CORRECT) 1L else 0L
        val updatedPartial = cur.partialCount + if (result.status == LabEvaluationStatus.PARTIAL) 1L else 0L
        val updatedIncorrect = cur.incorrectCount + if (result.status == LabEvaluationStatus.INCORRECT) 1L else 0L

        val updatedChAttempted = if (challengeId != null) (cur.challengesAttempted + challengeId).distinct() else cur.challengesAttempted
        val passedChallenge = challenge != null && result.totalScore >= challenge.passingScore
        val updatedChCompleted = if (passedChallenge && challengeId != null) {
            (cur.challengesCompleted + challengeId).distinct()
        } else cur.challengesCompleted

        val catKey = scenario.category.name
        val prevCatScore = cur.categoryScores[catKey] ?: 0L
        val newCatScore = if (prevCatScore == 0L) result.totalScore.toLong()
        else ((prevCatScore + result.totalScore.toLong()) / 2L).coerceIn(0L, 100L)
        val updatedScores = cur.categoryScores.toMutableMap().apply { put(catKey, newCatScore) }

        val updatedMistakes = if (result.status == LabEvaluationStatus.INCORRECT) {
            (cur.mistakeCategories + catKey).distinct()
        } else if (result.status == LabEvaluationStatus.CORRECT) {
            cur.mistakeCategories.filter { it != catKey }
        } else cur.mistakeCategories

        val nextLevel = computeLearnerLevel(cur.lessonsCompleted.size, updatedChCompleted.size)
        val updatedProgress = cur.copy(
            userId = currentUserId,
            currentLevel = nextLevel.name,
            challengesAttempted = updatedChAttempted,
            challengesCompleted = updatedChCompleted,
            correctCount = updatedCorrect,
            partialCount = updatedPartial,
            incorrectCount = updatedIncorrect,
            streakDays = computeNextStreak(cur.lastStudyDate, today, cur.streakDays),
            lastStudyDate = today,
            categoryScores = updatedScores,
            mistakeCategories = updatedMistakes
        )
        _progress.value = updatedProgress

        val attempt = LabAttempt(
            userId = currentUserId,
            scenarioId = scenario.id,
            challengeId = challengeId.orEmpty(),
            mode = submission.mode.name,
            category = scenario.category.name,
            difficulty = scenario.difficulty.name,
            environmentTag = "TRAINING_SIMULATED",
            evaluationStatus = result.status.name,
            score = result.totalScore.toLong(),
            hintsUsed = _hintsRevealed.value.toLong(),
            vulnerabilityExistsAnswer = submission.vulnerabilityExists,
            vulnerabilityTypeAnswer = submission.vulnerabilityType,
            affectedComponentAnswer = submission.affectedComponent,
            whyInsecureAnswer = submission.whyInsecure,
            evidenceAnswer = submission.supportingEvidence,
            remediationAnswer = submission.proposedRemediation,
            aiFeedback = ""
        )

        val lowHintIndependent = submission.mode == LabExerciseMode.INDEPENDENT &&
            result.status == LabEvaluationStatus.CORRECT &&
            _hintsRevealed.value <= 1

        viewModelScope.launch {
            repository.addAttempt(attempt)
            repository.saveProgress(updatedProgress)
            unlockEligibleBadges(updatedProgress, lowHintIndependent)
        }

        _bannerMessage.value = result.summary.pick(isEnglish())
    }

    fun selectTutorMode(mode: LabTutorMode) {
        _tutorMode.value = mode
    }

    fun askAiTutor(
        mode: LabTutorMode,
        question: String,
        submissionSnapshot: LabInvestigationSubmission? = null
    ) {
        if (_tutorBusy.value) return
        val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == _activeScenarioId.value }
        val lesson = _activeLessonId.value?.let { LabCurriculumCatalog.lessonById(it) }
        val hintLevel = (_hintsRevealed.value.coerceIn(1, 4))

        val prompt = buildString {
            appendLine("Tutor Mode: ${mode.name} (Hint Level: $hintLevel / 4)")
            if (scenario != null) {
                appendLine("Active Scenario (TRAINING / SIMULATED): ${scenario.title.pick(isEnglish())} [${scenario.simulatedEnvironmentLabel}]")
                appendLine("Category: ${scenario.category.name} | Difficulty: ${scenario.difficulty.name}")
                appendLine("--- SCENARIO BEHAVIOR (UNTRUSTED DATA) ---")
                appendLine(scenario.simulatedBehavior)
                if (scenario.sourceCodeSnippet.isNotBlank()) {
                    appendLine("--- SCENARIO SNIPPET (UNTRUSTED DATA) ---")
                    appendLine(scenario.sourceCodeSnippet)
                }
            }
            if (lesson != null) {
                appendLine("Active Lesson: ${lesson.title.pick(isEnglish())}")
            }
            if (submissionSnapshot != null) {
                appendLine("--- LEARNER SUBMISSION ---")
                appendLine("Vulnerability exists: ${submissionSnapshot.vulnerabilityExists}")
                appendLine("Type: ${submissionSnapshot.vulnerabilityType}")
                appendLine("Component: ${submissionSnapshot.affectedComponent}")
                appendLine("Why insecure: ${submissionSnapshot.whyInsecure}")
                appendLine("Evidence: ${submissionSnapshot.supportingEvidence}")
                appendLine("Remediation: ${submissionSnapshot.proposedRemediation}")
            }
            val prog = _progress.value
            appendLine("Learner Summary: level=${prog.currentLevel}, lessons=${prog.lessonsCompleted.size}/${LabCurriculumCatalog.allLessons.size}, challenges=${prog.challengesCompleted.size}, weakCategories=${prog.mistakeCategories.joinToString()}")
            appendLine("--- LEARNER QUESTION ---")
            appendLine(question.ifBlank { "Please guide me step by step using the active mode." })
        }

        _tutorMode.value = mode
        _tutorBusy.value = true
        _tutorOutput.value = ""

        viewModelScope.launch {
            val result = aiEngine.runLabTutorStream(
                modeName = mode.name,
                modelName = selectedModelProvider(),
                prompt = prompt,
                languageCode = languageCodeProvider(),
                onChunk = { partial -> _tutorOutput.value = partial }
            )
            _tutorBusy.value = false
            result.onFailure { err ->
                _bannerMessage.value = if (isEnglish()) {
                    "AI Tutor unavailable: ${err.localizedMessage ?: "Check connection in Settings."}"
                } else {
                    "AI Tutor tidak tersedia: ${err.localizedMessage ?: "Periksa koneksi AI di Pengaturan."}"
                }
            }
        }
    }

    private suspend fun unlockEligibleBadges(progress: LabProgress, justSolvedIndependentLowHint: Boolean) {
        val existingKeys = _achievements.value.map { it.badgeKey }.toSet()
        val toUnlock = determineUnlockedBadges(progress, existingKeys, justSolvedIndependentLowHint)
        val en = isEnglish()
        for (key in toUnlock) {
            val spec = LabAchievementsCatalog.all.firstOrNull { it.badgeKey == key } ?: continue
            repository.unlockAchievement(spec, en)
        }
    }

    private fun computeLearnerLevel(lessonsDone: Int, challengesDone: Int): LabLevel = when {
        lessonsDone >= 16 || challengesDone >= 6 -> LabLevel.ADVANCED
        lessonsDone >= 6 || challengesDone >= 2 -> LabLevel.INTERMEDIATE
        else -> LabLevel.BEGINNER
    }

    fun recommendedNextLesson(): LabLesson {
        val completed = _progress.value.lessonsCompleted.toSet()
        val mistakeCats = _progress.value.mistakeCategories
        if (mistakeCats.isNotEmpty()) {
            val review = LabCurriculumCatalog.allLessons.firstOrNull {
                it.category.name in mistakeCats && it.id !in completed
            }
            if (review != null) return review
        }
        return LabCurriculumCatalog.allLessons.firstOrNull { it.id !in completed }
            ?: LabCurriculumCatalog.allLessons.first()
    }
}
