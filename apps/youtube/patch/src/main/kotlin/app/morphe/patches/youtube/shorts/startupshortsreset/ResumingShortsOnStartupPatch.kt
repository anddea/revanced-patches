package app.morphe.patches.youtube.shorts.startupshortsreset

import app.morphe.extension.youtube.patches.shorts.bindings.ShortsPatch
import app.morphe.patches.shared.inlinedFeatureFlagReads
import app.morphe.patches.shared.overrideResult
import app.morphe.patches.youtube.utils.compatibility.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.patch.PatchList.DISABLE_RESUMING_SHORTS_ON_STARTUP
import app.morphe.patches.youtube.utils.playservice.is_20_02_or_greater
import app.morphe.patches.youtube.utils.playservice.is_20_39_or_greater
import app.morphe.patches.youtube.utils.playservice.is_21_03_or_greater
import app.morphe.patches.youtube.utils.playservice.versionCheckPatch
import app.morphe.patches.youtube.utils.settings.SettingsRows
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.morphe.patches.youtube.utils.settings.youtubeSettings
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.patch
import app.reseam.patch.point

private val rows = SettingsRows()

@Suppress("unused")
val resumingShortsOnStartupPatch = patch(DISABLE_RESUMING_SHORTS_ON_STARTUP.title) {
    description(DISABLE_RESUMING_SHORTS_ON_STARTUP.summary)
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
        versionCheckPatch
    )

    compatibleWith(COMPATIBILITY_YOUTUBE)

    settings(youtubeSettings) { rows.sections() }

    execute {
        when {
            is_21_03_or_greater -> {
                // The third argument of the state constructor is whether the user was in Shorts.
                UserWasInShortsEvaluateFingerprintMatch0.captureArgumentAs("userWasInShorts", 2).before {
                    capture("userWasInShorts").assign(
                        ShortsPatch.disableResumingStartupShortsPlayerOverride(capture("userWasInShorts"))
                    )
                }
            }
            is_20_39_or_greater -> {
                UserWasInShortsListenerFingerprintMatch2.captureAs("userWasInShorts").after {
                    capture("userWasInShorts").assign(
                        ShortsPatch.disableResumingStartupShortsPlayerOverride(capture("userWasInShorts"))
                    )
                }
            }
            is_20_02_or_greater -> {
                userWasInShortsAlternativeFingerprintStringMatch0
                    .previous { invoke(Opcode.INVOKE_VIRTUAL) { name("booleanValue") } }
                    .next { resultOf() }
                    .captureAs("userWasInShorts")
                    .after {
                        capture("userWasInShorts").assign(
                            ShortsPatch.disableResumingStartupShortsPlayerOverride(capture("userWasInShorts"))
                        )
                    }
            }
            else -> {
                userWasInShortsFingerprint.point {
                    invoke(Opcode.INVOKE_INTERFACE) {
                        owner("Lcom/google/common/util/concurrent/ListenableFuture;")
                        name("isDone")
                    }
                }.before {
                    whenTrue(ShortsPatch.disableResumingStartupShortsPlayer()) { returnVoid() }
                }
            }
        }

        // 21.39: the feature flag getter (flag 45358360) is inlined into its callers, so the
        // config method no longer exists. Override the inlined flag result instead.
        if (UserWasInShortsConfigFingerprint.all.isNotEmpty()) {
            UserWasInShortsConfigFingerprint.single().before {
                whenTrue(ShortsPatch.disableResumingStartupShortsPlayer()) { returnFalse() }
            }
        } else {
            val sites = inlinedFeatureFlagReads(45358360L).all
            sites.forEach { site ->
                site.overrideResult { ShortsPatch.disableResumingStartupShortsPlayerOverride(it) }
            }
            if (sites.isEmpty()) {
                log.warn("\"Disable resuming Shorts player\" is not fully supported in this version. Use YouTube versions up to 21.39.")
            }
        }

        // region add settings

        rows.addPreference(
            arrayOf(
                "PREFERENCE_SCREEN: SHORTS",
                "SETTINGS: DISABLE_RESUMING_SHORTS_PLAYER"
            )
        )
        DISABLE_RESUMING_SHORTS_ON_STARTUP.markIncluded()

        // endregion
    }
}
