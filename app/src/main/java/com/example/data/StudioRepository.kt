package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CreativeMode
import com.example.model.StudioCreation
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudioRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val BOOTSTRAPPED_ADMIN_EMAIL = "aliyevmuslimbek8@gmail.com"
        private const val USERS_COLLECTION = "users"
        private const val CREATIONS_COLLECTION = "creations"
        private const val ADMINS_COLLECTION = "admins"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun isBootstrappedAdmin(user: FirebaseUser?): Boolean {
        return user != null &&
            user.isEmailVerified &&
            user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = false)
    }

    suspend fun ensureUserProfile(user: FirebaseUser, preferredLanguage: String): Result<UserProfile> {
        val path = "$USERS_COLLECTION/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch" }
            val docRef = db.collection(USERS_COLLECTION).document(uid)
            val snapshot = docRef.get().await()

            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Studio Creator").take(80)
            val safeEmail = (user.email ?: "").take(160)
            val safePhoto = user.photoUrl?.toString()?.take(600)
            val safeLang = if (preferredLanguage in listOf("en", "uz", "ru")) preferredLanguage else "en"

            if (!snapshot.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "role" to "user",
                    "status" to "active",
                    "preferredLanguage" to safeLang,
                    "totalGenerations" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                docRef.set(payload).await()
                val created = docRef.get().await()
                    .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(
                        id = uid,
                        userId = uid,
                        displayName = safeName,
                        email = safeEmail,
                        photoUrl = safePhoto,
                        preferredLanguage = safeLang
                    )
                Result.success(created)
            } else {
                val existingProfile = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null && safePhoto != existingProfile?.photoUrl) {
                    updates["photoUrl"] = safePhoto
                }
                docRef.update(updates).await()
                Result.success(existingProfile ?: UserProfile(id = uid, userId = uid, displayName = safeName, email = safeEmail))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cross-user profile observation blocked" }
        val path = "$USERS_COLLECTION/$userId"
        emitAll(
            db.collection(USERS_COLLECTION).document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        val user = auth.currentUser
        if (isBootstrappedAdmin(user)) {
            emit(true)
            return@flow
        }
        val adminDocFlow = db.collection(ADMINS_COLLECTION).document(userId)
            .snapshots()
            .map { it.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }
        val profileRoleFlow = db.collection(USERS_COLLECTION).document(userId)
            .snapshots()
            .map { snap -> snap.getString("role") == "admin" }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }
        emitAll(
            combine(adminDocFlow, profileRoleFlow) { hasAdminDoc, hasAdminRole ->
                hasAdminDoc || hasAdminRole
            }
        )
    }

    suspend fun updatePreferredLanguage(userId: String, langCode: String): Result<Unit> {
        val path = "$USERS_COLLECTION/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLang = if (langCode in listOf("en", "uz", "ru")) langCode else "en"
            db.collection(USERS_COLLECTION).document(userId)
                .update(
                    mapOf(
                        "preferredLanguage" to safeLang,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserCreations(userId: String): Flow<List<StudioCreation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = CREATIONS_COLLECTION
        emitAll(
            db.collection(CREATIONS_COLLECTION)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioCreation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCreation(
        mode: CreativeMode,
        prompt: String,
        preserveFace: Boolean,
        hasOriginalInput: Boolean,
        localOriginalPath: String?,
        localEditedPath: String?,
        editedThumbnailBase64: String,
        originalThumbnailBase64: String?
    ): Result<String> {
        var docPath = CREATIONS_COLLECTION
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in before saving creations.")
            val uid = user.uid
            val cleanPrompt = prompt.trim().take(1000)
            require(cleanPrompt.isNotBlank()) { "Prompt must not be empty" }
            require(editedThumbnailBase64.isNotBlank() && editedThumbnailBase64.length <= 150_000) {
                "Edited thumbnail out of bounds"
            }

            val docRef = db.collection(CREATIONS_COLLECTION).document()
            docPath = docRef.path

            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Studio Creator").take(80)
            val safeEmail = (user.email ?: "").take(160)

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "userDisplayName" to safeName,
                "userEmail" to safeEmail,
                "mode" to mode.id,
                "prompt" to cleanPrompt,
                "preserveFace" to preserveFace,
                "hasOriginalInput" to hasOriginalInput,
                "localOriginalPath" to localOriginalPath?.take(500),
                "localEditedPath" to localEditedPath?.take(500),
                "editedThumbnailBase64" to editedThumbnailBase64,
                "originalThumbnailBase64" to originalThumbnailBase64?.takeIf { it.length <= 150_000 },
                "moderationStatus" to "approved",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            // Increment user's generation counter safely via FieldValue.increment(1)
            db.collection(USERS_COLLECTION).document(uid)
                .update(
                    mapOf(
                        "totalGenerations" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCreation(creationId: String): Result<Unit> {
        val docPath = "$CREATIONS_COLLECTION/$creationId"
        return try {
            requireUserId()
            require(creationId.isNotBlank())
            db.collection(CREATIONS_COLLECTION).document(creationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS (Guarded by Firestore rules & UI admin gate) ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(USERS_COLLECTION)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.totalGenerations }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, USERS_COLLECTION)
                    }
                    throw error
                }
        )
    }

    fun observeAllCreations(): Flow<List<StudioCreation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(CREATIONS_COLLECTION)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioCreation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, CREATIONS_COLLECTION)
                    }
                    throw error
                }
        )
    }

    suspend fun adminUpdateUserRoleAndStatus(
        targetUserId: String,
        role: String,
        status: String
    ): Result<Unit> {
        val docPath = "$USERS_COLLECTION/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank())
            require(role in listOf("user", "admin"))
            require(status in listOf("active", "suspended"))
            db.collection(USERS_COLLECTION).document(targetUserId)
                .update(
                    mapOf(
                        "role" to role,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateCreationModeration(
        creationId: String,
        moderationStatus: String
    ): Result<Unit> {
        val docPath = "$CREATIONS_COLLECTION/$creationId"
        return try {
            requireUserId()
            require(creationId.isNotBlank())
            require(moderationStatus in listOf("approved", "flagged", "hidden"))
            db.collection(CREATIONS_COLLECTION).document(creationId)
                .update(
                    mapOf(
                        "moderationStatus" to moderationStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
