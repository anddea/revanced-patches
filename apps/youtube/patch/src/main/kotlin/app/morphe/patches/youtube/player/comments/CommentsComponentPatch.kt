/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.player.comments

import app.morphe.extension.youtube.patches.components.bindings.CommentsFilter
import app.morphe.extension.youtube.patches.player.bindings.PlayerPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.beforeReturnsFallenInto
import app.morphe.patches.shared.comments.commentsPanelPatch
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.shared.spans.addSpanFilter
import app.morphe.patches.shared.spans.inclusiveSpanPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.componentlist.hookElementList
import app.morphe.patches.youtube.utils.componentlist.lazilyConvertedElementHookPatch
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.extension.Constants.SPANS_PATH
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_COMMENTS_COMPONENTS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.reserveLocal

private const val COMMENTS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/CommentsFilter;"
private const val SEARCH_LINKS_FILTER_CLASS_DESCRIPTOR =
    "$SPANS_PATH/SearchLinksFilter;"

private val rows = SettingsRows()

@Suppress("unused")
val commentsComponentPatch = patch(HIDE_COMMENTS_COMPONENTS.title) {
    description(HIDE_COMMENTS_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        morpheOrderPatch,
        settingsPatch,
        inclusiveSpanPatch,
        lithoFilterPatch,
        lithoLayoutPatch,
        elementProtoParserHookPatch,
        lazilyConvertedElementHookPatch,
        playerTypeHookPatch,
        sharedResourceIdPatch,
        commentsPanelPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {

        // region patch for emoji picker button in shorts

        ShortsLiveStreamEmojiPickerOpacityFingerprint.beforeReturnsFallenInto { picker ->
            PlayerPatch.changeEmojiPickerOpacity(checkNotNull(picker))
        }

        ShortsLiveStreamEmojiPickerOnClickListenerFingerprint.point { literal(126326492L) }
            .next { opcode(Opcode.INVOKE_DIRECT) }
            .callee()
            .point { opcode(Opcode.IF_EQZ) }
            .captureAs("onClickListener", "Ljava/lang/Object;")
            .before {
                capture("onClickListener").assign(PlayerPatch.disableEmojiPickerOnClickListener(capture("onClickListener")))
            }

        // endregion

        // region hide category bar in comments

        addInMorpheOrder(PanelSubheaderFingerprint, CommentsFilter.hideInComments, prepends = true) {
            PanelSubheaderFingerprint.points { invokeVirtual { name("removeAllViews") } }.all.last()
                .next { invokeVirtual { name("setVisibility") } }
                .captureArgumentAs("subheader", 0)
                .after { CommentsFilter.hideInComments(capture("subheader")) }
        }

        // endregion

        // region hide guidelines sheet shown before commenting

        val tag = EntityMutationPayloadFingerprint.reserveLocal("tag", Type.Int)
        EntityMutationPayloadFingerprint.point { opcode(Opcode.MOVE_RESULT) }
            .captureAs("tag")
            .after { local(tag).assign(capture("tag")) }
        EntityMutationPayloadFingerprint.after { returnValue(CommentsFilter.hideGuidelinesSheet(local(tag), result)) }

        // endregion

        addSpanFilter(SEARCH_LINKS_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(COMMENTS_FILTER_CLASS_DESCRIPTOR)
        hookElement(CommentsFilter.onCommentsLoaded)
        hookElementList(PlayerPatch.sanitizeCommentsCategoryBar)

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: PLAYER",
                "SETTINGS: HIDE_COMMENTS_COMPONENTS"
            )
        )
        HIDE_COMMENTS_COMPONENTS.markIncluded()

        // endregion

    }
}
