// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.preferences

import android.content.Context
import android.content.SharedPreferences
import com.kestrel.core.network.KestrelNetShieldRuntime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// ============================================================================
// 1. CHROMA & BACKDROP ATELIER
// ============================================================================

@Serializable
enum class AtelierBrightness(val label: String) {
    OBSIDIAN("Obsidian Dark"),
    DAYLIGHT("Daylight")
}

@Serializable
enum class AtelierChromaOrigin(val label: String) {
    NATIVE_KESTREL("Kestrel Native"),
    WALLPAPER_DYNAMIC("Wallpaper Dynamic"),
    CUSTOM_SWATCH("Custom Accent")
}

@Serializable
enum class AtelierTonalHarmony(val label: String, val previewColors: List<Long>) {
    TONAL_SPOT("Tonal Spot", listOf(0xFF8EE596, 0xFF28452D, 0xFF141A15)),
    FIDELITY("Fidelity", listOf(0xFF68D984, 0xFF1F5E32, 0xFF0F1C14)),
    MONOCHROME("Monochrome", listOf(0xFFF4F4F6, 0xFF71717A, 0xFF18181B)),
    NEUTRAL("Neutral", listOf(0xFFCBD5E1, 0xFF475569, 0xFF1E293B)),
    VIBRANT("Vibrant", listOf(0xFF34D399, 0xFF059669, 0xFF064E3B)),
    EXPRESSIVE("Expressive", listOf(0xFFF97316, 0xFF38BDF8, 0xFF1F2937)),
    CONTENT("Content", listOf(0xFF7DD3FC, 0xFF34D399, 0xFF17202A)),
    RAINBOW("Rainbow", listOf(0xFFFBBF24, 0xFF34D399, 0xFF38BDF8)),
    FRUIT_SALAD("Fruit Salad", listOf(0xFFFACC15, 0xFFFB923C, 0xFF4ADE80))
}

@Serializable
enum class AtelierGrainLevel(val label: String, val alpha: Float) {
    LOW("Low", 0.032f),
    MEDIUM("Medium", 0.068f),
    HIGH("High", 0.115f)
}

@Serializable
enum class AtelierCrestMotion(val label: String, val subtitle: String) {
    STATIC("Static Crest", "Zero motion for minimal distraction"),
    GLIDE("Kestrel Glide", "Gentle vertical lift on brand headers"),
    BREATHE("Breathing Halo", "Soft rhythmic accent pulse"),
    SHEEN("Glass Sheen", "Periodic specular highlight sweep")
}

@Serializable
data class AtelierChromaConfig(
    val brightness: AtelierBrightness = AtelierBrightness.OBSIDIAN,
    val chromaOrigin: AtelierChromaOrigin = AtelierChromaOrigin.NATIVE_KESTREL,
    val customAccentHex: String = "#8EE596",
    val tonalHarmony: AtelierTonalHarmony = AtelierTonalHarmony.CONTENT,
    val bloomEnabled: Boolean = true,
    val grainEnabled: Boolean = false,
    val grainLevel: AtelierGrainLevel = AtelierGrainLevel.LOW,
    val oledBlack: Boolean = false,
    val liquidGlassEnabled: Boolean = true,
    /** Empty string = bundled R.drawable.kestrel_sky_backdrop (user's provided sky wallpaper) */
    val customWallpaperUri: String = "",
    val useBundledSkyWallpaper: Boolean = true,
    val retainOriginalWallpaperColor: Boolean = true,
    val crestMotion: AtelierCrestMotion = AtelierCrestMotion.GLIDE
)

// ============================================================================
// 2. CANVAS, COMPONENT GALLERY & OPTIONAL NAVIGATION TABS
// ============================================================================

@Serializable
enum class AtelierDockLayout(val label: String) {
    MODERN("Modern"),
    LEGACY("Legacy")
}

@Serializable
enum class AtelierResumeCardStyle(val label: String, val subtitle: String) {
    CLASSIC("Classic", "Clean dark slate banner with crisp progress rail"),
    FROSTED_GLASS("Frosted Glass", "Translucent glass overlay tinted by series art"),
    COMPACT("Compact Strip", "Dense single-row quick resume strip")
}

