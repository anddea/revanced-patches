/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - COOLak (https://github.com/COOLak)
 *
 * Licensed under the GNU General Public License v3.0.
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
 */

package app.morphe.patches.shared.layout.branding

import app.morphe.patches.shared.descendants
import app.morphe.patches.shared.bundledResource
import app.morphe.patches.shared.bundledResourceOrNull
import app.morphe.patches.shared.copyResources
import app.reseam.patch.OptionPath
import app.reseam.patch.PatchRuntime
import app.reseam.patch.RunList
import app.reseam.patch.XmlElement
import app.reseam.patch.patch
import app.reseam.patch.resourceRef
import app.reseam.patch.settings.Choice
import app.reseam.patch.settings.Verbatim
import java.io.File
import java.io.StringWriter
import java.util.ArrayDeque
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

// region generated resource contract

private const val SPLASHLESS_LAUNCHER_ACTIVITY_CLASS_NAME =
    $$"app.morphe.extension.shared.patches.CustomBrandingPatch$SplashlessLauncherActivity"
private const val RVX_SETTINGS_ICON_FALLBACK_DRAWABLE_CLASS =
    $$"app.morphe.extension.shared.patches.CustomBrandingPatch$RvxSettingsIconFallbackDrawable"

private const val GENERATED_RESOURCE_PREFIX = "revanced_"
private const val CUSTOM_BRANDING_RESOURCE_PREFIX = "${GENERATED_RESOURCE_PREFIX}custom_branding_"
private const val CUSTOM_ICON_KEY = "custom"
private const val CUSTOM_ICON_LABEL = "Custom"
private const val SYSTEM_SPLASH_ALIAS_SUFFIX = "_system"
private const val SYSTEM_SPLASH_THEME_SEPARATOR = "__"
private const val THEME_SPLASH_STYLE_PREFIX = "revanced_theme_splash_"
private const val THEME_SPLASH_NO_ICON_SUFFIX = "_no_icon"
private const val SPLASH_STYLE_QUALIFIER = "v31"

/** Stable icon resource roles shared with the runtime extension. */
private enum class IconResource(private val role: String) {
    ADAPTIVE_BACKGROUND("adaptive_background"),
    ADAPTIVE_FOREGROUND("adaptive_foreground"),
    ADAPTIVE_MONOCHROME("adaptive_monochrome"),
    LAUNCHER("launcher"),
    NOTIFICATION("notification_icon"),
    RVX_SETTINGS("rvx_settings_icon"),
    HEADER("custom_branding_header"),
    SPLASH("custom_branding_splash");

    fun named(iconKey: String) = "$GENERATED_RESOURCE_PREFIX${role}_$iconKey"
}

/** Fixed generated resources read by name from the runtime extension or Android manifest. */
private enum class BrandingResource(key: String) {
    SPLASHLESS_LAUNCHER_STYLE("splashless_launcher"),
    SYSTEM_SPLASH_STYLE("system_splash"),
    ORIGINAL_APP_NAME("original_app_name"),
    CUSTOM_APP_NAME("name_custom"),
    DEFAULT_ICON("default_icon"),
    DEFAULT_NAME_INDEX("default_name_index"),
    MAIN_ACTIVITY("main_activity"),
    ORIGINAL_LAUNCHER("original_launcher");

    val resourceName = "$CUSTOM_BRANDING_RESOURCE_PREFIX$key"
}

// endregion

// region custom resource formats

private val customIconFileExtensions = arrayOf("xml", "png")
private val unsupportedAaptInterpolator = Regex(
    """<aapt:attr\s+name="android:interpolator"[^>]*>.*?</aapt:attr>""",
    setOf(RegexOption.DOT_MATCHES_ALL),
)

private val mipmapDirectories = arrayOf(
    "xxxhdpi",
    "xxhdpi",
    "xhdpi",
    "hdpi",
    "mdpi",
)
private val drawableDirectories = mipmapDirectories.map { "drawable-$it" }
private const val SPLASH_LIGHT_TEXT_COLOR = "#000000"
private const val SPLASH_DARK_TEXT_COLOR = "#ffffff"
private val splashWhiteColor = Regex("#ffffff(?![0-9a-fA-F])", RegexOption.IGNORE_CASE)
private val drawableReference = Regex("""@drawable/([A-Za-z0-9_$]+)""")

// endregion

// region models and options

/**
 * A launcher icon that can be exposed by the in-app selector.
 *
 * Stock entries intentionally have no bundled launcher resource. They point at the original
 * launcher, while themed entries are copied to stable resource names at patch time.
 *
 * [hasLauncherResource] is separate from [hasAdaptiveLayers] because a partial custom folder can
 * provide a standalone XML or density-specific PNG launcher. That resource remains usable even
 * when the adaptive background or foreground is missing.
 */
data class BrandingIcon(
    val key: String,
    val label: String,
    val hasAdaptiveLayers: Boolean,
    val hasMonochromeLayers: Boolean = hasAdaptiveLayers,
    val hasLauncherResource: Boolean = hasAdaptiveLayers,
    val systemVariants: SystemVariants? = null,
) {
    /** Existing adaptive presets referenced by one stable launcher alias. */
    data class SystemVariants(val light: String, val dark: String)
}

/** Application-specific details shared by the YouTube and Music branding wrappers. */
data class CustomBrandingConfig(
    val resourceRoot: String,
    val adaptiveBackgroundFileName: String,
    val adaptiveForegroundFileName: String,
    val monochromeFileName: String,
    val settingsIconFileName: String,
    val originalSettingsIconKey: String,
    val settingsPreferencePaths: List<String>,
    val settingsPreferenceKey: String,
    val originalLauncherIconName: String,
    val applicationNameKeys: Array<String>,
    val originalNameFallback: String,
    val namePresetLabels: List<String>,
    val icons: List<BrandingIcon>,
    val mainActivityName: String,
    val activityAliasNameWithIntents: String,
    val copyAliasIntentFilters: Boolean,
    val useSplashlessLauncherActivity: Boolean = true,
    /** Source drawable base names used for runtime header replacement. */
    val dynamicHeaderResourceNames: List<String> = emptyList(),
    /** Whether each dynamic header has separate light and dark source files. */
    val dynamicHeaderUsesThemes: Boolean = true,
    /** Source splash logo base name used when an animated-vector is unavailable. */
    val dynamicSplashResourceName: String? = null,
    /** Animated splash icon keys that need separate light and dark text variants. */
    val themedSplashIconKeys: Set<String> = emptySet(),
    /** Drawable directories containing the static splash fallback. */
    val dynamicSplashResourceDirectories: List<String> = drawableDirectories,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CustomBrandingConfig

        if (copyAliasIntentFilters != other.copyAliasIntentFilters) return false
        if (useSplashlessLauncherActivity != other.useSplashlessLauncherActivity) return false
        if (dynamicHeaderUsesThemes != other.dynamicHeaderUsesThemes) return false
        if (resourceRoot != other.resourceRoot) return false
        if (adaptiveBackgroundFileName != other.adaptiveBackgroundFileName) return false
        if (adaptiveForegroundFileName != other.adaptiveForegroundFileName) return false
        if (monochromeFileName != other.monochromeFileName) return false
        if (settingsIconFileName != other.settingsIconFileName) return false
        if (originalSettingsIconKey != other.originalSettingsIconKey) return false
        if (settingsPreferencePaths != other.settingsPreferencePaths) return false
        if (settingsPreferenceKey != other.settingsPreferenceKey) return false
        if (originalLauncherIconName != other.originalLauncherIconName) return false
        if (!applicationNameKeys.contentEquals(other.applicationNameKeys)) return false
        if (originalNameFallback != other.originalNameFallback) return false
        if (namePresetLabels != other.namePresetLabels) return false
        if (icons != other.icons) return false
        if (mainActivityName != other.mainActivityName) return false
        if (activityAliasNameWithIntents != other.activityAliasNameWithIntents) return false
        if (dynamicHeaderResourceNames != other.dynamicHeaderResourceNames) return false
        if (dynamicSplashResourceName != other.dynamicSplashResourceName) return false
        if (themedSplashIconKeys != other.themedSplashIconKeys) return false
        if (dynamicSplashResourceDirectories != other.dynamicSplashResourceDirectories) return false
        return true
    }

    override fun hashCode(): Int {
        var result = copyAliasIntentFilters.hashCode()
        result = 31 * result + useSplashlessLauncherActivity.hashCode()
        result = 31 * result + dynamicHeaderUsesThemes.hashCode()
        result = 31 * result + resourceRoot.hashCode()
        result = 31 * result + adaptiveBackgroundFileName.hashCode()
        result = 31 * result + adaptiveForegroundFileName.hashCode()
        result = 31 * result + monochromeFileName.hashCode()
        result = 31 * result + settingsIconFileName.hashCode()
        result = 31 * result + originalSettingsIconKey.hashCode()
        result = 31 * result + settingsPreferencePaths.hashCode()
        result = 31 * result + settingsPreferenceKey.hashCode()
        result = 31 * result + originalLauncherIconName.hashCode()
        result = 31 * result + applicationNameKeys.contentHashCode()
        result = 31 * result + originalNameFallback.hashCode()
        result = 31 * result + namePresetLabels.hashCode()
        result = 31 * result + icons.hashCode()
        result = 31 * result + mainActivityName.hashCode()
        result = 31 * result + activityAliasNameWithIntents.hashCode()
        result = 31 * result + dynamicHeaderResourceNames.hashCode()
        result = 31 * result + (dynamicSplashResourceName?.hashCode() ?: 0)
        result = 31 * result + themedSplashIconKeys.hashCode()
        result = 31 * result + dynamicSplashResourceDirectories.hashCode()
        return result
    }
}

