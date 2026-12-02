package app.morphe.extension.youtube.settings.preference;

import app.morphe.extension.youtube.settings.YouTubeSettingsStrings;
import static app.morphe.extension.shared.utils.IntentUtils.launchWebViewActivity;

import android.app.Dialog;
import android.content.Context;
import android.util.Pair;
import android.widget.LinearLayout;

import app.morphe.extension.shared.ui.CustomDialog;
import app.reseam.runtime.Export;

public final class GetCookiesDialog {
    // Me at the zoo
    private final String YOUTUBE_EMBEDDED_PLAYER_URL =
            "https://www.youtube.com/embed/jNQXAC9IVRw?autoplay=1&mute=1&cc_load_policy=1";
    private final String YOUTUBE_SIGN_IN_URL =
            "https://www.youtube.com/signin";

    private final Context context;

    private GetCookiesDialog(Context context) {
        this.context = context;
    }

    @Export
    public static void show(Context context) {
        new GetCookiesDialog(context).showDialog();
    }

    private void showDialog() {
        Pair<Dialog, LinearLayout> dialogPair = CustomDialog.create(
                context,
                // Title.
                YouTubeSettingsStrings.INSTANCE.getRevancedTranscriptCookiesDialogTitle(),
                // Message.
                YouTubeSettingsStrings.INSTANCE.getRevancedTranscriptCookiesDialogMessage(),
                // No EditText.
                null,
                // OK button text.
                YouTubeSettingsStrings.INSTANCE.getRevancedTranscriptCookiesDialogAuthText(),
                // OK button action.
                () -> launchWebViewActivity(
                        context,
                        false,
                        false,
                        false,
                        YOUTUBE_SIGN_IN_URL
                ),
                // Cancel button action (dismiss only).
                null,
                // Neutral button text.
                YouTubeSettingsStrings.INSTANCE.getRevancedTranscriptCookiesDialogNoAuthText(),
                // Neutral button action.
                () -> launchWebViewActivity(
                        context,
                        true,
                        true,
                        true,
                        YOUTUBE_EMBEDDED_PLAYER_URL
                ),
                // Dismiss dialog when onNeutralClick.
                true
        );
        dialogPair.first.show();
    }
}