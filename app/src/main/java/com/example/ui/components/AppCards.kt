package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppCategory
import com.example.data.AppListing
import com.example.data.InstalledApp
import com.example.data.formatDownloads
import com.example.data.formatSizeMb
import com.example.ui.CATEGORY_ALL

private enum class ButtonDownloadPhase { INSTALL, DOWNLOADING, OPEN }

@Composable
fun InstallActionButton(
    appId: String,
    isInstalled: Boolean,
    progress: Float?,
    onInstallClick: () -> Unit,
    onCancelClick: () -> Unit,
    onOpenClick: () -> Unit,
    large: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val phase = when {
        progress != null -> ButtonDownloadPhase.DOWNLOADING
        isInstalled -> ButtonDownloadPhase.OPEN
        else -> ButtonDownloadPhase.INSTALL
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (progress ?: 0f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "download_progress",
    )

    val buttonHeight = if (large) 52.dp else 40.dp
    val horizontalPad = if (large) 20.dp else 16.dp

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (large) Modifier.fillMaxWidth() else Modifier.widthIn(min = 92.dp)),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.92f)) togetherWith
                    (fadeOut() + scaleOut(targetScale = 0.92f))
            },
            label = "install_button_phase",
        ) { currentPhase ->
            when (currentPhase) {
                ButtonDownloadPhase.INSTALL -> {
                    Button(
                        onClick = onInstallClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 0.dp),
                        modifier = Modifier
                            .then(if (large) Modifier.fillMaxWidth() else Modifier.widthIn(min = 90.dp))
                            .height(buttonHeight)
                            .testTag(if (large) "detail_install_button" else "install_button_$appId"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_download),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }

                ButtonDownloadPhase.DOWNLOADING -> {
                    val percent = (animatedProgress * 100).toInt().coerceIn(0, 100)
                    Surface(
                        onClick = onCancelClick,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .then(if (large) Modifier.fillMaxWidth() else Modifier.widthIn(min = 90.dp))
                            .height(buttonHeight)
                            .testTag(if (large) "detail_progress_button" else "progress_button_$appId"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = horizontalPad),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(if (large) 26.dp else 22.dp),
                            ) {
                                CircularProgressIndicator(
                                    progress = { animatedProgress },
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                    strokeWidth = 2.8.dp,
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (!large) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.action_cancel),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(if (large) 10.dp else 6.dp))
                            Text(
                                text = if (large) "Installing... $percent%" else "$percent%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                ButtonDownloadPhase.OPEN -> {
                    OutlinedButton(
                        onClick = onOpenClick,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        ),
                        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 0.dp),
                        modifier = Modifier
                            .then(if (large) Modifier.fillMaxWidth() else Modifier.widthIn(min = 90.dp))
                            .height(buttonHeight)
                            .testTag(if (large) "detail_open_button" else "open_button_$appId"),
                    ) {
                        if (large) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.action_open),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

fun categoryIcon(label: String): ImageVector = when (label) {
    CATEGORY_ALL -> Icons.Rounded.Apps
    AppCategory.GAMES.label -> Icons.Rounded.SportsEsports
    AppCategory.PRODUCTIVITY.label -> Icons.Rounded.WorkOutline
    AppCategory.SOCIAL.label -> Icons.Rounded.Forum
    AppCategory.TOOLS.label -> Icons.Rounded.Build
    AppCategory.FINANCE.label -> Icons.Rounded.AccountBalanceWallet
    AppCategory.PHOTOGRAPHY.label -> Icons.Rounded.CameraAlt
    AppCategory.HEALTH.label -> Icons.Rounded.Favorite
    AppCategory.MUSIC.label -> Icons.Rounded.MusicNote
    AppCategory.EDUCATION.label -> Icons.Rounded.School
    AppCategory.SHOPPING.label -> Icons.Rounded.ShoppingBag
    else -> Icons.Rounded.Apps
}

@Composable
fun CategoryChipRow(
    selectedCategory: String,
    onCategorySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allCategories = listOf(CATEGORY_ALL) + AppCategory.validLabels
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(allCategories, key = { it }) { category ->
            val selected = category == selectedCategory
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(category) },
                label = {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("category_chip_${category.lowercase()}"),
            )
        }
    }
}

