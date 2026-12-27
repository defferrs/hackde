package com.example.lab.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

enum class LabSection {
    DASHBOARD,
    SANDBOX,
    LEARNING_CENTER,
    PRACTICE_LAB,
    AI_TUTOR,
    CHALLENGE_CENTER,
    LEARNING_PROGRESS
}

enum class LabLevel(val labelId: String, val labelEn: String) {
    BEGINNER("Pemula", "Beginner"),
    INTERMEDIATE("Menengah", "Intermediate"),
    ADVANCED("Lanjutan", "Advanced")
}

enum class LabExerciseMode {
    GUIDED,
    INDEPENDENT
}

enum class LabCategory(val labelId: String, val labelEn: String) {
    WEB_SECURITY("Keamanan Web", "Web Security"),
    API_SECURITY("Keamanan API", "API Security"),
    AUTHENTICATION("Autentikasi", "Authentication"),
    ACCESS_CONTROL("Kontrol Akses", "Access Control"),
    SOURCE_CODE_SECURITY("Keamanan Kode Sumber", "Source Code Security"),
    NETWORK_SECURITY("Keamanan Jaringan", "Network Security"),
    SECURITY_CONFIGURATION("Konfigurasi Keamanan", "Security Configuration")
}

enum class LabEvaluationStatus {
    CORRECT,
    PARTIAL,
    INCORRECT
}

enum class LabTutorMode(val labelId: String, val labelEn: String) {
    HINT("Mode Petunjuk", "Hint Mode"),
    EXPLANATION("Penjelasan", "Explanation"),
    CODE_REVIEW("Tinjauan Kode", "Code Review"),
    ANSWER_REVIEW("Evaluasi Jawaban", "Answer Review"),
    LEARNING("Rekomendasi Belajar", "Learning Path")
}

data class LocalizedText(val id: String, val en: String) {
    fun pick(isEnglish: Boolean): String = if (isEnglish) en else id
}

data class LabKnowledgeCheck(
    val question: LocalizedText,
    val optionsId: List<String>,
    val optionsEn: List<String>,
    val correctIndex: Int,
    val explanation: LocalizedText
)

data class LabLesson(
    val id: String,
    val level: LabLevel,
    val category: LabCategory,
    val title: LocalizedText,
    val estimatedMinutes: Int,
    val cweRefs: List<String> = emptyList(),
    val owaspRef: String = "",
    val learningObjectives: LocalizedText,
    val simpleExplanation: LocalizedText,
    val technicalExplanation: LocalizedText,
    val visualExample: String,
    val safeDemonstration: LocalizedText,
    val commonMistakes: LocalizedText,
    val defensiveDetection: LocalizedText,
    val remediationGuidance: LocalizedText,
    val knowledgeCheck: LabKnowledgeCheck,
    val relatedScenarioId: String? = null,
    val relatedChallengeId: String? = null
)

data class LabHint(
    val level: Int, // 1..4 progressively specific
    val title: LocalizedText,
    val content: LocalizedText
)

data class LabScenario(
    val id: String,
    val title: LocalizedText,
    val category: LabCategory,
    val difficulty: LabLevel,
    val hasVulnerability: Boolean,
    val expectedVulnType: String,
    val expectedVulnKeywords: List<String>,
    val expectedComponent: String,
    val expectedComponentKeywords: List<String>,
    val insecureReasonKeywords: List<String>,
    val evidenceKeywords: List<String>,
    val remediationKeywords: List<String>,
    val cweId: String,
    val owaspRef: String,
    val scenarioDescription: LocalizedText,
    val guidedWalkthrough: LocalizedText,
    val investigationObjectives: LocalizedText,
    val simulatedEnvironmentLabel: String, // Always labeled TRAINING / SIMULATED
    val simulatedBehavior: String,
    val simulatedEvidence: String,
    val sourceCodeSnippet: String = "",
    val fixedCodeSnippet: String = "",
    val rootCause: LocalizedText,
    val whyInsecure: LocalizedText,
    val howToRecognize: LocalizedText,
    val safeVerificationInLab: LocalizedText,
    val recommendedRemediation: LocalizedText,
    val howToVerifyRemediation: LocalizedText,
    val references: List<String>,
    val hints: List<LabHint>,
    val relatedLessonId: String
)

data class LabChallenge(
    val id: String,
    val title: LocalizedText,
    val category: LabCategory,
    val difficulty: LabLevel,
    val scenarioId: String,
    val lessonId: String,
    val learningObjective: LocalizedText,
    val timeEstimateMinutes: Int,
    val maxScore: Int = 100,
    val passingScore: Int = 70,
    val scoringCriteria: LocalizedText,
    val completionRequirements: LocalizedText
)

