/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2269
 * https://github.com/MorpheApp/morphe-patches/pull/3033
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.layout.lyrics

import app.morphe.extension.music.patches.lyrics.bindings.DeviceLyricsTab
import app.morphe.extension.music.patches.lyrics.bindings.LockScreenLyrics
import app.morphe.extension.music.patches.lyrics.bindings.LyricsBridge
import app.morphe.extension.music.patches.lyrics.bindings.LyricsPanelInstaller
import app.morphe.extension.music.patches.lyrics.bindings.LyricsPatch
import app.morphe.extension.music.patches.lyrics.bindings.MiniPlayerLyrics
import app.morphe.extension.music.settings.LyricsSettings
import app.morphe.extension.music.settings.MusicSettingsStrings
import app.morphe.extension.music.settings.preference.bindings.LyricsAbout
import app.morphe.extension.music.settings.preference.bindings.LyricsClearCache
import app.morphe.patches.music.MusicPatchStrings
import app.morphe.patches.music.interaction.crossfade.PauseVideoFingerprint
import app.morphe.patches.music.interaction.crossfade.PlayVideoFingerprint
import app.morphe.patches.music.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE_MUSIC_THIRD_PARTY_LYRICS
import app.morphe.patches.music.utils.extension.sharedExtensionPatch
import app.morphe.patches.music.utils.litho.lithoFilterPatch
import app.morphe.patches.music.utils.patch.PatchList.THIRD_PARTY_LYRICS
import app.morphe.patches.music.utils.playservice.is_9_00_or_greater
import app.morphe.patches.music.utils.playservice.versionCheckPatch
import app.morphe.patches.music.utils.settings.CategoryType
import app.morphe.patches.music.utils.settings.SettingsRows
import app.morphe.patches.music.utils.settings.musicSettings
import app.morphe.patches.music.utils.settings.settingsPatch
import app.morphe.patches.music.video.information.videoInformationPatch
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.misc.media.MediaSessionSetMetadataFingerprintMatch0
import app.morphe.patches.shared.misc.media.MediaSessionSetPlaybackStateFingerprintMatch0
import app.morphe.patches.shared.misc.media.hookMediaSessionArgument
import app.morphe.patches.shared.morpheOrderPatch
import app.reseam.patch.PatchRuntime
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.isSet
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.typeRef
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.StringRef
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onSummary

