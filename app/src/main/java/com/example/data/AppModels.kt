package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppCategory(val label: String) {
    GAMES("Games"),
    PRODUCTIVITY("Productivity"),
    SOCIAL("Social"),
    TOOLS("Tools"),
    FINANCE("Finance"),
    PHOTOGRAPHY("Photography"),
    HEALTH("Health"),
    MUSIC("Music"),
    EDUCATION("Education"),
    SHOPPING("Shopping");

    companion object {
        fun fromRaw(raw: String?): AppCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: TOOLS

        val validLabels: List<String> = entries.map { it.label }
    }
}

@Keep
@IgnoreExtraProperties
data class AppListing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val developer: String = "",
    val description: String = "",
    val category: String = AppCategory.TOOLS.label,
    val iconUrl: String = "",
    val iconColor: String = "#01875F",
    val iconGlyph: String = "apps",
    val downloadUrl: String = "",
    val version: String = "1.0.0",
    val sizeMb: Double = 0.0,
    val rating: Double = 4.5,
    val downloadsCount: Long = 0L,
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InstalledApp(
    @DocumentId val id: String = "",
    val appId: String = "",
    val appName: String = "",
    val developer: String = "",
    val category: String = AppCategory.TOOLS.label,
    val iconUrl: String = "",
    val iconColor: String = "#01875F",
    val iconGlyph: String = "apps",
    val version: String = "1.0.0",
    val sizeMb: Double = 0.0,
    @ServerTimestamp val installedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AppDraft(
    val id: String? = null,
    val name: String = "",
    val developer: String = "",
    val description: String = "",
    val category: String = AppCategory.PRODUCTIVITY.label,
    val iconUrl: String = "",
    val iconColor: String = "#01875F",
    val iconGlyph: String = "bolt",
    val downloadUrl: String = "",
    val version: String = "1.0.0",
    val sizeMb: Double = 24.0,
    val rating: Double = 4.6,
    val featured: Boolean = false,
)

val IconColorOptions: List<String> = listOf(
    "#01875F",
    "#1A73E8",
    "#D97706",
    "#7C3AED",
    "#E11D48",
    "#0891B2",
    "#0F766E",
    "#EA580C",
)

val IconGlyphOptions: List<String> = listOf(
    "bolt",
    "checklist",
    "gamepad",
    "camera",
    "music",
    "wallet",
    "heart",
    "school",
    "chat",
    "bag",
    "palette",
    "apps",
)

object StarterCatalog {
    fun drafts(): List<AppDraft> = listOf(
        AppDraft(
            name = "Nova Tasks",
            developer = "PixelCraft Labs",
            description = "Organize daily plans, focus timers, and collaborative checklists with crisp home screen widgets and instant cloud sync across every Android device.",
            category = AppCategory.PRODUCTIVITY.label,
            iconColor = "#01875F",
            iconGlyph = "checklist",
            version = "3.4.1",
            sizeMb = 26.8,
            rating = 4.9,
            featured = true,
        ),
        AppDraft(
            name = "Orbit Drift",
            developer = "Sunburst Interactive",
            description = "Pilot sleek low-poly gliders through gravity rings and solar storms. Features 60+ handcrafted levels, adaptive haptics, and offline arcade play.",
            category = AppCategory.GAMES.label,
            iconColor = "#7C3AED",
            iconGlyph = "gamepad",
            version = "2.1.0",
            sizeMb = 148.5,
            rating = 4.8,
            featured = true,
        ),
        AppDraft(
            name = "Lumen Lens",
            developer = "Northlight Studio",
            description = "Pro-grade RAW photo editor featuring film-inspired color grades, selective healing brushes, batch export presets, and non-destructive editing layers.",
            category = AppCategory.PHOTOGRAPHY.label,
            iconColor = "#0891B2",
            iconGlyph = "camera",
            version = "4.0.2",
            sizeMb = 62.4,
            rating = 4.7,
            featured = true,
        ),
        AppDraft(
            name = "Pulse Beat",
            developer = "Wavefront Audio",
            description = "High-fidelity music player and ambient soundscape mixer with smart workout playlists, crossfade engine, and parametric 10-band equalizer.",
            category = AppCategory.MUSIC.label,
            iconColor = "#E11D48",
            iconGlyph = "music",
            version = "5.2.0",
            sizeMb = 38.2,
            rating = 4.8,
            featured = false,
        ),
        AppDraft(
            name = "Ledgerly",
            developer = "Clearpath Financial",
            description = "Track monthly budgets, split group receipts, and visualize cashflow goals in a calm, privacy-first personal finance dashboard.",
            category = AppCategory.FINANCE.label,
            iconColor = "#D97706",
            iconGlyph = "wallet",
            version = "1.9.4",
            sizeMb = 21.5,
            rating = 4.6,
            featured = false,
        ),
        AppDraft(
            name = "StrideFit",
            developer = "PeakMotion Health",
            description = "Guided interval runs, daily mobility routines, sleep consistency trends, and heart-zone insights tailored to your weekly schedule.",
            category = AppCategory.HEALTH.label,
            iconColor = "#0F766E",
            iconGlyph = "heart",
            version = "2.7.3",
            sizeMb = 44.0,
            rating = 4.7,
            featured = false,
        ),
        AppDraft(
            name = "QuickFix Kit",
            developer = "Utility Works",
            description = "All-in-one pocket toolbox with a clean unit converter, QR scanner, level meter, color sampler, and file size analyzer.",
            category = AppCategory.TOOLS.label,
            iconColor = "#1A73E8",
            iconGlyph = "bolt",
            version = "1.5.0",
            sizeMb = 12.6,
            rating = 4.5,
            featured = false,
        ),
        AppDraft(
            name = "LinguaSpark",
            developer = "BrightLeaf Learning",
            description = "Bite-sized daily language lessons built around natural conversations, spaced repetition flashcards, and audio pronunciation drills.",
            category = AppCategory.EDUCATION.label,
            iconColor = "#EA580C",
            iconGlyph = "school",
            version = "3.0.1",
            sizeMb = 53.9,
            rating = 4.9,
            featured = false,
        ),
        AppDraft(
            name = "CircleNote",
            developer = "Kindred Social",
            description = "Private photo albums and real-time voice notes designed for small friend circles and family groups without noisy feeds.",
            category = AppCategory.SOCIAL.label,
            iconColor = "#0891B2",
            iconGlyph = "chat",
            version = "2.3.0",
            sizeMb = 34.7,
            rating = 4.6,
            featured = false,
        ),
        AppDraft(
            name = "MarketLane",
            developer = "Harbor Commerce",
            description = "Curated independent goods marketplace with price-drop alerts, saved wishlists, and one-tap order tracking across trusted makers.",
            category = AppCategory.SHOPPING.label,
            iconColor = "#01875F",
            iconGlyph = "bag",
            version = "6.1.2",
            sizeMb = 41.3,
            rating = 4.4,
            featured = false,
        ),
    )
}

fun formatDownloads(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM+", count / 1_000_000.0)
    count >= 1_000L -> String.format("%.1fK+", count / 1_000.0)
    count == 1L -> "1 install"
    count > 1L -> "$count installs"
    else -> "New"
}

fun formatSizeMb(sizeMb: Double): String =
    if (sizeMb >= 1000.0) String.format("%.1f GB", sizeMb / 1000.0)
    else if (sizeMb == sizeMb.toLong().toDouble()) "${sizeMb.toLong()} MB"
    else String.format("%.1f MB", sizeMb)
