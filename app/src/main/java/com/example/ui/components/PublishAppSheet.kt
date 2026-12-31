package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppCategory
import com.example.data.AppDraft
import com.example.data.IconColorOptions
import com.example.data.IconGlyphOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishAppSheet(
    initialDraft: AppDraft,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (AppDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialDraft) { mutableStateOf(initialDraft.name) }
    var developer by remember(initialDraft) { mutableStateOf(initialDraft.developer) }
    var description by remember(initialDraft) { mutableStateOf(initialDraft.description) }
    var category by remember(initialDraft) { mutableStateOf(initialDraft.category) }
    var version by remember(initialDraft) { mutableStateOf(initialDraft.version) }
    var sizeText by remember(initialDraft) { mutableStateOf(initialDraft.sizeMb.toString()) }
    var ratingText by remember(initialDraft) { mutableStateOf(initialDraft.rating.toString()) }
    var iconUrl by remember(initialDraft) { mutableStateOf(initialDraft.iconUrl) }
    var iconColor by remember(initialDraft) { mutableStateOf(initialDraft.iconColor) }
    var iconGlyph by remember(initialDraft) { mutableStateOf(initialDraft.iconGlyph) }
    var downloadUrl by remember(initialDraft) { mutableStateOf(initialDraft.downloadUrl) }
    var featured by remember(initialDraft) { mutableStateOf(initialDraft.featured) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (initialDraft.id == null) "Publish new app" else "Edit app listing",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                    )
                }
            }

            // Live icon preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AppIconBadge(
                    name = name.ifBlank { "App" },
                    iconUrl = iconUrl,
                    iconColor = iconColor,
                    iconGlyph = iconGlyph,
                    size = 64.dp,
                    cornerRadius = 18.dp,
                )
                Column {
                    Text(
                        text = name.ifBlank { "App name preview" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${developer.ifBlank { "Developer" }} • $category",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 60) name = it },
                label = { Text("App name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_name_input"),
            )

            OutlinedTextField(
                value = developer,
                onValueChange = { if (it.length <= 60) developer = it },
                label = { Text("Developer / studio") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_developer_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 600) description = it },
                label = { Text("Description") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_description_input"),
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(AppCategory.validLabels, key = { it }) { itemCat ->
                    FilterChip(
                        selected = category == itemCat,
                        onClick = { category = itemCat },
                        label = { Text(itemCat) },
                        shape = CircleShape,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = version,
                    onValueChange = { if (it.length <= 32) version = it },
                    label = { Text("Version") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it },
                    label = { Text("Size (MB)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = ratingText,
                    onValueChange = { ratingText = it },
                    label = { Text("Rating") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Badge color",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(IconColorOptions, key = { it }) { hex ->
                    val selected = hex.equals(iconColor, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.5f),
                                shape = CircleShape,
                            )
                            .clickable { iconColor = hex },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Text(
                text = "Icon symbol",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(IconGlyphOptions, key = { it }) { glyph ->
                    val selected = glyph == iconGlyph
                    Surface(
                        onClick = { iconGlyph = glyph },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = glyphToVector(glyph),
                                contentDescription = glyph,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = iconUrl,
                onValueChange = { if (it.length <= 500) iconUrl = it },
                label = { Text("Icon URL (optional HTTPS)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = downloadUrl,
                onValueChange = { if (it.length <= 500) downloadUrl = it },
                label = { Text("Download URL (optional HTTPS)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Featured banner",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Highlight this app at the top of Discover",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = featured,
                    onCheckedChange = { featured = it },
                )
            }

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsedSize = sizeText.toDoubleOrNull()
                    val parsedRating = ratingText.toDoubleOrNull()
                    val err = when {
                        name.isBlank() -> "Please enter an app name."
                        developer.isBlank() -> "Please enter a developer name."
                        description.isBlank() -> "Please enter a description."
                        version.isBlank() -> "Please enter a version."
                        parsedSize == null || parsedSize !in 0.0..50_000.0 ->
                            "Size must be a number between 0 and 50,000 MB."
                        parsedRating == null || parsedRating !in 0.0..5.0 ->
                            "Rating must be between 0.0 and 5.0."
                        iconUrl.isNotBlank() && !iconUrl.trim().startsWith("https://") ->
                            "Icon URL must start with https://"
                        downloadUrl.isNotBlank() && !downloadUrl.trim().startsWith("https://") ->
                            "Download URL must start with https://"
                        else -> null
                    }
                    if (err != null) {
                        validationError = err
                    } else {
                        validationError = null
                        onSave(
                            initialDraft.copy(
                                name = name.trim(),
                                developer = developer.trim(),
                                description = description.trim(),
                                category = category,
                                version = version.trim(),
                                sizeMb = parsedSize ?: 0.0,
                                rating = parsedRating ?: 4.5,
                                iconUrl = iconUrl.trim(),
                                iconColor = iconColor,
                                iconGlyph = iconGlyph,
                                downloadUrl = downloadUrl.trim(),
                                featured = featured,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