private const val LYRICS_PANEL_FILTER =
    "Lapp/morphe/extension/music/patches/components/LyricsPanelFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val lyricsPatch = patch(THIRD_PARTY_LYRICS.title) {
    description(THIRD_PARTY_LYRICS.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        lithoFilterPatch,
        videoInformationPatch,
        versionCheckPatch,        morpheOrderPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE_MUSIC_THIRD_PARTY_LYRICS)

    settings(musicSettings) { rows.sections() }

    execute {
        // The copy, romanize, and jump-to-current buttons need their icons whether or not the patches
        // that own these resources are applied.
        resources.copyResources(
            "music/lyrics",
            "drawable",
            "revanced_yt_copy_bold.xml",
            "revanced_yt_romanize.xml",
            "revanced_yt_crosshair.xml",
        )

        if (!is_9_00_or_greater) {
            log.warn("Third-party lyrics is not supported in this version. Use YouTube Music 9.00.00 or later.")
            return@execute
        }

        THIRD_PARTY_LYRICS.markIncluded()

        addLyricsPreferences()
        onAction(LyricsSettings.lyricsClearCache) { LyricsClearCache.show(activity) }
        onSummary(LyricsSettings.lyricsClearCache) { returnValue(LyricsClearCache.summary()) }
        onSummary(LyricsSettings.lyricsAbout) { returnValue(LyricsAbout.summary()) }

        // The panel content is built by Elements, so there is no view to hook. The timed
        // lyrics component is the earliest signal that the opened panel is the lyrics one.
        addLithoFilter(LYRICS_PANEL_FILTER)

        // The app builds the watch next response of device files itself, with only a Songs tab,
        // so there is no lyrics tab to show the panel in. A lyrics tab is added to that response,
        // and the page of the tab is replaced with one that only holds the panel.
        val tabRendererType = requireNotNull(SideloadedWatchNextResponseFingerprintMatch1.instruction.typeRef)
        val tabType = SideloadedWatchNextResponseFingerprintMatch4.field().owner
        val messageType = requireNotNull(requireNotNull(bytecode.findClass(tabType)).superclass)
        val tabDefaultInstance = SideloadedWatchNextResponseFingerprint.point {
            opcode(Opcode.SGET_OBJECT)
            field { owner(tabType); type(tabType) }
        }.field()

        // Only the Songs tab is added, in either of the paths that build the response.
        val addTabCalls = SideloadedWatchNextResponseFingerprint.points { invoke { params(tabType); returns("V") } }
        val addTabMethod = requireNotNull(addTabCalls.all.last().instruction.methodRef)
        addTabCalls.forEach {
            captureArgumentAs("tabsBuilder", 0).after { DeviceLyricsTab.addTab(capture("tabsBuilder")) }
        }

        LyricsBridge.defaultTab.implement { returnValue(staticField(tabDefaultInstance)) }
        LyricsBridge.parseTab.implement {
            returnValue(
                callStatic(messageType, "parseFrom", "($messageType[B)$messageType", param(0).cast(messageType), param(1))
            )
        }
        LyricsBridge.appendTab.implement {
            param(0).cast(addTabMethod.definingClass).callVirtual(
                addTabMethod.definingClass,
                addTabMethod.name,
                addTabMethod.proto,
                param(1).cast(tabType),
            )
            returnVoid()
        }

        val tabbedViewField = TabControllerAddTabFingerprintMatch1.field()
        val tabModelType = TabControllerAddTabFingerprint.parameterTypes.first()
        val tabRendererField = tabModelConstructorFingerprintMatch0(tabModelType, tabRendererType).field()

        TabControllerAddTabFingerprint.before {
            param(2).assign(
                DeviceLyricsTab.onAddTab(thisObject.field(tabbedViewField), thisObject, param(0), param(2))
            )
        }

        // Like the app, only check the tab renderer for null before casting it.
        LyricsBridge.serializeTabRenderer.implement {
            val renderer = param(0).cast(tabModelType).field(tabRendererField)
            whenNull(renderer) { returnNull() }
            returnValue(renderer.cast(tabRendererType).callVirtual(tabRendererType, "toByteArray", "()[B"))
        }

        LyricsBridge.removeTab.implement {
            param(0).cast(TabControllerRemoveTabFingerprint.owner)
                .call(TabControllerRemoveTabFingerprint, param(1).cast(tabModelType))
            returnVoid()
        }

        // Some accounts get lyrics as a player tab instead of an engagement panel. A tab page can
        // be built long before it is selected, so the litho filter alone can't install the panel.
        TabbedViewTabSelectedFingerprint.before { LyricsPanelInstaller.onTabSelected(thisObject) }

        // Some accounts get the panel without a heading, and then nothing in the view tree
        // tells the lyrics panel from the other panels sharing the same container. The panel
        // the app itself put in the container is what tells them apart. Panels with a
        // heading do not need this, so a miss here leaves the rest of the patch working.
        val engagementPanelType = runCatching { hookEngagementPanelChanged() }.onFailure {
            log.warn(
                "Engagement panel controller not found, a lyrics panel shown without a " +
                    "heading will not be used: ${it.message}"
            )
        }.getOrNull()

        // The panel identifier says which panel this is in any language, and with or without
        // a heading. The app reads it with a static helper taking the panel renderer, and the
        // panel hands out its renderer through the only method of the panel type that takes
        // nothing and returns that type.
        if (engagementPanelType != null) {
            val identifierHelper = requireNotNull(PanelIdentifierFingerprintMatch0.instruction.methodRef)
            val rendererType = identifierHelper.parameterTypes.single()
            val panelClass = requireNotNull(bytecode.findClass(engagementPanelType))
            val rendererGetter = panelClass.methods.single { method ->
                method.parameterTypes.isEmpty() && method.returnType == rendererType
            }

            LyricsBridge.panelIdentifier.implement {
                val panel = param(0).cast(engagementPanelType)
                val renderer = if (panelClass.isInterface) {
                    panel.callInterface(rendererGetter.owner, rendererGetter.name, rendererGetter.proto)
                } else {
                    panel.callVirtual(rendererGetter.owner, rendererGetter.name, rendererGetter.proto)
                }
                whenNull(renderer) { returnNull() }
                returnValue(
                    callStatic(identifierHelper.definingClass, identifierHelper.name, identifierHelper.proto, renderer)
                )
            }
        } else {
            LyricsBridge.panelIdentifier.implement { returnNull() }
        }

        MediaSessionSetMetadataFingerprintMatch0.hookMediaSessionArgument(LyricsPatch.onSetMetadata)
        MediaSessionSetMetadataFingerprintMatch0
            .hookMediaSessionArgument(MiniPlayerLyrics.onMediaSessionSetMetadata, withSession = true)
        MediaSessionSetMetadataFingerprintMatch0
            .hookMediaSessionArgument(LockScreenLyrics.onMediaSessionSetMetadata, withSession = true)

        MediaSessionSetPlaybackStateFingerprintMatch0.hookMediaSessionArgument(LyricsPatch.onSetPlaybackState)

        PauseVideoFingerprint.before { LyricsPatch.onPauseVideo() }
        PlayVideoFingerprint.before { LyricsPatch.onPlayVideo() }
    }
}

/**
 * Hooks the method of the engagement panel controller that assigns the panel it shows, and
 * returns the panel type.
 */
