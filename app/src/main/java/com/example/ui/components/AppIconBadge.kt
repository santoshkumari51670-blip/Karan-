package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R

fun parseHexColor(hex: String, fallback: Color = Color(0xFF01875F)): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
        when (clean.length) {
            6 -> Color(("FF$clean").toLong(16))
            8 -> Color(clean.toLong(16))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun glyphToVector(key: String): ImageVector = when (key.lowercase()) {
    "bolt" -> Icons.Rounded.Bolt
    "checklist" -> Icons.Rounded.CheckCircle
    "gamepad" -> Icons.Rounded.SportsEsports
    "camera" -> Icons.Rounded.CameraAlt
    "music" -> Icons.Rounded.MusicNote
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "heart" -> Icons.Rounded.Favorite
    "school" -> Icons.Rounded.School
    "chat" -> Icons.Rounded.Forum
    "bag" -> Icons.Rounded.ShoppingBag
    "palette" -> Icons.Rounded.Palette
    else -> Icons.Rounded.Apps
}

@Composable
fun AppIconBadge(
    name: String,
    iconUrl: String,
    iconColor: String,
    iconGlyph: String,
    size: Dp = 60.dp,
    cornerRadius: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val baseColor = remember(iconColor) { parseHexColor(iconColor) }
    val lighterColor = remember(baseColor) {
        Color(
            red = (baseColor.red + 0.16f).coerceAtMost(1f),
            green = (baseColor.green + 0.16f).coerceAtMost(1f),
            blue = (baseColor.blue + 0.16f).coerceAtMost(1f),
            alpha = 1f,
        )
    }
    val shape = RoundedCornerShape(cornerRadius)
    val validUrl = iconUrl.trim().takeIf { it.startsWith("https://") }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(lighterColor, baseColor))
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (validUrl != null) {
            val context = LocalContext.current
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(validUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "$name ${stringResource(R.string.cd_app_icon)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    FallbackGlyph(iconGlyph, size)
                },
                error = {
                    FallbackGlyph(iconGlyph, size)
                },
            )
        } else {
            FallbackGlyph(iconGlyph, size)
        }
    }
}

@Composable
private fun FallbackGlyph(iconGlyph: String, badgeSize: Dp) {
    Icon(
        imageVector = glyphToVector(iconGlyph),
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(badgeSize * 0.5f),
    )
}