// region branding application

/**
 * Applies the common runtime branding resources and manifest aliases.
 *
 * The stock app name remains the fallback application label, while aliases provide every
 * supported app-name and project-icon combination to the in-app selectors.
 *
 * @param customIcon Folder of custom branding resources: Android resource folders such as
 * 'mipmap-xxhdpi' or 'drawable' anywhere under the selected folder.
 * Shallower resources take precedence over deeper resources with the same filename.
 * Icon filenames are case-insensitive and accept repeated morphe/revanced/rvx prefixes
 * and an optional custom suffix.
 * Every resource is optional. Icon resources accept XML or PNG files.
 * A launcher icon is also used for the RVX settings entry when no
 * dedicated settings icon is present. A complete 'drawable/avd_anim.xml' splash takes priority
 * over static splash images.
 */
/** What the options chose: the settings default to these, and the extension reads them as its defaults too. */
class BrandingDefaults(
    val icon: String,
    val nameIndex: Int,
    val hasRvxSettingsPreference: Boolean,
    val iconChoices: List<Choice>,
    val nameChoices: List<Choice>,
)

fun PatchRuntime.applyCustomBranding(
    config: CustomBrandingConfig,
    customName: String? = null,
    customIcon: OptionPath? = null,
    appIcon: String = "original",
): BrandingDefaults {
    require(config.namePresetLabels.size == 4) {
        "Custom branding expects four preset app names."
    }

    resources.copyResources("shared/custombranding", "drawable", "revanced_settings_custom_checkmark.xml")
    resources.copyResources("shared/custombranding", "layout", "revanced_icon_list_item.xml")

    config.icons.filter { it.hasAdaptiveLayers }.forEach { icon ->
        copyAdaptiveLayers(config, icon)
    }
    val preset = config.icons.find { it.key == appIcon }
    val brandingIcon = copyCustomIcon(config, customIcon)
    val defaultIcon = when {
        appIcon == "original" -> "original"
        preset != null -> preset.key
        brandingIcon?.hasLauncherResource == true -> CUSTOM_ICON_KEY
        else -> error("The selected custom app icon requires a launcher resource")
    }
    val defaultBrandingIcon = preset.takeIf { defaultIcon != "original" }
        ?: brandingIcon.takeIf { defaultIcon == CUSTOM_ICON_KEY }
    brandingIcon?.takeIf { it.hasLauncherResource }?.let {
        addCustomIconFallbacks(config)
        val notification = IconResource.NOTIFICATION.named(CUSTOM_ICON_KEY)
        if (!resources.exists("drawable", notification)) {
            val source = if (it.hasAdaptiveLayers) IconResource.ADAPTIVE_FOREGROUND else IconResource.LAUNCHER
            addBrandingDrawableFallback(notification, "@mipmap/${source.named(CUSTOM_ICON_KEY)}")
        }
    }
    copyDynamicBrandingResources(config)
    config.icons.forEach { icon ->
        icon.systemVariants?.let { addSystemIcon(config, icon.key, it) }
    }

    val originalName = findOriginalAppName(config)
    addBrandingResources(config, originalName, customName, brandingIcon != null, defaultIcon)
    val aliasNameLabels = config.namePresetLabels + (customName ?: CUSTOM_ICON_LABEL)

    // Finds the RVX entry without replacing YouTube's version-specific preference implementation.
    val hasRvxSettingsPreference = config.settingsPreferencePaths
        .map { path -> path.substringAfter("res/").substringBefore('/') to path.substringAfterLast('/').substringBefore('.') }
        .filter { (type, name) -> resources.exists(type, name) }
        .any { (type, name) ->
            resources.xml(type, name).use { document ->
                document.root.descendants().any { preferenceKey(it) == config.settingsPreferenceKey }
            }
        }
    if (hasRvxSettingsPreference) copyRvxSettingsIcons(config)

    val launcherTheme = manifest.edit {
        val application = findByTag("application").single()
        val mainActivity = findByAttribute("android:name", config.mainActivityName).single()
        checkNotNull(mainActivity["android:theme"] ?: application["android:theme"]) {
            "Could not find the main activity theme"
        }
    }
    val systemSplashIconKeys = (config.icons.map { it.key } + CUSTOM_ICON_KEY).distinct()
    addLauncherSplashStyles(launcherTheme, systemSplashIconKeys)

    manifest.edit {
        val application = findByTag("application").single()
        application["android:label"] = "@string/${BrandingResource.CUSTOM_APP_NAME.resourceName}"
        if (defaultBrandingIcon?.hasLauncherResource == true) {
            // Android-owned surfaces read manifest icons and cannot follow runtime alias changes.
            val iconReference = "@mipmap/${iconResourceName(config, defaultBrandingIcon)}"
            application["android:icon"] = iconReference
            (findByTag("activity") + findByTag("activity-alias"))
                .filter { it["android:icon"] != null }
                .forEach { it["android:icon"] = iconReference }
        }

        // The launch aliases only declare 'android:icon', so a launcher that prefers the
        // round icon of the app keeps showing the unpatched icon. Adaptive icons replaced
        // round icons in Android 8 and the target apps require Android 8 or later, so the
        // declaration is removed instead of adding an obsolete icon to every alias.
        application.removeAttribute("android:roundIcon")

        val source = findByAttribute("android:name", config.activityAliasNameWithIntents).single()
        val sourceIntentFilters = source.children.filter { it.tag == "intent-filter" }

        // This entry must remain a standard activity. Inheriting the host's singleTask launch mode
        // prevents its forwarded MainActivity intent from opening in the current launcher task.
        application.appendChild(createElement("activity").apply {
            this["android:name"] = SPLASHLESS_LAUNCHER_ACTIVITY_CLASS_NAME
            this["android:theme"] = "@style/${BrandingResource.SPLASHLESS_LAUNCHER_STYLE.resourceName}"
            this["android:exported"] = "false"
            this["android:noHistory"] = "true"
        })

        // Always retain the custom aliases. Removing an alias that was enabled by a previous
        // installation can make the application impossible to launch until it is uninstalled.
        val customAliasIcon = brandingIcon ?: BrandingIcon(CUSTOM_ICON_KEY, CUSTOM_ICON_LABEL, false)
        val runtimeIcons =
            listOf(BrandingIcon("original", "Stock", false)) + config.icons + customAliasIcon
        val nameCount = aliasNameLabels.size
        val defaultNameIndex = if (customName != null) nameCount else 1

        fun addAlias(icon: BrandingIcon, nameIndex: Int, useSystemSplash: Boolean) {
            val suffix = if (useSystemSplash) SYSTEM_SPLASH_ALIAS_SUFFIX else ""
            val alias = createElement("activity-alias").apply {
                this["android:name"] = ".revanced_${icon.key}_$nameIndex$suffix"
                this["android:enabled"] =
                    (!useSystemSplash && icon.key == defaultIcon && nameIndex == defaultNameIndex).toString()
                this["android:exported"] = "true"
                this["android:icon"] = "@mipmap/${iconResourceName(config, icon)}"
                this["android:label"] = nameResourceName(nameIndex, originalName, aliasNameLabels)
                this["android:targetActivity"] =
                    if (useSystemSplash || icon.key == "original" || !config.useSplashlessLauncherActivity) {
                        config.mainActivityName
                    } else {
                        SPLASHLESS_LAUNCHER_ACTIVITY_CLASS_NAME
                    }
            }
            if (config.copyAliasIntentFilters) {
                source.children.forEach { alias.appendChild(it.clone()) }
            } else {
                alias.appendChild(createElement("intent-filter").apply {
                    appendChild(createElement("action").apply { this["android:name"] = "android.intent.action.MAIN" })
                    appendChild(createElement("category").apply {
                        this["android:name"] = "android.intent.category.LAUNCHER"
                    })
                })
            }

            application.appendChild(alias)
        }

        runtimeIcons.forEach { icon ->
            for (nameIndex in 1..nameCount) {
                addAlias(icon, nameIndex, useSystemSplash = false)
                if (icon.key != "original") {
                    addAlias(icon, nameIndex, useSystemSplash = true)
                }
            }
        }

        // Can only be done after adding the new aliases.
        if (!config.copyAliasIntentFilters) {
            // Remove the main action from the original alias, otherwise two app icons
            // can be shown in the launcher.
            sourceIntentFilters.flatMap { it.children }
                .filter { it.tag == "action" && it["android:name"] == "android.intent.action.MAIN" }
                .forEach(XmlElement::remove)
        } else {
            // All intent filters were copied to the new aliases. Remove them from the
            // original alias, otherwise two app icons can be shown in the launcher, and
            // intents such as the search shortcut match two activities of the app and
            // Android asks which one to use.
            sourceIntentFilters.forEach(XmlElement::remove)
        }
    }

    return BrandingDefaults(
        defaultIcon,
        defaultNameIndex(config, customName),
        hasRvxSettingsPreference,
        iconEntries(config, brandingIcon != null).map { Choice(it.key, Verbatim(it.label)) },
        nameLabels(config, customName).mapIndexed { index, label -> Choice((index + 1).toString(), Verbatim(label)) },
    )
}

