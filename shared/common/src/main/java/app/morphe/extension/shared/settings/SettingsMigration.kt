@file:JvmName("SettingsMigration")

package app.morphe.extension.shared.settings

import android.content.Context
import java.io.File
import app.morphe.extension.music.patches.lyrics.AiProviders
import app.morphe.extension.music.patches.lyrics.MiniLyricsFormatter
import app.morphe.extension.music.settings.LyricsSettings
import app.morphe.extension.shared.patches.PatchStatus
import app.morphe.extension.youtube.settings.CaptionsSettings
import app.morphe.extension.youtube.settings.DeprecatedSettings
import app.morphe.extension.youtube.settings.GeneralNavigationBarSettings
import app.morphe.extension.youtube.settings.GeneralOverrideButtonsSettings
import app.morphe.extension.youtube.settings.GeneralSettings
import app.morphe.extension.youtube.settings.PlayerActionButtonsSettings
import app.morphe.extension.youtube.settings.PlayerMiniplayerSettings
import app.morphe.extension.youtube.settings.ShortsSettings
import app.morphe.extension.youtube.settings.SwipeControlsSettings
import app.morphe.extension.youtube.sponsorblock.SponsorBlockSettings
import app.reseam.runtime.Export
import app.reseam.runtime.Reseam
import app.reseam.runtime.SettingValue
import app.reseam.runtime.TextValue

/** Where the Morphe build of these patches kept its settings. */
private const val MORPHE_SETTINGS = "revanced"

/** Set in the Morphe store once its settings moved, so a later start does not overwrite newer changes. */
private const val MOVED_TO_RESEAM = "reseam_settings_moved"

private const val OPEN_SHORTS_IN_REGULAR_PLAYER = "revanced_open_shorts_in_regular_player"

private val SB_CATEGORIES = setOf(
    "sponsor", "selfpromo", "interaction", "highlight", "intro",
    "outro", "preview", "filler", "music_offtopic", "unsubmitted",
)

/** Morphe's stored values by key: booleans as booleans, every other value as text. */
private typealias Stored = MutableMap<String, Any?>

/**
 * Moves the settings an update from the Morphe build left behind into this bundle's settings, once,
 * with the conversions Morphe's YouTube build ran on its stored values each time it loaded them.
 */
@Export
fun moveMorpheYouTubeSettings(context: Context) = move(context, ::convertYouTube)

/** As [moveMorpheYouTubeSettings], with the conversions of Morphe's YouTube Music build. */
@Export
fun moveMorpheMusicSettings(context: Context) = move(context) { _, stored -> convertMusic(stored) }

// Read the former prefix only at migration and import boundaries.
internal const val LEGACY_PREFIX = "morphe_"

internal fun currentKey(key: String) =
    if (key.startsWith(LEGACY_PREFIX)) "revanced_" + key.removePrefix(LEGACY_PREFIX) else key

private fun migratePrefix(context: Context) {
    val prefs = context.getSharedPreferences("reseam.${YouTubeSharedSettings.spoofVideoStreams.bundle}", Context.MODE_PRIVATE)
    val marker = "rvx_prefix_migrated"
    if (prefs.getBoolean(marker, false)) return
    val editor = prefs.edit()
    prefs.all.forEach { (key, value) ->
        if (!key.startsWith(LEGACY_PREFIX)) return@forEach
        val target = currentKey(key)
        if (!prefs.contains(target)) {
            when (value) {
                is Boolean -> editor.putBoolean(target, value)
                is String -> editor.putString(target, value)
                else -> return@forEach
            }
        }
        editor.remove(key)
    }

    // Offsets are user data. The voice catalog and casting files are disposable caches.
    val offsets = context.getSharedPreferences(LEGACY_PREFIX + "lyrics_offsets", Context.MODE_PRIVATE)
    if (offsets.all.isNotEmpty()) {
        val target = context.getSharedPreferences("revanced_lyrics_offsets", Context.MODE_PRIVATE)
        val changes = target.edit()
        offsets.all.forEach { (key, value) ->
            if (!target.contains(key)) when (value) {
                is Int -> changes.putInt(key, value)
                is String -> changes.putString(key, value)
            }
        }
        changes.apply()
    }
    for (suffix in listOf("push_notifications.txt", "push_notifications_previous.txt", "custom_seekbar_thumb", "sb_offline")) {
        val old = File(context.filesDir, LEGACY_PREFIX + suffix)
        val target = File(context.filesDir, "revanced_$suffix")
        if (old.exists() && !target.exists()) old.renameTo(target)
    }
    editor.putBoolean(marker, true).apply()
}

