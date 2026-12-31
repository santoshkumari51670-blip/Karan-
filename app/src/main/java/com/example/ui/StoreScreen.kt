package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.performSignOut
import com.example.data.AppDraft
import com.example.data.AppListing
import com.example.data.UiState
import com.example.data.formatSizeMb
import com.example.ui.components.AppDetailScreen
import com.example.ui.components.AppListingCard
import com.example.ui.components.CategoryChipRow
import com.example.ui.components.EmptyCatalogState
import com.example.ui.components.FeaturedHeroBanner
import com.example.ui.components.InstalledAppCard
import com.example.ui.components.PublishAppSheet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun StoreScreen(
    viewModel: StoreViewModel,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val isGuestMode = viewModel.isGuestMode
    val currentUser = Firebase.auth.currentUser
    val userDisplayName = if (isGuestMode) {
        "Guest Preview"
    } else {
        currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")
            ?: "AppHub User"
    }
    val userEmail = if (isGuestMode) "Local preview · not synced" else currentUser?.email.orEmpty()
    val userPhotoUrl = if (isGuestMode) "" else currentUser?.photoUrl?.toString().orEmpty()

    val allAppsState by viewModel.allAppsState.collectAsStateWithLifecycle()
    val installedAppsState by viewModel.installedAppsState.collectAsStateWithLifecycle()
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val installedIds by viewModel.installedIds.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val selectedApp by viewModel.selectedApp.collectAsStateWithLifecycle()
    val activeAppReviewsState by viewModel.activeAppReviewsState.collectAsStateWithLifecycle()

    var publishDraft by remember { mutableStateOf<AppDraft?>(null) }
    var appPendingDelete by remember { mutableStateOf<AppListing?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val openAppAction: (AppListing?) -> Unit = { listing ->
        val url = listing?.downloadUrl?.trim().orEmpty()
        if (url.startsWith("https://")) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            runCatching { context.startActivity(intent) }
                .onFailure { viewModel.notifyMessage("Opening ${listing?.name ?: "app"}...") }
        } else {
            viewModel.notifyMessage("Opening ${listing?.name ?: "app"} from your AppHub library")
        }
    }

    if (filterState.selectedTab == StoreTab.MY_APPS && selectedApp == null) {
        BackHandler { viewModel.onTabSelected(StoreTab.DISCOVER) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedApp,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 5 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "store_detail_transition",
        ) { detailApp ->
            if (detailApp != null) {
                AppDetailScreen(
                    app = detailApp,
                    isInstalled = installedIds.contains(detailApp.id),
                    downloadProgress = filterState.activeDownloads[detailApp.id],
                    reviewsState = activeAppReviewsState,
                    isPostingReview = filterState.isPostingReview,
                    currentUserDisplayName = userDisplayName,
                    onBack = { viewModel.closeAppDetail() },
                    onInstallClick = { viewModel.startDownload(detailApp) },
                    onCancelClick = { viewModel.cancelDownload(detailApp.id) },
                    onOpenClick = { openAppAction(detailApp) },
                    onUninstallClick = { viewModel.uninstallApp(detailApp.id, detailApp.name) },
                    onEditClick = {
                        publishDraft = AppDraft(
                            id = detailApp.id,
                            name = detailApp.name,
                            developer = detailApp.developer,
                            description = detailApp.description,
                            category = detailApp.category,
                            iconUrl = detailApp.iconUrl,
                            iconColor = detailApp.iconColor,
                            iconGlyph = detailApp.iconGlyph,
                            downloadUrl = detailApp.downloadUrl,
                            version = detailApp.version,
                            sizeMb = detailApp.sizeMb,
                            rating = detailApp.rating,
                            featured = detailApp.featured,
                        )
                    },
                    onDeleteClick = { appPendingDelete = detailApp },
                    onSubmitReview = { rating, comment, onDone ->
                        viewModel.submitReview(
                            appId = detailApp.id,
                            authorName = userDisplayName,
                            rating = rating,
                            comment = comment,
                            onSubmitted = onDone,
                        )
                    },
                    onDeleteReview = { reviewId ->
                        viewModel.deleteReview(detailApp.id, reviewId)
                    },
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .windowInsetsPadding(WindowInsets.safeDrawing),
                                header = {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    AccountAvatarButton(
                                        displayName = userDisplayName,
                                        photoUrl = userPhotoUrl,
                                        onClick = { showAccountDialog = true },
                                    )
                                },
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                StoreTab.entries.forEach { tab ->
                                    val selected = filterState.selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.onTabSelected(tab) },
                                        icon = { TabIcon(tab, selected) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            floatingActionButton = {
                                if (filterState.selectedTab == StoreTab.DISCOVER) {
                                    ExtendedFloatingActionButton(
                                        onClick = { publishDraft = AppDraft() },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = stringResource(R.string.action_publish),
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                        },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.testTag("publish_fab"),
                                    )
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 2.dp,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        StoreTab.entries.forEach { tab ->
                                            val selected = filterState.selectedTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.onTabSelected(tab) },
                                                icon = { TabIcon(tab, selected) },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 820.dp)
                                        .fillMaxSize(),
                                ) {
                                    if (isGuestMode) {
                                        GuestPreviewBanner(
                                            onSignInClick = onSignedOut,
                                        )
                                    }
                                    if (filterState.selectedTab == StoreTab.DISCOVER) {
                                        DiscoverContent(
                                            query = filterState.query,
                                            selectedCategory = filterState.selectedCategory,
                                            allAppsState = allAppsState,
                                            filteredApps = filteredApps,
                                            installedIds = installedIds,
                                            activeDownloads = filterState.activeDownloads,
                                            isSeeding = filterState.isSeeding,
                                            showAccountInHeader = !useRail,
                                            userDisplayName = userDisplayName,
                                            userPhotoUrl = userPhotoUrl,
                                            onAccountClick = { showAccountDialog = true },
                                            onQueryChange = viewModel::onQueryChange,
                                            onCategorySelected = viewModel::onCategorySelected,
                                            onResetFilters = viewModel::resetFilters,
                                            onPublishClick = { publishDraft = AppDraft() },
                                            onSeedClick = viewModel::seedStarterCatalog,
                                            onAppClick = { viewModel.openAppDetail(it.id) },
                                            onInstallClick = viewModel::startDownload,
                                            onCancelClick = viewModel::cancelDownload,
                                            onOpenClick = openAppAction,
                                        )
                                    } else {
                                        MyAppsContent(
                                            installedAppsState = installedAppsState,
                                            allAppsState = allAppsState,
                                            showAccountInHeader = !useRail,
                                            userDisplayName = userDisplayName,
                                            userPhotoUrl = userPhotoUrl,
                                            onAccountClick = { showAccountDialog = true },
                                            onBrowseClick = { viewModel.onTabSelected(StoreTab.DISCOVER) },
                                            onOpenDetail = { viewModel.openAppDetail(it) },
                                            onOpenClick = { appId, appName ->
                                                val match = (allAppsState as? UiState.Success)?.data
                                                    ?.firstOrNull { it.id == appId }
                                                if (match != null) openAppAction(match)
                                                else viewModel.notifyMessage("Opening $appName")
                                            },
                                            onUninstallClick = viewModel::uninstallApp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Publish / Edit Modal Bottom Sheet
    val currentDraft = publishDraft
    if (currentDraft != null) {
        PublishAppSheet(
            initialDraft = currentDraft,
            isSaving = filterState.isSaving,
            onDismiss = { publishDraft = null },
            onSave = { updated ->
                viewModel.saveApp(updated) {
                    publishDraft = null
                }
            },
        )
    }

    // Delete Confirmation Dialog
    val deleteTarget = appPendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { appPendingDelete = null },
            title = { Text("Delete ${deleteTarget.name}?") },
            text = {
                Text("This removes ${deleteTarget.name} from your Firestore apps collection and your installed library.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteApp(deleteTarget) {
                            appPendingDelete = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { appPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // Account Dialog
    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text(userDisplayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = if (isGuestMode) {
                            "Local-only preview session. Sign in with Google to load and save your Firestore apps catalog."
                        } else {
                            "Synced with Cloud Firestore (apps collection)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccountDialog = false
                        if (isGuestMode) {
                            onSignedOut()
                        } else {
                            performSignOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        }
                    },
                    modifier = Modifier.testTag(if (isGuestMode) "guest_sign_in_button" else "sign_out_button"),
                ) {
                    if (!isGuestMode) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = stringResource(
                            if (isGuestMode) R.string.action_sign_in_google else R.string.action_sign_out
                        ),
                        color = if (isGuestMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text(stringResource(R.string.cd_close))
                }
            },
        )
    }
}

@Composable
private fun DiscoverContent(
    query: String,
    selectedCategory: String,
    allAppsState: UiState<List<AppListing>>,
    filteredApps: List<AppListing>,
    installedIds: Set<String>,
    activeDownloads: Map<String, Float>,
    isSeeding: Boolean,
    showAccountInHeader: Boolean,
    userDisplayName: String,
    userPhotoUrl: String,
    onAccountClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onResetFilters: () -> Unit,
    onPublishClick: () -> Unit,
    onSeedClick: () -> Unit,
    onAppClick: (AppListing) -> Unit,
    onInstallClick: (AppListing) -> Unit,
    onCancelClick: (String) -> Unit,
    onOpenClick: (AppListing) -> Unit,
) {
    val allApps = (allAppsState as? UiState.Success)?.data ?: emptyList()
    val featuredApp = remember(allApps, selectedCategory, query) {
        if (query.isBlank() && selectedCategory == CATEGORY_ALL) {
            allApps.firstOrNull { it.featured }
        } else {
            null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Search Bar Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input"),
                )

                if (showAccountInHeader) {
                    AccountAvatarButton(
                        displayName = userDisplayName,
                        photoUrl = userPhotoUrl,
                        onClick = onAccountClick,
                    )
                }
            }
        }

        // Category Filter Chips
        item {
            CategoryChipRow(
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected,
            )
        }

        // Main States
        when (allAppsState) {
            UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Loading apps from Firestore...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            is UiState.Error -> item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Couldn't load store catalog",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = allAppsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (allApps.isEmpty()) {
                    item {
                        EmptyCatalogState(
                            title = stringResource(R.string.empty_catalog_title),
                            body = stringResource(R.string.empty_catalog_body),
                            isFirstLaunchEmpty = true,
                            isSeeding = isSeeding,
                            onPrimaryAction = onPublishClick,
                            primaryLabel = "Publish First App",
                            onSecondaryAction = onSeedClick,
                            secondaryLabel = stringResource(R.string.action_load_starters),
                        )
                    }
                } else {
                    if (featuredApp != null) {
                        item(key = "featured_hero") {
                            FeaturedHeroBanner(
                                featuredApp = featuredApp,
                                isInstalled = installedIds.contains(featuredApp.id),
                                progress = activeDownloads[featuredApp.id],
                                onCardClick = { onAppClick(featuredApp) },
                                onInstallClick = { onInstallClick(featuredApp) },
                                onCancelClick = { onCancelClick(featuredApp.id) },
                                onOpenClick = { onOpenClick(featuredApp) },
                            )
                        }
                    }

                    // Section header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = when {
                                    query.isNotBlank() -> "Search results (${filteredApps.size})"
                                    selectedCategory != CATEGORY_ALL -> "$selectedCategory (${filteredApps.size})"
                                    else -> "Explore apps"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (allApps.size < 3) {
                                OutlinedButton(
                                    onClick = onSeedClick,
                                    enabled = !isSeeding,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add starters", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    if (filteredApps.isEmpty()) {
                        item {
                            EmptyCatalogState(
                                title = stringResource(R.string.empty_search_title),
                                body = stringResource(R.string.empty_search_body),
                                isFirstLaunchEmpty = false,
                                isSeeding = false,
                                onPrimaryAction = onResetFilters,
                                primaryLabel = stringResource(R.string.action_reset_filters),
                            )
                        }
                    } else {
                        items(filteredApps, key = { it.id }) { app ->
                            AppListingCard(
                                app = app,
                                isInstalled = installedIds.contains(app.id),
                                progress = activeDownloads[app.id],
                                onCardClick = { onAppClick(app) },
                                onInstallClick = { onInstallClick(app) },
                                onCancelClick = { onCancelClick(app.id) },
                                onOpenClick = { onOpenClick(app) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyAppsContent(
    installedAppsState: UiState<List<com.example.data.InstalledApp>>,
    allAppsState: UiState<List<AppListing>>,
    showAccountInHeader: Boolean,
    userDisplayName: String,
    userPhotoUrl: String,
    onAccountClick: () -> Unit,
    onBrowseClick: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenClick: (String, String) -> Unit,
    onUninstallClick: (String, String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "My Apps",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Installed apps synced to your account",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (showAccountInHeader) {
                    AccountAvatarButton(
                        displayName = userDisplayName,
                        photoUrl = userPhotoUrl,
                        onClick = onAccountClick,
                    )
                }
            }
        }

        when (installedAppsState) {
            UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = installedAppsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            is UiState.Success -> {
                val installed = installedAppsState.data
                if (installed.isEmpty()) {
                    item {
                        EmptyCatalogState(
                            title = stringResource(R.string.empty_installed_title),
                            body = stringResource(R.string.empty_installed_body),
                            isFirstLaunchEmpty = false,
                            isSeeding = false,
                            onPrimaryAction = onBrowseClick,
                            primaryLabel = "Browse Discover",
                        )
                    }
                } else {
                    val totalSizeMb = installed.sumOf { it.sizeMb }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "${installed.size} installed",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = "Library size: ${formatSizeMb(totalSizeMb)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    )
                                }
                                Text(
                                    text = "Up to date",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    val availableIds = (allAppsState as? UiState.Success)?.data
                        ?.map { it.id }?.toSet() ?: emptySet()

                    items(installed, key = { it.appId }) { item ->
                        InstalledAppCard(
                            installed = item,
                            onCardClick = {
                                if (availableIds.contains(item.appId)) {
                                    onOpenDetail(item.appId)
                                }
                            },
                            onOpenClick = { onOpenClick(item.appId, item.appName) },
                            onUninstallClick = { onUninstallClick(item.appId, item.appName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: StoreTab, selected: Boolean) {
    val icon = when (tab) {
        StoreTab.DISCOVER -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
        StoreTab.MY_APPS -> if (selected) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2
    }
    Icon(imageVector = icon, contentDescription = null)
}

@Composable
private fun GuestPreviewBanner(
    onSignInClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .testTag("guest_preview_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.guest_banner_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onSignInClick,
                modifier = Modifier.testTag("guest_banner_sign_in"),
            ) {
                Text(
                    text = "Sign in",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AccountAvatarButton(
    displayName: String,
    photoUrl: String,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag("account_button"),
    ) {
        if (photoUrl.startsWith("https://")) {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(R.string.cd_account),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = displayName.firstOrNull()?.uppercase() ?: "A",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