private fun nameLabels(config: CustomBrandingConfig, customName: String?) =
    config.namePresetLabels + listOfNotNull(customName?.let { CUSTOM_ICON_LABEL })

private fun iconEntries(config: CustomBrandingConfig, hasCustomIcon: Boolean) =
    listOf(BrandingIcon("original", "Stock", false)) + config.icons +
        if (hasCustomIcon) listOf(BrandingIcon(CUSTOM_ICON_KEY, CUSTOM_ICON_LABEL, true)) else emptyList()

private fun defaultNameIndex(config: CustomBrandingConfig, customName: String?) =
    if (customName != null) config.namePresetLabels.size + 1 else 1

// endregion

// region custom folder resources

/** A file of the custom branding folder, at `<directory>/<name>.<extension>`. */
private class CustomIconSource(val directory: String, val name: String, val extension: String, val data: ByteArray)

/** Reads recursively indexed resources using the path option's boundary checks. */
private class CustomIconFolder(private val path: OptionPath) {
    private val files = CustomIconFiles(File(path.path))
    val resourceDirectories get() = files.resourceDirectories

    fun readFile(relativePath: String): ByteArray? =
        files.findFile(relativePath)?.let { path.readFile(it) }

    fun readIcon(directory: String, names: List<String>): CustomIconSource? =
        readSource(directory, files.findIcon(directory, names))

    fun readArtwork(directory: String, targetName: String, sourceName: String, role: CustomIconRole): CustomIconSource? =
        readSource(directory, files.findArtwork(directory, targetName, sourceName, role))

    fun readLauncher(directory: String, names: List<String>): CustomIconSource? =
        readSource(directory, files.findLauncher(directory, names))

    fun readSplashAnimation(names: List<String>): CustomIconSource? =
        readSource("drawable", files.findSplashAnimation("drawable", names))

