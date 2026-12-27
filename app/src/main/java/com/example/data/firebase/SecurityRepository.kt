package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AiChatMessage
import com.example.data.model.Assessment
import com.example.data.model.AuditLogEntry
import com.example.data.model.AuthorizedTarget
import com.example.data.model.RemediationRecord
import com.example.data.model.SecurityFinding
import com.example.data.model.SecurityReportRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SecurityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            userRoot(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTargets(uid: String): Flow<List<AuthorizedTarget>> =
        observeSubcollection(uid, "targets", AuthorizedTarget::class.java)

    fun observeAssessments(uid: String): Flow<List<Assessment>> =
        observeSubcollection(uid, "assessments", Assessment::class.java)

    fun observeFindings(uid: String): Flow<List<SecurityFinding>> =
        observeSubcollection(uid, "findings", SecurityFinding::class.java)

    fun observeRemediations(uid: String): Flow<List<RemediationRecord>> =
        observeSubcollection(uid, "remediations", RemediationRecord::class.java)

    fun observeReports(uid: String): Flow<List<SecurityReportRecord>> =
        observeSubcollection(uid, "reports", SecurityReportRecord::class.java)

    fun observeAiMessages(uid: String): Flow<List<AiChatMessage>> =
        observeSubcollection(uid, "ai_messages", AiChatMessage::class.java)

    fun observeAuditLogs(uid: String): Flow<List<AuditLogEntry>> =
        observeSubcollection(uid, "audit_logs", AuditLogEntry::class.java)

    private fun cleanMap(raw: Map<String, Any?>): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        raw.forEach { (k, v) -> if (v != null) out[k] = v }
        return out
    }

    suspend fun saveTarget(target: AuthorizedTarget): Result<String> {
        var path = "users/unauthenticated/targets"
        return try {
            val uid = requireUserId()
            require(target.authorizationConfirmed) { "Authorization confirmation is required." }
            require(target.name.isNotBlank()) { "Target name cannot be blank." }
            require(target.urlOrScope.isNotBlank()) { "Target URL/scope cannot be blank." }
            val col = userRoot(uid).collection("targets")
            val docRef = if (target.id.isNotBlank()) col.document(target.id) else col.document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "name" to target.name.trim().take(120),
                    "targetType" to target.targetType,
                    "urlOrScope" to target.urlOrScope.trim().take(500),
                    "boundaries" to target.boundaries.trim().take(1000).ifEmpty { null },
                    "excludedPaths" to target.excludedPaths.trim().take(1000).ifEmpty { null },
                    "permittedMethods" to target.permittedMethods.take(10),
                    "authorizationConfirmed" to true,
                    "allowPrivateAddresses" to target.allowPrivateAddresses,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTarget(targetId: String): Result<Unit> {
        var path = "users/unauthenticated/targets/$targetId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("targets").document(targetId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTargetFolderAndFindings(
        targetId: String?,
        findingIds: List<String>
    ): Result<Unit> {
        var path = "users/unauthenticated/findings"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            val findingsCol = root.collection("findings")
            path = findingsCol.path

            val validFindingIds = findingIds.filter { it.isNotBlank() }.distinct()
            val chunks = validFindingIds.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { fid ->
                    batch.delete(findingsCol.document(fid))
                }
                batch.commit().await()
            }

            if (!targetId.isNullOrBlank()) {
                val targetRef = root.collection("targets").document(targetId)
                path = targetRef.path
                targetRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createAssessment(assessment: Assessment): Result<String> {
        var path = "users/unauthenticated/assessments"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("assessments").document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "targetId" to assessment.targetId.take(128),
                    "targetName" to assessment.targetName.take(120),
                    "targetUrl" to assessment.targetUrl.take(500),
                    "mode" to assessment.mode,
                    "status" to assessment.status,
                    "currentStage" to assessment.currentStage.take(120),
                    "selectedModules" to assessment.selectedModules.take(20),
                    "completedChecks" to assessment.completedChecks.coerceIn(0L, 1000L),
                    "pendingChecks" to assessment.pendingChecks.coerceIn(0L, 1000L),
                    "findingsCount" to assessment.findingsCount.coerceIn(0L, 5000L),
                    "errorCount" to assessment.errorCount.coerceIn(0L, 500L),
                    "elapsedMs" to assessment.elapsedMs.coerceAtLeast(0L),
                    "customConcern" to assessment.customConcern.take(2000).ifEmpty { null },
                    "aiSummary" to assessment.aiSummary.take(12000).ifEmpty { null },
                    "limitations" to assessment.limitations.take(4000).ifEmpty { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAssessmentProgress(
        assessmentId: String,
        status: String,
        currentStage: String,
        completedChecks: Long,
        pendingChecks: Long,
        findingsCount: Long,
        errorCount: Long,
        elapsedMs: Long,
        aiSummary: String? = null,
        limitations: String? = null
    ): Result<Unit> {
        var path = "users/unauthenticated/assessments/$assessmentId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("assessments").document(assessmentId)
            path = ref.path
            val payload = cleanMap(
                mapOf(
                    "status" to status,
                    "currentStage" to currentStage.take(120),
                    "completedChecks" to completedChecks.coerceIn(0L, 1000L),
                    "pendingChecks" to pendingChecks.coerceIn(0L, 1000L),
                    "findingsCount" to findingsCount.coerceIn(0L, 5000L),
                    "errorCount" to errorCount.coerceIn(0L, 500L),
                    "elapsedMs" to elapsedMs.coerceAtLeast(0L),
                    "aiSummary" to aiSummary?.take(12000)?.ifEmpty { null },
                    "limitations" to limitations?.take(4000)?.ifEmpty { null },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addFinding(finding: SecurityFinding): Result<String> {
        var path = "users/unauthenticated/findings"
        return try {
            val uid = requireUserId()
            val docRef = userRoot(uid).collection("findings").document()
            path = docRef.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "assessmentId" to finding.assessmentId.take(128),
                    "targetId" to finding.targetId.take(128),
                    "targetName" to finding.targetName.take(120),
                    "title" to finding.title.take(200),
                    "description" to finding.description.take(4000),
                    "affectedComponent" to finding.affectedComponent.take(500),
                    "severity" to finding.severity,
                    "confidence" to finding.confidence.coerceIn(0L, 100L),
                    "cvssScore" to finding.cvssScore?.coerceIn(0.0, 10.0),
                    "classification" to finding.classification,
                    "evidenceOrigin" to finding.evidenceOrigin,
                    "cweId" to finding.cweId.take(40).ifEmpty { null },
                    "owaspRef" to finding.owaspRef.take(120).ifEmpty { null },
                    "cveRef" to finding.cveRef.take(120).ifEmpty { null },
                    "evidenceCollected" to finding.evidenceCollected.take(8000).ifEmpty { null },
                    "reproductionPrereqs" to finding.reproductionPrereqs.take(2000).ifEmpty { null },
                    "safeVerificationSteps" to finding.safeVerificationSteps.take(4000).ifEmpty { null },
                    "expectedBehavior" to finding.expectedBehavior.take(2000).ifEmpty { null },
                    "observedBehavior" to finding.observedBehavior.take(4000).ifEmpty { null },
                    "technicalExplanation" to finding.technicalExplanation.take(6000).ifEmpty { null },
                    "potentialImpact" to finding.potentialImpact.take(3000).ifEmpty { null },
                    "remediationAdvice" to finding.remediationAdvice.take(6000).ifEmpty { null },
                    "moduleName" to finding.moduleName.take(120).ifEmpty { null },
                    "vulnerabilityCategory" to finding.vulnerabilityCategory.take(120).ifEmpty { null },
                    "detectionMethod" to finding.detectionMethod.take(160).ifEmpty { null },
                    "sourceFilePath" to finding.sourceFilePath.take(500).ifEmpty { null },
                    "sourceLineNumber" to finding.sourceLineNumber?.coerceIn(0L, 1000000L),
                    "aiAnalyzed" to finding.aiAnalyzed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFinding(
        findingId: String,
        updates: Map<String, Any?>
    ): Result<Unit> {
        var path = "users/unauthenticated/findings/$findingId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("findings").document(findingId)
            path = ref.path
            val allowed = setOf(
                "severity", "confidence", "cvssScore", "classification", "evidenceOrigin",
                "cweId", "owaspRef", "cveRef", "safeVerificationSteps", "technicalExplanation",
                "potentialImpact", "remediationAdvice", "aiAnalyzed"
            )
            val payload = cleanMap(
                updates.filterKeys { it in allowed } + ("updatedAt" to FieldValue.serverTimestamp())
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addRemediation(record: RemediationRecord): Result<String> {
        var path = "users/unauthenticated/remediations"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("remediations").document()
            path = ref.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "findingId" to record.findingId.take(128).ifEmpty { null },
                    "mode" to record.mode,
                    "language" to record.language.take(40).ifEmpty { "Unknown" },
                    "filePath" to record.filePath.take(500).ifEmpty { "snippet" },
                    "title" to record.title.take(200),
                    "originalCode" to record.originalCode.take(20000),
                    "proposedCode" to record.proposedCode.take(20000),
                    "explanation" to record.explanation.take(6000),
                    "sideEffects" to record.sideEffects.take(3000).ifEmpty { null },
                    "verificationProcedure" to record.verificationProcedure.take(3000).ifEmpty { null },
                    "status" to record.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRemediationStatus(remediationId: String, status: String): Result<Unit> {
        var path = "users/unauthenticated/remediations/$remediationId"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("remediations").document(remediationId)
            path = ref.path
            ref.update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addReport(report: SecurityReportRecord): Result<String> {
        var path = "users/unauthenticated/reports"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("reports").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "assessmentId" to report.assessmentId.take(128),
                "title" to report.title.take(200),
                "format" to report.format,
                "executiveSummary" to report.executiveSummary.take(10000),
                "confirmedCount" to report.confirmedCount.coerceIn(0L, 5000L),
                "potentialCount" to report.potentialCount.coerceIn(0L, 5000L),
                "criticalCount" to report.criticalCount.coerceIn(0L, 5000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAiMessage(
        role: String,
        content: String,
        agentName: String = "",
        contextAssessmentId: String = "",
        modelUsed: String = ""
    ): Result<String> {
        var path = "users/unauthenticated/ai_messages"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("ai_messages").document()
            path = ref.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "role" to role,
                    "agentName" to agentName.take(80).ifEmpty { null },
                    "content" to content.take(15000).ifEmpty { " " },
                    "contextAssessmentId" to contextAssessmentId.take(128).ifEmpty { null },
                    "modelUsed" to modelUsed.take(80).ifEmpty { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAuditLog(
        action: String,
        target: String = "",
        detail: String = "",
        severity: String = "INFO"
    ): Result<Unit> {
        var path = "users/unauthenticated/audit_logs"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("audit_logs").document()
            path = ref.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "action" to action.take(120),
                    "target" to target.take(500).ifEmpty { null },
                    "detail" to detail.take(2000).ifEmpty { null },
                    "severity" to severity,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        val collections = listOf(
            "targets", "assessments", "findings",
            "remediations", "reports", "ai_messages", "audit_logs",
            "lab_progress", "lab_attempts", "lab_achievements"
        )
        return try {
            val uid = requireUserId()
            for (col in collections) {
                val snap = userRoot(uid).collection(col).get().await()
                val chunks = snap.documents.chunked(400)
                for (chunk in chunks) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/*")
            Result.failure(e)
        }
    }
}
