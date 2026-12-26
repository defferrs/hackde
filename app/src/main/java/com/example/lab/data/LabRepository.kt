package com.example.lab.data

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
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

/**
 * Isolated Firestore repository for Security Lab data.
 * Strictly stores records under users/{uid}/lab_* subcollections so lab exercises
 * NEVER mix with production targets, assessments, findings, or reports.
 */
class LabRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before saving Security Lab progress.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun cleanMap(raw: Map<String, Any?>): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        raw.forEach { (k, v) -> if (v != null) out[k] = v }
        return out
    }

    fun observeProgress(uid: String): Flow<LabProgress> = flow {
        val path = "users/$uid/lab_progress/summary"
        emitAll(
            userRoot(uid).collection("lab_progress").document("summary")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(LabProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: LabProgress(userId = uid)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAttempts(uid: String): Flow<List<LabAttempt>> = flow {
        val path = "users/$uid/lab_attempts"
        emitAll(
            userRoot(uid).collection("lab_attempts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LabAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAchievements(uid: String): Flow<List<LabAchievement>> = flow {
        val path = "users/$uid/lab_achievements"
        emitAll(
            userRoot(uid).collection("lab_achievements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LabAchievement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProgress(progress: LabProgress): Result<Unit> {
        var path = "users/unauthenticated/lab_progress/summary"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("lab_progress").document("summary")
            path = ref.path
            val safeCategories = progress.categoryScores.entries
                .take(12)
                .associate { it.key.take(40) to it.value.coerceIn(0L, 100L) }
            val existingSnap = ref.get().await()
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "currentLevel" to progress.currentLevel,
                    "lessonsStarted" to progress.lessonsStarted.distinct().take(100),
                    "lessonsCompleted" to progress.lessonsCompleted.distinct().take(100),
                    "challengesAttempted" to progress.challengesAttempted.distinct().take(100),
                    "challengesCompleted" to progress.challengesCompleted.distinct().take(100),
                    "correctCount" to progress.correctCount.coerceAtLeast(0L),
                    "partialCount" to progress.partialCount.coerceAtLeast(0L),
                    "incorrectCount" to progress.incorrectCount.coerceAtLeast(0L),
                    "streakDays" to progress.streakDays.coerceAtLeast(0L),
                    "lastStudyDate" to progress.lastStudyDate.take(16),
                    "categoryScores" to safeCategories,
                    "mistakeCategories" to progress.mistakeCategories.distinct().take(30),
                    "createdAt" to (existingSnap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addAttempt(attempt: LabAttempt): Result<String> {
        var path = "users/unauthenticated/lab_attempts"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("lab_attempts").document()
            path = ref.path
            val payload = cleanMap(
                mapOf(
                    "userId" to uid,
                    "scenarioId" to attempt.scenarioId.take(80),
                    "challengeId" to attempt.challengeId.take(80).ifEmpty { null },
                    "mode" to attempt.mode,
                    "category" to attempt.category,
                    "difficulty" to attempt.difficulty,
                    "environmentTag" to "TRAINING_SIMULATED",
                    "evaluationStatus" to attempt.evaluationStatus,
                    "score" to attempt.score.coerceIn(0L, 100L),
                    "hintsUsed" to attempt.hintsUsed.coerceIn(0L, 4L),
                    "vulnerabilityExistsAnswer" to attempt.vulnerabilityExistsAnswer,
                    "vulnerabilityTypeAnswer" to attempt.vulnerabilityTypeAnswer.take(200),
                    "affectedComponentAnswer" to attempt.affectedComponentAnswer.take(300),
                    "whyInsecureAnswer" to attempt.whyInsecureAnswer.take(1500),
                    "evidenceAnswer" to attempt.evidenceAnswer.take(1500),
                    "remediationAnswer" to attempt.remediationAnswer.take(1500),
                    "aiFeedback" to attempt.aiFeedback.take(4000).ifEmpty { null },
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

    suspend fun unlockAchievement(spec: LabAchievementSpec, isEnglish: Boolean): Result<Unit> {
        var path = "users/unauthenticated/lab_achievements/${spec.badgeKey}"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("lab_achievements").document(spec.badgeKey)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) return Result.success(Unit)
            val payload = mapOf(
                "userId" to uid,
                "badgeKey" to spec.badgeKey.take(64),
                "title" to spec.title.pick(isEnglish).take(100),
                "description" to spec.description.pick(isEnglish).take(400),
                "category" to spec.category.take(40),
                "unlockedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun deleteLabData(): Result<Unit> {
        val collections = listOf("lab_progress", "lab_attempts", "lab_achievements")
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
            handleFirestoreError(e, OperationType.DELETE, "users/*/lab_*")
            Result.failure(e)
        }
    }
}