    private fun readSource(directory: String, relative: String?): CustomIconSource? =
        relative?.let {
            path.readFile(it)?.let { data ->
                val source = File(it)
                CustomIconSource(directory, source.nameWithoutExtension, source.extension.lowercase(), data)
            }
        }
}

/**
 * Copies every recognized resource from a user-provided custom branding folder.
 *
 * Each file is independent: missing adaptive layers fall back to a custom launcher drawable or the
 * stock launcher, while missing headers, splash images, notification icons, and settings icons use
 * their runtime fallbacks. Returning null only hides the custom selector entry when the folder
 * contains no recognized file.
 */
private fun PatchRuntime.copyCustomIcon(
    config: CustomBrandingConfig,
    customIcon: OptionPath?,
): BrandingIcon? {
    val folder = CustomIconFolder(customIcon ?: return null)
    val resourceDirectories = folder.resourceDirectories

    fun copyIconResource(directory: String, targetResourceName: String, resourceNames: List<String>) =
        folder.readIcon(directory, resourceNames)?.also { addResourceFile(directory, targetResourceName, it.extension, it.data) }

    fun copyResource(directory: String, targetName: String, sourceName: String, role: CustomIconRole): Boolean {
        val source = folder.readArtwork(directory, targetName, sourceName, role) ?: return false
        addResourceFile(directory, targetName, source.extension, source.data)
        return true
    }

    val customAdaptiveBackground = IconResource.ADAPTIVE_BACKGROUND.named(CUSTOM_ICON_KEY)
    val customAdaptiveForeground = IconResource.ADAPTIVE_FOREGROUND.named(CUSTOM_ICON_KEY)
    val customLauncher = IconResource.LAUNCHER.named(CUSTOM_ICON_KEY)
    val customMonochrome = IconResource.ADAPTIVE_MONOCHROME.named(CUSTOM_ICON_KEY)
    val customNotification = IconResource.NOTIFICATION.named(CUSTOM_ICON_KEY)
    val customRvxSettings = IconResource.RVX_SETTINGS.named(CUSTOM_ICON_KEY)
    val customSplash = IconResource.SPLASH.named(CUSTOM_ICON_KEY)

    val copiedAnimatedSplash = folder.readSplashAnimation(listOf(customSplash, "avd_anim"))
        ?.let { copyCustomAnimatedVectorSplash(folder, it.data.decodeToString()) } == true

    var copiedAny = copiedAnimatedSplash
    var copiedAdaptiveBackground = false
    var copiedAdaptiveForeground = false
    var copiedLauncher = false
    val launcherDirectories = mutableListOf<String>()
    val adaptiveBackgroundNames = listOf(
        customAdaptiveBackground,
        config.adaptiveBackgroundFileName,
        "adaptive_background",
        "adaptive_icon_background",
    )
    val adaptiveForegroundNames = listOf(
        customAdaptiveForeground,
        config.adaptiveForegroundFileName,
        "adaptive_foreground",
        "adaptive_icon_foreground",
    )
    val launcherNames = listOf(
        customLauncher,
        config.originalLauncherIconName,
        "app_icon",
        "ic_launcher",
        "ic_launcher_release",
        "launcher_icon",
    )
    resourceDirectories.filter { it == "mipmap" || it.startsWith("mipmap-") }.forEach { directory ->
        copiedAdaptiveBackground =
            copyIconResource(directory, customAdaptiveBackground, adaptiveBackgroundNames) != null ||
                copiedAdaptiveBackground
        copiedAdaptiveForeground =
            copyIconResource(directory, customAdaptiveForeground, adaptiveForegroundNames) != null ||
                copiedAdaptiveForeground
        folder.readLauncher(directory, launcherNames)?.let {
            addResourceFile(directory, customLauncher, it.extension, it.data)
            copiedLauncher = true
            launcherDirectories += directory
        }
    }
    copiedAny = copiedAny || copiedAdaptiveBackground || copiedAdaptiveForeground || copiedLauncher

    var hasMonochrome = false
    var copiedNotification = false
    var copiedSettingsIcon = false
    val monochromeSources = mutableListOf<CustomIconSource>()
    val monochromeNames = listOf(
        customMonochrome,
        config.monochromeFileName,
        "adaptive_icon_monochrome",
        "adaptive_monochrome",
        "monochrome_icon",
    )
    val notificationNames = listOf(customNotification, "notification", "notification_icon")
    val settingsNames = listOf(
        customRvxSettings,
        config.settingsIconFileName,
        "settings",
        "settings_icon",
        "settings_key",
        "settings_key_icon",
    )
    resourceDirectories.filter { it == "drawable" || it.startsWith("drawable-") }.forEach { directory ->
        copyIconResource(directory, customMonochrome, monochromeNames)?.let { source ->
            hasMonochrome = true
            copiedAny = true
            monochromeSources += source
        }
        copiedNotification =
            copyIconResource(directory, customNotification, notificationNames) != null || copiedNotification
        copiedSettingsIcon =
            copyIconResource(directory, customRvxSettings, settingsNames) != null || copiedSettingsIcon

        config.dynamicHeaderResourceNames.forEach { resourceName ->
            if (config.dynamicHeaderUsesThemes) {
                arrayOf("light", "dark").forEach { theme ->
                    copiedAny = copyResource(
                        directory,
                        IconResource.HEADER.named("${CUSTOM_ICON_KEY}_${resourceName}_$theme"),
                        "${resourceName}_$theme",
                        CustomIconRole.HEADER,
                    ) || copiedAny
                }
            } else {
                copiedAny = copyResource(
                    directory,
                    IconResource.HEADER.named("${CUSTOM_ICON_KEY}_$resourceName"),
                    resourceName,
                    CustomIconRole.HEADER,
                ) || copiedAny
            }
        }

        if (!copiedAnimatedSplash) {
            config.dynamicSplashResourceName?.let { resourceName ->
                copiedAny = copyResource(directory, customSplash, resourceName, CustomIconRole.SPLASH) || copiedAny
            }
        }
    }

    // A monochrome adaptive layer is also a valid notification icon. Use it only when the folder
    // does not provide a notification-specific XML or density-specific PNG.
    if (!copiedNotification) {
        monochromeSources.forEach { source ->
            val data = if (source.extension == "xml") {
                normalizedNotificationIcon(source.data) ?: source.data
            } else {
                source.data
            }
            addResourceFile(source.directory, customNotification, source.extension, data)
            copiedNotification = true
        }
    }
    copiedAny = copiedAny || copiedNotification

    val hasAdaptiveLayers = copiedAdaptiveBackground && copiedAdaptiveForeground
    if (hasAdaptiveLayers && "mipmap-anydpi" !in launcherDirectories) {
        addAdaptiveIcon(customLauncher, customAdaptiveBackground, customAdaptiveForeground, customMonochrome.takeIf { hasMonochrome })
    }

    // Keep the launcher resource at its normal size for aliases and the manifest. The settings
    // fallback is a separate drawable wrapper so only the RVX settings row gets the smaller icon.
    if (!copiedSettingsIcon && (hasAdaptiveLayers || copiedLauncher)) {
        addRvxSettingsIconFallback(customRvxSettings)
        copiedSettingsIcon = true
    }
    copiedAny = copiedAny || copiedSettingsIcon

    if (!copiedAny) return null
    return BrandingIcon(
        CUSTOM_ICON_KEY,
        CUSTOM_ICON_LABEL,
        hasAdaptiveLayers,
        hasMonochrome,
        hasAdaptiveLayers || copiedLauncher,
    )
}

