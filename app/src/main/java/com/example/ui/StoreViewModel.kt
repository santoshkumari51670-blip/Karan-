package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDataSource
import com.example.data.AppDraft
import com.example.data.AppListing
import com.example.data.AppReview
import com.example.data.InstalledApp
import com.example.data.UiState
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StoreTab(val label: String) {
    DISCOVER("Discover"),
    MY_APPS("My Apps"),
}

data class StoreFilterState(
    val query: String = "",
    val selectedCategory: String = CATEGORY_ALL,
    val selectedTab: StoreTab = StoreTab.DISCOVER,
    val activeDownloads: Map<String, Float> = emptyMap(),
    val isSeeding: Boolean = false,
    val isSaving: Boolean = false,
    val isPostingReview: Boolean = false,
)

const val CATEGORY_ALL = "All"

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: AppDataSource,
    private val currentUserId: String,
    val isGuestMode: Boolean = false,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow(CATEGORY_ALL)
    private val _selectedTab = MutableStateFlow(StoreTab.DISCOVER)
    private val _selectedAppId = MutableStateFlow<String?>(null)
    val selectedAppId: StateFlow<String?> = _selectedAppId.asStateFlow()

    private val _activeDownloads = MutableStateFlow<Map<String, Float>>(emptyMap())
    private val _isSeeding = MutableStateFlow(false)
    private val _isSaving = MutableStateFlow(false)
    private val _isPostingReview = MutableStateFlow(false)
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val downloadJobs = mutableMapOf<String, Job>()

    val allAppsState: StateFlow<UiState<List<AppListing>>> =
        repository.observeApps(currentUserId)
            .map<List<AppListing>, UiState<List<AppListing>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing apps", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, "Failed to load apps.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val installedAppsState: StateFlow<UiState<List<InstalledApp>>> =
        repository.observeInstalledApps(currentUserId)
            .map<List<InstalledApp>, UiState<List<InstalledApp>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing installed apps", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, "Failed to load installed apps.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val selectedApp: StateFlow<AppListing?> = combine(
        allAppsState,
        _selectedAppId,
    ) { state, appId ->
        if (appId == null) null
        else (state as? UiState.Success)?.data?.firstOrNull { it.id == appId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null,
    )

    val activeAppReviewsState: StateFlow<UiState<List<AppReview>>> = _selectedAppId
        .flatMapLatest { appId ->
            if (appId.isNullOrBlank()) {
                flowOf<UiState<List<AppReview>>>(UiState.Success(emptyList()))
            } else {
                repository.observeReviews(appId, currentUserId)
                    .map<List<AppReview>, UiState<List<AppReview>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing reviews", rootError)
                        emit(
                            UiState.Error(
                                friendlyFirestoreMessage(rootError, "Failed to load reviews.")
                            )
                        )
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val filterState: StateFlow<StoreFilterState> = combine(
        _query,
        _selectedCategory,
        _selectedTab,
        _activeDownloads,
        _isSeeding,
    ) { query, category, tab, downloads, seeding ->
        StoreFilterState(
            query = query,
            selectedCategory = category,
            selectedTab = tab,
            activeDownloads = downloads,
            isSeeding = seeding,
        )
    }.combine(
        combine(_isSaving, _isPostingReview) { saving, posting -> saving to posting }
    ) { state, (saving, posting) ->
        state.copy(isSaving = saving, isPostingReview = posting)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StoreFilterState(),
    )

    val filteredApps: StateFlow<List<AppListing>> = combine(
        allAppsState,
        _query,
        _selectedCategory,
    ) { state, query, category ->
        val apps = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val trimmed = query.trim()
        apps.filter { app ->
            val matchesCategory = category == CATEGORY_ALL ||
                app.category.equals(category, ignoreCase = true)
            val matchesQuery = trimmed.isEmpty() ||
                app.name.contains(trimmed, ignoreCase = true) ||
                app.developer.contains(trimmed, ignoreCase = true) ||
                app.description.contains(trimmed, ignoreCase = true) ||
                app.category.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList(),
    )

    val installedIds: StateFlow<Set<String>> = installedAppsState
        .map { state ->
            (state as? UiState.Success)?.data?.map { it.appId }?.toSet() ?: emptySet()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet(),
        )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun onTabSelected(tab: StoreTab) {
        _selectedTab.value = tab
    }

    fun openAppDetail(appId: String) {
        _selectedAppId.value = appId
    }

    fun closeAppDetail() {
        _selectedAppId.value = null
    }

    fun resetFilters() {
        _query.value = ""
        _selectedCategory.value = CATEGORY_ALL
    }

    fun startDownload(app: AppListing) {
        if (app.id.isBlank() || downloadJobs.containsKey(app.id)) return
        if (installedIds.value.contains(app.id)) return

        val job = viewModelScope.launch {
            try {
                _activeDownloads.update { it + (app.id to 0.06f) }
                val steps = 12
                for (step in 1..steps) {
                    delay(140L)
                    _activeDownloads.update { it + (app.id to (step.toFloat() / steps)) }
                }
                val result = repository.recordInstall(app)
                result.onSuccess {
                    _events.tryEmit("${app.name} installed — ready to open")
                }.onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not install ${app.name}"))
                }
            } finally {
                _activeDownloads.update { it - app.id }
                downloadJobs.remove(app.id)
            }
        }
        downloadJobs[app.id] = job
    }

    fun cancelDownload(appId: String) {
        downloadJobs.remove(appId)?.cancel()
        _activeDownloads.update { it - appId }
    }

    fun uninstallApp(appId: String, appName: String) {
        viewModelScope.launch {
            repository.uninstallApp(appId)
                .onSuccess { _events.tryEmit("$appName uninstalled") }
                .onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not uninstall $appName"))
                }
        }
    }

    fun submitReview(
        appId: String,
        authorName: String,
        rating: Int,
        comment: String,
        onSubmitted: () -> Unit,
    ) {
        viewModelScope.launch {
            _isPostingReview.value = true
            repository.addReview(appId, authorName, rating, comment)
                .onSuccess {
                    _events.tryEmit("Review posted")
                    onSubmitted()
                }
                .onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not post review."))
                }
            _isPostingReview.value = false
        }
    }

    fun deleteReview(appId: String, reviewId: String) {
        viewModelScope.launch {
            repository.deleteReview(appId, reviewId)
                .onSuccess { _events.tryEmit("Review removed") }
                .onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not remove review."))
                }
        }
    }

    fun saveApp(draft: AppDraft, onSaved: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (draft.id.isNullOrBlank()) {
                repository.createApp(draft).map { }
            } else {
                repository.updateApp(draft)
            }
            _isSaving.value = false
            result.onSuccess {
                _events.tryEmit(
                    if (draft.id.isNullOrBlank()) "Published ${draft.name.trim()}"
                    else "Updated ${draft.name.trim()}"
                )
                onSaved()
            }.onFailure { err ->
                _events.tryEmit(friendlyFirestoreMessage(err, "Could not save app."))
            }
        }
    }

    fun deleteApp(app: AppListing, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            cancelDownload(app.id)
            repository.deleteApp(app.id)
                .onSuccess {
                    if (_selectedAppId.value == app.id) {
                        _selectedAppId.value = null
                    }
                    _events.tryEmit("Removed ${app.name}")
                    onDeleted()
                }
                .onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not delete ${app.name}"))
                }
        }
    }

    fun seedStarterCatalog() {
        if (_isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            repository.seedStarterCatalog()
                .onSuccess { count -> _events.tryEmit("Loaded $count starter apps into Firestore") }
                .onFailure { err ->
                    _events.tryEmit(friendlyFirestoreMessage(err, "Could not load starter catalog."))
                }
            _isSeeding.value = false
        }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        downloadJobs.values.forEach { it.cancel() }
        downloadJobs.clear()
    }

    private companion object {
        const val TAG = "StoreVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