@Composable
fun FeaturedHeroBanner(
    featuredApp: AppListing,
    isInstalled: Boolean,
    progress: Float?,
    onCardClick: () -> Unit,
    onInstallClick: () -> Unit,
    onCancelClick: () -> Unit,
    onOpenClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onCardClick)
            .testTag("featured_hero_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_hero_banner,
                contentDescription = stringResource(R.string.cd_hero_banner),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC003826),
                                Color(0x99004D36),
                                Color(0x33000000),
                            )
                        )
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = CircleShape,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFFCD34D),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Editor's Pick • ${featuredApp.category}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIconBadge(
                        name = featuredApp.name,
                        iconUrl = featuredApp.iconUrl,
                        iconColor = featuredApp.iconColor,
                        iconGlyph = featuredApp.iconGlyph,
                        size = 56.dp,
                        cornerRadius = 15.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = featuredApp.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = featuredApp.developer,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${String.format("%.1f", featuredApp.rating)} ★  •  ${formatSizeMb(featuredApp.sizeMb)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        modifier = Modifier.clip(CircleShape),
                    ) {
                        InstallActionButton(
                            appId = featuredApp.id,
                            isInstalled = isInstalled,
                            progress = progress,
                            onInstallClick = onInstallClick,
                            onCancelClick = onCancelClick,
                            onOpenClick = onOpenClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppListingCard(
    app: AppListing,
    isInstalled: Boolean,
    progress: Float?,
    onCardClick: () -> Unit,
    onInstallClick: () -> Unit,
    onCancelClick: () -> Unit,
    onOpenClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("app_item_card_${app.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIconBadge(
                    name = app.name,
                    iconUrl = app.iconUrl,
                    iconColor = app.iconColor,
                    iconGlyph = app.iconGlyph,
                    size = 60.dp,
                    cornerRadius = 16.dp,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.developer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = String.format("%.1f", app.rating),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Text(
                            text = formatSizeMb(app.sizeMb),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                        Text(
                            text = formatDownloads(app.downloadsCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                InstallActionButton(
                    appId = app.id,
                    isInstalled = isInstalled,
                    progress = progress,
                    onInstallClick = onInstallClick,
                    onCancelClick = onCancelClick,
                    onOpenClick = onOpenClick,
                )
            }

            Text(
                text = app.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape,
                ) {
                    Text(
                        text = app.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (isInstalled) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InstalledAppCard(
    installed: InstalledApp,
    onCardClick: () -> Unit,
    onOpenClick: () -> Unit,
    onUninstallClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("installed_card_${installed.appId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppIconBadge(
                name = installed.appName,
                iconUrl = installed.iconUrl,
                iconColor = installed.iconColor,
                iconGlyph = installed.iconGlyph,
                size = 52.dp,
                cornerRadius = 14.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = installed.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${installed.developer} • v${installed.version}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${installed.category} • ${formatSizeMb(installed.sizeMb)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            OutlinedButton(
                onClick = onOpenClick,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .testTag("installed_open_${installed.appId}"),
            ) {
                Text(
                    text = stringResource(R.string.action_open),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Surface(
                onClick = onUninstallClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("installed_uninstall_${installed.appId}"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.action_uninstall),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyCatalogState(
    title: String,
    body: String,
    isFirstLaunchEmpty: Boolean,
    isSeeding: Boolean,
    onPrimaryAction: () -> Unit,
    primaryLabel: String,
    onSecondaryAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_apps)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AsyncImage(
            model = R.drawable.img_empty_apps,
            contentDescription = stringResource(R.string.cd_empty_apps),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(168.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onPrimaryAction,
            shape = CircleShape,
            modifier = Modifier
                .height(48.dp)
                .testTag("empty_primary_button"),
        ) {
            if (isFirstLaunchEmpty) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(text = primaryLabel, style = MaterialTheme.typography.labelLarge)
        }
        if (onSecondaryAction != null && secondaryLabel != null) {
            OutlinedButton(
                onClick = onSecondaryAction,
                enabled = !isSeeding,
                shape = CircleShape,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_secondary_button"),
            ) {
                if (isSeeding) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = secondaryLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