/** Uses the custom launcher on in-app surfaces when the folder has no dedicated artwork. */
private fun PatchRuntime.addCustomIconFallbacks(config: CustomBrandingConfig) {
    val names = mutableListOf(IconResource.SPLASH.named(CUSTOM_ICON_KEY))
    config.dynamicHeaderResourceNames.forEach { header ->
        val base = IconResource.HEADER.named("${CUSTOM_ICON_KEY}_$header")
        if (config.dynamicHeaderUsesThemes) names.addAll(listOf("${base}_light", "${base}_dark"))
        else names.add(base)
    }
    names.filterNot { resources.exists("drawable", it) }.forEach { name ->
        addBrandingDrawableFallback(name, "@mipmap/${IconResource.LAUNCHER.named(CUSTOM_ICON_KEY)}")
    }
}

/** Keeps a drawable resource ID for consumers that cannot resolve a mipmap directly. */
private fun PatchRuntime.addBrandingDrawableFallback(
    name: String,
    reference: String,
    directory: String = "drawable",
) = addResourceFile(
    directory,
    name,
    "xml",
    """<?xml version="1.0" encoding="utf-8"?>
        <layer-list xmlns:android="http://schemas.android.com/apk/res/android">
            <item android:drawable="$reference" />
        </layer-list>
    """.trimIndent().encodeToByteArray(),
)

/**
 * Copies a complete custom animated-vector graph to stable names.
 *
 * A missing local companion makes the animation unusable, so the method skips the animation and
 * leaves the stock or static splash in place. References to drawables of the app remain unchanged.
 */
private fun PatchRuntime.copyCustomAnimatedVectorSplash(folder: CustomIconFolder, source: String): Boolean {
    val companionSources = linkedMapOf<String, CustomIconSource>()
    val visitedResources = mutableSetOf<String>()
    val pendingResources = ArrayDeque<String>().apply {
        drawableReference.findAll(source).forEach { addLast(it.groupValues[1]) }
    }

    while (pendingResources.isNotEmpty()) {
        val sourceResourceName = pendingResources.removeFirst()
        if (!visitedResources.add(sourceResourceName)) continue

        val companionSource = customIconFileExtensions.firstNotNullOfOrNull { extension ->
            folder.readFile("drawable/$sourceResourceName.$extension")
                ?.let { CustomIconSource("drawable", sourceResourceName, extension, it) }
        }
        if (companionSource == null) {
            if (!resources.exists("drawable", sourceResourceName)) return false
            continue
        }

        companionSources[sourceResourceName] = companionSource
        if (companionSource.extension == "xml") {
            drawableReference.findAll(companionSource.data.decodeToString()).forEach {
                pendingResources.addLast(it.groupValues[1])
            }
        }
    }

    val targetResourceNames = companionSources.keys.mapIndexed { index, sourceResourceName ->
        sourceResourceName to IconResource.SPLASH.named("${CUSTOM_ICON_KEY}_part_$index")
    }.toMap()

    // Companions are added first, so the drawables that reference them compile.
    companionSources.values.reversed().forEach { companion ->
        val data = if (companion.extension == "xml") {
            rewriteDrawableReferences(companion.data.decodeToString(), targetResourceNames).encodeToByteArray()
        } else {
            companion.data
        }
        addResourceFile("drawable", targetResourceNames.getValue(companion.name), companion.extension, data)
    }
    addResourceFile(
        "drawable",
        IconResource.SPLASH.named(CUSTOM_ICON_KEY),
        "xml",
        rewriteDrawableReferences(source, targetResourceNames).encodeToByteArray(),
    )
    return true
}

// Inline interpolators are dropped: the optional wrapper keeps the animated vector valid
// without them, and Android then uses its default interpolator.
private fun rewriteDrawableReferences(
    sourceXml: String,
    targetResourceNames: Map<String, String>,
    textColor: String? = null,
): String {
    var rewritten = unsupportedAaptInterpolator.replace(sourceXml, "")
    targetResourceNames.forEach { (sourceResourceName, targetResourceName) ->
        rewritten = rewritten.replace(
            "@drawable/$sourceResourceName",
            "@drawable/$targetResourceName",
        )
    }
    textColor?.let { rewritten = splashWhiteColor.replace(rewritten, it) }
    return rewritten
}

// endregion

// region bundled branding resources

private fun PatchRuntime.copyAdaptiveLayers(
    config: CustomBrandingConfig,
    icon: BrandingIcon,
) {
    val sourceDirectory = "${config.resourceRoot}/branding/${icon.key}/launcher"

    mipmapDirectories.forEach { density ->
        copyBundledResource(
            sourceDirectory,
            "mipmap-$density",
            config.adaptiveBackgroundFileName,
            IconResource.ADAPTIVE_BACKGROUND.named(icon.key),
        )
        copyBundledResource(
            sourceDirectory,
            "mipmap-$density",
            config.adaptiveForegroundFileName,
            IconResource.ADAPTIVE_FOREGROUND.named(icon.key),
        )
    }

    if (icon.hasMonochromeLayers) {
        val monochrome = bundledResource(
            "${config.resourceRoot}/branding/${icon.key}/monochrome",
            "drawable/${config.monochromeFileName}.xml",
        )
        addResourceFile("drawable", IconResource.ADAPTIVE_MONOCHROME.named(icon.key), "xml", monochrome)
        addResourceFile(
            "drawable",
            IconResource.NOTIFICATION.named(icon.key),
            "xml",
            checkNotNull(normalizedNotificationIcon(monochrome)) {
                "Cannot normalize the bundled notification icon: ${config.resourceRoot}/${icon.key}"
            },
        )
    } else {
        addBrandingDrawableFallback(
            IconResource.NOTIFICATION.named(icon.key),
            "@mipmap/${IconResource.ADAPTIVE_FOREGROUND.named(icon.key)}",
        )
    }

    addAdaptiveIcon(
        IconResource.LAUNCHER.named(icon.key),
        IconResource.ADAPTIVE_BACKGROUND.named(icon.key),
        IconResource.ADAPTIVE_FOREGROUND.named(icon.key),
        IconResource.ADAPTIVE_MONOCHROME.named(icon.key).takeIf { icon.hasMonochromeLayers },
    )
}

