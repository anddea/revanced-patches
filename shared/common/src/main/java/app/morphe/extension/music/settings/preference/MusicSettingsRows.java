package app.morphe.extension.music.settings.preference;

import android.app.Activity;
import app.morphe.extension.music.settings.MusicSettingsStrings;
import app.morphe.extension.shared.ui.AboutDialog;
import app.reseam.runtime.Export;

public final class MusicSettingsRows {

    @Export
    public static String defaultAppSettingsSummary() {
        return MusicSettingsStrings.INSTANCE.getRevancedDefaultAppSettingsSummary();
    }

    @Export
    public static String gmsCoreSettingsSummary() {
        return MusicSettingsStrings.INSTANCE.getGmsCoreSettingsSummary();
    }

    @Export
    public static String enableOpusCodecSummary() {
        return MusicSettingsStrings.INSTANCE.getRevancedEnableOpusCodecSummary();
    }

    @Export
    public static void showReplaceNavigationButtonAbout(Activity activity) {
        AboutDialog.show(activity,
                MusicSettingsStrings.INSTANCE.getRevancedReplaceNavigationButtonAboutTitle(),
                MusicSettingsStrings.INSTANCE.getRevancedReplaceNavigationButtonAboutSummary());
    }
}