@Serializable
enum class AtelierCarouselStyle(val label: String, val subtitle: String) {
    CLASSIC("Classic Spotlight", "Full-width hero artwork with synopsis"),
    PORTRAIT("Portrait Deck", "Vertical poster card showcase carousel")
}

@Serializable
enum class AtelierNavIndicatorStyle(val label: String, val subtitle: String) {
    CLASSIC_DOCK("Classic Dock", "Evenly spaced icons with frosted capsule"),
    DYNAMIC_PILL("Dynamic Pill", "Selected tab expands with label while others condense")
}

@Serializable
enum class AtelierRowTileStyle(val label: String, val subtitle: String) {
    CLASSIC("Classic", "Borderless divider list rows"),
    EXPRESSIVE("M3 Expressive", "Sculpted rounded glass containers with shaped icon badges")
}

@Serializable
enum class AtelierIconShape(val label: String, val description: String) {
    DEFAULT("Default", "Circle for Expressive, Rounded Square for Classic"),
    CIRCLE("Circle", "Circular emblem container"),
    ROUNDED_SQUARE("Rounded Square", "Soft-cornered square container"),
    SLANTED_SQUARE("Slanted Square", "Kinetic slanted square badge"),
    ARCH("Arch", "Architectural domed container"),
    SEMI_CIRCLE("Semi Circle", "Half-circle horizon badge"),
    OVAL("Oval", "Horizontal oval emblem"),
    TRIANGLE("Triangle", "Sharp delta polygon container"),
    ARROW("Arrow", "Directional upward pointer badge"),
    FAN("Fan", "Asymmetric curved fan emblem"),
    DIAMOND("Diamond", "Faceted rhombus badge"),
    CLAM_SHELL("Clam Shell", "Scalloped crest silhouette"),
    PENTAGON("Pentagon", "Five-sided shield container"),
    GEM("Gem", "Cut-crystal jewel container")
}

@Serializable
enum class AtelierDockTabId(
    val routeKey: String,
    val label: String,
    val isOptionalByDefault: Boolean = false,
    val isLockedVisible: Boolean = false
) {
    HOME("home", "Home", isOptionalByDefault = false, isLockedVisible = true),
    SEARCH("search", "Search", isOptionalByDefault = false),
    READER("reader", "Reader", isOptionalByDefault = false),
    SCHEDULE("schedule", "Schedule", isOptionalByDefault = false),
    PROFILE("profile", "Profile", isOptionalByDefault = false, isLockedVisible = true),
    EXTENSIONS("extensions", "Extensions", isOptionalByDefault = true),
    IPTV("iptv", "IPTV", isOptionalByDefault = true),
    MUSIC("music", "Music", isOptionalByDefault = true)
}

/**
 * Default navigation tabs on a fresh install:
 * Extensions, IPTV, and Music are STRICTLY HIDDEN by default and only appear
 * after the user explicitly enables them in Settings -> Canvas & Dock Workbench.
 */
fun defaultAtelierVisibleTabs(): List<AtelierDockTabId> = listOf(
    AtelierDockTabId.HOME,
    AtelierDockTabId.SEARCH,
    AtelierDockTabId.READER,
    AtelierDockTabId.SCHEDULE,
    AtelierDockTabId.PROFILE
)

fun defaultAtelierHiddenTabs(): List<AtelierDockTabId> = listOf(
    AtelierDockTabId.EXTENSIONS,
    AtelierDockTabId.IPTV,
    AtelierDockTabId.MUSIC
)

