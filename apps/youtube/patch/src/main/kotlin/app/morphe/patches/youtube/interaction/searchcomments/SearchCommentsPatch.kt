/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/3942
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.youtube.interaction.searchcomments

import app.morphe.extension.youtube.patches.components.bindings.CommentsSearchFilter
import app.morphe.extension.youtube.patches.components.bindings.SectionListAccess
import app.morphe.patches.shared.copyResources
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.mapping.resourceMappingPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.engagement.engagementPanelHookPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.SEARCH_COMMENTS
import app.morphe.patches.youtube.utils.playservice.is_19_25_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_05_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.field
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

internal val searchCommentsResourcesPatch = patch {
    execute {
        resources.copyResources(
            "searchcomments",
            "drawable",
            "revanced_search_comments_button.xml",
            "revanced_search_comments_button_active.xml",
            "revanced_search_comments_button_bold.xml",
            "revanced_search_comments_button_active_bold.xml"
        )
    }
}

@Suppress("unused")
val searchCommentsPatch = patch(SEARCH_COMMENTS.title) {
    description(SEARCH_COMMENTS.summary)
    dependsOn(
        sharedExtensionPatch,
        resourceMappingPatch,
        settingsPatch,
        lithoFilterPatch,
        engagementPanelHookPatch,
        videoInformationPatch,
        versionCheckPatch,
        searchCommentsResourcesPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        if (!is_19_25_or_greater) {
            log.warn("\"Search comments\" is not supported in this version. Use YouTube 19.28 or greater.")
            return@execute
        }

        rows.addPreference(arrayOf("PREFERENCE_SCREEN: GENERAL", "SETTINGS: SEARCH_COMMENTS"))
        SEARCH_COMMENTS.markIncluded()

        addLithoFilter(CommentsSearchFilter.descriptor)

        // Lavin: every panel binds its close button, including Shorts without a subheader.
        PanelSubheaderCloseButtonLookup.next { opcode(Opcode.MOVE_RESULT_OBJECT) }
            .captureAs("closeButton", "Landroid/view/View;")
            .after { CommentsSearchFilter.onPanelHeaderBound(capture("closeButton")) }

        // The comments are reloaded after a search, as when the sort order is changed,
        // so the search applies to all of them.
        val reloadContinuationType = SectionListRefreshFingerprintMatch0.field()
        val hasContinuation = SectionListRefreshFingerprintMatch1.instruction.methodRef!!
        val reload = SectionListRefreshFingerprintMatch4.instruction.methodRef!!
        val sectionListClass = SectionListControllerFingerprint.owner

        if (is_20_05_or_greater) {
            val listViewField = SectionListControllerConstructorFingerprintMatch0.field()
            SectionListAccess.listView.implement {
                returnValue(param(0).cast(sectionListClass).field(listViewField))
            }
        } else {
            SectionListAccess.listView.implement {
                returnValue(param(0).cast(sectionListClass).call(SectionListViewFingerprint))
            }
        }

        SectionListAccess.reload.implement {
            val sectionList = param(0).cast(sectionListClass)
            whenTrue(
                sectionList.callVirtual(
                    hasContinuation.definingClass,
                    hasContinuation.name,
                    hasContinuation.proto,
                    staticField(reloadContinuationType),
                )
            ) {
                sectionList.callVirtual(reload.definingClass, reload.name, reload.proto)
                returnTrue()
            }
            returnFalse()
        }

        (if (is_20_05_or_greater) SectionListControllerConstructorFingerprintMatch1
        else SectionListLegacyConstructorFingerprintMatch0).all.last().before {
            CommentsSearchFilter.onSectionListCreated(thisObject)
        }
    }
}
