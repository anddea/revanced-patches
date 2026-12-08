/*
 * Portions of this file are ported from Morphe:
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions of this file are modified by anddea:
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * Original hard forked code:
 * https://github.com/ReVanced/revanced-patches/commit/724e6d61b2ecd868c1a9a37d465a688e83a74799
 *
 * See the included NOTICE file for GPLv3 §7(b) and §7(c) terms that apply to Morphe contributions.
 *
 * Modified by lavinhoque33, 2026-10-21.
 * Compatibility adaptations from lavinhoque33; modified for Reseam, 2026-12-03.
 */

package app.morphe.patches.youtube.feed.components

import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.extension.youtube.patches.components.bindings.FeedComponentsFilter
import app.morphe.extension.youtube.patches.feed.bindings.ChannelTabs
import app.morphe.extension.youtube.patches.feed.bindings.FeedCardBackgroundPatch
import app.morphe.extension.youtube.patches.feed.bindings.FeedPatch
import app.morphe.extension.youtube.settings.AisListSettings
import app.morphe.extension.youtube.settings.FeedCarouselShelfSettings
import app.morphe.extension.youtube.settings.preference.bindings.AiSListStats
import app.morphe.patches.shared.litho.addLithoFilter
import app.morphe.patches.shared.mainactivity.onCreateMethod
import app.morphe.patches.shared.overrideLiteralResult
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.engagement.engagementPanelHookPatch
import app.morphe.patches.youtube.utils.extension.Constants.COMPONENTS_PATH
import app.morphe.patches.youtube.utils.litho.lithoFilterPatch
import app.morphe.patches.youtube.utils.mainactivity.mainActivityResolvePatch
import app.morphe.patches.youtube.utils.navigation.addBrowseIdHook
import app.morphe.patches.youtube.utils.navigation.addSearchResultsHook
import app.morphe.patches.youtube.utils.navigation.browseIdHookPatch
import app.morphe.patches.youtube.utils.navigation.navigationBarHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.HIDE_FEED_COMPONENTS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_20_02_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_10_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_26_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_28_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_13_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.proto.elementProtoParserHookPatch
import app.morphe.patches.youtube.utils.proto.hookElement
import app.morphe.patches.youtube.utils.resourceid.bar
import app.morphe.patches.youtube.utils.resourceid.captionToggleContainer
import app.morphe.patches.youtube.utils.resourceid.channelListSubMenu
import app.morphe.patches.youtube.utils.resourceid.contentPill
import app.morphe.patches.youtube.utils.resourceid.horizontalCardList
import app.morphe.patches.youtube.utils.resourceid.relatedChipCloudMargin
import app.morphe.patches.youtube.utils.resourceid.sharedResourceIdPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.ExtMethod
import app.reseam.patch.MethodTarget
import app.reseam.patch.after
import app.morphe.patches.youtube.utils.playservice.is_21_41_or_greater
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.parameterTypes
import app.reseam.patch.dex.returnType
import app.reseam.patch.dex.typeRef
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.onAction
import app.reseam.patch.settings.onSummary

private const val FEED_COMPONENTS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/FeedComponentsFilter;"
private const val FEED_VIDEO_VIEWS_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/FeedVideoViewsFilter;"
private const val KEYWORD_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/KeywordContentFilter;"
private const val AISLIST_FILTER_CLASS_DESCRIPTOR =
    "$COMPONENTS_PATH/AiSListFilter;"

private val rows = SettingsRows()

/** Morphe's `injectLiteralInstructionViewCall`: hands [hook] the view found with [literal]. */
private fun MethodTarget.hookLiteralView(literal: Long, hook: ExtMethod) =
    point { literal(literal) }.next { opcode(Opcode.MOVE_RESULT_OBJECT) }.captureAs("view").after {
        call(hook, capture("view"))
    }