// Let Android resolve night mode even when the app process is stopped.
// Both configurations share the exact artwork used by the manual presets.
private fun PatchRuntime.addSystemIcon(
    config: CustomBrandingConfig,
    key: String,
    variants: BrandingIcon.SystemVariants,
) {
    fun add(source: String, qualifier: String) {
        val preset = config.icons.single { it.key == source && it.hasAdaptiveLayers }
        val foreground = IconResource.ADAPTIVE_FOREGROUND.named(source)
        addAdaptiveIcon(
            IconResource.LAUNCHER.named(key),
            IconResource.ADAPTIVE_BACKGROUND.named(source),
            foreground,
            IconResource.ADAPTIVE_MONOCHROME.named(source).takeIf { preset.hasMonochromeLayers },
            "mipmap$qualifier-anydpi",
        )
        addBrandingDrawableFallback(
            IconResource.NOTIFICATION.named(key),
            "@drawable/${IconResource.NOTIFICATION.named(source)}",
            "drawable$qualifier",
        )
        if (config.dynamicSplashResourceName != null) {
            addBrandingDrawableFallback(
                IconResource.SPLASH.named(key),
                "@drawable/${IconResource.SPLASH.named(source)}",
                "drawable$qualifier",
            )
        }
    }
    add(variants.light, "")
    add(variants.dark, "-night")

    // The toolbar selects its theme explicitly, independently of Android's night qualifier.
    if (config.dynamicHeaderUsesThemes) {
        config.dynamicHeaderResourceNames.forEach { header ->
            fun alias(theme: String, source: String) {
                val suffix = "_${header}_$theme"
                addBrandingDrawableFallback(
                    IconResource.HEADER.named(key + suffix),
                    "@drawable/${IconResource.HEADER.named(source + suffix)}",
                )
            }
            alias("light", variants.light)
            alias("dark", variants.dark)
        }
    }
}

private fun PatchRuntime.addAdaptiveIcon(
    name: String,
    background: String,
    foreground: String,
    monochrome: String?,
    directory: String = "mipmap-anydpi",
) {
    val monochromeLayer = monochrome?.let { "<monochrome android:drawable=\"@drawable/$it\" />" }.orEmpty()
    addResourceFile(
        directory,
        name,
        "xml",
        """<?xml version="1.0" encoding="utf-8"?>
            <adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
                <background android:drawable="@mipmap/$background" />
                <foreground android:drawable="@mipmap/$foreground" />
                $monochromeLayer
            </adaptive-icon>
        """.trimIndent().encodeToByteArray(),
    )
}

/** Copies icon-specific header and splash resources to stable names consumed by the extension. */
private fun PatchRuntime.copyDynamicBrandingResources(config: CustomBrandingConfig) {
    val dynamicHeaderIcons = config.icons.filter {
        it.hasAdaptiveLayers && it.key != config.originalSettingsIconKey
    }

    dynamicHeaderIcons.forEach { icon ->
        val headerDirectory = "${config.resourceRoot}/branding/${icon.key}/header"
        config.dynamicHeaderResourceNames.forEach { resourceName ->
            drawableDirectories.forEach { directory ->
                if (config.dynamicHeaderUsesThemes) {
                    arrayOf("light", "dark").forEach { theme ->
                        copyBundledResource(
                            headerDirectory,
                            directory,
                            "${resourceName}_$theme",
                            IconResource.HEADER.named("${icon.key}_${resourceName}_$theme"),
                        )
                    }
                } else {
                    copyBundledResource(
                        headerDirectory,
                        directory,
                        resourceName,
                        IconResource.HEADER.named("${icon.key}_$resourceName"),
                    )
                }
            }
        }
    }

    val splashResourceName = config.dynamicSplashResourceName ?: return
    config.icons.filter { it.systemVariants == null }.forEach { icon ->
        val splashDirectory = "${config.resourceRoot}/branding/${icon.key}/splash"
        val animatedVector = bundledResourceOrNull(splashDirectory, "drawable/avd_anim.xml")

        if (animatedVector != null) {
            copyAnimatedVectorSplash(
                splashDirectory,
                animatedVector.decodeToString(),
                icon.key,
                icon.key in config.themedSplashIconKeys,
            )
        } else {
            config.dynamicSplashResourceDirectories.forEach { directory ->
                copyBundledResource(
                    splashDirectory,
                    directory,
                    splashResourceName,
                    IconResource.SPLASH.named(icon.key),
                )
            }
        }
    }
}

/**
 * Copies an animated-vector splash and its generated companion drawables.
 *
 * Some bundled vectors reference names such as {@code $avd_anim__0}, whose animator XML can then
 * reference additional resources such as {@code $$avd_anim__1__0}. Those names are shared by
 * multiple source icons, so traverse the complete graph and rewrite every local reference to a
 * stable, icon-specific resource name.
 */
private fun PatchRuntime.copyAnimatedVectorSplash(
    sourceDirectory: String,
    source: String,
    iconKey: String,
    useThemeVariants: Boolean,
) {
    val companionSources = linkedMapOf<String, String>()
    val visitedResources = mutableSetOf<String>()
    val pendingResources = ArrayDeque<String>().apply {
        drawableReference.findAll(source).forEach { addLast(it.groupValues[1]) }
    }

    while (pendingResources.isNotEmpty()) {
        val sourceResourceName = pendingResources.removeFirst()
        if (!visitedResources.add(sourceResourceName)) continue

        val companionSource = bundledResourceOrNull(sourceDirectory, "drawable/$sourceResourceName.xml")
            ?.decodeToString() ?: continue

        companionSources[sourceResourceName] = companionSource
        drawableReference.findAll(companionSource).forEach {
            pendingResources.addLast(it.groupValues[1])
        }
    }

    fun addSplashVariant(suffix: String, textColor: String?) {
        val variantResourceNames = companionSources.keys.mapIndexed { index, sourceResourceName ->
            sourceResourceName to IconResource.SPLASH.named("${iconKey}${suffix}_part_$index")
        }.toMap()

        // Companions are added first, so the drawables that reference them compile.
        companionSources.entries.reversed().forEach { (sourceResourceName, companionSource) ->
            addResourceFile(
                "drawable",
                variantResourceNames.getValue(sourceResourceName),
                "xml",
                rewriteDrawableReferences(companionSource, variantResourceNames, textColor).encodeToByteArray(),
            )
        }
        addResourceFile(
            "drawable",
            IconResource.SPLASH.named("$iconKey$suffix"),
            "xml",
            rewriteDrawableReferences(source, variantResourceNames, textColor).encodeToByteArray(),
        )
    }

    addSplashVariant("", null)
    if (useThemeVariants) {
        addSplashVariant("_light", SPLASH_LIGHT_TEXT_COLOR)
        addSplashVariant("_dark", SPLASH_DARK_TEXT_COLOR)
    }
}

// endregion

// region launcher and settings integration

/** A generated system splash style, with the items it sets on Android 12 and later. */
private class SystemSplashStyle(val name: String, val splashItems: Map<String, String>)