@Serializable
data class AtelierCanvasDockConfig(
    val dockLayout: AtelierDockLayout = AtelierDockLayout.LEGACY,
    val visibleTabs: List<AtelierDockTabId> = defaultAtelierVisibleTabs(),
    val hiddenTabs: List<AtelierDockTabId> = defaultAtelierHiddenTabs(),
    val translucentNav: Boolean = true,
    val bottomNavMarginDp: Float = 24f,
    val useLegacyHeader: Boolean = false,
    val showContinueWatchingBar: Boolean = true,
    val enableCarouselAnimation: Boolean = true,
    val immersiveMode: Boolean = false,
    val glowMultiplier: Float = 1.0f,
    val radiusMultiplier: Float = 1.0f,
    val blurMultiplier: Float = 1.0f,
    val cardRoundness: Float = 1.0f,
    val cardAnimationDurationMs: Int = 200,
    val resumeCardStyle: AtelierResumeCardStyle = AtelierResumeCardStyle.FROSTED_GLASS,
    val carouselStyle: AtelierCarouselStyle = AtelierCarouselStyle.CLASSIC,
    val navIndicatorStyle: AtelierNavIndicatorStyle = AtelierNavIndicatorStyle.DYNAMIC_PILL,
    val rowTileStyle: AtelierRowTileStyle = AtelierRowTileStyle.EXPRESSIVE,
    val tileIconShape: AtelierIconShape = AtelierIconShape.DEFAULT
)

// ============================================================================
// 3. POSTER SHOWCASE TUNER
// ============================================================================

@Serializable
enum class AtelierPosterPreset(val label: String) {
    DEFAULT("Default"),
    EXOTIC("Exotic"),
    MINIMAL_EXOTIC("Minimal Exotic"),
    SAIKOU("Saikou"),
    MODERN("Modern")
}

@Serializable
enum class AtelierPosterRatio(val label: String, val value: Float) {
    RATIO_2_3("2:3", 2f / 3f),
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_1_1("1:1", 1f),
    RATIO_9_16("9:16", 9f / 16f)
}

@Serializable
data class AtelierPosterShowcaseConfig(
    val preset: AtelierPosterPreset = AtelierPosterPreset.MODERN,
    val cardScalePercent: Int = 105,
    val landscapeCards: Boolean = false,
    val aspectRatio: AtelierPosterRatio = AtelierPosterRatio.RATIO_2_3,
    val titleMaxLines: Int = 2
)

// ============================================================================
// 4. TITLE STAGE & DETAIL PAGE EDIT STUDIO
// ============================================================================

@Serializable
enum class AtelierDetailBlurStyle(val label: String) {
    GAUSSIAN("Gaussian"),
    FLUID_MESH("Fluid Mesh")
}

@Serializable
enum class AtelierDetailBlurMechanism(val label: String) {
    LIVE("Live Blur"),
    BAKED("Baked Blur")
}

@Serializable
enum class AtelierDetailBlurScope(val label: String) {
    HEADER_ONLY("Header Only"),
    FULL_SCREEN("Full Screen"),
    GRADIENT("Gradient")
}

@Serializable
enum class AtelierDetailBackdropSource(val label: String) {
    COVER("Cover"),
    POSTER("Poster")
}

@Serializable
enum class AtelierDetailBlurTint(val label: String) {
    NATURAL("Natural"),
    TINTED("Tinted")
}

@Serializable
enum class DetailStudioElementId(val label: String) {
    SCORE_BADGE("Score Badge"),
    TITLE_SYNOPSIS("Title & Synopsis"),
    PLAY_BUTTON("Play Button"),
    WATCHLIST_BUTTON("Watchlist"),
    DOWNLOAD_BUTTON("Download"),
    TRAILER_BUTTON("Trailer"),
    SPECS_GRID("Specs Grid"),
    UTILITY_BAR("Utility Actions"),
    EPISODES_SECTION("Episodes Row")
}

@Serializable
data class DetailStudioPlacement(
    val id: DetailStudioElementId,
    /** Horizontal position as fraction of canvas width [0.0f .. 0.85f] */
    val xFraction: Float,
    /** Vertical position as fraction of stage height [0.02f .. 0.90f] */
    val yFraction: Float,
    /** Element width fraction [0.18f .. 0.96f] */
    val widthFraction: Float,
    /** Visual scale multiplier [0.80f .. 1.25f] */
    val scale: Float = 1.0f,
    val visible: Boolean = true
)