private fun move(context: Context, convert: (Context, Stored) -> Unit) {
    migratePrefix(context)
    val morphe = context.getSharedPreferences(MORPHE_SETTINGS, Context.MODE_PRIVATE)
    if (morphe.getBoolean(MOVED_TO_RESEAM, false)) return
    val stored = morphe.all.toMutableMap()
    for (key in stored.keys.toList()) {
        if (key.startsWith(LEGACY_PREFIX)) {
            val value = stored.remove(key)
            if (currentKey(key) !in stored) stored[currentKey(key)] = value
        }
    }
    convert(context, stored)
    if (stored.isEmpty()) return
    convertShared(stored)

    // Every setting of these patches belongs to one bundle.
    val settings = Reseam.bundle(YouTubeSharedSettings.spoofVideoStreams.bundle).settings
    stored.forEach { (key, value) ->
        when (value) {
            is Boolean -> settings.setBoolean(key, value)
            is String -> settings.setString(key, value)
            is Int, is Long, is Float -> settings.setString(key, value.toString())
        }
    }
    morphe.edit().putBoolean(MOVED_TO_RESEAM, true).apply()
}

private fun convertShared(stored: Stored) {
    val sanitize = YouTubeSharedSettings.sanitizeSharingLinks
    stored.moveChanged("revanced_sanitize_url_query", true, sanitize)

    // Stream spoofing wins over the PoToken provider when both are on.
    val spoof = YouTubeSharedSettings.spoofVideoStreams
    val poToken = YouTubeSharedSettings.potokenProvider
    if (stored.valueOf(spoof) == true && stored.valueOf(poToken) == true) stored[poToken.key] = false
}