private val systemSplashStyles = RunList<SystemSplashStyle>()
private val themeSplashStyles = RunList<String>()

/**
 * Registers [styleName], a preset background style of a theme patch for the system splash screen.
 * Call from `execute` of a patch that depends on [customBrandingSplashThemePatch].
 */
fun addThemeSplashStyle(styleName: String) = themeSplashStyles.add(styleName)

/**
 * Combines Theme's concrete preset backgrounds with branding's generated splash animations.
 *
 * Android resolves the starting-window style before the app process can install its runtime color
 * overlay. A child style for every available preset keeps that background process-safe while
 * inheriting the selected branding icon attributes on Android 12 and later. Custom branding and
 * the theme patches both depend on this patch, which combines their styles once both have run,
 * so Custom branding remains usable without forcing Theme as a dependency.
 */
val customBrandingSplashThemePatch = patch {
    afterDependents {
        val themeStyles = themeSplashStyles.values.distinct().filter {
            it.startsWith(THEME_SPLASH_STYLE_PREFIX) && !it.endsWith(THEME_SPLASH_NO_ICON_SUFFIX)
        }
        systemSplashStyles.values.forEach { systemStyle ->
            themeStyles.forEach { themeStyle ->
                val themeKey = themeStyle.removePrefix(THEME_SPLASH_STYLE_PREFIX)
                val combinedStyleName = systemStyle.name + SYSTEM_SPLASH_THEME_SEPARATOR + themeKey
                // Only the extension's API 31+ path reads these styles, so they need no default configuration.
                resources.styleIn(combinedStyleName, SPLASH_STYLE_QUALIFIER, "@style/$themeStyle") {
                    systemStyle.splashItems.forEach { (name, value) -> this[name] = value }
                }
            }
        }
    }
}

/**
 * Adds the two launcher handoff paths used by custom branding.
 *
 * Normal aliases clear Android 12's starting-window artwork and forward to the main activity,
 * where the custom animation's size and timing remain controllable. System-splash aliases launch
 * the main activity directly. Since an activity alias cannot override its target activity's theme,
 * the runtime extension persists the stable generated system-splash style before the next launch.
 * The original theme remains the parent to preserve all app- and version-specific window
 * attributes.
 *
 * Each style is added to the Android 12 configuration first, so it does not start from the items
 * of the default configuration.
 */
private fun PatchRuntime.addLauncherSplashStyles(
    parent: String,
    systemSplashIconKeys: List<String>,
) {
    val styleName = BrandingResource.SPLASHLESS_LAUNCHER_STYLE.resourceName

    resources.styleIn(styleName, SPLASH_STYLE_QUALIFIER, parent) {
        this["android:windowDisablePreview"] = "true"
        // Clear every artwork layer because OEM splash implementations may retain the branding
        // image or icon background even when the primary animated icon is transparent.
        arrayOf(
            "android:windowSplashScreenAnimatedIcon",
            "android:windowSplashScreenBrandingImage",
            "android:windowSplashScreenIconBackgroundColor",
        ).forEach { this[it] = "@android:color/transparent" }
        this["android:windowSplashScreenAnimationDuration"] = "0"
    }

    // Android 11 and earlier have no platform splash API. The forwarding activity is only a
    // transparent host for the custom AVD, so do not let its inherited starting window show
    // before the main activity attaches the animation in its first frame.
    resources.styleIn(styleName, "", parent) {
        this["android:windowDisablePreview"] = "true"
        this["android:windowIsTranslucent"] = "true"
        this["android:windowBackground"] = "@android:color/transparent"
        this["android:windowAnimationStyle"] = "@null"
        this["android:backgroundDimEnabled"] = "false"
    }

    systemSplashIconKeys.forEach { iconKey ->
        val hasSplashResource = resources.exists("drawable", IconResource.SPLASH.named(iconKey))
        val splashItems = buildMap {
            put(
                "android:windowSplashScreenAnimatedIcon",
                if (hasSplashResource) "@drawable/${IconResource.SPLASH.named(iconKey)}" else "@android:color/transparent",
            )
            put("android:windowSplashScreenBrandingImage", "@android:color/transparent")
            put("android:windowSplashScreenIconBackgroundColor", "@android:color/transparent")
            put("android:windowSplashScreenAnimationDuration", if (hasSplashResource) "1000" else "0")
            if (hasSplashResource) put("android:windowSplashScreenBehavior", "icon_preferred")
        }
        val systemStyle = SystemSplashStyle(systemSplashStyleName(iconKey), splashItems)

        resources.styleIn(systemStyle.name, SPLASH_STYLE_QUALIFIER, parent) {
            splashItems.forEach { (name, value) -> this[name] = value }
        }
        resources.styleIn(systemStyle.name, "", parent) { }
        systemSplashStyles.add(systemStyle)
    }
}

private fun systemSplashStyleName(iconKey: String) =
    "${BrandingResource.SYSTEM_SPLASH_STYLE.resourceName}_$iconKey"

/** Copies an optional dedicated settings icon, otherwise uses that preset's launcher at runtime. */
private fun PatchRuntime.copyRvxSettingsIcons(config: CustomBrandingConfig) {
    fun copy(sourceIconKey: String, targetIconKey: String) {
        val targetResourceName = IconResource.RVX_SETTINGS.named(targetIconKey)
        val source = bundledResourceOrNull(
            "${config.resourceRoot}/branding/$sourceIconKey/settings",
            "drawable/${config.settingsIconFileName}.xml",
        )
        if (source == null) addRvxSettingsIconFallback(targetResourceName)
        else addResourceFile("drawable", targetResourceName, "xml", source)
    }

    copy(config.originalSettingsIconKey, "original")
    config.icons.forEach { icon -> copy(icon.key, icon.key) }
}

/** Adds the runtime wrapper used when a launcher is the only available branding icon. */
private fun PatchRuntime.addRvxSettingsIconFallback(resourceName: String) =
    addResourceFile("drawable", resourceName, "xml", drawableOfClass(RVX_SETTINGS_ICON_FALLBACK_DRAWABLE_CLASS))

private fun drawableOfClass(drawableClass: String) =
    """<?xml version="1.0" encoding="utf-8"?>
        <drawable xmlns:android="http://schemas.android.com/apk/res/android"
            class="$drawableClass" />
    """.trimIndent().encodeToByteArray()

/**
 * Preserves the currently selected static Music settings icon as a fallback, then replaces its
 * public resource with a drawable that resolves the in-app branding choice at inflation time.
 */
fun PatchRuntime.installDynamicRvxSettingsIcon(settingsIconFileName: String) {
    if (!resources.exists("drawable", settingsIconFileName)) return
    val drawableClass =
        $$"app.morphe.extension.shared.patches.CustomBrandingPatch$RvxSettingsIconDrawable"
    if (resources.xml("drawable", settingsIconFileName).use { it.root["class"] == drawableClass }) return

    copyResourceFile("drawable", settingsIconFileName, "revanced_rvx_settings_icon_fallback")
    addResourceFile("drawable", settingsIconFileName, "xml", drawableOfClass(drawableClass))
}