fun defaultDetailStudioPlacements(): Map<DetailStudioElementId, DetailStudioPlacement> = mapOf(
    DetailStudioElementId.SCORE_BADGE to DetailStudioPlacement(
        DetailStudioElementId.SCORE_BADGE, 0.04f, 0.06f, 0.30f
    ),
    DetailStudioElementId.TRAILER_BUTTON to DetailStudioPlacement(
        DetailStudioElementId.TRAILER_BUTTON, 0.68f, 0.06f, 0.28f
    ),
    DetailStudioElementId.TITLE_SYNOPSIS to DetailStudioPlacement(
        DetailStudioElementId.TITLE_SYNOPSIS, 0.04f, 0.22f, 0.92f
    ),
    DetailStudioElementId.PLAY_BUTTON to DetailStudioPlacement(
        DetailStudioElementId.PLAY_BUTTON, 0.04f, 0.45f, 0.44f
    ),
    DetailStudioElementId.WATCHLIST_BUTTON to DetailStudioPlacement(
        DetailStudioElementId.WATCHLIST_BUTTON, 0.50f, 0.45f, 0.22f
    ),
    DetailStudioElementId.DOWNLOAD_BUTTON to DetailStudioPlacement(
        DetailStudioElementId.DOWNLOAD_BUTTON, 0.74f, 0.45f, 0.22f
    ),
    DetailStudioElementId.SPECS_GRID to DetailStudioPlacement(
        DetailStudioElementId.SPECS_GRID, 0.04f, 0.59f, 0.92f
    ),
    DetailStudioElementId.UTILITY_BAR to DetailStudioPlacement(
        DetailStudioElementId.UTILITY_BAR, 0.04f, 0.75f, 0.92f
    ),
    DetailStudioElementId.EPISODES_SECTION to DetailStudioPlacement(
        DetailStudioElementId.EPISODES_SECTION, 0.04f, 0.86f, 0.92f
    )
)

@Serializable
data class AtelierTitleStageConfig(
    val blurStyle: AtelierDetailBlurStyle = AtelierDetailBlurStyle.GAUSSIAN,
    val blurMechanism: AtelierDetailBlurMechanism = AtelierDetailBlurMechanism.BAKED,
    val blurScope: AtelierDetailBlurScope = AtelierDetailBlurScope.GRADIENT,
    val backdropSource: AtelierDetailBackdropSource = AtelierDetailBackdropSource.POSTER,
    val blurTint: AtelierDetailBlurTint = AtelierDetailBlurTint.TINTED,
    val usePosterColor: Boolean = true,
    val oledDetails: Boolean = false,
    val customStudioEnabled: Boolean = true,
    val snapToGrid: Boolean = true,
    val placements: Map<DetailStudioElementId, DetailStudioPlacement> = defaultDetailStudioPlacements()
)

// ============================================================================
// 5. CINEMA DECK & TOUCH ZONES
// ============================================================================

@Serializable
enum class AtelierPlayerHudPreset(val label: String, val subtitle: String) {
    KESTREL_NATIVE("Kestrel Native", "Clean matte transport with centered skip buttons"),
    IOS_26("iOS 26 Glass", "Translucent floating glass pills and rounded scrubber"),
    IOS_LEGACY("iOS Legacy", "Classic frost HUD with dual skip badges and dock"),
    NETFLIX_DESKTOP("Netflix (Desktop)", "Wide scarlet scrubber and desktop utility controls"),
    NETFLIX_MOBILE("Netflix (Mobile)", "Thumb-focused transport and bottom speed/lock bar")
}

@Serializable
data class AtelierCinemaDeckConfig(
    val hudPreset: AtelierPlayerHudPreset = AtelierPlayerHudPreset.IOS_LEGACY,
    val brightnessAreaPercent: Int = 35,
    val overlayTapAreaPercent: Int = 30,
    val volumeAreaPercent: Int = 35,
    val gestureBrightnessVolume: Boolean = true,
    val holdToSpeedUp: Boolean = true,
    val holdSpeedMultiplier: Float = 2.0f,
    val swipeToSeek: Boolean = true,
    val seekPreviewEnabled: Boolean = true,
    val megaSkipSeconds: Int = 85,
    val enableChapterSkipPrompts: Boolean = true,
    val autoSkipOpening: Boolean = false,
    val autoSkipEnding: Boolean = false,
    val autoSkipRecap: Boolean = false,
    val autoSkipOnceOnly: Boolean = true,
    val autoSkipFiller: Boolean = false,
    val markAsWatchedPercent: Int = 90,
    val customJsonThemeName: String = "",
    val customJsonAccentHex: String = ""
)