private fun PatchRuntime.hookEngagementPanelChanged(): String {
    val controller = EngagementPanelControllerFingerprint.classDef
    val controllerType = controller.descriptor

    // Only instance fields the controller reassigns can hold the panel it shows,
    // and leaving the primitive ones out keeps flags from matching as a type.
    val panelFieldTypes = controller.instanceFields.filter { field ->
        field.fieldType.startsWith("L") && !AccessFlags.FINAL.isSet(field.accessFlags)
    }.mapTo(mutableSetOf()) { it.fieldType }

    // The only method taking that type along with a flag is the one that assigns it.
    val setCurrentPanel = controller.methods.single { method ->
        method.returnType == "V" &&
            method.parameterTypes.size == 2 &&
            method.parameterTypes[1] == "Z" &&
            method.parameterTypes[0] in panelFieldTypes
    }
    val panelType = setCurrentPanel.parameterTypes.first()

    // Hooked after the assignment, because the argument is cleared to null
    // before it when the panel is being closed rather than shown. The panel
    // is also handed to other objects here, so the owner is checked too.
    methodTarget("setCurrentPanel") { setCurrentPanel }
        .point {
            opcode(Opcode.IPUT_OBJECT)
            field { owner(controllerType); type(panelType) }
        }
        .captureArgumentAs("panel", 1)
        .after { LyricsPanelInstaller.onEngagementPanelChanged(capture("panel")) }

    return panelType
}

/** Adds the settings in the upstream section order. */
private fun addLyricsPreferences() {
    fun add(section: StringRef?, vararg keys: String) =
        keys.forEach { rows.add(CategoryType.LYRICS, "revanced_music_lyrics_$it", section) }

    add(null, "enabled", "word_smooth_sweep", "relax_scroll", "blur_inactive", "duet_opposite_side")
    add(
        MusicPatchStrings.lyricsSectionService,
        "source_dialog", "source_advice", "translation_provider_dialog", "translation_language_dialog",
        "romanization_provider_dialog", "romanize_language_dialog", "allow_transliteration", "clear_cache",
    )
    // RVX edits these from the provider lists and the AI section switch, not from rows of their own.
    rows.store(
        LyricsSettings.lyricsQuicklrcEnabled,
        LyricsSettings.lyricsTranscribeKey,
        LyricsSettings.lyricsCaptionCookies,
        LyricsSettings.appleMusicToken,
        LyricsSettings.spotifyToken,
        LyricsSettings.deezerArl,
        LyricsSettings.musixmatchToken,
        LyricsSettings.lyricsDeeplApiKey,
        LyricsSettings.lyricsAiBaseUrl,
        LyricsSettings.lyricsAiApiToken,
        LyricsSettings.lyricsAiModel,
        LyricsSettings.lyricsAiReasoningEffort,
        LyricsSettings.lyricsAiExtraBody,
        LyricsSettings.lyricsAiExtraHeaders,
        LyricsSettings.lyricsAiTranslationPrompt,
        LyricsSettings.lyricsAiRomanizationPrompt,
        LyricsSettings.lyricsAiRubyPrompt,
        LyricsSettings.lyricsAiSectionPrompt,
        LyricsSettings.lyricsRimeCustomDicts,
        LyricsSettings.lyricsRubyLanguage,
    )
    add(
        MusicPatchStrings.lyricsSectionDisplay,
        "text_size", "word_sync", "spring_scroll", "gap_dots",
        "focus_spotlight", "line_scale", "split_background", "show_section",
        "use_ai_section", "hide_played", "hide_unplayed", "hide_info",
        "force_capitalize", "strip_trailing_punctuation", "han_form", "swap_trans_roma",
        "force_center",
    )
    add(
        MusicPatchStrings.lyricsSectionPanel,
        "tap_to_seek", "keep_screen_on", "dynamic_background", "dynamic_background_animated",
        "show_copy_button", "show_refresh_button", "show_translate_button", "show_romanize_button",
        "show_current_button",
    )
    add(
        MusicPatchStrings.lyricsSectionSync,
        "offset_ms", "sb_matching", "miniplayer", "mediasession",
        "mini_track_format_dialog", "mini_encapsulation", "mini_char_limit_dialog", "mini_instrumental",
        "mini_next_offset_ms",
    )
    rows.store(
        LyricsSettings.lyricsMiniTrackFormat,
        LyricsSettings.lyricsMiniArtistMinMs,
        LyricsSettings.lyricsMiniArtistMaxMs,
        LyricsSettings.lyricsMiniCharLimit,
        LyricsSettings.lyricsMiniArtistCharLimit,
        LyricsSettings.lyricsMiniFullWidthMultiplier,
    )
    add(MusicPatchStrings.lyricsSectionFilters, "custom_regex", "text_filter", "credit_line_regex")
    add(MusicSettingsStrings.sectionAboutTitle, "about")
}