/** Installs the Cairo RVX row used by both dynamic branding and static visual-icon fallbacks. */
fun PatchRuntime.installYouTubeRvxSettingsIconLayout() {
    if (!resources.exists("drawable", "revanced_settings_key_icon")) return

    copyResourceFile("drawable", "revanced_settings_key_icon", "revanced_settings_cairo_key_icon")
    resources.editXml("drawable", "revanced_settings_cairo_key_icon") {
        findByTag("group").forEach { group ->
            group["android:scaleX"] = "0.6"
            group["android:scaleY"] = "0.6"
        }
    }

    addResourceFile(
        "drawable",
        "revanced_circle_mask",
        "xml",
        """<?xml version="1.0" encoding="utf-8"?>
            <shape xmlns:android="http://schemas.android.com/apk/res/android"
                android:shape="oval">
                <solid android:color="#00000000" />
            </shape>
        """.trimIndent().encodeToByteArray(),
    )
    resources.addId("revanced_custom_icon")
    addResourceFile(
        "layout",
        "revanced_preference_with_icon",
        "xml",
        $$"""<?xml version="1.0" encoding="utf-8"?>
            <LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
                android:orientation="horizontal"
                android:layout_width="fill_parent"
                android:layout_height="wrap_content"
                android:minHeight="54.0dp">
                <view
                    class="app.morphe.extension.youtube.patches.general.FixPreferenceIconPatch$RvxSettingsIconView"
                    android:id="@id/revanced_custom_icon"
                    android:layout_width="48dp"
                    android:layout_height="48dp"
                    android:layout_gravity="center|end"
                    android:layout_marginHorizontal="6.0dp"
                    android:contentDescription="@null"
                    android:scaleType="fitCenter"
                    android:background="@drawable/revanced_circle_mask"
                    android:clipToOutline="true"
                    android:src="@drawable/revanced_settings_cairo_key_icon" />
                <TextView
                    android:id="@android:id/title"
                    android:layout_width="fill_parent"
                    android:layout_height="wrap_content"
                    android:layout_gravity="center_vertical"
                    android:gravity="center"
                    android:textAlignment="viewStart"
                    android:textColor="?attr/ytTextPrimary"
                    android:textSize="@dimen/medium_font_size" />
            </LinearLayout>
        """.trimIndent().encodeToByteArray(),
    )

    if (!resources.exists("xml", "settings_fragment_cairo")) return
    resources.editXml("xml", "settings_fragment_cairo") {
        root.descendants()
            .filter { preferenceKey(it) == "revanced_settings_key" }
            .forEach { preference ->
                preference["android:icon"] = "@drawable/revanced_settings_cairo_key_icon"
                preference["android:layout"] = "@layout/revanced_preference_with_icon"
            }
    }
}

// endregion

// region resource helpers

/** Adds `<directory>/<name>.<extension>`, typed and qualified by its directory, such as `mipmap-xxhdpi`. */
private fun PatchRuntime.addResourceFile(directory: String, name: String, extension: String, data: ByteArray) {
    resources.addFile(
        directory.substringBefore('-'),
        name,
        "res/$directory/$name.$extension",
        data,
        directory.substringAfter('-', ""),
    )
}

private fun PatchRuntime.copyBundledResource(
    sourceDirectory: String,
    directory: String,
    sourceName: String,
    targetName: String,
) = addResourceFile(directory, targetName, "png", bundledResource(sourceDirectory, "$directory/$sourceName.png"))

/** Adds resource [copy] of [type] with the compiled file of resource [source]. */
private fun PatchRuntime.copyResourceFile(type: String, source: String, copy: String) {
    val path = "res/$type/$copy.xml"
    files.write(path, requireNotNull(files.read(resources.path(type, source))))
    resources.addFile(type, copy, path)
}

/** The key of a preference, whether it is written as text or as a string resource. */
private fun PatchRuntime.preferenceKey(preference: XmlElement): String? =
    preference["android:key"]?.let { key -> resourceRef(key)?.let { resources.getString(it) } ?: key }


/** [normalizeNotificationIcon] on vector XML text, or null when the drawable is left intact. */
private fun normalizedNotificationIcon(xml: ByteArray): ByteArray? {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml.inputStream())
    if (!normalizeNotificationIcon(document)) return null
    return StringWriter().also {
        TransformerFactory.newInstance().newTransformer().transform(DOMSource(document), StreamResult(it))
    }.toString().encodeToByteArray()
}

private fun PatchRuntime.findOriginalAppName(config: CustomBrandingConfig): String =
    config.applicationNameKeys.firstNotNullOfOrNull { key ->
        resources.getString(key)?.takeIf { it.isNotBlank() && !it.startsWith("@string/") }
    } ?: config.originalNameFallback

private fun PatchRuntime.addBrandingResources(
    config: CustomBrandingConfig,
    originalName: String,
    customName: String?,
    hasCustomIcon: Boolean,
    defaultIcon: String,
) {
    val nameLabels = nameLabels(config, customName)
    val iconEntries = iconEntries(config, hasCustomIcon)

    resources.addString(BrandingResource.ORIGINAL_APP_NAME.resourceName, originalName)
    // Keep the generated defaults aligned with YouTubeSharedSettings. A value equal to a
    // Setting's default is intentionally removed from SharedPreferences, so these defaults
    // must not be a different, patch-time-only value or the next launch would undo the user's
    // selection.
    resources.addString(BrandingResource.CUSTOM_APP_NAME.resourceName, customName ?: originalName)
    resources.addString(BrandingResource.DEFAULT_ICON.resourceName, defaultIcon)
    resources.addString(BrandingResource.DEFAULT_NAME_INDEX.resourceName, defaultNameIndex(config, customName).toString())
    resources.addString(BrandingResource.MAIN_ACTIVITY.resourceName, config.mainActivityName)
    resources.addString(BrandingResource.ORIGINAL_LAUNCHER.resourceName, config.originalLauncherIconName)
    config.applicationNameKeys.forEach { key -> resources.addString(key, originalName) }

    resources.setStringArray("revanced_custom_branding_name_entries", nameLabels)
    resources.setStringArray("revanced_custom_branding_name_entry_values", nameLabels.indices.map { (it + 1).toString() })
    resources.setStringArray("revanced_custom_branding_icon_entries", iconEntries.map { it.label })
    resources.setStringArray("revanced_custom_branding_icon_entry_values", iconEntries.map { it.key })
}

private fun iconResourceName(
    config: CustomBrandingConfig,
    icon: BrandingIcon,
) = if (icon.hasLauncherResource) {
    IconResource.LAUNCHER.named(icon.key)
} else {
    config.originalLauncherIconName
}

private fun nameResourceName(index: Int, originalName: String, labels: List<String>) =
    if (index == 1) originalName else labels[index - 1]

// endregion