private fun convertYouTube(context: Context, stored: Stored) {
    moveOldStores(context, stored)
    if (stored.isEmpty()) return

    val actionBar = PlayerActionButtonsSettings.videoActionBarLayout.key
    val tabletLayout = stored.remove(GeneralSettings.deprecatedTabletLayoutInPlayer.key) == true
    val oldActionBar = stored.takeChanged(PlayerActionButtonsSettings.deprecatedRestoreOldVideoActionBar.key, false)
    when {
        tabletLayout -> stored[actionBar] = "CLASSIC_TWO_ROWS"
        oldActionBar != null -> stored[actionBar] = if (oldActionBar == true) "CLASSIC" else "DEFAULT"
    }

    if (stored.remove(GeneralNavigationBarSettings.deprecatedDisableTranslucentNavigationBar.key) == true) {
        stored[GeneralNavigationBarSettings.navigationBarStyle.key] = "OPAQUE"
    }

    convertSwipeSwitchesToZones(stored)

    val musicButtons = GeneralOverrideButtonsSettings.overrideYoutubeMusicButtons
    stored.moveChanged(DeprecatedSettings.deprecatedRevancedOverrideYoutubeMusicButton.key, false, musicButtons)
    stored.moveChanged(
        DeprecatedSettings.deprecatedRevancedThirdPartyYoutubeMusicPackageName.key,
        PatchStatus.PackageNameYouTubeMusic(),
        GeneralOverrideButtonsSettings.revancedMusicPackageName,
    )

    // The old size applied to vertical zones only, so it carries over to both directions.
    val rectSize = (stored.remove(DeprecatedSettings.deprecatedSwipeOverlayRectSize.key) as String?)?.toIntOrNull()
    rectSize?.takeIf { it != 20 }?.let { size ->
        val zone = size.coerceIn(0, 50).toString()
        stored[SwipeControlsSettings.swipeVerticalZone.key] = zone
        stored[SwipeControlsSettings.swipeHorizontalZone.key] = zone
    }

    // Renamed miniplayer types; from 20.37 the minimal entry is the rebuilt floating bar.
    val miniplayer = PlayerMiniplayerSettings.miniplayerType.key
    val floatingBar = context.isVersionOrGreater("20.37.00")
    when (stored[miniplayer]) {
        "PHONE" -> stored[miniplayer] = if (floatingBar) "MINIMAL_BAR" else "MINIMAL"
        "MINIMAL" -> if (floatingBar) stored[miniplayer] = "MINIMAL_BAR"
    }

    val captionsMigrated = CaptionsSettings.autoCaptionsStyleMigrated.key
    if (stored[captionsMigrated] != true) {
        val style = CaptionsSettings.autoCaptionsStyle.key
        if (style !in stored && stored[BaseAppSettings.disableAutoCaptions.key] == true) {
            stored[style] = "BOTH_DISABLED"
        }
        stored[captionsMigrated] = true
    }

    // Colours saved before opacity was part of them.
    listOf(
        "sb_sponsor_color" to DeprecatedSettings.deprecatedSbCategorySponsorOpacity,
        "sb_selfpromo_color" to DeprecatedSettings.deprecatedSbCategorySelfPromoOpacity,
        "sb_interaction_color" to DeprecatedSettings.deprecatedSbCategoryInteractionOpacity,
        "sb_highlight_color" to DeprecatedSettings.deprecatedSbCategoryHighlightOpacity,
        "sb_hook_color" to DeprecatedSettings.deprecatedSbCategoryHookOpacity,
        "sb_intro_color" to DeprecatedSettings.deprecatedSbCategoryIntroOpacity,
        "sb_outro_color" to DeprecatedSettings.deprecatedSbCategoryOutroOpacity,
        "sb_preview_color" to DeprecatedSettings.deprecatedSbCategoryPreviewOpacity,
        "sb_filler_color" to DeprecatedSettings.deprecatedSbCategoryFillerOpacity,
        "sb_music_offtopic_color" to DeprecatedSettings.deprecatedSbCategoryMusicOfftopicOpacity,
    ).forEach { (color, opacity) ->
        val oldColor = stored[color] as? String ?: return@forEach
        val alpha = (stored[opacity.key] as? String)?.toFloatOrNull() ?: opacity.default.toFloat()
        stored[color] = SponsorBlockSettings.migrateOldColorString(oldColor, alpha)
    }
}

/** The former independent gesture switches become the four edge actions. */
private fun convertSwipeSwitchesToZones(stored: Stored) {
    val swipe = SwipeControlsSettings
    stored.takeChanged(swipe.swipeBrightness.key, true)?.let {
        stored.setIfDefault(swipe.swipeLeftZone, "OFF")
    }
    stored.takeChanged(swipe.swipeVolume.key, true)?.let {
        stored.setIfDefault(swipe.swipeRightZone, "OFF")
    }
    val speed = stored.takeChanged(swipe.swipeSpeed.key, true)
    val seek = stored.takeChanged(swipe.swipeSeek.key, true)
    val switched = stored.takeChanged(swipe.swipeSwitchSpeedAndSeek.key, false)
    if (speed == null && seek == null && switched == null) return
    val speedAction = if (speed == null) "SPEED" else "OFF"
    val seekAction = if (seek == null) "SEEK" else "OFF"
    val switch = switched != null
    stored.setIfDefault(swipe.swipeTopZone, if (switch) speedAction else seekAction)
    stored.setIfDefault(swipe.swipeBottomZone, if (switch) seekAction else speedAction)
}

/**
 * The oldest builds kept settings in stores of their own, SponsorBlock categories without their
 * prefix. Morphe moved them into its store on every start.
 */
