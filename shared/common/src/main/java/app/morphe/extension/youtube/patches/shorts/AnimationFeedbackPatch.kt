package app.morphe.extension.youtube.patches.shorts

import app.morphe.extension.youtube.settings.ShortsPlayerComponentsAnimationFeedbackSettings
import app.morphe.extension.shared.settings.SettingValues
import app.morphe.extension.shared.utils.ResourceUtils
import app.morphe.extension.youtube.patches.utils.LottieAnimationViewPatch
import app.reseam.runtime.Export
import com.airbnb.lottie.LottieAnimationView

@Suppress("unused")
object AnimationFeedbackPatch {
    private val CURRENT_TYPE = SettingValues.enumValue(ShortsPlayerComponentsAnimationFeedbackSettings.animationType, AnimationFeedbackPatch.AnimationType::class.java)

    val pauseTapFeedbackHidden: Int by lazy {
        ResourceUtils.getRawIdentifier("pause_tap_feedback_hidden")
    }

    val playTapFeedbackHidden: Int by lazy {
        ResourceUtils.getRawIdentifier("play_tap_feedback_hidden")
    }

    /**
     * Injection point.
     */
    @Export
    @JvmStatic
    fun getShortsLikeFeedbackId(originalId: Int): Int {
        return if (CURRENT_TYPE == AnimationType.ORIGINAL || CURRENT_TYPE.rawRes == 0)
            return originalId
        else CURRENT_TYPE.rawRes
    }

    /**
     * Injection point.
     */
    @Export
    @JvmStatic
    fun setShortsLikeFeedback(lottieAnimationView: LottieAnimationView?) {
        if (CURRENT_TYPE != AnimationType.ORIGINAL) {
            lottieAnimationView?.let {
                LottieAnimationViewPatch.setLottieAnimationRawResources(
                    it,
                    CURRENT_TYPE.rawRes
                )
            }
        }
    }

    /**
     * Injection point.
     */
    @Export
    @JvmStatic
    fun setShortsPauseFeedback(lottieAnimationView: LottieAnimationView?) {
        if (ShortsPlayerComponentsAnimationFeedbackSettings.hideShortsPlayPauseButtonBackground.value) {
            if (pauseTapFeedbackHidden != 0) {
                lottieAnimationView?.let {
                    LottieAnimationViewPatch.setLottieAnimationRawResources(
                        it,
                        pauseTapFeedbackHidden
                    )
                }
            }
        }
    }

    /**
     * Injection point.
     */
    @Export
    @JvmStatic
    fun setShortsPlayFeedback(lottieAnimationView: LottieAnimationView?) {
        if (ShortsPlayerComponentsAnimationFeedbackSettings.hideShortsPlayPauseButtonBackground.value) {
            if (playTapFeedbackHidden != 0) {
                lottieAnimationView?.let {
                    LottieAnimationViewPatch.setLottieAnimationRawResources(
                        it,
                        playTapFeedbackHidden
                    )
                }
            }
        }
    }

    enum class AnimationType(jsonName: String) {
        /**
         * Unmodified type, and same as un-patched.
         */
        ORIGINAL(""),
        THUMBS_UP("like_tap_feedback"),
        THUMBS_UP_CAIRO("like_tap_feedback_cairo"),
        HEART("like_tap_feedback_heart"),
        HEART_TINT("like_tap_feedback_heart_tint"),
        HIDDEN("like_tap_feedback_hidden");

        /**
         * Animation id.
         */
        val rawRes: Int = if (jsonName.isNotEmpty())
            ResourceUtils.getRawIdentifier(jsonName)
        else
            0
    }
}