// ============================================================================
// 6. TRANSFER VAULT EXTENSIONS (MERGED WITH KestrelSystemDeckStore.transferVault)
// ============================================================================

@Serializable
data class AtelierDownloadExtrasConfig(
    val wifiOnly: Boolean = false,
    val preferredQuality: String = "1080p",
    val autoRetryInterrupted: Boolean = true
)

// ============================================================================
// 7. GUILD HALL & PROFILE ATELIER
// ============================================================================

@Serializable
data class AtelierGuildProfileConfig(
    val points: Int = 8420,
    val equippedDecorationId: String? = "leafy_halo",
    val equippedNameplateId: String? = "emerald_drift",
    val equippedBannerId: String? = "sky_observatory",
    val customBannerUrl: String = "",
    val equippedEffectId: String? = "autumn_drift",
    val followedMemberIds: List<String> = listOf("m1")
)

// ============================================================================
// 8. SNAPSHOT ARCHIVE & GITHUB GIST SYNC
// ============================================================================

@Serializable
data class AtelierArchiveSyncConfig(
    val includeLibrary: Boolean = true,
    val includeSettings: Boolean = true,
    val includeExtensions: Boolean = true,
    val includeHistory: Boolean = true,
    val includeDetailStudio: Boolean = true,
    val lastBackupTimestampLabel: String = "",
    val lastBackupFileName: String = "",
    val githubGistId: String = "",
    val githubUserLogin: String = "",
    val lastGistSyncLabel: String = ""
)

// ============================================================================
// ROOT PERSISTENT STORE
// ============================================================================

@Serializable
data class KestrelAtelierConfig(
    val chroma: AtelierChromaConfig = AtelierChromaConfig(),
    val canvasDock: AtelierCanvasDockConfig = AtelierCanvasDockConfig(),
    val posterShowcase: AtelierPosterShowcaseConfig = AtelierPosterShowcaseConfig(),
    val titleStage: AtelierTitleStageConfig = AtelierTitleStageConfig(),
    val cinemaDeck: AtelierCinemaDeckConfig = AtelierCinemaDeckConfig(),
    val downloadExtras: AtelierDownloadExtrasConfig = AtelierDownloadExtrasConfig(),
    val guildProfile: AtelierGuildProfileConfig = AtelierGuildProfileConfig(),
    val archiveSync: AtelierArchiveSyncConfig = AtelierArchiveSyncConfig()
)

object KestrelAtelierStore {
    private const val PREFS_NAME = "kestrel_atelier_settings_v1"
    private const val KEY_CONFIG_JSON = "atelier_config_json"
    private const val KEY_GIST_TOKEN = "atelier_gist_pat_private"

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
        prettyPrint = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(KestrelAtelierConfig())
    val state: StateFlow<KestrelAtelierConfig> = _state.asStateFlow()

    val current: KestrelAtelierConfig
        get() = _state.value

