/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4324
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to Morphe contributions.
 */

package app.morphe.patches.youtube.interaction.playlist

import app.morphe.extension.youtube.patches.bindings.PlaylistEditResponses
import app.morphe.extension.youtube.patches.bindings.PlaylistPatch
import app.morphe.patches.shared.addInMorpheOrder
import app.morphe.patches.shared.misc.fix.proto.fixProtoLibraryPatch
import app.morphe.patches.shared.morpheOrderPatch
import app.morphe.patches.youtube.interaction.feedactions.FeedComponentHostLayoutFingerprint
import app.morphe.patches.youtube.interaction.feedactions.FeedComponentHostTouchFingerprint
import app.morphe.patches.youtube.utils.commandrouter.parseProto
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.navigation.addBrowseIdHook
import app.morphe.patches.youtube.utils.navigation.addSearchResultsHook
import app.morphe.patches.youtube.utils.navigation.browseIdHookPatch
import app.morphe.patches.youtube.utils.patch.PatchList.PLAYLIST_IMPROVEMENTS
import app.morphe.patches.youtube.utils.playertype.playerTypeHookPatch
import app.morphe.patches.youtube.utils.playservice.is_21_05_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.patch

private val rows = SettingsRows()

@Suppress("unused")
val playlistPatch = patch(PLAYLIST_IMPROVEMENTS.title) {
    description(PLAYLIST_IMPROVEMENTS.summary)
    dependsOn(
        morpheOrderPatch,
        morpheOrderPatch,
        sharedExtensionPatch,
        fixProtoLibraryPatch,
        settingsPatch,
        // Finds if a playlist page is shown.
        browseIdHookPatch,
        // Finds if the player covers the playlist.
        playerTypeHookPatch,
        versionCheckPatch,
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: PLAYLIST_IMPROVEMENTS"))
        PLAYLIST_IMPROVEMENTS.markIncluded()

        addBrowseIdHook(PlaylistPatch.setBrowseId)
        addSearchResultsHook(PlaylistPatch.clearBrowseId)

        // region Wide drag handles.

        // Drag handles of regular views. The original code reuses the view register.
        DragHandleTouchListenerFingerprint.before { PlaylistPatch.onDragHandleCreated(param(0)) }

        // Litho sets the size of the drag handle of its rows, so instead
        // the row host forwards the touches of a wider area to the handle.
        // Before 21.05, ComponentHost does not override onInterceptTouchEvent().
        if (is_21_05_or_greater) {
            addInMorpheOrder(FeedComponentHostLayoutFingerprint, PlaylistPatch.onComponentHostLayout) {
                FeedComponentHostLayoutFingerprint.after { PlaylistPatch.onComponentHostLayout(thisObject) }
            }

            ComponentHostInterceptTouchFingerprint.before {
                whenTrue(PlaylistPatch.onComponentHostInterceptTouch(thisObject, param(0))) { returnTrue() }
            }
        }

        // endregion

        // region Long press to reorder.

        if (is_21_05_or_greater) {
            rows.addPreference(arrayOf("PREFERENCE_SCREEN: FEED", "SETTINGS: PLAYLIST_LONG_PRESS_DRAG"))

            addInMorpheOrder(FeedComponentHostTouchFingerprint, PlaylistPatch.onComponentHostTouch) {
                FeedComponentHostTouchFingerprint.before {
                    whenTrue(PlaylistPatch.onComponentHostTouch(thisObject, param(0))) { returnTrue() }
                }
            }
        }

        // endregion

        // region Hide removal snackbar.

        val playlistIdField = PlaylistEditCallbackConstructorFingerprintMatch0.field()
        val actionsField = PlaylistEditCallbackConstructorFingerprintMatch1.field()
        val responseMethod = queueSaveEditSuccessFingerprint(QueueSaveEditErrorFingerprint.owner)
        val responseType = responseMethod.parameterTypes.single()

        PlaylistEditResponses.parse.implement { returnValue(parseProto(responseType, param(0))) }

        // The toasts are removed before the app runs the actions of the response.
        responseMethod.before {
            param(0).assign(
                PlaylistPatch.onPlaylistEditResponse(
                    thisObject.field(playlistIdField),
                    thisObject.field(actionsField),
                    param(0),
                ).cast(responseType)
            )
        }

        // endregion
    }
}
