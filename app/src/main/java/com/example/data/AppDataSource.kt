package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

interface AppDataSource {
    fun observeApps(userId: String): Flow<List<AppListing>>
    fun observeInstalledApps(userId: String): Flow<List<InstalledApp>>
    fun observeReviews(appId: String, userId: String): Flow<List<AppReview>>
    suspend fun createApp(draft: AppDraft): Result<String>
    suspend fun updateApp(draft: AppDraft): Result<Unit>
    suspend fun deleteApp(appId: String): Result<Unit>
    suspend fun recordInstall(app: AppListing): Result<Unit>
    suspend fun uninstallApp(appId: String): Result<Unit>
    suspend fun addReview(
        appId: String,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit>
    suspend fun deleteReview(appId: String, reviewId: String): Result<Unit>
    suspend fun seedStarterCatalog(): Result<Int>
}

class GuestAppRepository : AppDataSource {
    private val appsFlow = MutableStateFlow(buildInitialGuestApps())
    private val installsFlow = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val reviewsFlow = MutableStateFlow<Map<String, List<AppReview>>>(emptyMap())

    override fun observeApps(userId: String): Flow<List<AppListing>> =
        appsFlow.map { list ->
            list.sortedWith(
                compareByDescending<AppListing> { it.featured }
                    .thenByDescending { it.rating }
                    .thenBy { it.name.lowercase() }
            )
        }

    override fun observeInstalledApps(userId: String): Flow<List<InstalledApp>> =
        installsFlow.map { list ->
            list.sortedByDescending { it.installedAt?.seconds ?: 0L }
        }

    override fun observeReviews(appId: String, userId: String): Flow<List<AppReview>> =
        reviewsFlow.map { map ->
            map[appId].orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    override suspend fun createApp(draft: AppDraft): Result<String> {
        val now = Timestamp.now()
        val id = "guest_${UUID.randomUUID().toString().take(8)}"
        val listing = AppListing(
            id = id,
            userId = GUEST_USER_ID,
            name = draft.name.trim(),
            developer = draft.developer.trim(),
            description = draft.description.trim(),
            category = AppCategory.fromRaw(draft.category).label,
            iconUrl = draft.iconUrl.trim(),
            iconColor = draft.iconColor.ifBlank { "#01875F" },
            iconGlyph = draft.iconGlyph.ifBlank { "apps" },
            downloadUrl = draft.downloadUrl.trim(),
            version = draft.version.trim().ifBlank { "1.0.0" },
            sizeMb = draft.sizeMb.coerceIn(0.0, 50_000.0),
            rating = draft.rating.coerceIn(0.0, 5.0),
            downloadsCount = 0L,
            featured = draft.featured,
            createdAt = now,
            updatedAt = now,
        )
        appsFlow.update { it + listing }
        return Result.success(id)
    }

    override suspend fun updateApp(draft: AppDraft): Result<Unit> {
        val appId = draft.id?.trim().orEmpty()
        if (appId.isBlank()) return Result.failure(IllegalArgumentException("App ID required."))
        val now = Timestamp.now()
        appsFlow.update { list ->
            list.map { item ->
                if (item.id == appId) {
                    item.copy(
                        name = draft.name.trim(),
                        developer = draft.developer.trim(),
                        description = draft.description.trim(),
                        category = AppCategory.fromRaw(draft.category).label,
                        iconUrl = draft.iconUrl.trim(),
                        iconColor = draft.iconColor.ifBlank { "#01875F" },
                        iconGlyph = draft.iconGlyph.ifBlank { "apps" },
                        downloadUrl = draft.downloadUrl.trim(),
                        version = draft.version.trim().ifBlank { "1.0.0" },
                        sizeMb = draft.sizeMb.coerceIn(0.0, 50_000.0),
                        rating = draft.rating.coerceIn(0.0, 5.0),
                        featured = draft.featured,
                        updatedAt = now,
                    )
                } else {
                    item
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteApp(appId: String): Result<Unit> {
        appsFlow.update { list -> list.filterNot { it.id == appId } }
        installsFlow.update { list -> list.filterNot { it.appId == appId } }
        reviewsFlow.update { map -> map - appId }
        return Result.success(Unit)
    }

    override suspend fun recordInstall(app: AppListing): Result<Unit> {
        val now = Timestamp.now()
        val install = InstalledApp(
            id = app.id,
            appId = app.id,
            appName = app.name,
            developer = app.developer,
            category = app.category,
            iconUrl = app.iconUrl,
            iconColor = app.iconColor,
            iconGlyph = app.iconGlyph,
            version = app.version,
            sizeMb = app.sizeMb,
            installedAt = now,
            updatedAt = now,
        )
        installsFlow.update { list ->
            list.filterNot { it.appId == app.id } + install
        }
        appsFlow.update { list ->
            list.map { item ->
                if (item.id == app.id) {
                    item.copy(downloadsCount = item.downloadsCount + 1L, updatedAt = now)
                } else {
                    item
                }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun uninstallApp(appId: String): Result<Unit> {
        installsFlow.update { list -> list.filterNot { it.appId == appId } }
        return Result.success(Unit)
    }

    override suspend fun addReview(
        appId: String,
        authorName: String,
        rating: Int,
        comment: String,
    ): Result<Unit> {
        val cleanComment = comment.trim()
        if (cleanComment.isEmpty()) {
            return Result.failure(IllegalArgumentException("Review cannot be empty."))
        }
        val now = Timestamp.now()
        val review = AppReview(
            id = "guest_rev_${UUID.randomUUID().toString().take(8)}",
            userId = GUEST_USER_ID,
            appId = appId,
            authorName = authorName.trim().ifBlank { "Guest Preview" },
            rating = rating.coerceIn(1, 5).toLong(),
            comment = cleanComment.take(400),
            createdAt = now,
            updatedAt = now,
        )
        reviewsFlow.update { map ->
            map + (appId to (map[appId].orEmpty() + review))
        }
        return Result.success(Unit)
    }

    override suspend fun deleteReview(appId: String, reviewId: String): Result<Unit> {
        reviewsFlow.update { map ->
            map + (appId to map[appId].orEmpty().filterNot { it.id == reviewId })
        }
        return Result.success(Unit)
    }

    override suspend fun seedStarterCatalog(): Result<Int> {
        val additions = buildInitialGuestApps(idPrefix = "guest_extra_${UUID.randomUUID().toString().take(4)}")
        appsFlow.update { it + additions }
        return Result.success(additions.size)
    }

    companion object {
        const val GUEST_USER_ID = "local_guest_preview"

        private fun buildInitialGuestApps(idPrefix: String = "guest_app"): List<AppListing> {
            val now = Timestamp.now()
            val initialDownloads = listOf(14200L, 38500L, 9400L, 22100L, 5300L, 7800L, 16400L, 11900L, 6200L, 8700L)
            return StarterCatalog.drafts().mapIndexed { index, draft ->
                AppListing(
                    id = "${idPrefix}_$index",
                    userId = GUEST_USER_ID,
                    name = draft.name,
                    developer = draft.developer,
                    description = draft.description,
                    category = draft.category,
                    iconUrl = draft.iconUrl,
                    iconColor = draft.iconColor,
                    iconGlyph = draft.iconGlyph,
                    downloadUrl = draft.downloadUrl,
                    version = draft.version,
                    sizeMb = draft.sizeMb,
                    rating = draft.rating,
                    downloadsCount = initialDownloads.getOrElse(index) { 1000L },
                    featured = draft.featured,
                    createdAt = now,
                    updatedAt = now,
                )
            }
        }
    }
}
