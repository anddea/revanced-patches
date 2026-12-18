package app.morphe.extension.youtube.patches.utils;

import com.airbnb.lottie.LottieAnimationView;

import app.morphe.extension.shared.utils.Logger;

public class LottieAnimationViewPatch {

    public static void setLottieAnimationRawResources(LottieAnimationView lottieAnimationView, int rawRes) {
        if (lottieAnimationView == null) {
            Logger.printDebug(() -> "View is null");
            return;
        }
        if (rawRes == 0) {
            Logger.printDebug(() -> "Resource is not found");
            return;
        }
        LottieAnimationViewActions.setAnimation(lottieAnimationView, rawRes);
    }
}