@Suppress("unused")
val feedComponentsPatch = patch(HIDE_FEED_COMPONENTS.title) {
    description(HIDE_FEED_COMPONENTS.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        mainActivityResolvePatch,
        navigationBarHookPatch,
        browseIdHookPatch,
        playerTypeHookPatch,
        sharedResourceIdPatch,
        settingsPatch,
        elementProtoParserHookPatch,
        engagementPanelHookPatch,
        lithoFilterPatch,
        versionCheckPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        hookElement(FeedComponentsFilter.hidePageHeaderButtons)
        hookElement(FeedCardBackgroundPatch.normalizeCardBackground)


        // region patch for hide carousel shelf, subscriptions channel section, latest videos button

        listOf(
            // carousel shelf, only used to tablet layout.
            Triple(breakingNewsFingerprint, FeedPatch.hideBreakingNewsShelf, horizontalCardList),
            // subscriptions channel section.
            Triple(channelListSubMenuFingerprint, FeedPatch.hideSubscriptionsChannelSectionView, channelListSubMenu),
            // latest videos button
            Triple(contentPillFingerprint, FeedPatch.hideLatestVideosButton, contentPill),
            Triple(latestVideosButtonFingerprint, FeedPatch.hideLatestVideosButton, bar),
        ).forEach { (fingerprint, hook, literal) ->
            fingerprint.hookLiteralView(literal, hook)
        }

        // endregion

        // region patch for hide caption button

        val captionsButton = if (!is_21_13_or_greater) {
            captionsButtonSyntheticFingerprint.hookLiteralView(
                captionToggleContainer,
                FeedPatch.hideCaptionsButtonContainer,
            )
            captionsButtonFingerprint.point { literal(captionToggleContainer) }.previous { opcode(Opcode.IF_EQZ) }
        } else {
            ModernCaptionsButtonSyntheticFingerprintMatch1.captureAs("container").after {
                FeedPatch.hideCaptionsButtonContainer(capture("container"))
            }
            ModernCaptionsButtonFingerprintMatch0
        }
        captionsButton.captureAs("captionsButton", "Landroid/view/View;").before {
            capture("captionsButton").assign(FeedPatch.hideCaptionsButton(capture("captionsButton")))
        }

        // endregion

        // region patch for hide floating button

        if (!is_20_28_or_greater) {
            val floatingButton = onCreateMethod.point { string("fab") }.captureAs("fab")
                .next { invokeDirect { name("<init>") } }
            val afterFloatingButton = floatingButton.next { opcode(Opcode.CONST_STRING) }
            floatingButton.before {
                capture("fab").assign(FeedPatch.hideFloatingButton(capture("fab")))
                whenNull(capture("fab")) { jumpTo(afterFloatingButton) }
            }
        } else {
            method("hideFloatingButtonFingerprint") {
                name("<clinit>")
                returns("V")
                params()
                strings("fab")
            }.point { string("fab") }
                .captureAs("fab")
                .next { string("initFloatingActionButton") }
                .before { capture("fab").assign(FeedPatch.hideFloatingButton(capture("fab"))) }
        }

        // endregion

        // region patch for hide subscriptions channel section for tablet

        // Integrated as a litho component since YouTube 20.02.
        if (!is_20_02_or_greater) {
            arrayOf(
                channelListSubMenuTabletFingerprint,
                channelListSubMenuTabletSyntheticFingerprint
            ).forEach { fingerprint ->
                fingerprint.before {
                    whenTrue(FeedPatch.hideSubscriptionsChannelSection()) { returnVoid() }
                }
            }
        }

        // endregion

        // region patch for hide category bar

        filterBarHeightFingerprintMatch3.captureAs("height", "I").before {
            capture("height").assign(FeedPatch.hideCategoryBarInFeed(capture("height")))
        }

        searchResultsChipBarFingerprintMatch4.previous { opcode(Opcode.MOVE_RESULT) }.captureAs("height").after {
            capture("height").assign(FeedPatch.hideCategoryBarInSearch(capture("height")))
        }

        relatedChipCloudFingerprint.hookLiteralView(relatedChipCloudMargin, FeedPatch.hideCategoryBarInRelatedVideos)

        if (is_20_10_or_greater) {
            relatedChipCloudFingerprint.point { invokeVirtual { name("setMinimumHeight") } }
                .captureArgumentAs("height", 1)
                .before { capture("height").assign(FeedPatch.hideCategoryBarInRelatedVideosHeight(capture("height"))) }

            relatedChipCloudFingerprint.point { literal(45682279L) }.overrideLiteralResult {
                FeedPatch.hideCategoryBarInRelatedVideosFlag(it)
            }
        }

        // endregion

        // region patch for hide mix playlists

        val emptyComponent = if (is_21_41_or_greater) ParseElementFromBufferModernEmpty
            else ParseElementFromBufferFingerprintMatch4
        val emptyComponentField = emptyComponent.next { opcode(Opcode.IGET_OBJECT) }.field()
        val filterMix: app.reseam.patch.CodeScope.() -> Unit = {
            whenTrue(FeedComponentsFilter.filterMixPlaylists(param(2))) {
                returnValue(call(emptyComponent.callee(), param(0)).field(emptyComponentField))
            }
        }
        if (is_21_41_or_greater) ParseElementFromBufferModernFingerprint.before(filterMix)
        else ParseElementFromBufferFingerprintMatch0.before(filterMix)

        // endregion

        // region patch for hide show more button

        showMoreButtonFingerprint.after { FeedPatch.hideShowMoreButton(result) }

        // endregion

        // region patch for hide channel tab

        channelTabRendererFingerprintMatch1.captureArgumentAs("selectedIndex", 1).before {
            capture("selectedIndex").assign(FeedPatch.getChannelTabSelectedIndex(capture("selectedIndex")))
        }

        // Hidden channel tabs are removed from the tab list once it is filled, before its tabs are built.
        val channelTab = channelTabRendererFingerprint.point {
            invokeInterface { owner("Ljava/util/Iterator;"); name("next") }
        }.next { opcode(Opcode.CHECK_CAST) }
        val channelTabClass = checkNotNull(channelTab.instruction.typeRef)
        val channelTabRenderer = channelTab.next {
            opcode(Opcode.IGET_OBJECT)
            field { owner(channelTabClass) }
        }.field()

        // 21.39: the 4-parameter tab builder no longer exists (now has 5+ params): the tab view builder
        // call moved out of this method into a per-tab handler method `handler(TabItem, int, X)V`
        // that is invoked inside the iterator loop, and the builder signature also changed.
        val channelTabName = if (channelTabBuilderFingerprint.all.isNotEmpty()) {
            val channelTabBuilder = channelTabBuilderFingerprint.all.distinctBy { it.returnType to it.parameterTypes }.single()
            channelTabRendererFingerprint.point {
                opcode(Opcode.INVOKE_INTERFACE)
                where {
                    methodRef?.let {
                        it.returnType == channelTabBuilder.returnType && it.parameterTypes == channelTabBuilder.parameterTypes
                    } == true
                }
            }
        } else {
            channelTabRendererFingerprint.point {
                invokeVirtual { owner(channelTabRendererFingerprint.owner); returns("V"); paramCount(3) }
                where { methodRef?.parameterTypes?.get(1) == "I" }
            }.callee().point {
                invoke(Opcode.INVOKE_INTERFACE, Opcode.INVOKE_INTERFACE_RANGE) { returns("Landroid/view/View;") }
                where {
                    methodRef?.parameterTypes?.let {
                        it.size >= 3 && it.take(3) == listOf("Ljava/lang/CharSequence;", "Ljava/lang/CharSequence;", "Z")
                    } == true
                }
            }
        }.previous { opcode(Opcode.IGET_OBJECT) }.field()

        ChannelTabs.channelTabName.implement {
            returnValue(
                param(0).cast(channelTabClass).field(channelTabRenderer)
                    .cast(channelTabName.owner).field(channelTabName)
            )
        }

        channelTabRendererFingerprint.point {
            invokeInterface { name("addAll"); paramCount(1) }
        }.captureArgumentAs("tabs", 0)
            .captureArgumentAs("originalTabs", 1)
            .also { addAll ->
                addAll.before { FeedPatch.setChannelTabs(capture("tabs"), capture("originalTabs")) }
                addAll.after { FeedPatch.hideChannelTabs(capture("tabs")) }
            }

        // endregion

        addLithoFilter(FEED_COMPONENTS_FILTER_CLASS_DESCRIPTOR)

        // The community posts are not hidden on the community page of a channel.
        addBrowseIdHook(FeedComponentsFilter.setBrowseId)
        addSearchResultsHook(FeedComponentsFilter.clearBrowseId)

        addLithoFilter(FEED_VIDEO_VIEWS_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(KEYWORD_FILTER_CLASS_DESCRIPTOR)
        addLithoFilter(AISLIST_FILTER_CLASS_DESCRIPTOR)

        // region add settings

        val hideExpandableCard = if (is_20_26_or_greater) {
            "SETTINGS: HIDE_EXPANDABLE_CARD"
        } else {
            "SETTINGS: LEGACY_HIDE_EXPANDABLE_CARD"
        }

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: FEED",
                "SETTINGS: HIDE_FEED_COMPONENTS",
                hideExpandableCard
            )
        )
        onAction(AisListSettings.aislistHiddenDay) { AiSListStats.resetHiddenDay(activity) }
        onAction(AisListSettings.aislistHiddenAllTime) { AiSListStats.resetHiddenAllTime(activity) }
        onSummary(AisListSettings.aislistHiddenDay) { returnValue(AiSListStats.hiddenDaySummary()) }
        onSummary(AisListSettings.aislistHiddenAllTime) { returnValue(AiSListStats.hiddenAllTimeSummary()) }
        onSummary(AisListSettings.aislistBlocklistChannels) { returnValue(AiSListStats.blocklistSummary()) }
        onSummary(AisListSettings.aislistWarnlistChannels) { returnValue(AiSListStats.warnlistSummary()) }
        onAction(AisListSettings.hideAislistAttribution) { UrlLink.open(activity, string("https://aisloplist.com")) }
        HIDE_FEED_COMPONENTS.markIncluded()

        // endregion

    }
}
