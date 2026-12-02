/*
 * Copyright (C) 2022-2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - inotia00 (https://github.com/inotia00)
 *
 * Licensed under the GNU General Public License v3.0.
 * Modified by lavinhoque33, 2026-10-13.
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

package app.morphe.patches.youtube.utils.returnyoutubedislike

import app.morphe.extension.shared.settings.preference.bindings.UrlLink
import app.morphe.extension.youtube.patches.utils.bindings.ReturnYouTubeDislikePatch
import app.morphe.extension.youtube.settings.ReturnYouTubeDislikeSettings
import app.morphe.patches.shared.overrideLiteralResult
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.shared.textcomponent.hookTextComponent
import app.morphe.patches.shared.textcomponent.textComponentPatch
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.componentlist.hookElementList
import app.morphe.patches.youtube.utils.componentlist.lazilyConvertedElementHookPatch
import app.morphe.patches.youtube.utils.fix.litho.lithoLayoutPatch
import app.morphe.patches.youtube.utils.patch.PatchList.RETURN_YOUTUBE_DISLIKE
import app.morphe.patches.youtube.utils.playservice.is_18_49_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_07_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.rollingNumberTextViewAnimationUpdateFingerprint
import app.morphe.patches.youtube.utils.rollingNumberTextViewFingerprint
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.morphe.patches.youtube.video.information.videoInformationPatch
import app.morphe.patches.youtube.video.videoid.hookPlayerResponseVideoId
import app.morphe.patches.youtube.video.videoid.hookVideoId
import app.morphe.patches.youtube.player.action.restoreOldVideoActionBarPatch
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.invokeRegisters
import app.reseam.patch.dex.methodRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.regA
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.methodTarget
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.points
import app.reseam.patch.settings.onAction

internal val returnYouTubeDislikeRollingNumberPatch = patch {
    dependsOn(versionCheckPatch)

    execute {
        if (!is_18_49_or_greater) {
            return@execute
        }

        val rollingNumberClass = RollingNumberSetterFingerprintMatch0.instruction.typeRef!!
        val charSequenceField = methodTarget("rollingNumberConstructor") {
            bytecode.findClass(rollingNumberClass)!!.directMethods.first { it.name == "<init>" }
        }.point { opcode(Opcode.IPUT_OBJECT) }.field("charSequenceField")

        RollingNumberSetterFingerprintMatch0.captureAs("rollingNumber").after {
            val rollingNumber = capture("rollingNumber")
            rollingNumber.set(
                charSequenceField,
                ReturnYouTubeDislikePatch.onRollingNumberLoaded(param(1), rollingNumber.field(charSequenceField)),
            )
        }

        // Rolling Number text views use the measured width of the raw string for layout.
        // Modify the measure text calculation to include the left drawable separator if needed.
        val width = RollingNumberMeasureAnimatedTextFingerprintMatch4.previous { opcode(Opcode.ADD_FLOAT_2ADDR) }
        val widthRegister = checkNotNull(width.instruction.regA)
        // Read the accumulated width at the first use after the loop, including an empty string.
        width.next { opcode(Opcode.GOTO) }
            .next {
                where {
                    (opcode == Opcode.RETURN && regA == widthRegister) ||
                        (methodRef?.definingClass == "Ljava/lang/Math;" &&
                            methodRef?.name == "max" &&
                            invokeRegisters?.firstOrNull() == widthRegister)
                }
            }
            .captureArgumentAs("measuredTextWidth", 0, "F")
            .before {
                capture("measuredTextWidth").assign(
                    ReturnYouTubeDislikePatch.onRollingNumberMeasured(paramOfType("Ljava/lang/String;"), capture("measuredTextWidth")),
                )
            }

        RollingNumberMeasureStaticLabelFingerprintMatch0
            .next { opcode(Opcode.MOVE_RESULT) }
            .overrideResult { ReturnYouTubeDislikePatch.onRollingNumberMeasured(paramOfType("Ljava/lang/String;"), it) }

        // The rolling number Span is missing styling since it's initially set as a String.
        // Modify the UI text view and use the styled like/dislike Span.
        arrayOf(
            // Initial TextView is set in this method.
            rollingNumberTextViewFingerprint,

            // Video less than 24 hours after uploaded, like counts will be updated in real time.
            // Whenever like counts are updated, TextView is set in this method.
            rollingNumberTextViewAnimationUpdateFingerprint
        ).forEach { method ->
            // YouTube 21.39 added a two-line branch with its own setText before the bitmap
            // ImageSpan setText, so hooking only the first call left the regular path showing
            // YouTube's bitmap of the raw text (separator placeholder visible).
            // Hook every setText.
            method.points { where { methodRef?.name == "setText" } }.all
                .also { check(it.isNotEmpty()) { "No setText call in $method" } }
                .forEach { setText ->
                    setText.captureArgumentAs("textView", 0)
                        .captureArgumentAs("textSpan", 1)
                        .before {
                            capture("textSpan").assign(
                                ReturnYouTubeDislikePatch.updateRollingNumber(capture("textView"), capture("textSpan")),
                            )
                        }
                }
        }
    }
}

private val rows = SettingsRows()

@Suppress("unused")
val returnYouTubeDislikePatch = patch(RETURN_YOUTUBE_DISLIKE.title) {
    description(RETURN_YOUTUBE_DISLIKE.summary)
    compatibleWith(COMPATIBILITY_YOUTUBE)

    dependsOn(
        settingsPatch,
        returnYouTubeDislikeRollingNumberPatch,
        textComponentPatch,
        lithoLayoutPatch,
        restoreOldVideoActionBarPatch,
        videoInformationPatch,
        lazilyConvertedElementHookPatch,
    )

    settings(youtubeSettings) { rows.sections() }

    execute {
        // Hook the endpoint parser instead of three endpoint methods. Playlist actions use the
        // same endpoint names but omit the video ID, so passing both values lets the extension
        // reject them without generating incorrect RYD requests.
        val endpointServiceNameField = EndpointServiceNameFingerprintMatch1.field("endpointServiceNameField")
        val likeEndpointParserClass = DislikeFingerprint.method.classDef.superclass!!
        val videoIdField = requestParameterCheckFingerprintMatch2(
            requestParameterCheckFingerprint(likeEndpointParserClass)
        ).field("videoIdField")

        likeEndpointParserFingerprintMatch1(
            likeEndpointParserFingerprint(likeEndpointParserClass),
            likeEndpointParserClass,
        ).captureAs("likeEndpointTarget", videoIdField.owner).after {
            ReturnYouTubeDislikePatch.sendVote(
                thisObject.field(endpointServiceNameField),
                capture("likeEndpointTarget").field(videoIdField),
            )
        }

        hookTextComponent(ReturnYouTubeDislikePatch.onLithoTextLoaded)
        hookElementList(ReturnYouTubeDislikePatch.onLazilyConvertedElementLoaded)

        // region Inject newVideoLoaded event handler to update dislikes when a new video is loaded
        hookVideoId(ReturnYouTubeDislikePatch.newVideoLoaded)

        // Hook the player response video id, to start loading RYD sooner in the background.
        hookPlayerResponseVideoId(ReturnYouTubeDislikePatch.preloadVideoId)

        // endregion

        if (is_20_07_or_greater) {
            // Turn off a/b flag that enables new code for creating litho spans.
            // If enabled then the litho text span hook is never called.
            // Target code is very obfuscated and exactly what the code does is not clear.
            TextComponentFeatureFlagFingerprint.point { literal(LITHO_NEW_TEXT_COMPONENT_FEATURE_FLAG) }
                .overrideLiteralResult { bool(false) }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: RETURN_YOUTUBE_DISLIKE"
            )
        )
        onAction(ReturnYouTubeDislikeSettings.rydAttribution) {
            UrlLink.open(activity, string("https://returnyoutubedislike.com"))
        }
        RETURN_YOUTUBE_DISLIKE.markIncluded()

        // endregion
    }
}
