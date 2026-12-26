package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TargetType { WEBSITE, WEB_APP, API, SOURCE_CODE, NETWORK_CONFIG }
enum class AssessmentMode { AUTONOMOUS, CUSTOM }
enum class AssessmentStatus { RUNNING, COMPLETED, CANCELLED, FAILED }
enum class SeverityLevel { CRITICAL, HIGH, MEDIUM, LOW, INFO }
enum class FindingClassification { CONFIRMED, POTENTIAL, FALSE_POSITIVE, NEEDS_REVIEW, FIXED, REGRESSION }
enum class EvidenceOrigin { TECHNICAL_OBSERVATION, REPRODUCIBLE_FINDING, INDEPENDENTLY_VERIFIED, AI_HYPOTHESIS }
enum class RemediationMode { AUTO_AI, MANUAL }
enum class RemediationStatus { PROPOSED, APPROVED, APPLIED, ROLLED_BACK, VERIFIED }
enum class ReportFormat { PDF, HTML, JSON }
enum class LogSeverity { INFO, WARNING, ALERT }
enum class ModuleSupportStatus { READY, PARTIAL, RUNNING, COMPLETED, FAILED, UNSUPPORTED }

@Keep
@IgnoreExtraProperties
data class AuthorizedTarget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetType: String = TargetType.WEBSITE.name,
    val urlOrScope: String = "",
    val boundaries: String = "",
    val excludedPaths: String = "",
    val permittedMethods: List<String> = emptyList(),
    val authorizationConfirmed: Boolean = false,
    val allowPrivateAddresses: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): TargetType =
        enumValues<TargetType>().firstOrNull { it.name == targetType } ?: TargetType.WEBSITE
}

@Keep
@IgnoreExtraProperties
data class Assessment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val targetUrl: String = "",
    val mode: String = AssessmentMode.AUTONOMOUS.name,
    val status: String = AssessmentStatus.RUNNING.name,
    val currentStage: String = "",
    val selectedModules: List<String> = emptyList(),
    val completedChecks: Long = 0L,
    val pendingChecks: Long = 0L,
    val findingsCount: Long = 0L,
    val errorCount: Long = 0L,
    val elapsedMs: Long = 0L,
    val customConcern: String = "",
    val aiSummary: String = "",
    val limitations: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): AssessmentStatus =
        enumValues<AssessmentStatus>().firstOrNull { it.name == status } ?: AssessmentStatus.RUNNING
    fun modeEnum(): AssessmentMode =
        enumValues<AssessmentMode>().firstOrNull { it.name == mode } ?: AssessmentMode.AUTONOMOUS
}

@Keep
@IgnoreExtraProperties
data class SecurityFinding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assessmentId: String = "",
    val targetId: String = "",
    val targetName: String = "",
    val title: String = "",
    val description: String = "",
    val affectedComponent: String = "",
    val severity: String = SeverityLevel.INFO.name,
    val confidence: Long = 50L,
    val cvssScore: Double? = null,
    val classification: String = FindingClassification.POTENTIAL.name,
    val evidenceOrigin: String = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
    val cweId: String = "",
    val owaspRef: String = "",
    val cveRef: String = "",
    val evidenceCollected: String = "",
    val reproductionPrereqs: String = "",
    val safeVerificationSteps: String = "",
    val expectedBehavior: String = "",
    val observedBehavior: String = "",
    val technicalExplanation: String = "",
    val potentialImpact: String = "",
    val remediationAdvice: String = "",
    val moduleName: String = "",
    val vulnerabilityCategory: String = "",
    val detectionMethod: String = "",
    val sourceFilePath: String = "",
    val sourceLineNumber: Long? = null,
    val aiAnalyzed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun severityEnum(): SeverityLevel =
        enumValues<SeverityLevel>().firstOrNull { it.name == severity } ?: SeverityLevel.INFO
    fun classificationEnum(): FindingClassification =
        enumValues<FindingClassification>().firstOrNull { it.name == classification } ?: FindingClassification.POTENTIAL
    fun originEnum(): EvidenceOrigin =
        enumValues<EvidenceOrigin>().firstOrNull { it.name == evidenceOrigin } ?: EvidenceOrigin.TECHNICAL_OBSERVATION
}

@Keep
@IgnoreExtraProperties
data class RemediationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val findingId: String = "",
    val mode: String = RemediationMode.AUTO_AI.name,
    val language: String = "Kotlin",
    val filePath: String = "",
    val title: String = "",
    val originalCode: String = "",
    val proposedCode: String = "",
    val explanation: String = "",
    val sideEffects: String = "",
    val verificationProcedure: String = "",
    val status: String = RemediationStatus.PROPOSED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): RemediationStatus =
        enumValues<RemediationStatus>().firstOrNull { it.name == status } ?: RemediationStatus.PROPOSED
    fun modeEnum(): RemediationMode =
        enumValues<RemediationMode>().firstOrNull { it.name == mode } ?: RemediationMode.AUTO_AI
}

@Keep
@IgnoreExtraProperties
data class SecurityReportRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assessmentId: String = "",
    val title: String = "",
    val format: String = ReportFormat.HTML.name,
    val executiveSummary: String = "",
    val confirmedCount: Long = 0L,
    val potentialCount: Long = 0L,
    val criticalCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formatEnum(): ReportFormat =
        enumValues<ReportFormat>().firstOrNull { it.name == format } ?: ReportFormat.HTML
}

@Keep
@IgnoreExtraProperties
data class AiChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val agentName: String = "",
    val content: String = "",
    val contextAssessmentId: String = "",
    val modelUsed: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val target: String = "",
    val detail: String = "",
    val severity: String = LogSeverity.INFO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun severityEnum(): LogSeverity =
        enumValues<LogSeverity>().firstOrNull { it.name == severity } ?: LogSeverity.INFO
}

data class SecurityTestingModule(
    val id: String,
    val nameId: String,
    val nameEn: String,
    val descId: String,
    val descEn: String,
    val supportedType: String,
    val requiredPermissions: String,
    val status: ModuleSupportStatus,
    val limitationsId: String,
    val limitationsEn: String
)
