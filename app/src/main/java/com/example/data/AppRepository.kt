package com.example.data

import android.content.Context
import com.example.R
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

class AppRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : AppDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    override fun observeApps(userId: String): Flow<List<AppListing>> = flow {
        require(userId.isNotBlank()) { "Authenticated user ID required to observe apps." }
        val path = COLLECTION_APPS
        emitAll(
            db.collection(COLLECTION_APPS)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(
                        compareByDescending<AppListing> { it.featured }
                            .thenByDescending { it.rating }
                            .thenBy { it.name.lowercase() }
                    )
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

    override fun observeInstalledApps(userId: String): Flow<List<InstalledApp>> = flow {
        require(userId.isNotBlank()) { "Authenticated user ID required to observe installs." }
        val path = "users/$userId/$COLLECTION_INSTALLS"
        emitAll(
            db.collection(COLLECTION_USERS)
                .document(userId)
                .collection(COLLECTION_INSTALLS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        InstalledApp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.installedAt?.seconds ?: 0L }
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

    override suspend fun createApp(draft: AppDraft): Result<String> {
        var docPath = COLLECTION_APPS
        return try {
            val uid = requireUserId()
            val validated = validateDraft(draft)
            val docRef = db.collection(COLLECTION_APPS).document()
            docPath = docRef.path

            val payload = buildCreateAppMap(uid, validated)
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateApp(draft: AppDraft): Result<Unit> {
        val appId = draft.id?.trim().orEmpty()
        var docPath = "$COLLECTION_APPS/$appId"
        return try {
            requireUserId()
            require(appId.isNotBlank()) { "App ID is required for update." }
            val validated = validateDraft(draft)
            val docRef = db.collection(COLLECTION_APPS).document(appId)
            docPath = docRef.path

            val updates = mapOf<String, Any>(
                "name" to validated.name,
                "developer" to validated.developer,
                "description" to validated.description,
                "category" to validated.category,
                "iconUrl" to validated.iconUrl,
                "iconColor" to validated.iconColor,
                "iconGlyph" to validated.iconGlyph,
                "downloadUrl" to validated.downloadUrl,
                "version" to validated.version,
                "sizeMb" to validated.sizeMb,
                "rating" to validated.rating,
                "featured" to validated.featured,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteApp(appId: String): Result<Unit> {
        var docPath = "$COLLECTION_APPS/$appId"
        return try {
            val uid = requireUserId()
            require(appId.isNotBlank()) { "App ID cannot be blank." }
            val docRef = db.collection(COLLECTION_APPS).document(appId)
            docPath = docRef.path
            docRef.delete().await()

            // Best-effort cleanup of install record if present
            runCatching {
                db.collection(COLLECTION_USERS)
                    .document(uid)
                    .collection(COLLECTION_INSTALLS)
                    .document(appId)
                    .delete()
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordInstall(app: AppListing): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$COLLECTION_INSTALLS/${app.id}"
        return try {
            val uid = requireUserId()
            require(app.id.isNotBlank()) { "App ID cannot be blank." }

            val installRef = db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(COLLECTION_INSTALLS)
                .document(app.id)
            docPath = installRef.path

            val installPayload = mapOf<String, Any>(
                "appId" to app.id,
                "appName" to app.name.take(60),
                "developer" to app.developer.take(60),
                "category" to AppCategory.fromRaw(app.category).label,
                "iconUrl" to app.iconUrl.take(500),
                "iconColor" to app.iconColor.take(16),
                "iconGlyph" to app.iconGlyph.take(32),
                "version" to app.version.ifBlank { "1.0.0" }.take(32),
                "sizeMb" to app.sizeMb.coerceIn(0.0, 50_000.0),
                "installedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val appRef = db.collection(COLLECTION_APPS).document(app.id)

            // Commit install record and +1 downloadsCount increment atomically
            val batch = db.batch()
            batch.set(installRef, installPayload)
            batch.update(
                appRef,
                mapOf(
                    "downloadsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun uninstallApp(appId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$COLLECTION_INSTALLS/$appId"
        return try {
            val uid = requireUserId()
            require(appId.isNotBlank()) { "App ID cannot be blank." }
            val installRef = db.collection(COLLECTION_USERS)
                .document(uid)
                .collection(COLLECTION_INSTALLS)
                .document(appId)
            docPath = installRef.path
            installRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override fun observeReviews(appId: String, userId: String): Flow<List<AppReview>> = flow {
        require(appId.isNotBlank()) { "App ID required to observe reviews." }
        require(userId.isNotBlank()) { "Authenticated user ID required to observe reviews." }
        val path = "$COLLECTION_APPS/$appId/$COLLECTION_REVIEWS"
        emitAll(
            db.collection(COLLECTION_APPS)
                .document(appId)
                .collection(COLLECTION_REVIEWS)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AppReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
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

    override suspend fun addReview(
        appId: String,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit> {
        var docPath = "$COLLECTION_APPS/$appId/$COLLECTION_REVIEWS"
        return try {
            val uid = requireUserId()
            val cleanAuthor = authorName.trim().ifBlank { "AppHub User" }.take(60)
            val cleanComment = comment.trim()
            require(appId.isNotBlank()) { "App ID cannot be blank." }
            require(rating in 1..5) { "Rating must be between 1 and 5 stars." }
            require(cleanComment.length in 1..400) { "Review must be 1 to 400 characters." }

            val reviewRef = db.collection(COLLECTION_APPS)
                .document(appId)
                .collection(COLLECTION_REVIEWS)
                .document()
            docPath = reviewRef.path

            val payload = mapOf<String, Any>(
                "userId" to uid,
                "appId" to appId,
                "authorName" to cleanAuthor,
                "rating" to rating.toLong(),
                "comment" to cleanComment,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            reviewRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteReview(appId: String, reviewId: String): Result<Unit> {
        var docPath = "$COLLECTION_APPS/$appId/$COLLECTION_REVIEWS/$reviewId"
        return try {
            requireUserId()
            require(appId.isNotBlank() && reviewId.isNotBlank()) { "IDs cannot be blank." }
            val reviewRef = db.collection(COLLECTION_APPS)
                .document(appId)
                .collection(COLLECTION_REVIEWS)
                .document(reviewId)
            docPath = reviewRef.path
            reviewRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun seedStarterCatalog(): Result<Int> {
        return try {
            val uid = requireUserId()
            val drafts = StarterCatalog.drafts()
            val batch = db.batch()
            drafts.forEachIndexed { index, draft ->
                val validated = validateDraft(draft)
                val docRef = db.collection(COLLECTION_APPS).document()
                val initialDownloads = when (index) {
                    0 -> 14200L
                    1 -> 38500L
                    2 -> 9400L
                    3 -> 22100L
                    4 -> 5300L
                    5 -> 7800L
                    6 -> 16400L
                    7 -> 11900L
                    8 -> 6200L
                    else -> 8700L
                }
                batch.set(docRef, buildCreateAppMap(uid, validated, initialDownloads))
            }
            batch.commit().await()
            Result.success(drafts.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, COLLECTION_APPS)
            Result.failure(e)
        }
    }

    private fun validateDraft(raw: AppDraft): AppDraft {
        val name = raw.name.trim()
        val developer = raw.developer.trim()
        val description = raw.description.trim()
        val version = raw.version.trim().ifBlank { "1.0.0" }
        val iconUrl = raw.iconUrl.trim()
        val downloadUrl = raw.downloadUrl.trim()
        val category = AppCategory.fromRaw(raw.category).label

        require(name.length in 1..60) { "App name must be 1 to 60 characters." }
        require(developer.length in 1..60) { "Developer name must be 1 to 60 characters." }
        require(description.length in 1..600) { "Description must be 1 to 600 characters." }
        require(version.length in 1..32) { "Version must be 1 to 32 characters." }
        require(iconUrl.isEmpty() || (iconUrl.startsWith("https://") && iconUrl.length <= 500)) {
            "Icon URL must start with https:// and be under 500 characters."
        }
        require(downloadUrl.isEmpty() || (downloadUrl.startsWith("https://") && downloadUrl.length <= 500)) {
            "Download URL must start with https:// and be under 500 characters."
        }
        require(raw.sizeMb in 0.0..50_000.0) { "App size must be between 0 and 50,000 MB." }
        require(raw.rating in 0.0..5.0) { "Rating must be between 0.0 and 5.0." }

        return raw.copy(
            name = name,
            developer = developer,
            description = description,
            category = category,
            version = version,
            iconUrl = iconUrl,
            iconColor = raw.iconColor.ifBlank { "#01875F" }.take(16),
            iconGlyph = raw.iconGlyph.ifBlank { "apps" }.take(32),
            downloadUrl = downloadUrl,
        )
    }

    private fun buildCreateAppMap(
        uid: String,
        validated: AppDraft,
        initialDownloads: Long = 0L,
    ): Map<String, Any> = mapOf<String, Any>(
        "userId" to uid,
        "name" to validated.name,
        "developer" to validated.developer,
        "description" to validated.description,
        "category" to validated.category,
        "iconUrl" to validated.iconUrl,
        "iconColor" to validated.iconColor,
        "iconGlyph" to validated.iconGlyph,
        "downloadUrl" to validated.downloadUrl,
        "version" to validated.version,
        "sizeMb" to validated.sizeMb,
        "rating" to validated.rating,
        "downloadsCount" to initialDownloads,
        "featured" to validated.featured,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        const val COLLECTION_APPS = "apps"
        const val COLLECTION_REVIEWS = "reviews"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_INSTALLS = "installs"
    }
}
