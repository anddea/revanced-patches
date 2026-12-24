package app.morphe.extension.music.patches.general;

import app.morphe.extension.shared.settings.YouTubeSharedSettings;
import app.reseam.runtime.Export;

import app.morphe.extension.music.settings.GeneralSettings;

@SuppressWarnings("unused")
public class CairoSplashAnimationPatch {

    @Export
    public static boolean disableCairoSplashAnimation(boolean original) {
        return original
                && !GeneralSettings.disableCairoSplashAnimation.getValue()
                && "original".equals(YouTubeSharedSettings.customBrandingIcon.getValue());
    }
}
