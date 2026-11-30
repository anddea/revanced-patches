package app.morphe.extension.youtube.settings;

import static app.morphe.extension.youtube.utils.ExtendedUtils.IS_20_31_OR_GREATER;
import static app.morphe.extension.youtube.utils.ExtendedUtils.isSpoofingToLessThan;

import app.morphe.extension.shared.settings.BaseAppSettings;
import app.morphe.extension.shared.utils.Utils;
import app.reseam.runtime.Export;

public final class YouTubeActivityHook {

    /**
     * Whether YouTube and extension-created icons should use the bold resources.
     *
     * <p>This is intentionally exposed as a field. Referencing it from an extension icon's
     * static initializer also guarantees that this hook class is initialized before the icon
     * selection is made.
     */
    public static final boolean USE_BOLD_ICONS = IS_20_31_OR_GREATER
            && !BaseAppSettings.settingsDisableBoldIcons.getValue()
            && !GeneralSettings.restoreOldSettingsMenus.getValue()
            && !isSpoofingToLessThan("20.31.00");

    static {
        Utils.setAppIsUsingBoldIcons(USE_BOLD_ICONS);
    }

    /**
     * Injection point.
     */
    @SuppressWarnings("unused")
    @Export
    public static boolean disableCairoSettingsFragment(boolean original) {
        return !GeneralSettings.restoreOldSettingsMenus.getValue() && original;
    }

    /**
     * Injection point.
     * <p>
     * Returns the same icon-style decision used by extension-created icons. The static initializer
     * publishes that decision to the legacy shared state for callers that still use it.
     *
     * @param original the value returned by YouTube's feature flag.
     * @return whether YouTube and extension-created icons should use the bold resources.
     */
    @SuppressWarnings("unused")
    @Export
    public static boolean useBoldIcons(boolean original) {
        return USE_BOLD_ICONS;
    }
}