private fun moveOldStores(context: Context, stored: Stored) {
    context.moveOldStore("sponsor-block", stored) { key ->
        when {
            key.startsWith("sb_") -> key
            key.removeSuffix("_color") in SB_CATEGORIES -> "sb_$key"
            else -> null
        }
    }
    context.moveOldStore("ryd", stored) { key -> key.takeIf { it.startsWith("ryd_") } }
    context.moveOldStore("youtube", stored) { key ->
        key.takeIf { it.startsWith("revanced_") && it != OPEN_SHORTS_IN_REGULAR_PLAYER }
    }

    val youtube = context.getSharedPreferences("youtube", Context.MODE_PRIVATE)
    if (youtube.contains(OPEN_SHORTS_IN_REGULAR_PLAYER)) {
        val regularPlayer = youtube.getBoolean(OPEN_SHORTS_IN_REGULAR_PLAYER, false)
        youtube.edit().remove(OPEN_SHORTS_IN_REGULAR_PLAYER).apply()
        if (regularPlayer) stored.setIfDefault(ShortsSettings.shortsPlayerType, "REGULAR_PLAYER")
    }
}

private fun Context.moveOldStore(name: String, stored: Stored, keyOf: (String) -> String?) {
    val old = getSharedPreferences(name, Context.MODE_PRIVATE)
    val moved = old.all.mapNotNull { (key, value) -> keyOf(key)?.let { Triple(key, it, value) } }
    if (moved.isEmpty()) return
    val editor = old.edit()
    moved.forEach { (key, newKey, value) ->
        stored[newKey] = value
        editor.remove(key)
    }
    editor.apply()
}

private fun convertMusic(stored: Stored) {
    if (stored.remove("revanced_music_lyrics_display_artist_first") == true) {
        stored.setIfDefault(LyricsSettings.lyricsMiniTrackFormat, MiniLyricsFormatter.ARTIST_FIRST_TRACK_FORMAT)
    }

    // The switches of lyrics v2.0.0 became entries of the provider lists.
    val translation = LyricsSettings.lyricsTranslationProviders
    val romanization = LyricsSettings.lyricsRomanizationProviders
    if (stored.remove("revanced_music_lyrics_use_ai_translation") == true) {
        stored.enableProvider(translation, AiProviders.TRANSLATION_ORDER, AiProviders.OPENAI_COMPATIBLE)
    }
    if (stored.remove("revanced_music_lyrics_use_ai_romanization") == true) {
        stored.enableProvider(romanization, AiProviders.ROMANIZATION_ORDER, AiProviders.OPENAI_COMPATIBLE)
    }
    if (stored.remove("revanced_music_lyrics_local_romanization") == true) {
        stored.enableProvider(romanization, AiProviders.ROMANIZATION_ORDER, AiProviders.LOCAL)
    }
}

private fun Stored.enableProvider(setting: TextValue, order: List<String>, provider: String) {
    this[setting.key] = AiProviders.withProviderEnabled(valueOf(setting) as String, order, provider, true)
}

/** The stored value, else the default, as Morphe's `Setting.get()` read it. */
private fun Stored.valueOf(setting: SettingValue<*>): Any? = this[setting.key] ?: setting.default

/** Whether the value equals the default, as Morphe's `Setting.isSetToDefault()`; Morphe also stored defaults. */
private fun Stored.isDefault(setting: SettingValue<*>) = valueOf(setting).toString() == setting.default.toString()

private fun Stored.setIfDefault(setting: SettingValue<*>, value: Any) {
    if (isDefault(setting)) this[setting.key] = value
}

/** Removes a setting Morphe replaced, returning its value when that was not its default. */
private fun Stored.takeChanged(key: String, default: Any): Any? =
    remove(key)?.takeIf { it.toString() != default.toString() }

/** Morphe's `migrateOldSettingToNew`: a changed old value replaces the new one. */
private fun Stored.moveChanged(oldKey: String, default: Any, setting: SettingValue<*>) {
    takeChanged(oldKey, default)?.let { this[setting.key] = it }
}

private fun Context.isVersionOrGreater(version: String) =
    packageManager.getPackageInfo(packageName, 0).versionName.orEmpty() > version