data class LabInvestigationSubmission(
    val scenarioId: String,
    val mode: LabExerciseMode,
    val vulnerabilityExists: Boolean,
    val vulnerabilityType: String,
    val affectedComponent: String,
    val whyInsecure: String,
    val supportingEvidence: String,
    val proposedRemediation: String
)

data class CriterionFeedback(
    val labelId: String,
    val labelEn: String,
    val score: Int,
    val maxScore: Int,
    val verdict: String, // CORRECT_ID, PARTIAL_ID, UNSUPPORTED_ASSUMPTION, INCORRECT_CONCLUSION
    val detail: LocalizedText
)

data class LabEvaluationResult(
    val status: LabEvaluationStatus,
    val totalScore: Int,
    val criteria: List<CriterionFeedback>,
    val summary: LocalizedText,
    val recommendedLessonId: String?
)

// --- Firestore Persisted Models (STRICTLY SEPARATED under users/{uid}/lab_*) ---

data class LabAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scenarioId: String = "",
    val challengeId: String = "",
    val mode: String = LabExerciseMode.INDEPENDENT.name,
    val category: String = LabCategory.WEB_SECURITY.name,
    val difficulty: String = LabLevel.BEGINNER.name,
    val environmentTag: String = "TRAINING_SIMULATED",
    val evaluationStatus: String = LabEvaluationStatus.PARTIAL.name,
    val score: Long = 0L,
    val hintsUsed: Long = 0L,
    val vulnerabilityExistsAnswer: Boolean = true,
    val vulnerabilityTypeAnswer: String = "",
    val affectedComponentAnswer: String = "",
    val whyInsecureAnswer: String = "",
    val evidenceAnswer: String = "",
    val remediationAnswer: String = "",
    val aiFeedback: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class LabProgress(
    @DocumentId val id: String = "summary",
    val userId: String = "",
    val currentLevel: String = LabLevel.BEGINNER.name,
    val lessonsStarted: List<String> = emptyList(),
    val lessonsCompleted: List<String> = emptyList(),
    val challengesAttempted: List<String> = emptyList(),
    val challengesCompleted: List<String> = emptyList(),
    val correctCount: Long = 0L,
    val partialCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val streakDays: Long = 0L,
    val lastStudyDate: String = "", // yyyy-MM-dd
    val categoryScores: Map<String, Long> = emptyMap(),
    val mistakeCategories: List<String> = emptyList(),
    val updatedAt: Timestamp? = null,
    val createdAt: Timestamp? = null
)

data class LabAchievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeKey: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "LEARNING",
    val unlockedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class LabAchievementSpec(
    val badgeKey: String,
    val title: LocalizedText,
    val description: LocalizedText,
    val category: String
)

object LabAchievementsCatalog {
    val all: List<LabAchievementSpec> = listOf(
        LabAchievementSpec(
            "first_lesson",
            LocalizedText("Langkah Pertama", "First Step"),
            LocalizedText("Menyelesaikan pelajaran pertama di Pusat Belajar.", "Completed your first lesson in the Learning Center."),
            "LEARNING"
        ),
        LabAchievementSpec(
            "beginner_graduate",
            LocalizedText("Lulusan Pemula", "Beginner Graduate"),
            LocalizedText("Menyelesaikan semua 8 pelajaran level Pemula.", "Completed all 8 Beginner level lessons."),
            "CURRICULUM"
        ),
        LabAchievementSpec(
            "careful_investigator",
            LocalizedText("Investigator Teliti", "Careful Investigator"),
            LocalizedText("Menyelesaikan 3 latihan di Practice Lab dengan evaluasi akurat.", "Completed 3 Practice Lab exercises with accurate evaluations."),
            "PRACTICE"
        ),
        LabAchievementSpec(
            "hint_wise",
            LocalizedText("Belajar Mandiri", "Hint-Wise Learner"),
            LocalizedText("Menyelesaikan latihan independen dengan maksimal 1 petunjuk.", "Solved an independent exercise using at most 1 hint."),
            "INDEPENDENCE"
        ),
        LabAchievementSpec(
            "challenge_solver",
            LocalizedText("Penjelajah Tantangan", "Challenge Explorer"),
            LocalizedText("Menyelesaikan 3 tantangan dari Challenge Center.", "Completed 3 challenges from the Challenge Center."),
            "CHALLENGE"
        ),
        LabAchievementSpec(
            "streak_3",
            LocalizedText("Konsisten 3 Hari", "3-Day Study Streak"),
            LocalizedText("Belajar keamanan siber selama 3 hari berturut-turut.", "Studied cybersecurity for 3 consecutive days."),
            "HABIT"
        )
    )
}