    fun initialize(context: Context) {
        KestrelSystemDeckStore.initialize(context)
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val raw = sp.getString(KEY_CONFIG_JSON, null)
            if (!raw.isNullOrBlank()) {
                val restored = runCatching { json.decodeFromString<KestrelAtelierConfig>(raw) }.getOrNull()
                if (restored != null) {
                    _state.value = sanitizeTabs(restored)
                }
            }
            KestrelNetShieldRuntime.syncFromStore()
        }
    }

    private fun sanitizeTabs(config: KestrelAtelierConfig): KestrelAtelierConfig {
        val all = AtelierDockTabId.entries.toSet()
        val vis = config.canvasDock.visibleTabs.distinct().filter { it in all }.toMutableList()
        if (AtelierDockTabId.HOME !in vis) vis.add(0, AtelierDockTabId.HOME)
        if (AtelierDockTabId.PROFILE !in vis) vis.add(AtelierDockTabId.PROFILE)
        val hid = (all - vis.toSet()).toList()
        return config.copy(
            canvasDock = config.canvasDock.copy(
                visibleTabs = vis,
                hiddenTabs = hid
            )
        )
    }

    fun update(transform: (KestrelAtelierConfig) -> KestrelAtelierConfig) {
        val next = sanitizeTabs(transform(_state.value))
        _state.value = next
        persist(next)
    }

    fun updateChroma(transform: (AtelierChromaConfig) -> AtelierChromaConfig) {
        update { it.copy(chroma = transform(it.chroma)) }
    }

    fun updateCanvasDock(transform: (AtelierCanvasDockConfig) -> AtelierCanvasDockConfig) {
        update { it.copy(canvasDock = transform(it.canvasDock)) }
    }

    fun updatePosterShowcase(transform: (AtelierPosterShowcaseConfig) -> AtelierPosterShowcaseConfig) {
        update { it.copy(posterShowcase = transform(it.posterShowcase)) }
    }

    fun updateTitleStage(transform: (AtelierTitleStageConfig) -> AtelierTitleStageConfig) {
        update { it.copy(titleStage = transform(it.titleStage)) }
    }

    fun updateCinemaDeck(transform: (AtelierCinemaDeckConfig) -> AtelierCinemaDeckConfig) {
        update { it.copy(cinemaDeck = transform(it.cinemaDeck)) }
    }

    fun updateDownloadExtras(transform: (AtelierDownloadExtrasConfig) -> AtelierDownloadExtrasConfig) {
        update { it.copy(downloadExtras = transform(it.downloadExtras)) }
    }

    fun updateGuildProfile(transform: (AtelierGuildProfileConfig) -> AtelierGuildProfileConfig) {
        update { it.copy(guildProfile = transform(it.guildProfile)) }
    }

    fun updateArchiveSync(transform: (AtelierArchiveSyncConfig) -> AtelierArchiveSyncConfig) {
        update { it.copy(archiveSync = transform(it.archiveSync)) }
    }

    fun setTabEnabled(tabId: AtelierDockTabId, enabled: Boolean) {
        if (!enabled && tabId.isLockedVisible) return
        updateCanvasDock { dock ->
            val vis = dock.visibleTabs.filterNot { it == tabId }.toMutableList()
            val hid = dock.hiddenTabs.filterNot { it == tabId }.toMutableList()
            if (enabled) vis.add(tabId) else hid.add(tabId)
            dock.copy(visibleTabs = vis, hiddenTabs = hid)
        }
    }

    fun moveVisibleTab(fromIndex: Int, toIndex: Int) {
        updateCanvasDock { dock ->
            if (fromIndex !in dock.visibleTabs.indices || toIndex !in dock.visibleTabs.indices) {
                return@updateCanvasDock dock
            }
            val mutable = dock.visibleTabs.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            dock.copy(visibleTabs = mutable)
        }
    }

    fun resetDetailStudioPlacements() {
        updateTitleStage { it.copy(placements = defaultDetailStudioPlacements()) }
    }

    fun saveGithubGistToken(token: String) {
        prefs?.edit()?.putString(KEY_GIST_TOKEN, token.trim())?.apply()
    }

    fun readGithubGistToken(): String {
        return prefs?.getString(KEY_GIST_TOKEN, "").orEmpty()
    }

    fun clearGithubGistToken() {
        prefs?.edit()?.remove(KEY_GIST_TOKEN)?.apply()
        updateArchiveSync {
            it.copy(githubUserLogin = "", githubGistId = "", lastGistSyncLabel = "")
        }
    }

    fun exportConfigJson(): String = json.encodeToString(_state.value)

    fun importConfigJson(rawJson: String): Result<Unit> = runCatching {
        val parsed = json.decodeFromString<KestrelAtelierConfig>(rawJson)
        val clean = sanitizeTabs(parsed)
        _state.value = clean
        persist(clean)
    }

    private fun persist(config: KestrelAtelierConfig) {
        val sp = prefs ?: return
        runCatching {
            sp.edit().putString(KEY_CONFIG_JSON, json.encodeToString(config)).apply()
        }
    }
}
