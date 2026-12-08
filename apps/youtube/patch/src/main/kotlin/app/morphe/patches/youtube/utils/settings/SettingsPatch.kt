/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 * - KobeW50 (https://github.com/KobeW50)
 *
 * experimental YouTube 21.39 support
 * (inlined Cairo fragment flag).
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-23.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.utils.settings

import app.morphe.extension.shared.settings.BaseAppSettings
import app.morphe.extension.shared.settings.YouTubeSharedSettings
import app.morphe.extension.youtube.settings.GeneralSettings
import app.morphe.extension.shared.patches.bindings.SettingsNamePatch
import app.morphe.extension.shared.settings.preference.bindings.OpenDefaultAppSettings
import app.morphe.patches.shared.copyResourceFile
import app.reseam.patch.appEntry
import app.morphe.extension.shared.settings.bindings.SettingsMigration
import app.morphe.extension.shared.utils.bindings.BaseThemeUtils
import app.morphe.extension.shared.utils.bindings.Utils
import app.morphe.extension.youtube.patches.general.bindings.GeneralPatch
import app.morphe.extension.youtube.patches.general.offline.bindings.OfflineScreens
import app.morphe.extension.youtube.patches.utils.bindings.StartupCachePatch
import app.morphe.extension.youtube.patches.utils.bindings.InitializationPatch
import app.morphe.extension.youtube.settings.bindings.YouTubeActivityHook
import app.morphe.patches.shared.BOLD_ICONS_FEATURE_FLAG
import app.morphe.patches.shared.boldIconsFeatureFlagMethodFingerprint
import app.morphe.patches.shared.insertLiteralOverride
import app.morphe.patches.shared.mainactivity.injectConstructorMethodCall
import app.morphe.patches.shared.misc.settings.YOUTUBE_SETTINGS_ENTRY_KEY
import app.morphe.patches.shared.misc.settings.applyCustomSettingsName
import app.morphe.patches.shared.settings.addSharedSettingsResources
import app.morphe.patches.shared.settings.addTranslations
import app.morphe.patches.shared.settings.addValues
import app.morphe.patches.shared.settings.baseSettingsPatch
import app.morphe.patches.shared.settings.previewAppearanceOptions
import app.morphe.patches.youtube.YouTubePatchStrings
import app.morphe.patches.youtube.utils.CAIRO_FRAGMENT_FEATURE_FLAG
import app.morphe.patches.youtube.utils.cairoFragmentConfigFingerprint
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.fix.attributes.themeAttributesPatch
import app.morphe.patches.youtube.utils.fix.contentprovider.fixContentProviderPatch
import app.morphe.patches.youtube.utils.fix.mediasession.fixMediaSessionStopPatch
import app.morphe.patches.youtube.utils.fix.padding.fixPagePaddingPatch
import app.morphe.patches.youtube.utils.fix.playbackspeed.playbackSpeedWhilePlayingPatch
import app.morphe.patches.youtube.utils.fix.preference.addPreferenceScreenHook
import app.morphe.patches.youtube.utils.fix.preference.fixPreferenceIconPatch
import app.morphe.patches.youtube.utils.fix.splash.darkModeSplashScreenPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.patch.PatchList.SETTINGS_FOR_YOUTUBE
import app.morphe.patches.youtube.utils.playservice.is_19_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_31_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_12_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_41_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.resourceid.settingsFragment
import app.morphe.patches.youtube.utils.resourceid.settingsFragmentCairo
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settingsFragmentSyntheticFingerprint
import app.reseam.patch.MethodTarget
import app.reseam.patch.Type
import app.reseam.patch.XmlElement
import app.reseam.patch.addMethod
import app.reseam.patch.after
import app.reseam.patch.alwaysReturn
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.methods
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.replace
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.stored
import app.reseam.patch.OptionPreset

private val TRANSLATIONS = setOf(
    "ar",
    "az-rAZ",
    "bn",
    "cs-rCZ",
    "de-rDE",
    "el-rGR",
    "es-rES",
    "fa-rIR",
    "fr-rFR",
    "hu-rHU",
    "in",
    "it-rIT",
    "iw-rIL",
    "ja-rJP",
    "ko-rKR",
    "pl-rPL",
    "pt-rBR",
    "ru-rRU",
    "th-rTH",
    "tr-rTR",
    "uk-rUA",
    "vi-rVN",
    "zh-rCN",
    "zh-rTW",
)

private const val LICENSE_ACTIVITY = "com.google.android.libraries.social.licenses.LicenseActivity"

/** Turns YouTube's Cairo flag off where [this] reads it, while 'Restore old settings menus' is on. */
private fun MethodTarget.disableCairoFragmentConfig() {
    // YouTube 21.x+ inlines the Cairo flag check (const-wide + flag getter call) into its callers.
    val inlinedReads = points { literal(CAIRO_FRAGMENT_FEATURE_FLAG) }.all
    if (inlinedReads.isNotEmpty()) {
        inlinedReads.forEach { it.insertLiteralOverride(YouTubeActivityHook.disableCairoSettingsFragment) }
        return
    }
    point {
        calls(cairoFragmentConfigFingerprint)
        then { opcode(Opcode.MOVE_RESULT) }
    }.captureAs("cairo").after {
        capture("cairo").assign(YouTubeActivityHook.disableCairoSettingsFragment(capture("cairo")))
    }
}

val settingsBytecodePatch = patch {
    dependsOn(
        sharedExtensionPatch,
        sharedResourceIdPatch,
        mainActivityResolvePatch,
        versionCheckPatch,
        baseSettingsPatch,
    )

    execute {
        // region fix cairo fragment

        if (is_21_41_or_greater) {
            // Cairo is unconditional; apply the XML selector at each actual inflation site.
            methods("Cairo settings inflation") { returns("V"); literals(settingsFragmentCairo) }
                .points { literal(settingsFragmentCairo) }.forEach {
                    captureAs("settingsFragment", Type.Int).after {
                        capture("settingsFragment").assign(GeneralPatch.useLegacySettingsFragment(capture("settingsFragment")))
                    }
                }
        } else if (is_19_28_or_greater) {
            listOf(
                // Load cairo fragment xml.
                settingsFragmentSyntheticFingerprint,
                // Set style to cairo preference.
                settingsFragmentStylePrimaryFingerprint,
                settingsFragmentStyleSecondaryFingerprint,
            ).forEach { it.disableCairoFragmentConfig() }

            // YouTube 21.39 always inflates the Cairo XML. The resource patch builds the flat layout from it.
            val originalSettingsFragment = if (resources.exists("xml", YOUTUBE_SETTINGS)) {
                settingsFragment
            } else {
                settingsFragmentCairo
            }
            settingsFragmentSyntheticFingerprint.point { literal(originalSettingsFragment) }
                .captureAs("settingsFragment", Type.Int)
                .after {
                    capture("settingsFragment").assign(GeneralPatch.useLegacySettingsFragment(capture("settingsFragment")))
                }
        }

        if (is_20_31_or_greater && !is_21_12_or_greater) {
            boldIconsFeatureFlagMethodFingerprint.point { literal(BOLD_ICONS_FEATURE_FLAG) }
                .insertLiteralOverride(YouTubeActivityHook.useBoldIcons)
        }

        // endregion

        // apply the current theme of the settings page
        themeSetterSystemFingerprint.after { BaseThemeUtils.updateLightDarkModeStatusEnum(result) }

        GlobalConfigGroupFingerprintMatch2.before { InitializationPatch.onGlobalConfigUpdated() }
        injectConstructorMethodCall(Utils.setActivity)

        // Modify the license activity and remove all existing layout code.
        // Must modify an existing activity and cannot add a new activity to the manifest,
        // as that fails for root installations.
        // The license activity hosts the offline library and player.
        val licenseActivity = classTarget("licenseActivity") { licenseActivityOnCreateFingerprint.method.classDef }
        val superclass = requireNotNull(licenseActivity.classDef.info.superclass)

        licenseActivityOnCreateFingerprint.replace {
            thisObject.callSuper(superclass, "onCreate", "(Landroid/os/Bundle;)V", param(0))
            OfflineScreens.initialize(thisObject)
            returnVoid()
        }

        // Remove other methods as they will break as the onCreate method is modified above.
        licenseActivity.classDef.methods
            .filter { it.name != "onCreate" && it.name != "<init>" && it.name != "<clinit>" }
            .forEach { it.remove() }

        // Override the context for setting a specific language.
        licenseActivity.addMethod("attachBaseContext", "(Landroid/content/Context;)V", AccessFlags.PROTECTED) {
            thisObject.callSuper(
                superclass,
                "attachBaseContext",
                "(Landroid/content/Context;)V",
                Utils.getLocalizedContext(param(0)),
            )
            returnVoid()
        }

        // Override finish() to intercept back gesture, so offline screens can handle back presses.
        licenseActivity.addMethod("finish", "()V", AccessFlags.PUBLIC) {
            whenFalse(OfflineScreens.handleBackPress(thisObject)) {
                thisObject.callSuper("Landroid/app/Activity;", "finish", "()V")
            }
            returnVoid()
        }

        addPreferenceScreenHook { screen -> applyCustomSettingsName(screen, YOUTUBE_SETTINGS_ENTRY_KEY) }
    }
}

private const val DEFAULT_LABEL = "RVX"

private object SettingsResources

private fun bundled(path: String) =
    SettingsResources::class.java.getResourceAsStream("/youtube/settings/$path")
        ?: error("youtube/settings/$path is missing from the patch jar")

private val rows = SettingsRows()

val settingsPatch = patch(SETTINGS_FOR_YOUTUBE.title) {
    description(SETTINGS_FOR_YOUTUBE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsBytecodePatch,
        darkModeSplashScreenPatch,
        fixPreferenceIconPatch,
        playbackSpeedWhilePlayingPatch,
        themeAttributesPatch,

        /* contentProviderNullMapEntryReproPatch is for crash reproduction,
        can be left uncommented if fixContentProviderPatch is enabled.
        Uncomment contentProviderNullMapEntryReproPatch and
        comment fixContentProviderPatch below to reproduce crash.
        */
        // contentProviderNullMapEntryReproPatch,
        fixContentProviderPatch,
        fixPagePaddingPatch,
        fixMediaSessionStopPatch,
        patchInformationPatch,
    )

    val rvxSettingsLabel = stringOption(
        key = "rvxSettingsLabel",
        title = YouTubePatchStrings.rvxSettingsLabel,
        description = YouTubePatchStrings.rvxSettingsLabelDescription,
        default = DEFAULT_LABEL,
        presets = listOf(
            OptionPreset(YouTubePatchStrings.rvxSettingsLabelRevancedExtended, "ReVanced Extended"),
            OptionPreset(YouTubePatchStrings.rvxSettingsLabelRvx, DEFAULT_LABEL),
        ),
        required = true,
    )

    settings(youtubeSettings) { rows.sections() }
    settings(youtubeSettings, stored(BaseAppSettings.settingsSearchEntries))

    execute {
        appEntry {
            SettingsMigration.moveMorpheYouTubeSettings(application)
            StartupCachePatch.initialize(application)
        }
        // Settings icons come with the visual preferences icons patch, which shows them again.
        youtubeSettings.showIconsOf(emptySet())
        onAction(BaseAppSettings.defaultAppSettings) { OpenDefaultAppSettings.open(activity) }
        enableRowsLikeRvx()
        summariseRowsLikeRvx()
        reactLikeRvxRows()
        previewAppearanceOptions(
            YouTubeSharedSettings.customBrandingIcon, GeneralSettings.darkTheme, GeneralSettings.lightTheme, music = false,
        )

        /**
         * YouTube 21.39 no longer ships the flat (non-Cairo) res/xml/settings_fragment.xml.
         * Rebuild it from settings_fragment_cairo.xml by hoisting every preference out of
         * its category, which is the layout the old settings menu used.
         *
         * Added by lavinhoque33 (2026-10-04) for experimental YouTube 21.39 support.
         */
        if (!resources.exists("xml", YOUTUBE_SETTINGS)) {
            copyResourceFile("xml", YOUTUBE_CAIRO_SETTINGS, YOUTUBE_SETTINGS)
            resources.editXml("xml", YOUTUBE_SETTINGS) {
                findByTag("PreferenceCategory").forEach { category ->
                    category.children.forEach { root.insertBefore(it, category) }
                    category.remove()
                }
            }
        }

        resources.addSharedSettingsResources()
        mapOf(
            "drawable" to listOf(
                "revanced_settings_screen_02_dearrow",
                "revanced_settings_screen_02_dearrow_bold",
                "revanced_offline_aspect",
                "revanced_offline_audio_track",
                "revanced_offline_back",
                "revanced_offline_check",
                "revanced_offline_close",
                "revanced_offline_closed_captions",
                "revanced_offline_download",
                "revanced_offline_next",
                "revanced_offline_pause",
                "revanced_offline_play",
                "revanced_offline_previous",
                "revanced_offline_rotate",
                "revanced_offline_search",
                "revanced_offline_sort",
                "revanced_offline_speed",
                "revanced_offline_sponsorblock",
                "revanced_offline_voice_over",
                "revanced_settings_icon",
                "revanced_settings_toolbar_arrow_left",
            ),
        ).forEach { (type, names) ->
            names.forEach { name ->
                resources.addFile(type, name, "res/$type/$name.xml", bundled("$type/$name.xml").use { it.readBytes() })
            }
        }

        // The styles use the drawables.
        listOf("strings", "dimens", "styles", "arrays").forEach { addValues(bundled("host/values/$it.xml")) }
        addTranslations("youtube", TRANSLATIONS)

        /**
         * initialize ReVanced Extended Settings
         */
        addSettingsEntry(options[rvxSettingsLabel])
        SettingsNamePatch.getDefaultSettingsName.target.alwaysReturn(options[rvxSettingsLabel])

        val generalExperimentalSettings = mutableListOf(
            "PREFERENCE_SCREEN: GENERAL",
            "SETTINGS: THEME_SETTINGS",
            "PREFERENCE_CATEGORY: GENERAL_EXPERIMENTAL_FLAGS",
            "SETTINGS: RESTORE_OLD_SETTINGS_MENUS",
        )
        if (is_20_31_or_greater && !is_21_12_or_greater) {
            generalExperimentalSettings += "SETTINGS: DISABLE_BOLD_ICONS"
        }
        rows.addPreference(generalExperimentalSettings.toTypedArray())
        SETTINGS_FOR_YOUTUBE.markIncluded()

        val playbackKey = resources.id("string", "playback_key")
        val autoPlayKey = resources.id("string", "auto_play_key")
        resources.editXml("xml", YOUTUBE_SETTINGS) {
            val preferences = findByTag("Preference")
            fun keyOf(preference: XmlElement) = preference["android:key"]?.let(::resourceRef)

            if (preferences.none { keyOf(it) == playbackKey }) {
                preferences.find { keyOf(it) == autoPlayKey }?.let { autoPlay ->
                    val playback = autoPlay.clone(deep = false)
                    playback["android:key"] = "@string/playback_key"
                    requireNotNull(autoPlay.parent).insertBefore(playback, autoPlay)
                }
            }
        }

        copyResourceFile("xml", YOUTUBE_SETTINGS, YOUTUBE_LEGACY_SETTINGS)

        /**
         * remove ReVanced Extended Settings divider
         */
        listOf("Theme.YouTube.Settings", "Theme.YouTube.Settings.Dark").forEach { theme ->
            resources.style(theme) { this["android:listDivider"] = "@null" }
        }
    }
}

@Suppress("unused")
val offlineActivityManifestPatch = patch(YouTubePatchStrings.offlineActivityManifest) {
    description(YouTubePatchStrings.offlineActivityManifestDescription)
    compatibleWith(COMPATIBILITY_YOUTUBE)
    dependsOn(settingsPatch)

    execute {
        // Modify the manifest to enhance LicenseActivity behavior, which hosts the offline library and player:
        // 1. Add a data intent filter with MIME type "text/plain".
        //    Some devices crash if undeclared data is passed to an intent,
        //    and this change appears to fix the issue.
        // 2. Add android:configChanges="orientation|screenSize|keyboardHidden".
        //    This prevents the activity from being recreated on configuration changes
        //    (e.g., screen rotation), preserving its current state and fragment.
        // 3. In Android 16+, the default value for the 'android:enableOnBackInvokedCallback' flag is 'true'.
        //    According to the 'Unsupported platform APIs, but unable to migrate' section of the Android documentation,
        //    Projects that don't use AndroidX APIs are recommended to change the 'android:enableOnBackInvokedCallback' attribute in the <activity> tag to 'false':
        //    https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture#update-custom
        manifest.edit {
            val activity = findByAttribute("android:name", LICENSE_ACTIVITY).single()
            if (activity["android:configChanges"] == null) {
                activity["android:configChanges"] = "keyboardHidden|orientation|screenSize"
            }
            activity["android:enableOnBackInvokedCallback"] = "false"
        }
        manifest.addIntentFilter(LICENSE_ACTIVITY, mimeType = "text/plain")
    }
}
